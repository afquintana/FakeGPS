package com.afquintana.fakegps.domain.analytics

interface AnalyticsLogger {
    fun logEvent(name: String, params: Map<String, String> = emptyMap())
}

