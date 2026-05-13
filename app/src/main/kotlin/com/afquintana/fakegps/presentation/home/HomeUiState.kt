package com.afquintana.fakegps.presentation.home

import com.afquintana.fakegps.domain.model.FakeLocation
import com.afquintana.fakegps.domain.model.MockLocationStatus

data class HomeUiState(
    val selectedLocation: FakeLocation = FakeLocation.Madrid,
    val latitudeText: String = "",
    val longitudeText: String = "",
    val status: MockLocationStatus = MockLocationStatus.Stopped,
    val hasCoordinateError: Boolean = false,
) {
    val isRunning: Boolean
        get() = status is MockLocationStatus.Running
}

