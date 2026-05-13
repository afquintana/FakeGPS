package com.afquintana.fakegps.data.analytics

import com.afquintana.fakegps.domain.analytics.CrashReporter
import com.google.firebase.crashlytics.FirebaseCrashlytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseCrashReporter @Inject constructor() : CrashReporter {

    private val crashlytics by lazy(LazyThreadSafetyMode.NONE) {
        runCatching { FirebaseCrashlytics.getInstance() }.getOrNull()
    }

    override fun record(throwable: Throwable, message: String?) {
        runCatching {
            message?.let { crashlytics?.log(it.take(MAX_LOG_LENGTH)) }
            crashlytics?.recordException(throwable)
        }
    }

    private companion object {
        const val MAX_LOG_LENGTH = 1_000
    }
}

