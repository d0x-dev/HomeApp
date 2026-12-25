package com.example.systemintegration

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Context

class AbrarAppWidgetHost(context: Context) {
    val widgetManager: AppWidgetManager = AppWidgetManager.getInstance(context.applicationContext)
    val widgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, HOST_ID)

    fun startListening() {
        runCatching { widgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { widgetHost.stopListening() }
    }

    fun allocateId(): Int = widgetHost.allocateAppWidgetId()

    fun deleteId(id: Int) {
        runCatching { widgetHost.deleteAppWidgetId(id) }
    }

    companion object {
        const val HOST_ID = 2048
    }
}
