package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.core.PerformanceMode
import com.example.ui.theme.LocalAbrarVisualConfig

/**
 * Adaptive iOS-style translucent card surface.
 * - Performance Mode: Pure lightweight alpha layer (zero blur overhead, consistent 60 FPS).
 * - Balanced Mode: Subtle layered tint + delicate hairline rim.
 * - Premium Mode: Richer multi-stop glass sheen + highlighted specular border.
 */
@Composable
fun GlassSurface(
    shape: Shape,
    modifier: Modifier = Modifier,
    darkTint: Boolean = true,
    alphaOverride: Float? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val visual = LocalAbrarVisualConfig.current
    val baseAlpha = alphaOverride ?: when (visual.performanceMode) {
        PerformanceMode.PERFORMANCE -> if (darkTint) 0.72f else 0.86f
        PerformanceMode.BALANCED -> if (darkTint) 0.56f else 0.76f
        PerformanceMode.PREMIUM -> if (darkTint) 0.44f else 0.66f
    }

    val bgColor = if (darkTint) {
        Color(0xFF1F2330).copy(alpha = baseAlpha)
    } else {
        Color(0xFFF6F7FB).copy(alpha = baseAlpha)
    }

    val borderStroke = when (visual.performanceMode) {
        PerformanceMode.PERFORMANCE -> BorderStroke(
            0.75.dp,
            if (darkTint) Color.White.copy(alpha = 0.19f) else Color.Black.copy(alpha = 0.08f)
        )
        PerformanceMode.BALANCED -> BorderStroke(
            0.85.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTint) 0.28f else 0.72f),
                    Color.White.copy(alpha = if (darkTint) 0.08f else 0.22f)
                )
            )
        )
        PerformanceMode.PREMIUM -> BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (darkTint) 0.38f else 0.85f),
                    Color.White.copy(alpha = if (darkTint) 0.10f else 0.25f)
                )
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(borderStroke, shape),
        content = content
    )
}
