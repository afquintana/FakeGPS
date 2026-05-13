package com.afquintana.fakegps.presentation.map

import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface

class MapBridge(
    private val onLocationSelected: (Double, Double) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onLocationSelected(latitude: String, longitude: String) {
        val parsedLatitude = latitude.toDoubleOrNull() ?: return
        val parsedLongitude = longitude.toDoubleOrNull() ?: return
        mainHandler.post {
            onLocationSelected(parsedLatitude, parsedLongitude)
        }
    }
}

