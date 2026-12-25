package com.example.core

enum class PerformanceMode(val label: String, val subtitle: String) {
    PERFORMANCE("Performance", "Max 60 FPS smoothness, minimal blur"),
    BALANCED("Balanced", "Crisp spring motion with light glass"),
    PREMIUM("Premium", "Rich live blur (Android 12+) & depth")
}

enum class ThemeMode(val label: String) {
    AUTO("Automatic"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class AccentPreset(val label: String, val lightHex: Long, val darkHex: Long) {
    BLUE("System Blue", 0xFF007AFF, 0xFF0A84FF),
    INDIGO("Indigo", 0xFF5856D6, 0xFF5E5CE6),
    TEAL("Ocean Teal", 0xFF00838F, 0xFF32ADE6),
    EMERALD("Emerald", 0xFF28A745, 0xFF30D158),
    AMBER("Warm Amber", 0xFFD97706, 0xFFFF9F0A),
    CORAL("Coral Red", 0xFFFF3B30, 0xFFFF453A),
    GRAPHITE("Graphite", 0xFF48484A, 0xFF98989D)
}

enum class AppFontFamily(val label: String) {
    INTER("Clean (Inter)"),
    JAKARTA("Display (Jakarta)"),
    OUTFIT("Rounded (Outfit)"),
    MONO("Mono (JetBrains)")
}

enum class IconShapeStyle(val label: String) {
    SQUIRCLE("iOS Squircle"),
    ROUNDED("Soft Rounded"),
    CIRCLE("Circle"),
    TEARDROP("Drop")
}

enum class PageTransitionStyle(val label: String) {
    SLIDE("Classic Slide"),
    DEPTH("Zoom Depth"),
    FADE("Soft Fade"),
    CUBE("Gentle Tilt")
}

enum class AppSortOrder(val label: String) {
    ALPHABETICAL("A to Z"),
    RECENTLY_INSTALLED("Recently Installed"),
    MOST_USED("Most Used")
}

enum class GestureTrigger(val label: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_TOP_LEFT("Top-Left Pull"),
    SWIPE_TOP_RIGHT("Top-Right Pull"),
    DOUBLE_TAP("Double Tap"),
    TWO_FINGER_SWIPE("Two-Finger Swipe"),
    LONG_PRESS_EMPTY("Long Press Wallpaper"),
    PINCH_IN("Pinch In"),
    PINCH_OUT("Pinch Out")
}

enum class GestureAction(val label: String) {
    NONE("Do Nothing"),
    OPEN_APP_DRAWER("Open App Library"),
    OPEN_CONTROL_CENTER("Open Control Center"),
    OPEN_NOTIFICATIONS("Open Notifications"),
    OPEN_SEARCH("Open Spotlight Search"),
    OPEN_HIDDEN_APPS("Open Hidden Apps Vault"),
    OPEN_SETTINGS("Open Settings"),
    LOCK_SCREEN("Open Display / Power Info"),
    LAUNCH_APP("Launch Selected App")
}

enum class HomeSlotType {
    APP,
    FOLDER,
    BUILTIN_WIDGET,
    ANDROID_WIDGET
}

enum class BuiltInWidgetType(val label: String, val defaultSpanX: Int, val defaultSpanY: Int) {
    CLOCK("Clock", 2, 2),
    DATE("Date Pill", 2, 1),
    CALENDAR("Calendar", 2, 2),
    WEATHER("Weather", 2, 2),
    BATTERY("Battery", 2, 1),
    MUSIC("Music", 4, 1)
}

enum class WallpaperCategory(val label: String) {
    ALL("All"),
    FEATURED("Featured"),
    GRADIENT("Gradients"),
    ABSTRACT("Abstract"),
    NATURE("Nature"),
    MINIMAL("Minimal"),
    AMOLED("AMOLED"),
    DYNAMIC("Dynamic"),
    CUSTOM("Custom"),
    FAVORITES("Favorites")
}

enum class WallpaperSourceType {
    DRAWABLE,
    GRADIENT,
    CUSTOM_URI
}

enum class LauncherOverlay {
    NONE,
    APP_LIBRARY,
    SEARCH,
    CONTROL_CENTER,
    NOTIFICATIONS,
    HIDDEN_APPS,
    SETTINGS,
    WALLPAPER_STUDIO,
    ICON_THEME_STUDIO,
    WIDGET_PICKER
}

enum class SettingsSection(val label: String) {
    ROOT("Settings"),
    GENERAL("General"),
    HOME_SCREEN("Home Screen"),
    APPEARANCE("Appearance"),
    APPLICATIONS("Applications"),
    GESTURES("Gestures"),
    ANIMATIONS("Animations & Speed"),
    PRIVACY("Privacy & Hidden Apps"),
    ABOUT("About Abrar")
}
