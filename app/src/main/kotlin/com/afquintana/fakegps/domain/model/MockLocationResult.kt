package com.afquintana.fakegps.domain.model

sealed interface MockLocationResult {
    data object Success : MockLocationResult
    data class Failure(val error: MockLocationError) : MockLocationResult
}

