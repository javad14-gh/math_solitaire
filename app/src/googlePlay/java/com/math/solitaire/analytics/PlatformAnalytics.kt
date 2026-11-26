package com.math.solitaire.analytics

import android.app.Application

object PlatformAnalytics {
    fun create(app: Application): AnalyticsTracker = NoOpTracker
}