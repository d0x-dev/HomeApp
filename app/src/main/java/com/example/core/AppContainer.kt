package com.example.core

import android.content.Context
import com.example.authentication.PinSecurityManager
import com.example.data.local.AbrarDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.LauncherRepository
import com.example.performance.DevicePerformanceAdvisor
import com.example.performance.DeviceResourceProfile
import com.example.systemintegration.AbrarAppWidgetHost
import com.example.systemintegration.AppCatalogManager
import com.example.systemintegration.IconCache
import com.example.systemintegration.IconPackLoader
import com.example.systemintegration.OnlineIconPackManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AbrarDatabase by lazy { AbrarDatabase.getInstance(appContext) }
    val settingsStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val repository: LauncherRepository by lazy { LauncherRepository(database.launcherDao(), settingsStore) }

    val iconCache: IconCache by lazy { IconCache() }
    val iconPackLoader: IconPackLoader by lazy { IconPackLoader(appContext) }
    val onlineIconPackManager: OnlineIconPackManager by lazy { OnlineIconPackManager(appContext) }
    val appCatalog: AppCatalogManager by lazy {
        AppCatalogManager(appContext, iconCache, iconPackLoader, onlineIconPackManager)
    }
    val pinSecurity: PinSecurityManager by lazy { PinSecurityManager(appContext) }
    val widgetHost: AbrarAppWidgetHost by lazy { AbrarAppWidgetHost(appContext) }
    val deviceProfile: DeviceResourceProfile by lazy { DevicePerformanceAdvisor.inspect(appContext) }
}
