package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.abrarSettingsStore: DataStore<Preferences> by preferencesDataStore(name = "abrar_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val ICON_SIZE_DP = floatPreferencesKey("icon_size_dp")
        val ICON_CORNER_PERCENT = floatPreferencesKey("icon_corner_percent")
        val H_SPACING_DP = floatPreferencesKey("h_spacing_dp")
        val V_SPACING_DP = floatPreferencesKey("v_spacing_dp")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val LABEL_SIZE_SP = floatPreferencesKey("label_size_sp")
        val PAGE_TRANSITION = stringPreferencesKey("page_transition")

        val DOCK_MAX_ICONS = intPreferencesKey("dock_max_icons")
        val DOCK_HEIGHT_DP = floatPreferencesKey("dock_height_dp")
        val DOCK_TRANSPARENCY = floatPreferencesKey("dock_transparency")
        val DOCK_SHOW_LABELS = booleanPreferencesKey("dock_show_labels")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_PACK = stringPreferencesKey("icon_pack")
        val DOWNLOADED_ICON_PACK = stringPreferencesKey("downloaded_icon_pack")
        val AUTO_FRAME_ROUNDED_SQUARE = booleanPreferencesKey("auto_frame_rounded_square")
        val USE_BUILTIN_IOS_ICONS = booleanPreferencesKey("use_builtin_ios_icons")
        val IOS_GLOSS_OVERLAY = booleanPreferencesKey("ios_gloss_overlay")
        val ICON_BG_TINT_ENABLED = booleanPreferencesKey("icon_bg_tint_enabled")
        val ICON_BG_TINT_HEX = longPreferencesKey("icon_bg_tint_hex")

        val ACTIVE_WALLPAPER_ID = stringPreferencesKey("active_wallpaper_id")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        val WALLPAPER_SCALE = floatPreferencesKey("wallpaper_scale")

        val APP_SORT_ORDER = stringPreferencesKey("app_sort_order")
        val DRAWER_ICON_SIZE_DP = floatPreferencesKey("drawer_icon_size_dp")
        val SEARCH_HISTORY_ENABLED = booleanPreferencesKey("search_history_enabled")
        val CONTACT_SEARCH_ENABLED = booleanPreferencesKey("contact_search_enabled")

        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val ICON_PRESS_ANIM = booleanPreferencesKey("icon_press_anim")
        val ENABLE_BLUR = booleanPreferencesKey("enable_blur")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")

        val HIDE_VAULT_ENTRY = booleanPreferencesKey("hide_vault_entry")
        val AUTO_LOCK_VAULT = booleanPreferencesKey("auto_lock_vault")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")

        val GESTURE_SWIPE_UP = stringPreferencesKey("gesture_swipe_up")
        val GESTURE_SWIPE_DOWN = stringPreferencesKey("gesture_swipe_down")
        val GESTURE_TOP_LEFT = stringPreferencesKey("gesture_top_left")
        val GESTURE_TOP_RIGHT = stringPreferencesKey("gesture_top_right")
        val GESTURE_DOUBLE_TAP = stringPreferencesKey("gesture_double_tap")
        val GESTURE_TWO_FINGER = stringPreferencesKey("gesture_two_finger")
        val GESTURE_LONG_PRESS_EMPTY = stringPreferencesKey("gesture_long_press_empty")
        val GESTURE_PINCH_IN = stringPreferencesKey("gesture_pinch_in")
        val GESTURE_PINCH_OUT = stringPreferencesKey("gesture_pinch_out")
        val GESTURE_CUSTOM_APPS = stringSetPreferencesKey("gesture_custom_apps")

        val INITIAL_SEED_DONE = booleanPreferencesKey("initial_seed_done")
        val CONTROL_SETTINGS_SEEDED = booleanPreferencesKey("control_settings_seeded")
        val CUSTOM_CATEGORIES = stringSetPreferencesKey("custom_categories")
        val NOTIFICATION_HISTORY = booleanPreferencesKey("notification_history")
    }

    val settingsFlow: Flow<LauncherSettings> = context.abrarSettingsStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }
        .map { prefs -> prefs.toLauncherSettings() }

    private fun Preferences.toLauncherSettings(): LauncherSettings {
        val customAppEntries = this[Keys.GESTURE_CUSTOM_APPS].orEmpty()
        val customAppMap = buildMap {
            customAppEntries.forEach { raw ->
                val parts = raw.split("||", limit = 2)
                if (parts.size == 2) {
                    runCatching { GestureTrigger.valueOf(parts[0]) }.getOrNull()?.let { trigger ->
                        put(trigger, parts[1])
                    }
                }
            }
        }
        return LauncherSettings(
            gridColumns = (this[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            gridRows = (this[Keys.GRID_ROWS] ?: 6).coerceIn(4, 8),
            iconSizeDp = (this[Keys.ICON_SIZE_DP] ?: 58f).coerceIn(42f, 74f),
            iconCornerPercent = (this[Keys.ICON_CORNER_PERCENT] ?: 22.5f).coerceIn(8f, 50f),
            horizontalSpacingDp = (this[Keys.H_SPACING_DP] ?: 14f).coerceIn(6f, 24f),
            verticalSpacingDp = (this[Keys.V_SPACING_DP] ?: 16f).coerceIn(6f, 28f),
            showIconLabels = this[Keys.SHOW_LABELS] ?: true,
            iconLabelSizeSp = (this[Keys.LABEL_SIZE_SP] ?: 11.5f).coerceIn(9.5f, 14f),
            pageTransition = enumOrDefault(this[Keys.PAGE_TRANSITION], PageTransitionStyle.SLIDE),

            dockMaxIcons = (this[Keys.DOCK_MAX_ICONS] ?: 4).coerceIn(3, 6),
            dockHeightDp = (this[Keys.DOCK_HEIGHT_DP] ?: 86f).coerceIn(68f, 108f),
            dockTransparency = (this[Keys.DOCK_TRANSPARENCY] ?: 0.28f).coerceIn(0.05f, 0.85f),
            dockShowLabels = this[Keys.DOCK_SHOW_LABELS] ?: false,

            themeMode = enumOrDefault(this[Keys.THEME_MODE], ThemeMode.AUTO),
            accentPreset = enumOrDefault(this[Keys.ACCENT_PRESET], AccentPreset.BLUE),
            fontFamily = enumOrDefault(this[Keys.FONT_FAMILY], AppFontFamily.INTER),
            iconShape = enumOrDefault(this[Keys.ICON_SHAPE], IconShapeStyle.SQUIRCLE),
            activeIconPackPackage = this[Keys.ICON_PACK]?.takeIf { it.isNotBlank() },
            activeDownloadedPackId = this[Keys.DOWNLOADED_ICON_PACK]?.takeIf { it.isNotBlank() },
            autoFrameRoundedSquare = this[Keys.AUTO_FRAME_ROUNDED_SQUARE] ?: true,
            useBuiltInIosCoreIcons = this[Keys.USE_BUILTIN_IOS_ICONS] ?: true,
            iosGlossOverlay = this[Keys.IOS_GLOSS_OVERLAY] ?: true,
            iconBackgroundTintEnabled = this[Keys.ICON_BG_TINT_ENABLED] ?: false,
            iconBackgroundTintHex = this[Keys.ICON_BG_TINT_HEX] ?: 0xFF1C1C1E,

            activeWallpaperId = this[Keys.ACTIVE_WALLPAPER_ID] ?: "wp_aurora",
            wallpaperDim = (this[Keys.WALLPAPER_DIM] ?: 0.12f).coerceIn(0f, 0.65f),
            wallpaperBlurDp = (this[Keys.WALLPAPER_BLUR_DP] ?: 0f).coerceIn(0f, 24f),
            wallpaperScale = (this[Keys.WALLPAPER_SCALE] ?: 1f).coerceIn(1f, 1.3f),

            appSortOrder = enumOrDefault(this[Keys.APP_SORT_ORDER], AppSortOrder.ALPHABETICAL),
            drawerIconSizeDp = (this[Keys.DRAWER_ICON_SIZE_DP] ?: 54f).coerceIn(42f, 68f),
            searchHistoryEnabled = this[Keys.SEARCH_HISTORY_ENABLED] ?: true,
            contactSearchEnabled = this[Keys.CONTACT_SEARCH_ENABLED] ?: false,

            performanceMode = enumOrDefault(this[Keys.PERFORMANCE_MODE], PerformanceMode.PERFORMANCE),
            animationSpeed = (this[Keys.ANIMATION_SPEED] ?: 1f).coerceIn(0.5f, 1.8f),
            enableIconPressAnimation = this[Keys.ICON_PRESS_ANIM] ?: true,
            enableBlurEffects = this[Keys.ENABLE_BLUR] ?: true,
            reducedMotion = this[Keys.REDUCED_MOTION] ?: false,

            hideVaultEntryFromUi = this[Keys.HIDE_VAULT_ENTRY] ?: true,
            autoLockVaultOnExit = this[Keys.AUTO_LOCK_VAULT] ?: true,
            biometricEnabled = this[Keys.BIOMETRIC_ENABLED] ?: true,

            gestureSwipeUp = enumOrDefault(this[Keys.GESTURE_SWIPE_UP], GestureAction.OPEN_APP_DRAWER),
            gestureSwipeDown = enumOrDefault(this[Keys.GESTURE_SWIPE_DOWN], GestureAction.OPEN_SEARCH),
            gestureSwipeTopLeft = enumOrDefault(this[Keys.GESTURE_TOP_LEFT], GestureAction.OPEN_NOTIFICATIONS),
            gestureSwipeTopRight = enumOrDefault(this[Keys.GESTURE_TOP_RIGHT], GestureAction.OPEN_CONTROL_CENTER),
            gestureDoubleTap = enumOrDefault(this[Keys.GESTURE_DOUBLE_TAP], GestureAction.OPEN_HIDDEN_APPS),
            gestureTwoFingerSwipe = enumOrDefault(this[Keys.GESTURE_TWO_FINGER], GestureAction.OPEN_HIDDEN_APPS),
            gestureLongPressEmpty = enumOrDefault(this[Keys.GESTURE_LONG_PRESS_EMPTY], GestureAction.OPEN_SETTINGS),
            gesturePinchIn = enumOrDefault(this[Keys.GESTURE_PINCH_IN], GestureAction.OPEN_SEARCH),
            gesturePinchOut = enumOrDefault(this[Keys.GESTURE_PINCH_OUT], GestureAction.OPEN_SETTINGS),
            gestureCustomAppMap = customAppMap,

            hasCompletedInitialSeed = this[Keys.INITIAL_SEED_DONE] ?: false,
            hasSeededControlSettingsShortcut = this[Keys.CONTROL_SETTINGS_SEEDED] ?: false,
            customCategories = this[Keys.CUSTOM_CATEGORIES].orEmpty(),
            notificationHistoryEnabled = this[Keys.NOTIFICATION_HISTORY] ?: true
        )
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.abrarSettingsStore.edit { prefs ->
            val updated = transform(prefs.toLauncherSettings())
            prefs[Keys.GRID_COLUMNS] = updated.gridColumns
            prefs[Keys.GRID_ROWS] = updated.gridRows
            prefs[Keys.ICON_SIZE_DP] = updated.iconSizeDp
            prefs[Keys.ICON_CORNER_PERCENT] = updated.iconCornerPercent
            prefs[Keys.H_SPACING_DP] = updated.horizontalSpacingDp
            prefs[Keys.V_SPACING_DP] = updated.verticalSpacingDp
            prefs[Keys.SHOW_LABELS] = updated.showIconLabels
            prefs[Keys.LABEL_SIZE_SP] = updated.iconLabelSizeSp
            prefs[Keys.PAGE_TRANSITION] = updated.pageTransition.name

            prefs[Keys.DOCK_MAX_ICONS] = updated.dockMaxIcons
            prefs[Keys.DOCK_HEIGHT_DP] = updated.dockHeightDp
            prefs[Keys.DOCK_TRANSPARENCY] = updated.dockTransparency
            prefs[Keys.DOCK_SHOW_LABELS] = updated.dockShowLabels

            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.ACCENT_PRESET] = updated.accentPreset.name
            prefs[Keys.FONT_FAMILY] = updated.fontFamily.name
            prefs[Keys.ICON_SHAPE] = updated.iconShape.name
            prefs[Keys.ICON_PACK] = updated.activeIconPackPackage.orEmpty()
            prefs[Keys.DOWNLOADED_ICON_PACK] = updated.activeDownloadedPackId.orEmpty()
            prefs[Keys.AUTO_FRAME_ROUNDED_SQUARE] = updated.autoFrameRoundedSquare
            prefs[Keys.USE_BUILTIN_IOS_ICONS] = updated.useBuiltInIosCoreIcons
            prefs[Keys.IOS_GLOSS_OVERLAY] = updated.iosGlossOverlay
            prefs[Keys.ICON_BG_TINT_ENABLED] = updated.iconBackgroundTintEnabled
            prefs[Keys.ICON_BG_TINT_HEX] = updated.iconBackgroundTintHex

            prefs[Keys.ACTIVE_WALLPAPER_ID] = updated.activeWallpaperId
            prefs[Keys.WALLPAPER_DIM] = updated.wallpaperDim
            prefs[Keys.WALLPAPER_BLUR_DP] = updated.wallpaperBlurDp
            prefs[Keys.WALLPAPER_SCALE] = updated.wallpaperScale

            prefs[Keys.APP_SORT_ORDER] = updated.appSortOrder.name
            prefs[Keys.DRAWER_ICON_SIZE_DP] = updated.drawerIconSizeDp
            prefs[Keys.SEARCH_HISTORY_ENABLED] = updated.searchHistoryEnabled
            prefs[Keys.CONTACT_SEARCH_ENABLED] = updated.contactSearchEnabled

            prefs[Keys.PERFORMANCE_MODE] = updated.performanceMode.name
            prefs[Keys.ANIMATION_SPEED] = updated.animationSpeed
            prefs[Keys.ICON_PRESS_ANIM] = updated.enableIconPressAnimation
            prefs[Keys.ENABLE_BLUR] = updated.enableBlurEffects
            prefs[Keys.REDUCED_MOTION] = updated.reducedMotion

            prefs[Keys.HIDE_VAULT_ENTRY] = updated.hideVaultEntryFromUi
            prefs[Keys.AUTO_LOCK_VAULT] = updated.autoLockVaultOnExit
            prefs[Keys.BIOMETRIC_ENABLED] = updated.biometricEnabled

            prefs[Keys.GESTURE_SWIPE_UP] = updated.gestureSwipeUp.name
            prefs[Keys.GESTURE_SWIPE_DOWN] = updated.gestureSwipeDown.name
            prefs[Keys.GESTURE_TOP_LEFT] = updated.gestureSwipeTopLeft.name
            prefs[Keys.GESTURE_TOP_RIGHT] = updated.gestureSwipeTopRight.name
            prefs[Keys.GESTURE_DOUBLE_TAP] = updated.gestureDoubleTap.name
            prefs[Keys.GESTURE_TWO_FINGER] = updated.gestureTwoFingerSwipe.name
            prefs[Keys.GESTURE_LONG_PRESS_EMPTY] = updated.gestureLongPressEmpty.name
            prefs[Keys.GESTURE_PINCH_IN] = updated.gesturePinchIn.name
            prefs[Keys.GESTURE_PINCH_OUT] = updated.gesturePinchOut.name
            prefs[Keys.GESTURE_CUSTOM_APPS] = updated.gestureCustomAppMap
                .entries.map { "${it.key.name}||${it.value}" }.toSet()

            prefs[Keys.INITIAL_SEED_DONE] = updated.hasCompletedInitialSeed
            prefs[Keys.CONTROL_SETTINGS_SEEDED] = updated.hasSeededControlSettingsShortcut
            prefs[Keys.CUSTOM_CATEGORIES] = updated.customCategories
            prefs[Keys.NOTIFICATION_HISTORY] = updated.notificationHistoryEnabled
        }
    }

    suspend fun resetToDefaults() {
        context.abrarSettingsStore.edit { prefs ->
            val seeded = prefs[Keys.INITIAL_SEED_DONE] ?: false
            prefs.clear()
            prefs[Keys.INITIAL_SEED_DONE] = seeded
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
