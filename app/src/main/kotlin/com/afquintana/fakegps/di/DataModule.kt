package com.afquintana.fakegps.di

import com.afquintana.fakegps.data.analytics.FirebaseAnalyticsLogger
import com.afquintana.fakegps.data.analytics.FirebaseCrashReporter
import com.afquintana.fakegps.data.location.AndroidMockLocationRepository
import com.afquintana.fakegps.domain.analytics.AnalyticsLogger
import com.afquintana.fakegps.domain.analytics.CrashReporter
import com.afquintana.fakegps.domain.repository.MockLocationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindMockLocationRepository(
        repository: AndroidMockLocationRepository,
    ): MockLocationRepository

    @Binds
    @Singleton
    abstract fun bindAnalyticsLogger(
        logger: FirebaseAnalyticsLogger,
    ): AnalyticsLogger

    @Binds
    @Singleton
    abstract fun bindCrashReporter(
        reporter: FirebaseCrashReporter,
    ): CrashReporter
}

