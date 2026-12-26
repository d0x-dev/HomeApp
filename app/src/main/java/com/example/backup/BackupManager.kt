package com.example.backup

import com.example.core.AccentPreset
import com.example.core.AppFontFamily
import com.example.core.AppSortOrder
import com.example.core.GestureAction
import com.example.core.GestureTrigger
import com.example.core.IconShapeStyle
import com.example.core.LauncherSettings
import com.example.core.PageTransitionStyle
import com.example.core.PerformanceMode
import com.example.core.ThemeMode
import com.example.data.local.AppMetaEntity
import com.example.data.local.FolderEntity
import com.example.data.local.HomeItemEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Schema-validated JSON backup/restore engine.
 * Explicitly excludes PIN hashes, salts, and biometric keys for security.
 */
@JsonClass(generateAdapter = true)
data class AbrarBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: BackupSettingsDto,
    val homeItems: List<BackupHomeItemDto> = emptyList(),
    val folders: List<BackupFolderDto> = emptyList(),
    val appMeta: List<BackupAppMetaDto> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@JsonClass(generateAdapter = true)
data class BackupSettingsDto(
    val gridColumns: Int = 4,
    val gridRows: Int = 6,
    val iconSizeDp: Float = 58f,
    val iconCornerPercent: Float = 24f,
    val horizontalSpacingDp: Float = 14f,
    val verticalSpacingDp: Float = 16f,
    val showIconLabels: Boolean = true,
    val iconLabelSizeSp: Float = 11.5f,
    val pageTransition: String = PageTransitionStyle.SLIDE.name,
    val dockMaxIcons: Int = 4,
    val dockHeightDp: Float = 86f,
    val dockTransparency: Float = 0.28f,
    val dockShowLabels: Boolean = false,
    val themeMode: String = ThemeMode.AUTO.name,
    val accentPreset: String = AccentPreset.BLUE.name,
    val fontFamily: String = AppFontFamily.INTER.name,
    val iconShape: String = IconShapeStyle.SQUIRCLE.name,
    val activeIconPackPackage: String? = null,
    val activeDownloadedPackId: String? = null,
    val autoFrameRoundedSquare: Boolean = true,
    val useBuiltInIosCoreIcons: Boolean = true,
    val iosGlossOverlay: Boolean = true,
    val activeWallpaperId: String = "wp_aurora",
    val wallpaperDim: Float = 0.12f,
    val wallpaperBlurDp: Float = 0f,
    val appSortOrder: String = AppSortOrder.ALPHABETICAL.name,
    val performanceMode: String = PerformanceMode.PERFORMANCE.name,
    val animationSpeed: Float = 1f,
    val enableBlurEffects: Boolean = false,
    val reducedMotion: Boolean = false,
    val hideVaultEntryFromUi: Boolean = true,
    val autoLockVaultOnExit: Boolean = true,
    val gestureSwipeUp: String = GestureAction.OPEN_APP_DRAWER.name,
    val gestureSwipeDown: String = GestureAction.OPEN_SEARCH.name,
    val gestureSwipeTopLeft: String = GestureAction.OPEN_NOTIFICATIONS.name,
    val gestureSwipeTopRight: String = GestureAction.OPEN_CONTROL_CENTER.name,
    val gestureDoubleTap: String = GestureAction.OPEN_HIDDEN_APPS.name,
    val gestureTwoFingerSwipe: String = GestureAction.OPEN_HIDDEN_APPS.name,
    val gestureLongPressEmpty: String = GestureAction.OPEN_SETTINGS.name,
    val gesturePinchIn: String = GestureAction.OPEN_SEARCH.name,
    val gesturePinchOut: String = GestureAction.OPEN_SETTINGS.name,
    val customCategories: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupHomeItemDto(
    val id: String,
    val type: String,
    val pageIndex: Int,
    val position: Int,
    val isDock: Boolean,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val componentKey: String? = null,
    val folderId: String? = null,
    val widgetType: String? = null
)

@JsonClass(generateAdapter = true)
data class BackupFolderDto(
    val id: String,
    val name: String,
    val colorHex: Long,
    val isPrivate: Boolean,
    val memberKeys: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupAppMetaDto(
    val componentKey: String,
    val packageName: String,
    val customLabel: String? = null,
    val customIconUri: String? = null,
    val customCategory: String? = null,
    val isHidden: Boolean = false
)

object BackupManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AbrarBackupPayload::class.java).indent("  ")

    fun exportToJson(
        settings: LauncherSettings,
        homeItems: List<HomeItemEntity>,
        folders: List<FolderEntity>,
        appMeta: List<AppMetaEntity>
    ): String {
        val payload = AbrarBackupPayload(
            settings = BackupSettingsDto(
                gridColumns = settings.gridColumns,
                gridRows = settings.gridRows,
                iconSizeDp = settings.iconSizeDp,
                iconCornerPercent = settings.iconCornerPercent,
                horizontalSpacingDp = settings.horizontalSpacingDp,
                verticalSpacingDp = settings.verticalSpacingDp,
                showIconLabels = settings.showIconLabels,
                iconLabelSizeSp = settings.iconLabelSizeSp,
                pageTransition = settings.pageTransition.name,
                dockMaxIcons = settings.dockMaxIcons,
                dockHeightDp = settings.dockHeightDp,
                dockTransparency = settings.dockTransparency,
                dockShowLabels = settings.dockShowLabels,
                themeMode = settings.themeMode.name,
                accentPreset = settings.accentPreset.name,
                fontFamily = settings.fontFamily.name,
                iconShape = settings.iconShape.name,
                activeIconPackPackage = settings.activeIconPackPackage,
                activeDownloadedPackId = settings.activeDownloadedPackId,
                autoFrameRoundedSquare = settings.autoFrameRoundedSquare,
                useBuiltInIosCoreIcons = settings.useBuiltInIosCoreIcons,
                iosGlossOverlay = settings.iosGlossOverlay,
                activeWallpaperId = settings.activeWallpaperId,
                wallpaperDim = settings.wallpaperDim,
                wallpaperBlurDp = settings.wallpaperBlurDp,
                appSortOrder = settings.appSortOrder.name,
                performanceMode = settings.performanceMode.name,
                animationSpeed = settings.animationSpeed,
                enableBlurEffects = settings.enableBlurEffects,
                reducedMotion = settings.reducedMotion,
                hideVaultEntryFromUi = settings.hideVaultEntryFromUi,
                autoLockVaultOnExit = settings.autoLockVaultOnExit,
                gestureSwipeUp = settings.gestureSwipeUp.name,
                gestureSwipeDown = settings.gestureSwipeDown.name,
                gestureSwipeTopLeft = settings.gestureSwipeTopLeft.name,
                gestureSwipeTopRight = settings.gestureSwipeTopRight.name,
                gestureDoubleTap = settings.gestureDoubleTap.name,
                gestureTwoFingerSwipe = settings.gestureTwoFingerSwipe.name,
                gestureLongPressEmpty = settings.gestureLongPressEmpty.name,
                gesturePinchIn = settings.gesturePinchIn.name,
                gesturePinchOut = settings.gesturePinchOut.name,
                customCategories = settings.customCategories.toList()
            ),
            // Skip Android AppWidgetIds since they cannot bind across restores/devices
            homeItems = homeItems.filter { it.type != "ANDROID_WIDGET" }.map {
                BackupHomeItemDto(
                    id = it.id,
                    type = it.type,
                    pageIndex = it.pageIndex,
                    position = it.position,
                    isDock = it.isDock,
                    spanX = it.spanX,
                    spanY = it.spanY,
                    componentKey = it.componentKey,
                    folderId = it.folderId,
                    widgetType = it.widgetType
                )
            },
            folders = folders.map {
                BackupFolderDto(
                    id = it.id,
                    name = it.name,
                    colorHex = it.colorHex,
                    isPrivate = it.isPrivate,
                    memberKeys = it.memberKeysCsv.split("||").filter { k -> k.isNotBlank() }
                )
            },
            appMeta = appMeta.map {
                BackupAppMetaDto(
                    componentKey = it.componentKey,
                    packageName = it.packageName,
                    customLabel = it.customLabel,
                    customIconUri = it.customIconUri,
                    customCategory = it.customCategory,
                    isHidden = it.isHidden
                )
            }
        )
        return adapter.toJson(payload)
    }

    fun parseAndValidate(json: String): Result<AbrarBackupPayload> = runCatching {
        require(json.isNotBlank()) { "Backup file is empty." }
        val payload = adapter.fromJson(json) ?: error("Invalid backup format.")
        require(payload.schemaVersion in 1..AbrarBackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup version: ${payload.schemaVersion}"
        }
        payload
    }

    fun BackupSettingsDto.applyOnto(current: LauncherSettings): LauncherSettings {
        fun <T : Enum<T>> safeEnum(name: String, enumValues: Array<T>, fallback: T): T =
            enumValues.firstOrNull { it.name == name } ?: fallback

        return current.copy(
            gridColumns = gridColumns.coerceIn(3, 6),
            gridRows = gridRows.coerceIn(4, 8),
            iconSizeDp = iconSizeDp.coerceIn(42f, 74f),
            iconCornerPercent = iconCornerPercent.coerceIn(8f, 50f),
            horizontalSpacingDp = horizontalSpacingDp.coerceIn(6f, 24f),
            verticalSpacingDp = verticalSpacingDp.coerceIn(6f, 28f),
            showIconLabels = showIconLabels,
            iconLabelSizeSp = iconLabelSizeSp.coerceIn(9.5f, 14f),
            pageTransition = safeEnum(pageTransition, PageTransitionStyle.entries.toTypedArray(), current.pageTransition),
            dockMaxIcons = dockMaxIcons.coerceIn(3, 6),
            dockHeightDp = dockHeightDp.coerceIn(68f, 108f),
            dockTransparency = dockTransparency.coerceIn(0.05f, 0.85f),
            dockShowLabels = dockShowLabels,
            themeMode = safeEnum(themeMode, ThemeMode.entries.toTypedArray(), current.themeMode),
            accentPreset = safeEnum(accentPreset, AccentPreset.entries.toTypedArray(), current.accentPreset),
            fontFamily = safeEnum(fontFamily, AppFontFamily.entries.toTypedArray(), current.fontFamily),
            iconShape = safeEnum(iconShape, IconShapeStyle.entries.toTypedArray(), current.iconShape),
            activeIconPackPackage = activeIconPackPackage,
            activeDownloadedPackId = activeDownloadedPackId,
            autoFrameRoundedSquare = autoFrameRoundedSquare,
            useBuiltInIosCoreIcons = useBuiltInIosCoreIcons,
            iosGlossOverlay = iosGlossOverlay,
            activeWallpaperId = activeWallpaperId.ifBlank { current.activeWallpaperId },
            wallpaperDim = wallpaperDim.coerceIn(0f, 0.65f),
            wallpaperBlurDp = wallpaperBlurDp.coerceIn(0f, 24f),
            appSortOrder = safeEnum(appSortOrder, AppSortOrder.entries.toTypedArray(), current.appSortOrder),
            performanceMode = safeEnum(performanceMode, PerformanceMode.entries.toTypedArray(), current.performanceMode),
            animationSpeed = animationSpeed.coerceIn(0.5f, 1.8f),
            enableBlurEffects = enableBlurEffects,
            reducedMotion = reducedMotion,
            hideVaultEntryFromUi = hideVaultEntryFromUi,
            autoLockVaultOnExit = autoLockVaultOnExit,
            gestureSwipeUp = safeEnum(gestureSwipeUp, GestureAction.entries.toTypedArray(), current.gestureSwipeUp),
            gestureSwipeDown = safeEnum(gestureSwipeDown, GestureAction.entries.toTypedArray(), current.gestureSwipeDown),
            gestureSwipeTopLeft = safeEnum(gestureSwipeTopLeft, GestureAction.entries.toTypedArray(), current.gestureSwipeTopLeft),
            gestureSwipeTopRight = safeEnum(gestureSwipeTopRight, GestureAction.entries.toTypedArray(), current.gestureSwipeTopRight),
            gestureDoubleTap = safeEnum(gestureDoubleTap, GestureAction.entries.toTypedArray(), current.gestureDoubleTap),
            gestureTwoFingerSwipe = safeEnum(gestureTwoFingerSwipe, GestureAction.entries.toTypedArray(), current.gestureTwoFingerSwipe),
            gestureLongPressEmpty = safeEnum(gestureLongPressEmpty, GestureAction.entries.toTypedArray(), current.gestureLongPressEmpty),
            gesturePinchIn = safeEnum(gesturePinchIn, GestureAction.entries.toTypedArray(), current.gesturePinchIn),
            gesturePinchOut = safeEnum(gesturePinchOut, GestureAction.entries.toTypedArray(), current.gesturePinchOut),
            customCategories = customCategories.filter { it.isNotBlank() }.toSet()
        )
    }

    fun unusedTriggerMarker(): List<GestureTrigger> = GestureTrigger.entries
}
