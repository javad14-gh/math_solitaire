package com.math.solitaire

import android.app.Application
import com.math.solitaire.analytics.Analytics

class MathApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Analytics.init(this)
    }
}