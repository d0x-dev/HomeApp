package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AccentPreset
import com.example.core.AppFontFamily
import com.example.core.PerformanceMode
import com.example.core.ThemeMode

data class AbrarVisualConfig(
    val isDark: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.PERFORMANCE,
    val blurEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val animationSpeed: Float = 1f,
    val activeDownloadedPackId: String? = null,
    val autoFrameRoundedSquare: Boolean = true,
    val useBuiltInIosCoreIcons: Boolean = true,
    val iosGlossOverlay: Boolean = true
)

val LocalAbrarVisualConfig = staticCompositionLocalOf { AbrarVisualConfig() }

val AbrarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AbrarTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    accentPreset: AccentPreset = AccentPreset.BLUE,
    fontFamily: AppFontFamily = AppFontFamily.INTER,
    performanceMode: PerformanceMode = PerformanceMode.PERFORMANCE,
    blurEnabled: Boolean = false,
    reducedMotion: Boolean = false,
    animationSpeed: Float = 1f,
    activeDownloadedPackId: String? = null,
    autoFrameRoundedSquare: Boolean = true,
    useBuiltInIosCoreIcons: Boolean = true,
    iosGlossOverlay: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val primary = if (isDark) Color(accentPreset.darkHex) else Color(accentPreset.lightHex)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = IosEmerald,
            onSecondary = Color.Black,
            background = DarkCanvas,
            onBackground = DarkInk,
            surface = DarkSurface,
            onSurface = DarkInk,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkSecondaryInk,
            outline = DarkOutline,
            outlineVariant = DarkOutline.copy(alpha = 0.55f),
            error = IosCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = IosEmerald,
            onSecondary = Color.White,
            background = LightCanvas,
            onBackground = LightInk,
            surface = LightSurface,
            onSurface = LightInk,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightSecondaryInk,
            outline = LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.65f),
            error = IosCoral,
            onError = Color.White
        )
    }

    val visualConfig = AbrarVisualConfig(
        isDark = isDark,
        performanceMode = performanceMode,
        blurEnabled = blurEnabled,
        reducedMotion = reducedMotion,
        animationSpeed = animationSpeed,
        activeDownloadedPackId = activeDownloadedPackId,
        autoFrameRoundedSquare = autoFrameRoundedSquare,
        useBuiltInIosCoreIcons = useBuiltInIosCoreIcons,
        iosGlossOverlay = iosGlossOverlay
    )

    CompositionLocalProvider(LocalAbrarVisualConfig provides visualConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAbrarTypography(fontFamily),
            shapes = AbrarShapes,
            content = content
        )
    }
}
