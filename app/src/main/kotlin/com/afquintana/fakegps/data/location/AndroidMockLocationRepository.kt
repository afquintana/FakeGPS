@file:Suppress("DEPRECATION")

package com.afquintana.fakegps.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.SystemClock
import com.afquintana.fakegps.di.ApplicationScope
import com.afquintana.fakegps.di.IoDispatcher
import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.model.MockLocationError
import com.afquintana.fakegps.domain.model.MockLocationResult
import com.afquintana.fakegps.domain.model.MockLocationStatus
import com.afquintana.fakegps.domain.repository.MockLocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidMockLocationRepository @Inject constructor(
    @ApplicationContext context: Context,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : MockLocationRepository {

    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    private val _status = MutableStateFlow<MockLocationStatus>(MockLocationStatus.Stopped)
    private var mockingJob: Job? = null
    private var activeProviders = emptyList<String>()

    override val status: StateFlow<MockLocationStatus> = _status.asStateFlow()

    override suspend fun start(location: FakeLocation): MockLocationResult = withContext(ioDispatcher) {
        if (!location.isValid) {
            val failure = MockLocationResult.Failure(MockLocationError.InvalidCoordinates)
            _status.value = MockLocationStatus.Failed(failure.error)
            return@withContext failure
        }

        runCatching {
            stop()
            val providerFailures = mutableListOf<Throwable>()
            activeProviders = providers.mapNotNull { provider ->
                runCatching {
                    prepareProvider(provider)
                    provider
                }.onFailure { throwable ->
                    providerFailures += throwable
                }.getOrNull()
            }

            if (activeProviders.isEmpty()) {
                providerFailures.firstOrNull()?.let { throw it }
                throw IllegalArgumentException("No mock providers available")
            }

            setMockLocationForProviders(location)
            mockingJob = applicationScope.launch(ioDispatcher) {
                while (isActive) {
                    setMockLocationForProviders(location)
                    delay(MOCK_INTERVAL_MILLIS)
                }
            }
            _status.value = MockLocationStatus.Running(location)
            MockLocationResult.Success
        }.getOrElse { throwable ->
            val error = throwable.toMockLocationError()
            _status.value = MockLocationStatus.Failed(error)
            MockLocationResult.Failure(error)
        }
    }

    override suspend fun stop() {
        withContext(ioDispatcher) {
            mockingJob?.cancel()
            mockingJob = null
            activeProviders.forEach { provider ->
                runCatching { locationManager.removeTestProvider(provider) }
            }
            activeProviders = emptyList()
            _status.value = MockLocationStatus.Stopped
        }
    }

    @SuppressLint("NewApi", "WrongConstant")
    private fun prepareProvider(provider: String) {
        runCatching { locationManager.removeTestProvider(provider) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val properties = ProviderProperties.Builder()
                .setAccuracy(ProviderProperties.ACCURACY_FINE)
                .setPowerUsage(ProviderProperties.POWER_USAGE_LOW)
                .build()
            locationManager.addTestProvider(provider, properties)
        } else {
            @Suppress("DEPRECATION")
            locationManager.addTestProvider(
                provider,
                false,
                false,
                false,
                false,
                true,
                true,
                true,
                Criteria.POWER_LOW,
                Criteria.ACCURACY_FINE,
            )
        }

        @Suppress("DEPRECATION")
        locationManager.setTestProviderEnabled(provider, true)
    }

    private fun setMockLocationForProviders(location: FakeLocation) {
        activeProviders.forEach { provider ->
            locationManager.setTestProviderLocation(provider, location.toAndroidLocation(provider))
        }
    }

    private fun FakeLocation.toAndroidLocation(provider: String) = Location(provider).apply {
        latitude = this@toAndroidLocation.latitude
        longitude = this@toAndroidLocation.longitude
        accuracy = MOCK_ACCURACY_METERS
        time = System.currentTimeMillis()
        elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    }

    private fun Throwable.toMockLocationError() = when (this) {
        is SecurityException -> MockLocationError.MockLocationNotEnabled
        is IllegalArgumentException -> MockLocationError.ProviderUnavailable
        else -> MockLocationError.Unknown
    }

    private companion object {
        const val MOCK_INTERVAL_MILLIS = 1_000L
        const val MOCK_ACCURACY_METERS = 3f
    }
}
