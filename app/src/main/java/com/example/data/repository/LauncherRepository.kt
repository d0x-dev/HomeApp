package com.example.data.repository

import com.example.backup.BackupManager
import com.example.backup.BackupManager.applyOnto
import com.example.core.AbrarBuiltIns
import com.example.core.BuiltInWidgetType
import com.example.core.FolderModel
import com.example.core.HomeItem
import com.example.core.HomeSlotType
import com.example.core.InstalledApp
import com.example.core.LauncherSettings
import com.example.core.NotificationItem
import com.example.core.WallpaperCategory
import com.example.core.WallpaperItem
import com.example.core.WallpaperSourceType
import com.example.data.local.AppMetaEntity
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.example.data.local.LauncherDao
import com.example.data.local.NotificationHistoryEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.WallpaperMetaEntity
import com.example.systemintegration.RawAppInfo
import com.example.wallpapers.WallpaperCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class LauncherRepository(
    private val dao: LauncherDao,
    private val settingsStore: SettingsDataStore
) {
    val settingsFlow: Flow<LauncherSettings> = settingsStore.settingsFlow

    val homeItemsFlow: Flow<List<HomeItem>> = dao.observeHomeItems().map { list ->
        list.map { it.toDomain() }
    }

    val foldersFlow: Flow<List<FolderModel>> = dao.observeFolders().map { list ->
        list.map { it.toDomain() }
    }

    val appMetaFlow: Flow<Map<String, AppMetaEntity>> = dao.observeAppMeta().map { list ->
        list.associateBy { it.componentKey }
    }

    val searchHistoryFlow: Flow<List<String>> = dao.observeSearchHistory().map { list ->
        list.map { it.query }
    }

    val notificationHistoryFlow: Flow<List<NotificationItem>> = dao.observeNotificationHistory().map { list ->
        list.map {
            NotificationItem(
                key = it.key,
                packageName = it.packageName,
                appName = it.appName,
                title = it.title,
                text = it.text,
                subText = it.subText,
                postTime = it.postTime,
                groupKey = it.groupKey,
                isClearable = false,
                isHistoryOnly = true
            )
        }
    }

    val wallpapersFlow: Flow<List<WallpaperItem>> = dao.observeWallpaperMeta().map { metas ->
        val metaMap = metas.associateBy { it.wallpaperId }
        val bundled = WallpaperCatalog.bundledWallpapers.map { wp ->
            val m = metaMap[wp.id]
            wp.copy(
                isFavorite = m?.isFavorite ?: false,
                lastUsedAt = m?.lastUsedAt ?: 0L
            )
        }
        val custom = metas.filter { it.customUri != null }.map { m ->
            WallpaperItem(
                id = m.wallpaperId,
                title = m.title,
                category = WallpaperCategory.CUSTOM,
                sourceType = WallpaperSourceType.CUSTOM_URI,
                customUri = m.customUri,
                isFavorite = m.isFavorite,
                lastUsedAt = m.lastUsedAt
            )
        }
        custom + bundled
    }

    fun combineInstalledApps(rawAppsFlow: Flow<List<RawAppInfo>>): Flow<List<InstalledApp>> =
        combine(rawAppsFlow, appMetaFlow) { raw, metaMap ->
            raw.map { r ->
                val m = metaMap[r.componentKey]
                InstalledApp(
                    packageName = r.packageName,
                    activityName = r.activityName,
                    componentKey = r.componentKey,
                    originalLabel = r.label,
                    customLabel = m?.customLabel,
                    category = m?.customCategory?.takeIf { it.isNotBlank() } ?: r.category,
                    firstInstallTime = r.firstInstallTime,
                    lastUpdateTime = r.lastUpdateTime,
                    launchCount = m?.launchCount ?: 0,
                    lastLaunchedAt = m?.lastLaunchedAt ?: 0L,
                    isHidden = m?.isHidden ?: false,
                    isSystemApp = r.isSystemApp,
                    customIconUri = m?.customIconUri
                )
            }
        }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        settingsStore.updateSettings(transform)
    }

    suspend fun seedInitialHomeIfNeeded(apps: List<RawAppInfo>) {
        val currentSettings = settingsStore.settingsFlow.first()
        if (currentSettings.hasCompletedInitialSeed) return
        if (apps.isEmpty()) return

        val dockPreferredKeywords = listOf("phone", "dialer", "message", "sms", "chrome", "browser", "camera")
        val dockApps = mutableListOf<RawAppInfo>()
        dockPreferredKeywords.forEach { kw ->
            if (dockApps.size < 4) {
                val match = apps.firstOrNull { app ->
                    app !in dockApps && (app.label.lowercase().contains(kw) || app.packageName.lowercase().contains(kw))
                }
                if (match != null) dockApps.add(match)
            }
        }
        apps.forEach { app ->
            if (dockApps.size < 4 && app !in dockApps) dockApps.add(app)
        }

        val items = mutableListOf<HomeItemEntity>()
        dockApps.forEachIndexed { idx, app ->
            items.add(
                HomeItemEntity(
                    id = "dock_${app.componentKey}",
                    type = HomeSlotType.APP.name,
                    pageIndex = 0,
                    position = idx,
                    isDock = true,
                    spanX = 1,
                    spanY = 1,
                    componentKey = app.componentKey,
                    folderId = null,
                    widgetType = null,
                    appWidgetId = null
                )
            )
        }

        // Seed signature Clock & Date/Battery built-in widgets at top of page 0
        items.add(
            HomeItemEntity(
                id = "widget_clock_home",
                type = HomeSlotType.BUILTIN_WIDGET.name,
                pageIndex = 0,
                position = 0,
                isDock = false,
                spanX = 2,
                spanY = 2,
                componentKey = null,
                folderId = null,
                widgetType = BuiltInWidgetType.CLOCK.name,
                appWidgetId = null
            )
        )
        items.add(
            HomeItemEntity(
                id = "widget_calendar_home",
                type = HomeSlotType.BUILTIN_WIDGET.name,
                pageIndex = 0,
                position = 1,
                isDock = false,
                spanX = 2,
                spanY = 2,
                componentKey = null,
                folderId = null,
                widgetType = BuiltInWidgetType.CALENDAR.name,
                appWidgetId = null
            )
        )

        val remaining = apps.filter { it !in dockApps }
        val page0Capacity = 12
        val perPageCapacity = 20
        remaining.take(36).forEachIndexed { index, app ->
            val page = if (index < page0Capacity) 0 else 1 + ((index - page0Capacity) / perPageCapacity)
            val pos = if (index < page0Capacity) index + 2 else (index - page0Capacity) % perPageCapacity
            items.add(
                HomeItemEntity(
                    id = "home_${app.componentKey}",
                    type = HomeSlotType.APP.name,
                    pageIndex = page,
                    position = pos,
                    isDock = false,
                    spanX = 1,
                    spanY = 1,
                    componentKey = app.componentKey,
                    folderId = null,
                    widgetType = null,
                    appWidgetId = null
                )
            )
        }

        dao.upsertHomeItems(items)
        settingsStore.updateSettings { it.copy(hasCompletedInitialSeed = true) }
    }

    suspend fun ensureControlSettingsShortcutIfNeeded() {
        val currentSettings = settingsStore.settingsFlow.first()
        if (currentSettings.hasSeededControlSettingsShortcut) return
        val existingItems = dao.getHomeItemsOnce()
        val alreadyOnHome = existingItems.any { it.componentKey == AbrarBuiltIns.COMPONENT_CONTROL_SETTINGS }
        if (!alreadyOnHome) {
            val page0Items = existingItems.filter { !it.isDock && it.pageIndex == 0 }
            val nextPos = page0Items.maxOfOrNull { it.position }?.plus(1) ?: 2
            dao.upsertHomeItem(
                HomeItemEntity(
                    id = "home_control_settings_builtin",
                    type = HomeSlotType.APP.name,
                    pageIndex = 0,
                    position = nextPos,
                    isDock = false,
                    spanX = 1,
                    spanY = 1,
                    componentKey = AbrarBuiltIns.COMPONENT_CONTROL_SETTINGS,
                    folderId = null,
                    widgetType = null,
                    appWidgetId = null
                )
            )
        }
        settingsStore.updateSettings { it.copy(hasSeededControlSettingsShortcut = true) }
    }

    suspend fun recordAppLaunch(app: InstalledApp) {
        val existing = dao.getAppMetaByKey(app.componentKey)
        val updated = (existing ?: AppMetaEntity(
            componentKey = app.componentKey,
            packageName = app.packageName,
            customLabel = null,
            customIconUri = null,
            customCategory = null,
            isHidden = false,
            launchCount = 0,
            lastLaunchedAt = 0L
        )).copy(
            launchCount = (existing?.launchCount ?: 0) + 1,
            lastLaunchedAt = System.currentTimeMillis()
        )
        dao.upsertAppMeta(updated)
    }

    suspend fun setAppsHidden(apps: List<InstalledApp>, hidden: Boolean) {
        val updates = apps.map { app ->
            val existing = dao.getAppMetaByKey(app.componentKey)
            (existing ?: AppMetaEntity(
                componentKey = app.componentKey,
                packageName = app.packageName,
                customLabel = null,
                customIconUri = null,
                customCategory = null,
                isHidden = hidden,
                launchCount = 0,
                lastLaunchedAt = 0L
            )).copy(isHidden = hidden)
        }
        dao.upsertAppMetaList(updates)
        if (hidden) {
            apps.forEach { dao.deleteHomeItemsByComponent(it.componentKey) }
        }
    }

    suspend fun updateAppCustomization(
        app: InstalledApp,
        customLabel: String?,
        customIconUri: String?,
        customCategory: String?
    ) {
        val existing = dao.getAppMetaByKey(app.componentKey)
        dao.upsertAppMeta(
            (existing ?: AppMetaEntity(
                componentKey = app.componentKey,
                packageName = app.packageName,
                customLabel = null,
                customIconUri = null,
                customCategory = null,
                isHidden = app.isHidden,
                launchCount = app.launchCount,
                lastLaunchedAt = app.lastLaunchedAt
            )).copy(
                customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() },
                customIconUri = customIconUri?.takeIf { it.isNotBlank() },
                customCategory = customCategory?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }

    suspend fun addAppToHome(componentKey: String, pageIndex: Int, isDock: Boolean = false) {
        val current = dao.getHomeItemsOnce()
        val nextPos = current.filter { it.isDock == isDock && it.pageIndex == pageIndex }
            .maxOfOrNull { it.position }?.plus(1) ?: 0
        dao.upsertHomeItem(
            HomeItemEntity(
                id = if (isDock) "dock_$componentKey" else "home_${UUID.randomUUID()}",
                type = HomeSlotType.APP.name,
                pageIndex = pageIndex,
                position = nextPos,
                isDock = isDock,
                spanX = 1,
                spanY = 1,
                componentKey = componentKey,
                folderId = null,
                widgetType = null,
                appWidgetId = null
            )
        )
    }

    suspend fun addBuiltInWidget(type: BuiltInWidgetType, pageIndex: Int) {
        val current = dao.getHomeItemsOnce().filter { !it.isDock && it.pageIndex == pageIndex }
        val nextPos = current.maxOfOrNull { it.position }?.plus(1) ?: 0
        dao.upsertHomeItem(
            HomeItemEntity(
                id = "widget_${type.name}_${UUID.randomUUID()}",
                type = HomeSlotType.BUILTIN_WIDGET.name,
                pageIndex = pageIndex,
                position = nextPos,
                isDock = false,
                spanX = type.defaultSpanX,
                spanY = type.defaultSpanY,
                componentKey = null,
                folderId = null,
                widgetType = type.name,
                appWidgetId = null
            )
        )
    }

    suspend fun addAndroidWidget(appWidgetId: Int, pageIndex: Int, spanX: Int = 4, spanY: Int = 2) {
        val current = dao.getHomeItemsOnce().filter { !it.isDock && it.pageIndex == pageIndex }
        val nextPos = current.maxOfOrNull { it.position }?.plus(1) ?: 0
        dao.upsertHomeItem(
            HomeItemEntity(
                id = "appwidget_$appWidgetId",
                type = HomeSlotType.ANDROID_WIDGET.name,
                pageIndex = pageIndex,
                position = nextPos,
                isDock = false,
                spanX = spanX.coerceIn(1, 4),
                spanY = spanY.coerceIn(1, 4),
                componentKey = null,
                folderId = null,
                widgetType = null,
                appWidgetId = appWidgetId
            )
        )
    }

    suspend fun removeHomeItem(id: String) {
        dao.deleteHomeItem(id)
    }

    suspend fun moveHomeItem(item: HomeItem, targetPage: Int, targetPosition: Int, targetDock: Boolean) {
        dao.upsertHomeItem(
            item.copy(pageIndex = targetPage.coerceAtLeast(0), position = targetPosition.coerceAtLeast(0), isDock = targetDock).toEntity()
        )
    }

    suspend fun swapHomeItems(first: HomeItem, second: HomeItem) {
        dao.upsertHomeItems(
            listOf(
                first.copy(pageIndex = second.pageIndex, position = second.position, isDock = second.isDock).toEntity(),
                second.copy(pageIndex = first.pageIndex, position = first.position, isDock = first.isDock).toEntity()
            )
        )
    }

    suspend fun createFolder(name: String, memberKeys: List<String>, pageIndex: Int, isPrivate: Boolean = false): FolderModel {
        val folder = FolderModel(
            id = "folder_${UUID.randomUUID()}",
            name = name.ifBlank { "Folder" },
            colorHex = if (isPrivate) 0x551C1C1E else 0x33FFFFFF,
            isPrivate = isPrivate,
            memberKeys = memberKeys.distinct()
        )
        dao.upsertFolder(folder.toEntity())
        if (!isPrivate) {
            memberKeys.forEach { dao.deleteHomeItemsByComponent(it) }
            val nextPos = dao.getHomeItemsOnce()
                .filter { !it.isDock && it.pageIndex == pageIndex }
                .maxOfOrNull { it.position }?.plus(1) ?: 0
            dao.upsertHomeItem(
                HomeItemEntity(
                    id = "home_${folder.id}",
                    type = HomeSlotType.FOLDER.name,
                    pageIndex = pageIndex,
                    position = nextPos,
                    isDock = false,
                    spanX = 1,
                    spanY = 1,
                    componentKey = null,
                    folderId = folder.id,
                    widgetType = null,
                    appWidgetId = null
                )
            )
        }
        return folder
    }

    suspend fun updateFolder(folder: FolderModel) {
        dao.upsertFolder(folder.toEntity())
    }

    suspend fun deleteFolder(folderId: String, restoreAppsToHomePage: Int? = null) {
        val folder = dao.getFoldersOnce().firstOrNull { it.id == folderId }
        dao.deleteFolder(folderId)
        dao.getHomeItemsOnce().filter { it.folderId == folderId }.forEach { dao.deleteHomeItem(it.id) }
        if (restoreAppsToHomePage != null && folder != null && !folder.isPrivate) {
            val members = folder.memberKeysCsv.split("||").filter { it.isNotBlank() }
            members.forEach { addAppToHome(it, restoreAppsToHomePage, false) }
        }
    }

    suspend fun saveSearchQuery(query: String) {
        if (query.trim().length < 2) return
        dao.upsertSearchQuery(SearchHistoryEntity(query.trim(), System.currentTimeMillis()))
    }

    suspend fun clearSearchHistory() {
        dao.clearSearchHistory()
    }

    suspend fun saveCustomWallpaper(title: String, uri: String): WallpaperItem {
        val id = "wp_custom_${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        dao.upsertWallpaperMeta(
            WallpaperMetaEntity(
                wallpaperId = id,
                title = title.ifBlank { "Custom Wallpaper" },
                customUri = uri,
                isFavorite = false,
                lastUsedAt = now
            )
        )
        return WallpaperItem(
            id = id,
            title = title.ifBlank { "Custom Wallpaper" },
            category = WallpaperCategory.CUSTOM,
            sourceType = WallpaperSourceType.CUSTOM_URI,
            customUri = uri,
            lastUsedAt = now
        )
    }

    suspend fun toggleWallpaperFavorite(wallpaper: WallpaperItem) {
        val existing = dao.getWallpaperMetaOnce().firstOrNull { it.wallpaperId == wallpaper.id }
        dao.upsertWallpaperMeta(
            WallpaperMetaEntity(
                wallpaperId = wallpaper.id,
                title = wallpaper.title,
                customUri = wallpaper.customUri ?: existing?.customUri,
                isFavorite = !(existing?.isFavorite ?: wallpaper.isFavorite),
                lastUsedAt = existing?.lastUsedAt ?: wallpaper.lastUsedAt
            )
        )
    }

    suspend fun markWallpaperUsed(wallpaper: WallpaperItem) {
        val existing = dao.getWallpaperMetaOnce().firstOrNull { it.wallpaperId == wallpaper.id }
        dao.upsertWallpaperMeta(
            WallpaperMetaEntity(
                wallpaperId = wallpaper.id,
                title = wallpaper.title,
                customUri = wallpaper.customUri ?: existing?.customUri,
                isFavorite = existing?.isFavorite ?: wallpaper.isFavorite,
                lastUsedAt = System.currentTimeMillis()
            )
        )
        settingsStore.updateSettings { it.copy(activeWallpaperId = wallpaper.id) }
    }

    suspend fun deleteCustomWallpaper(wallpaperId: String) {
        dao.deleteWallpaperMeta(wallpaperId)
    }

    suspend fun recordNotificationHistory(items: List<NotificationItem>) {
        items.take(20).forEach { n ->
            dao.upsertNotificationHistory(
                NotificationHistoryEntity(
                    key = n.key,
                    packageName = n.packageName,
                    appName = n.appName,
                    title = n.title,
                    text = n.text,
                    subText = n.subText,
                    postTime = n.postTime,
                    groupKey = n.groupKey
                )
            )
        }
    }

    suspend fun clearNotificationHistory() {
        dao.clearNotificationHistory()
    }

    suspend fun exportBackupJson(): String {
        val settings = settingsStore.settingsFlow.first()
        return BackupManager.exportToJson(
            settings = settings,
            homeItems = dao.getHomeItemsOnce(),
            folders = dao.getFoldersOnce(),
            appMeta = dao.getAppMetaOnce()
        )
    }

    suspend fun importBackupJson(json: String): Result<Unit> = runCatching {
        val payload = BackupManager.parseAndValidate(json).getOrThrow()
        settingsStore.updateSettings { current ->
            payload.settings.run { applyOnto(current) }.copy(hasCompletedInitialSeed = true)
        }
        val folders = payload.folders.map {
            FolderEntity(
                id = it.id,
                name = it.name,
                colorHex = it.colorHex,
                isPrivate = it.isPrivate,
                memberKeysCsv = it.memberKeys.joinToString("||")
            )
        }
        val items = payload.homeItems.map {
            HomeItemEntity(
                id = it.id,
                type = it.type,
                pageIndex = it.pageIndex,
                position = it.position,
                isDock = it.isDock,
                spanX = it.spanX,
                spanY = it.spanY,
                componentKey = it.componentKey,
                folderId = it.folderId,
                widgetType = it.widgetType,
                appWidgetId = null
            )
        }
        val metas = payload.appMeta.map {
            AppMetaEntity(
                componentKey = it.componentKey,
                packageName = it.packageName,
                customLabel = it.customLabel,
                customIconUri = it.customIconUri,
                customCategory = it.customCategory,
                isHidden = it.isHidden,
                launchCount = 0,
                lastLaunchedAt = 0L
            )
        }
        dao.replaceHomeLayout(items, folders)
        if (metas.isNotEmpty()) dao.upsertAppMetaList(metas)
    }

    suspend fun resetAllSettings() {
        settingsStore.resetToDefaults()
    }

    private fun HomeItemEntity.toDomain(): HomeItem = HomeItem(
        id = id,
        type = runCatching { HomeSlotType.valueOf(type) }.getOrDefault(HomeSlotType.APP),
        pageIndex = pageIndex,
        position = position,
        isDock = isDock,
        spanX = spanX,
        spanY = spanY,
        componentKey = componentKey,
        folderId = folderId,
        widgetType = widgetType?.let { runCatching { BuiltInWidgetType.valueOf(it) }.getOrNull() },
        appWidgetId = appWidgetId
    )

    private fun HomeItem.toEntity(): HomeItemEntity = HomeItemEntity(
        id = id,
        type = type.name,
        pageIndex = pageIndex,
        position = position,
        isDock = isDock,
        spanX = spanX,
        spanY = spanY,
        componentKey = componentKey,
        folderId = folderId,
        widgetType = widgetType?.name,
        appWidgetId = appWidgetId
    )

    private fun FolderEntity.toDomain(): FolderModel = FolderModel(
        id = id,
        name = name,
        colorHex = colorHex,
        isPrivate = isPrivate,
        memberKeys = memberKeysCsv.split("||").filter { it.isNotBlank() }
    )

    private fun FolderModel.toEntity(): FolderEntity = FolderEntity(
        id = id,
        name = name,
        colorHex = colorHex,
        isPrivate = isPrivate,
        memberKeysCsv = memberKeys.distinct().joinToString("||")
    )
}
