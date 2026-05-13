package com.afquintana.fakegps.domain.model

data class FakeLocation(
    val latitude: Double,
    val longitude: Double,
) {
    val isValid: Boolean
        get() = latitude in MIN_LATITUDE..MAX_LATITUDE &&
            longitude in MIN_LONGITUDE..MAX_LONGITUDE

    companion object {
        const val MIN_LATITUDE = -90.0
        const val MAX_LATITUDE = 90.0
        const val MIN_LONGITUDE = -180.0
        const val MAX_LONGITUDE = 180.0

        val Madrid = FakeLocation(
            latitude = 40.416775,
            longitude = -3.703790,
        )
    }
}

