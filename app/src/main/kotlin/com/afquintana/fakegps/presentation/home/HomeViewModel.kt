package com.afquintana.fakegps.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.afquintana.fakegps.domain.analytics.AnalyticsLogger
import com.afquintana.fakegps.domain.analytics.CrashReporter
import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.model.MockLocationResult
import com.afquintana.fakegps.domain.usecase.ObserveMockLocationStatusUseCase
import com.afquintana.fakegps.domain.usecase.StartMockLocationUseCase
import com.afquintana.fakegps.domain.usecase.StopMockLocationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeMockLocationStatusUseCase: ObserveMockLocationStatusUseCase,
    private val startMockLocationUseCase: StartMockLocationUseCase,
    private val stopMockLocationUseCase: StopMockLocationUseCase,
    private val analyticsLogger: AnalyticsLogger,
    private val crashReporter: CrashReporter,
) : ViewModel() {

    private val selectedLocation = MutableStateFlow(FakeLocation.Madrid)
    private val latitudeText = MutableStateFlow(FakeLocation.Madrid.latitude.toCoordinateText())
    private val longitudeText = MutableStateFlow(FakeLocation.Madrid.longitude.toCoordinateText())
    private val hasCoordinateError = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        selectedLocation,
        latitudeText,
        longitudeText,
        observeMockLocationStatusUseCase(),
        hasCoordinateError,
    ) { location, latitude, longitude, status, hasError ->
        HomeUiState(
            selectedLocation = location,
            latitudeText = latitude,
            longitudeText = longitude,
            status = status,
            hasCoordinateError = hasError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            selectedLocation = FakeLocation.Madrid,
            latitudeText = FakeLocation.Madrid.latitude.toCoordinateText(),
            longitudeText = FakeLocation.Madrid.longitude.toCoordinateText(),
        ),
    )

    init {
        analyticsLogger.logEvent("home_screen_opened")
    }

    fun onMapLocationSelected(latitude: Double, longitude: Double) {
        val location = FakeLocation(latitude, longitude)
        if (!location.isValid) return

        selectedLocation.value = location
        latitudeText.value = latitude.toCoordinateText()
        longitudeText.value = longitude.toCoordinateText()
        hasCoordinateError.value = false
        analyticsLogger.logEvent("map_location_selected")
    }

    fun onLatitudeChanged(value: String) {
        latitudeText.value = value
        hasCoordinateError.value = false
        updateSelectedLocationFromInput()
    }

    fun onLongitudeChanged(value: String) {
        longitudeText.value = value
        hasCoordinateError.value = false
        updateSelectedLocationFromInput()
    }

    fun applyManualCoordinates() {
        val location = parseInputLocation()
        if (location == null) {
            hasCoordinateError.value = true
            analyticsLogger.logEvent("manual_location_invalid")
            return
        }

        selectedLocation.value = location
        hasCoordinateError.value = false
        analyticsLogger.logEvent("manual_location_applied")
    }

    fun startMocking() {
        val location = parseInputLocation() ?: selectedLocation.value
        if (!location.isValid) {
            hasCoordinateError.value = true
            analyticsLogger.logEvent("mock_location_invalid")
            return
        }

        viewModelScope.launch {
            when (val result = startMockLocationUseCase(location)) {
                MockLocationResult.Success -> {
                    selectedLocation.value = location
                    hasCoordinateError.value = false
                    analyticsLogger.logEvent(
                        name = "mock_location_started",
                        params = mapOf("source" to "home"),
                    )
                }

                is MockLocationResult.Failure -> {
                    analyticsLogger.logEvent(
                        name = "mock_location_failed",
                        params = mapOf("reason" to result.error.name.lowercase(Locale.US)),
                    )
                    crashReporter.record(
                        throwable = IllegalStateException("Mock location failed: ${result.error}"),
                        message = "Mock location start failed",
                    )
                }
            }
        }
    }

    fun stopMocking() {
        viewModelScope.launch {
            stopMockLocationUseCase()
            analyticsLogger.logEvent("mock_location_stopped")
        }
    }

    private fun updateSelectedLocationFromInput() {
        parseInputLocation()?.let { selectedLocation.value = it }
    }

    private fun parseInputLocation(): FakeLocation? {
        val latitude = latitudeText.value.toCoordinateDouble() ?: return null
        val longitude = longitudeText.value.toCoordinateDouble() ?: return null
        return FakeLocation(latitude, longitude).takeIf { it.isValid }
    }

    private fun String.toCoordinateDouble(): Double? = trim()
        .replace(',', '.')
        .toDoubleOrNull()

    private fun Double.toCoordinateText(): String = String.format(Locale.US, "%.6f", this)
}

