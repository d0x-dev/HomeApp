package com.example.ui.state

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AbrarApplication
import com.example.core.AbrarBuiltIns
import com.example.core.BuiltInWidgetType
import com.example.core.ContactResult
import com.example.core.DownloadedIconPackInfo
import com.example.core.FolderModel
import com.example.core.GestureAction
import com.example.core.GestureTrigger
import com.example.core.HomeItem
import com.example.core.IconPackDownloadState
import com.example.core.IconPackInfo
import com.example.core.InstalledApp
import com.example.core.LauncherOverlay
import com.example.core.LauncherSettings
import com.example.core.NotificationItem
import com.example.core.SettingsSection
import com.example.core.WallpaperItem
import com.example.notifications.NotificationHub
import com.example.performance.DeviceResourceProfile
import com.example.systemintegration.ContactsHelper
import com.example.systemintegration.DeviceTelemetry
import com.example.systemintegration.RawAppInfo
import com.example.systemintegration.SystemActions
import com.example.wallpapers.WallpaperCatalog
import com.example.wallpapers.WallpaperEngine
import com.example.wallpapers.WallpaperTarget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LauncherUiState(
    val isLoadingApps: Boolean = true,
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<InstalledApp> = emptyList(),
    val visibleApps: List<InstalledApp> = emptyList(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val homeItems: List<HomeItem> = emptyList(),
    val folders: List<FolderModel> = emptyList(),
    val wallpapers: List<WallpaperItem> = WallpaperCatalog.bundledWallpapers,
    val searchHistory: List<String> = emptyList(),
    val contactResults: List<ContactResult> = emptyList(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val downloadedIconPacks: List<DownloadedIconPackInfo> = emptyList(),
    val iconPackDownloadState: IconPackDownloadState = IconPackDownloadState(),
    val activeNotifications: List<NotificationItem> = emptyList(),
    val notificationHistory: List<NotificationItem> = emptyList(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val deviceProfile: DeviceResourceProfile? = null,
    val currentOverlay: LauncherOverlay = LauncherOverlay.NONE,
    val settingsSection: SettingsSection = SettingsSection.ROOT,
    val openFolderId: String? = null,
    val isEditMode: Boolean = false,
    val currentHomePage: Int = 0,
    val isVaultUnlocked: Boolean = false,
    val showPinGate: Boolean = false,
    val hasConfiguredPin: Boolean = false,
    val brightnessFraction: Float = 0.72f
) {
    val activeWallpaper: WallpaperItem
        get() = wallpapers.firstOrNull { it.id == settings.activeWallpaperId }
            ?: WallpaperCatalog.bundledWallpapers.first()

    val openFolder: FolderModel?
        get() = folders.firstOrNull { it.id == openFolderId }

    val appsByKey: Map<String, InstalledApp>
        get() = allApps.associateBy { it.componentKey }
}

private data class TransientUiState(
    val isLoadingApps: Boolean = true,
    val currentOverlay: LauncherOverlay = LauncherOverlay.NONE,
    val settingsSection: SettingsSection = SettingsSection.ROOT,
    val openFolderId: String? = null,
    val isEditMode: Boolean = false,
    val currentHomePage: Int = 0,
    val isVaultUnlocked: Boolean = false,
    val showPinGate: Boolean = false,
    val hasConfiguredPin: Boolean = false,
    val brightnessFraction: Float = 0.72f,
    val isTorchOn: Boolean = false,
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val iconPacks: List<IconPackInfo> = emptyList(),
    val contactResults: List<ContactResult> = emptyList()
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val container = (application as AbrarApplication).container
    private val repo = container.repository
    private val rawApps = MutableStateFlow<List<RawAppInfo>>(emptyList())
    private val transient = MutableStateFlow(
        TransientUiState(
            hasConfiguredPin = container.pinSecurity.hasPin(),
            telemetry = SystemActions.readTelemetry(application, false)
        )
    )

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val appsFlow = repo.combineInstalledApps(rawApps)

    private val onlinePackFlow = combine(
        container.onlineIconPackManager.packsFlow,
        container.onlineIconPackManager.downloadState
    ) { packs, dlState -> packs to dlState }

    val uiState: StateFlow<LauncherUiState> = combine(
        repo.settingsFlow,
        appsFlow,
        repo.homeItemsFlow,
        repo.foldersFlow,
        combine(
            combine(
                repo.wallpapersFlow,
                repo.searchHistoryFlow,
                NotificationHub.activeNotifications,
                repo.notificationHistoryFlow,
                transient
            ) { wallpapers, history, liveNotifs, notifHistory, t ->
                BundleExtras(wallpapers, history, liveNotifs, notifHistory, t)
            },
            onlinePackFlow
        ) { extras, online -> extras to online }
    ) { settings, apps, homeItems, folders, (extras, online) ->
        val t = extras.t
        LauncherUiState(
            isLoadingApps = t.isLoadingApps,
            settings = settings,
            allApps = apps,
            visibleApps = apps.filter { !it.isHidden },
            hiddenApps = apps.filter { it.isHidden },
            homeItems = homeItems,
            folders = folders,
            wallpapers = extras.wallpapers,
            searchHistory = extras.searchHistory,
            contactResults = t.contactResults,
            iconPacks = t.iconPacks,
            downloadedIconPacks = online.first,
            iconPackDownloadState = online.second,
            activeNotifications = extras.liveNotifs,
            notificationHistory = extras.notifHistory,
            telemetry = t.telemetry,
            deviceProfile = container.deviceProfile,
            currentOverlay = t.currentOverlay,
            settingsSection = t.settingsSection,
            openFolderId = t.openFolderId,
            isEditMode = t.isEditMode,
            currentHomePage = t.currentHomePage,
            isVaultUnlocked = t.isVaultUnlocked,
            showPinGate = t.showPinGate,
            hasConfiguredPin = t.hasConfiguredPin,
            brightnessFraction = t.brightnessFraction
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(
            deviceProfile = container.deviceProfile,
            hasConfiguredPin = container.pinSecurity.hasPin(),
            telemetry = SystemActions.readTelemetry(application, false)
        )
    )

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshInstalledApps()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            application,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )

        refreshInstalledApps()
        refreshIconPacks()
        observeIconPackChanges()
        observeLiveNotificationsForHistory()
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val loaded = container.appCatalog.loadInstalledApps()
            val builtInControlSettings = RawAppInfo(
                packageName = AbrarBuiltIns.PACKAGE,
                activityName = AbrarBuiltIns.ACTIVITY_CONTROL_SETTINGS,
                componentKey = AbrarBuiltIns.COMPONENT_CONTROL_SETTINGS,
                label = AbrarBuiltIns.LABEL_CONTROL_SETTINGS,
                category = "Utilities",
                firstInstallTime = 0L,
                lastUpdateTime = 0L,
                isSystemApp = true
            )
            rawApps.value = (loaded + builtInControlSettings).sortedBy { it.label.lowercase() }
            repo.seedInitialHomeIfNeeded(loaded)
            repo.ensureControlSettingsShortcutIfNeeded()
            transient.value = transient.value.copy(isLoadingApps = false)
        }
    }

    fun refreshTelemetry() {
        val t = transient.value
        val updated = SystemActions.readTelemetry(getApplication(), t.isTorchOn)
        transient.value = t.copy(telemetry = updated)
        NotificationHub.refresh()
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            val packs = container.iconPackLoader.discoverIconPacks()
            transient.value = transient.value.copy(iconPacks = packs)
        }
    }

    fun downloadIconPackFromUrl(url: String) {
        viewModelScope.launch {
            val result = container.onlineIconPackManager.downloadFromUrl(url)
            result.onSuccess { info ->
                container.onlineIconPackManager.activatePack(info.id)
                repo.updateSettings {
                    it.copy(
                        activeDownloadedPackId = info.id,
                        activeIconPackPackage = null
                    )
                }
                container.iconCache.clear()
                emitToast("Applied \"${info.name}\" (${info.iconCount} icons)")
            }.onFailure { err ->
                emitToast(err.message ?: "Icon pack download failed")
            }
        }
    }

    fun importIconPackZip(uri: Uri, fallbackName: String = "Imported Icon Pack") {
        viewModelScope.launch {
            val result = container.onlineIconPackManager.importLocalZip(uri, fallbackName)
            result.onSuccess { info ->
                container.onlineIconPackManager.activatePack(info.id)
                repo.updateSettings {
                    it.copy(
                        activeDownloadedPackId = info.id,
                        activeIconPackPackage = null
                    )
                }
                container.iconCache.clear()
                emitToast("Imported \"${info.name}\" (${info.iconCount} icons)")
            }.onFailure { err ->
                emitToast(err.message ?: "Could not import ZIP icon pack")
            }
        }
    }

    fun selectDownloadedIconPack(packId: String?) {
        viewModelScope.launch {
            container.onlineIconPackManager.activatePack(packId)
            repo.updateSettings {
                it.copy(
                    activeDownloadedPackId = packId,
                    activeIconPackPackage = if (packId != null) null else it.activeIconPackPackage
                )
            }
            container.iconCache.clear()
        }
    }

    fun deleteDownloadedIconPack(packId: String) {
        viewModelScope.launch {
            container.onlineIconPackManager.deletePack(packId)
            val current = repo.settingsFlow.first()
            if (current.activeDownloadedPackId == packId) {
                repo.updateSettings { it.copy(activeDownloadedPackId = null) }
            }
            container.iconCache.clear()
            emitToast("Downloaded icon pack removed")
        }
    }

    fun clearIconPackDownloadStatus() {
        container.onlineIconPackManager.clearDownloadStatus()
    }

    private fun observeIconPackChanges() {
        viewModelScope.launch {
            var lastSignature = "__init__"
            repo.settingsFlow.collect { s ->
                val signature = "${s.activeIconPackPackage.orEmpty()}|${s.activeDownloadedPackId.orEmpty()}|${s.autoFrameRoundedSquare}|${s.useBuiltInIosCoreIcons}|${s.iosGlossOverlay}"
                if (signature != lastSignature) {
                    lastSignature = signature
                    container.iconPackLoader.activatePack(s.activeIconPackPackage)
                    container.onlineIconPackManager.activatePack(s.activeDownloadedPackId)
                    container.iconCache.clear()
                }
            }
        }
    }

    private fun observeLiveNotificationsForHistory() {
        viewModelScope.launch {
            NotificationHub.activeNotifications.collect { items ->
                if (items.isNotEmpty() && repo.settingsFlow.first().notificationHistoryEnabled) {
                    repo.recordNotificationHistory(items)
                }
            }
        }
    }

    // Navigation & overlays
    fun openOverlay(overlay: LauncherOverlay) {
        if (overlay == LauncherOverlay.HIDDEN_APPS) {
            requestOpenHiddenApps()
            return
        }
        transient.value = transient.value.copy(
            currentOverlay = overlay,
            openFolderId = null,
            isEditMode = false,
            settingsSection = if (overlay == LauncherOverlay.SETTINGS) SettingsSection.ROOT else transient.value.settingsSection
        )
        if (overlay == LauncherOverlay.CONTROL_CENTER || overlay == LauncherOverlay.NOTIFICATIONS || overlay == LauncherOverlay.SETTINGS) {
            refreshTelemetry()
        }
    }

    fun closeOverlay() {
        val t = transient.value
        val shouldLock = t.currentOverlay == LauncherOverlay.HIDDEN_APPS && uiState.value.settings.autoLockVaultOnExit
        transient.value = t.copy(
            currentOverlay = LauncherOverlay.NONE,
            showPinGate = false,
            isVaultUnlocked = if (shouldLock) false else t.isVaultUnlocked,
            settingsSection = SettingsSection.ROOT
        )
    }

    fun navigateSettings(section: SettingsSection) {
        transient.value = transient.value.copy(
            currentOverlay = LauncherOverlay.SETTINGS,
            settingsSection = section
        )
    }

    fun setCurrentHomePage(page: Int) {
        transient.value = transient.value.copy(currentHomePage = page.coerceAtLeast(0))
    }

    fun setEditMode(enabled: Boolean) {
        transient.value = transient.value.copy(isEditMode = enabled)
    }

    fun openFolder(folderId: String?) {
        transient.value = transient.value.copy(openFolderId = folderId)
    }

    // Gestures
    fun handleGesture(trigger: GestureTrigger) {
        val settings = uiState.value.settings
        val action = settings.actionFor(trigger)
        when (action) {
            GestureAction.NONE -> Unit
            GestureAction.OPEN_APP_DRAWER -> openOverlay(LauncherOverlay.APP_LIBRARY)
            GestureAction.OPEN_CONTROL_CENTER -> openOverlay(LauncherOverlay.CONTROL_CENTER)
            GestureAction.OPEN_NOTIFICATIONS -> openOverlay(LauncherOverlay.NOTIFICATIONS)
            GestureAction.OPEN_SEARCH -> openOverlay(LauncherOverlay.SEARCH)
            GestureAction.OPEN_HIDDEN_APPS -> requestOpenHiddenApps()
            GestureAction.OPEN_SETTINGS -> openOverlay(LauncherOverlay.SETTINGS)
            GestureAction.LOCK_SCREEN -> SystemActions.openDisplaySettings(getApplication())
            GestureAction.LAUNCH_APP -> {
                val key = settings.gestureCustomAppMap[trigger]
                val app = key?.let { uiState.value.appsByKey[it] }
                if (app != null) launchApp(app) else openOverlay(LauncherOverlay.APP_LIBRARY)
            }
        }
    }

    // Hidden Apps Vault & Auth
    fun requestOpenHiddenApps() {
        val t = transient.value
        if (t.isVaultUnlocked && t.hasConfiguredPin) {
            transient.value = t.copy(
                currentOverlay = LauncherOverlay.HIDDEN_APPS,
                showPinGate = false
            )
        } else {
            transient.value = t.copy(
                showPinGate = true,
                hasConfiguredPin = container.pinSecurity.hasPin()
            )
        }
    }

    fun dismissPinGate() {
        transient.value = transient.value.copy(showPinGate = false)
    }

    fun setupPin(pin: String): Boolean {
        val ok = container.pinSecurity.setPin(pin)
        if (ok) {
            transient.value = transient.value.copy(
                hasConfiguredPin = true,
                isVaultUnlocked = true,
                showPinGate = false,
                currentOverlay = LauncherOverlay.HIDDEN_APPS
            )
            emitToast("Vault PIN saved securely")
        }
        return ok
    }

    fun verifyPin(pin: String): Boolean {
        val ok = container.pinSecurity.verifyPin(pin)
        if (ok) {
            transient.value = transient.value.copy(
                isVaultUnlocked = true,
                showPinGate = false,
                currentOverlay = LauncherOverlay.HIDDEN_APPS
            )
        }
        return ok
    }

    fun onBiometricSuccess() {
        transient.value = transient.value.copy(
            isVaultUnlocked = true,
            showPinGate = false,
            currentOverlay = LauncherOverlay.HIDDEN_APPS
        )
    }

    fun lockVaultNow() {
        transient.value = transient.value.copy(
            isVaultUnlocked = false,
            showPinGate = false,
            currentOverlay = if (transient.value.currentOverlay == LauncherOverlay.HIDDEN_APPS) {
                LauncherOverlay.NONE
            } else transient.value.currentOverlay
        )
    }

    fun resetPin() {
        container.pinSecurity.clearPin()
        transient.value = transient.value.copy(hasConfiguredPin = false, isVaultUnlocked = false)
        emitToast("Vault PIN cleared")
    }

    fun onAppBackgrounded() {
        if (uiState.value.settings.autoLockVaultOnExit && transient.value.isVaultUnlocked) {
            lockVaultNow()
        }
    }

    // Apps & Home mutations
    fun launchApp(app: InstalledApp) {
        if (app.componentKey == AbrarBuiltIns.COMPONENT_CONTROL_SETTINGS) {
            openOverlay(LauncherOverlay.CONTROL_CENTER)
            viewModelScope.launch { repo.recordAppLaunch(app) }
            return
        }
        val ok = SystemActions.launchApp(getApplication(), app)
        if (ok) {
            viewModelScope.launch { repo.recordAppLaunch(app) }
        } else {
            emitToast("Could not open ${app.displayLabel}")
        }
    }

    fun hideApps(apps: List<InstalledApp>) {
        viewModelScope.launch {
            repo.setAppsHidden(apps, true)
            emitToast(if (apps.size == 1) "${apps.first().displayLabel} hidden" else "${apps.size} apps hidden")
        }
    }

    fun restoreApps(apps: List<InstalledApp>) {
        viewModelScope.launch {
            repo.setAppsHidden(apps, false)
            emitToast(if (apps.size == 1) "${apps.first().displayLabel} restored" else "${apps.size} apps restored")
        }
    }

    fun customizeApp(app: InstalledApp, label: String?, iconUri: String?, category: String?) {
        viewModelScope.launch {
            repo.updateAppCustomization(app, label, iconUri, category)
            container.iconCache.removePrefix(app.componentKey)
            emitToast("Updated ${app.originalLabel}")
        }
    }

    fun addAppToHome(app: InstalledApp, pageIndex: Int = uiState.value.currentHomePage, isDock: Boolean = false) {
        viewModelScope.launch {
            repo.addAppToHome(app.componentKey, pageIndex, isDock)
            emitToast(if (isDock) "Added to Dock" else "Added to Home Screen")
        }
    }

    fun removeHomeItem(item: HomeItem) {
        viewModelScope.launch {
            if (item.appWidgetId != null) {
                container.widgetHost.deleteId(item.appWidgetId)
            }
            repo.removeHomeItem(item.id)
        }
    }

    fun moveHomeItem(item: HomeItem, targetPage: Int, targetPosition: Int, targetDock: Boolean) {
        viewModelScope.launch {
            repo.moveHomeItem(item, targetPage, targetPosition, targetDock)
        }
    }

    fun swapHomeItems(first: HomeItem, second: HomeItem) {
        viewModelScope.launch {
            repo.swapHomeItems(first, second)
        }
    }

    // Folders
    fun createFolder(name: String, memberKeys: List<String>, pageIndex: Int = uiState.value.currentHomePage, isPrivate: Boolean = false) {
        viewModelScope.launch {
            repo.createFolder(name, memberKeys, pageIndex, isPrivate)
            emitToast("Folder created")
        }
    }

    fun renameFolder(folder: FolderModel, newName: String) {
        viewModelScope.launch {
            repo.updateFolder(folder.copy(name = newName.trim().ifBlank { folder.name }))
        }
    }

    fun updateFolderColor(folder: FolderModel, colorHex: Long) {
        viewModelScope.launch {
            repo.updateFolder(folder.copy(colorHex = colorHex))
        }
    }

    fun addAppToFolder(folder: FolderModel, componentKey: String, removeFromHome: Boolean = true) {
        viewModelScope.launch {
            repo.updateFolder(folder.copy(memberKeys = (folder.memberKeys + componentKey).distinct()))
            if (removeFromHome) {
                uiState.value.homeItems.filter { it.componentKey == componentKey && !it.isDock }
                    .forEach { repo.removeHomeItem(it.id) }
            }
        }
    }

    fun removeAppFromFolder(folder: FolderModel, componentKey: String, restoreToHome: Boolean = true) {
        viewModelScope.launch {
            val remaining = folder.memberKeys.filter { it != componentKey }
            if (remaining.isEmpty()) {
                repo.deleteFolder(folder.id, restoreAppsToHomePage = null)
                openFolder(null)
            } else {
                repo.updateFolder(folder.copy(memberKeys = remaining))
            }
            if (restoreToHome && !folder.isPrivate) {
                repo.addAppToHome(componentKey, uiState.value.currentHomePage, false)
            }
        }
    }

    fun deleteFolder(folder: FolderModel) {
        viewModelScope.launch {
            repo.deleteFolder(folder.id, restoreAppsToHomePage = uiState.value.currentHomePage)
            openFolder(null)
        }
    }

    // Widgets
    fun addBuiltInWidget(type: BuiltInWidgetType) {
        viewModelScope.launch {
            repo.addBuiltInWidget(type, uiState.value.currentHomePage)
            closeOverlay()
            emitToast("${type.label} widget added")
        }
    }

    fun addAndroidWidget(appWidgetId: Int, spanX: Int = 4, spanY: Int = 2) {
        viewModelScope.launch {
            repo.addAndroidWidget(appWidgetId, uiState.value.currentHomePage, spanX, spanY)
            closeOverlay()
            emitToast("Widget added to Home Screen")
        }
    }

    // Search
    fun recordSearch(query: String) {
        viewModelScope.launch {
            if (uiState.value.settings.searchHistoryEnabled) {
                repo.saveSearchQuery(query)
            }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repo.clearSearchHistory()
            emitToast("Search history cleared")
        }
    }

    fun searchContactsIfEnabled(query: String) {
        if (!uiState.value.settings.contactSearchEnabled) {
            transient.value = transient.value.copy(contactResults = emptyList())
            return
        }
        viewModelScope.launch {
            val res = ContactsHelper.searchContacts(getApplication(), query)
            transient.value = transient.value.copy(contactResults = res)
        }
    }

    // Control Center live actions
    fun toggleTorch() {
        val next = !transient.value.isTorchOn
        val ok = SystemActions.setTorch(getApplication(), next)
        if (ok) {
            transient.value = transient.value.copy(
                isTorchOn = next,
                telemetry = transient.value.telemetry.copy(isTorchOn = next)
            )
        } else {
            emitToast("Flashlight unavailable on this device")
        }
    }

    fun setBrightness(activity: Activity?, fraction: Float) {
        transient.value = transient.value.copy(brightnessFraction = fraction.coerceIn(0.05f, 1f))
        SystemActions.setSystemBrightness(getApplication(), activity, fraction)
    }

    fun setMediaVolume(volume: Int) {
        SystemActions.setMediaVolume(getApplication(), volume)
        refreshTelemetry()
    }

    fun toggleAutoRotate() {
        SystemActions.toggleAutoRotate(getApplication())
        refreshTelemetry()
    }

    // Wallpapers
    fun selectWallpaper(wallpaper: WallpaperItem) {
        viewModelScope.launch {
            repo.markWallpaperUsed(wallpaper)
            emitToast("Wallpaper applied to Abrar")
        }
    }

    fun applySystemWallpaper(wallpaper: WallpaperItem, target: WallpaperTarget) {
        viewModelScope.launch {
            repo.markWallpaperUsed(wallpaper)
            val result = WallpaperEngine.applySystemWallpaper(getApplication(), wallpaper, target)
            if (result.isSuccess) {
                emitToast("System wallpaper updated")
            } else {
                emitToast("Applied in Abrar (system wallpaper denied)")
            }
        }
    }

    fun importCustomWallpaper(uriString: String) {
        viewModelScope.launch {
            val item = repo.saveCustomWallpaper("Imported Photo", uriString)
            repo.markWallpaperUsed(item)
            emitToast("Custom wallpaper imported")
        }
    }

    fun toggleWallpaperFavorite(wallpaper: WallpaperItem) {
        viewModelScope.launch { repo.toggleWallpaperFavorite(wallpaper) }
    }

    fun deleteCustomWallpaper(wallpaperId: String) {
        viewModelScope.launch { repo.deleteCustomWallpaper(wallpaperId) }
    }

    // Categories
    fun addCustomCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.updateSettings { it.copy(customCategories = it.customCategories + clean) }
            emitToast("Category \"$clean\" created")
        }
    }

    fun deleteCustomCategory(name: String) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(customCategories = it.customCategories - name) }
        }
    }

    // Settings
    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { repo.updateSettings(transform) }
    }

    fun clearNotificationHistory() {
        viewModelScope.launch {
            repo.clearNotificationHistory()
            emitToast("Notification history cleared")
        }
    }

    // Backup & Restore
    suspend fun buildBackupJson(): String = repo.exportBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            val result = repo.importBackupJson(json)
            if (result.isSuccess) {
                container.iconCache.clear()
                emitToast("Backup restored successfully")
            } else {
                emitToast("Invalid or corrupted backup file")
            }
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            repo.resetAllSettings()
            container.iconCache.clear()
            emitToast("Launcher settings reset to defaults")
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private data class BundleExtras(
        val wallpapers: List<WallpaperItem>,
        val searchHistory: List<String>,
        val liveNotifs: List<NotificationItem>,
        val notifHistory: List<NotificationItem>,
        val t: TransientUiState
    )
}
