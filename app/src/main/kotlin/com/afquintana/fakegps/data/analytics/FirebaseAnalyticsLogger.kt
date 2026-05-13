package com.afquintana.fakegps.data.analytics

import android.content.Context
import android.os.Bundle
import com.afquintana.fakegps.domain.analytics.AnalyticsLogger
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAnalyticsLogger @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : AnalyticsLogger {

    private val analytics by lazy(LazyThreadSafetyMode.NONE) {
        runCatching { FirebaseAnalytics.getInstance(context) }.getOrNull()
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        val bundle = Bundle().apply {
            params.forEach { (key, value) ->
                putString(key.take(MAX_PARAM_KEY_LENGTH), value.take(MAX_PARAM_VALUE_LENGTH))
            }
        }
        runCatching { analytics?.logEvent(name.take(MAX_EVENT_NAME_LENGTH), bundle) }
    }

    private companion object {
        const val MAX_EVENT_NAME_LENGTH = 40
        const val MAX_PARAM_KEY_LENGTH = 40
        const val MAX_PARAM_VALUE_LENGTH = 100
    }
}
