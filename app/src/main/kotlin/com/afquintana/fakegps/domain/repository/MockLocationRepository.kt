package com.afquintana.fakegps.domain.repository

import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.model.MockLocationResult
import com.afquintana.fakegps.domain.model.MockLocationStatus
import kotlinx.coroutines.flow.StateFlow

interface MockLocationRepository {
    val status: StateFlow<MockLocationStatus>

    suspend fun start(location: FakeLocation): MockLocationResult

    suspend fun stop()
}

