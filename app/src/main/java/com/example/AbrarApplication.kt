package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import com.example.core.AppContainer

class AbrarApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            container.iconCache.clear()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            container.iconCache.trimHalf()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        container.iconCache.clear()
    }
}
