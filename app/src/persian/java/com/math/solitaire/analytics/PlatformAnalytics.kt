package com.math.solitaire.analytics

import android.app.Application
import com.math.solitaire.BuildConfig
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig

object PlatformAnalytics {
    private const val API_KEY = "c95745b0-5440-4550-a4d3-8bda80b39a27"

    fun create(app: Application): AnalyticsTracker {
        val config = AppMetricaConfig.newConfigBuilder(API_KEY)
            .apply { if (BuildConfig.DEBUG) withLogs() }
            .build()
        AppMetrica.activate(app, config)
        AppMetrica.enableActivityAutoTracking(app)

        return object : AnalyticsTracker {
            override fun logEvent(name: String, params: Map<String, Any>) {
                AppMetrica.reportEvent(name, params)
            }
        }
    }
}