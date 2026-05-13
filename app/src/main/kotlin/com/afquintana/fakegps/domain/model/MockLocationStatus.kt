package com.afquintana.fakegps.domain.model

sealed interface MockLocationStatus {
    data object Stopped : MockLocationStatus
    data class Running(val location: FakeLocation) : MockLocationStatus
    data class Failed(val error: MockLocationError) : MockLocationStatus
}

