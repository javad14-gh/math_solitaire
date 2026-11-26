package com.math.solitaire.analytics

import android.app.Application
import com.math.solitaire.BuildConfig
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig

object PlatformAnalytics {
    private const val API_KEY = "YOUR_APPMETRICA_API_KEY" // TODO(math): create a new app in AppMetrica; invalid key => analytics stays off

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