package com.afquintana.fakegps.domain.analytics

interface CrashReporter {
    fun record(throwable: Throwable, message: String? = null)
}

