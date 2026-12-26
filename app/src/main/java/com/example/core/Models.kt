package com.example.core

import androidx.compose.runtime.Immutable

object AbrarBuiltIns {
    const val PACKAGE = "abrar.builtin"
    const val ACTIVITY_CONTROL_SETTINGS = "control_settings"
    const val COMPONENT_CONTROL_SETTINGS = "$PACKAGE/$ACTIVITY_CONTROL_SETTINGS"
    const val LABEL_CONTROL_SETTINGS = "Control Settings"
}

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val componentKey: String,
    val originalLabel: String,
    val customLabel: String?,
    val category: String,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val isHidden: Boolean = false,
    val isSystemApp: Boolean = false,
    val customIconUri: String? = null
) {
    val displayLabel: String
        get() = customLabel?.takeIf { it.isNotBlank() } ?: originalLabel
}

@Immutable
data class HomeItem(
    val id: String,
    val type: HomeSlotType,
    val pageIndex: Int,
    val position: Int,
    val isDock: Boolean = false,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val componentKey: String? = null,
    val folderId: String? = null,
    val widgetType: BuiltInWidgetType? = null,
    val appWidgetId: Int? = null
)

@Immutable
data class FolderModel(
    val id: String,
    val name: String,
    val colorHex: Long = 0x33FFFFFF,
    val isPrivate: Boolean = false,
    val memberKeys: List<String> = emptyList()
)

@Immutable
data class WallpaperItem(
    val id: String,
    val title: String,
    val category: WallpaperCategory,
    val sourceType: WallpaperSourceType,
    val drawableResName: String? = null,
    val customUri: String? = null,
    val gradientColors: List<Long> = emptyList(),
    val isFavorite: Boolean = false,
    val lastUsedAt: Long = 0L
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

@Immutable
data class DownloadedIconPackInfo(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val iconCount: Int,
    val sizeBytes: Long,
    val downloadedAt: Long
)

@Immutable
data class IconPackDownloadState(
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@Immutable
data class NotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val subText: String?,
    val postTime: Long,
    val groupKey: String,
    val isClearable: Boolean,
    val isHistoryOnly: Boolean = false
)

@Immutable
data class ContactResult(
    val id: String,
    val displayName: String,
    val phoneNumber: String?
)

@Immutable
data class LauncherSettings(
    // Grid & Home
    val gridColumns: Int = 4,
    val gridRows: Int = 6,
    val iconSizeDp: Float = 58f,
    val iconCornerPercent: Float = 22.5f,
    val horizontalSpacingDp: Float = 14f,
    val verticalSpacingDp: Float = 16f,
    val showIconLabels: Boolean = true,
    val iconLabelSizeSp: Float = 11.5f,
    val pageTransition: PageTransitionStyle = PageTransitionStyle.SLIDE,

    // Dock
    val dockMaxIcons: Int = 4,
    val dockHeightDp: Float = 86f,
    val dockTransparency: Float = 0.28f,
    val dockShowLabels: Boolean = false,

    // Theme & Icons
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val accentPreset: AccentPreset = AccentPreset.BLUE,
    val fontFamily: AppFontFamily = AppFontFamily.INTER,
    val iconShape: IconShapeStyle = IconShapeStyle.SQUIRCLE,
    val activeIconPackPackage: String? = null,
    val activeDownloadedPackId: String? = null,
    val autoFrameRoundedSquare: Boolean = true,
    val useBuiltInIosCoreIcons: Boolean = true,
    val iosGlossOverlay: Boolean = true,
    val iconBackgroundTintEnabled: Boolean = false,
    val iconBackgroundTintHex: Long = 0xFF1C1C1E,

    // Wallpaper
    val activeWallpaperId: String = "wp_aurora",
    val wallpaperDim: Float = 0.12f,
    val wallpaperBlurDp: Float = 0f,
    val wallpaperScale: Float = 1f,

    // App Library & Search
    val appSortOrder: AppSortOrder = AppSortOrder.ALPHABETICAL,
    val drawerIconSizeDp: Float = 54f,
    val searchHistoryEnabled: Boolean = true,
    val contactSearchEnabled: Boolean = false,

    // Performance & Animations (Default: Performance Mode per user preference)
    val performanceMode: PerformanceMode = PerformanceMode.PERFORMANCE,
    val animationSpeed: Float = 1f,
    val enableIconPressAnimation: Boolean = true,
    val enableBlurEffects: Boolean = true,
    val reducedMotion: Boolean = false,

    // Privacy & Hidden Apps
    val hideVaultEntryFromUi: Boolean = true,
    val autoLockVaultOnExit: Boolean = true,
    val biometricEnabled: Boolean = true,

    // Gestures (Default: Double-tap & Two-finger swipe open Hidden Apps Vault)
    val gestureSwipeUp: GestureAction = GestureAction.OPEN_APP_DRAWER,
    val gestureSwipeDown: GestureAction = GestureAction.OPEN_SEARCH,
    val gestureSwipeTopLeft: GestureAction = GestureAction.OPEN_NOTIFICATIONS,
    val gestureSwipeTopRight: GestureAction = GestureAction.OPEN_CONTROL_CENTER,
    val gestureDoubleTap: GestureAction = GestureAction.OPEN_HIDDEN_APPS,
    val gestureTwoFingerSwipe: GestureAction = GestureAction.OPEN_HIDDEN_APPS,
    val gestureLongPressEmpty: GestureAction = GestureAction.OPEN_SETTINGS,
    val gesturePinchIn: GestureAction = GestureAction.OPEN_SEARCH,
    val gesturePinchOut: GestureAction = GestureAction.OPEN_SETTINGS,
    val gestureCustomAppMap: Map<GestureTrigger, String> = emptyMap(),

    // Meta
    val hasCompletedInitialSeed: Boolean = false,
    val hasSeededControlSettingsShortcut: Boolean = false,
    val customCategories: Set<String> = emptySet(),
    val notificationHistoryEnabled: Boolean = true
) {
    fun actionFor(trigger: GestureTrigger): GestureAction = when (trigger) {
        GestureTrigger.SWIPE_UP -> gestureSwipeUp
        GestureTrigger.SWIPE_DOWN -> gestureSwipeDown
        GestureTrigger.SWIPE_TOP_LEFT -> gestureSwipeTopLeft
        GestureTrigger.SWIPE_TOP_RIGHT -> gestureSwipeTopRight
        GestureTrigger.DOUBLE_TAP -> gestureDoubleTap
        GestureTrigger.TWO_FINGER_SWIPE -> gestureTwoFingerSwipe
        GestureTrigger.LONG_PRESS_EMPTY -> gestureLongPressEmpty
        GestureTrigger.PINCH_IN -> gesturePinchIn
        GestureTrigger.PINCH_OUT -> gesturePinchOut
    }

    val effectiveBlurEnabled: Boolean
        get() = when (performanceMode) {
            PerformanceMode.PERFORMANCE -> false
            PerformanceMode.BALANCED -> enableBlurEffects
            PerformanceMode.PREMIUM -> true
        }
}
