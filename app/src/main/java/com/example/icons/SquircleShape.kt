package com.example.icons

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.core.IconShapeStyle
import kotlin.math.min

/**
 * Smooth iOS-inspired continuous superellipse (squircle) icon mask.
 * Renders cleanly with low vertex cost for 60 FPS scrolling on budget GPUs.
 */
class SquircleShape(private val cornerPercent: Float = 24f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val r = (min(w, h) * (cornerPercent.coerceIn(4f, 50f) / 100f))
        val c = r * 1.18f // slightly stretched control point for continuous curvature
        val path = Path().apply {
            moveTo(0f, c.coerceAtMost(h / 2f))
            cubicTo(0f, r * 0.14f, r * 0.14f, 0f, c.coerceAtMost(w / 2f), 0f)
            lineTo(w - c.coerceAtMost(w / 2f), 0f)
            cubicTo(w - r * 0.14f, 0f, w, r * 0.14f, w, c.coerceAtMost(h / 2f))
            lineTo(w, h - c.coerceAtMost(h / 2f))
            cubicTo(w, h - r * 0.14f, w - r * 0.14f, h, w - c.coerceAtMost(w / 2f), h)
            lineTo(c.coerceAtMost(w / 2f), h)
            cubicTo(r * 0.14f, h, 0f, h - r * 0.14f, 0f, h - c.coerceAtMost(h / 2f))
            close()
        }
        return Outline.Generic(path)
    }
}

fun resolveIconShape(style: IconShapeStyle, cornerPercent: Float): Shape = when (style) {
    IconShapeStyle.SQUIRCLE -> SquircleShape(cornerPercent)
    IconShapeStyle.ROUNDED -> RoundedCornerShape(percent = cornerPercent.toInt().coerceIn(8, 50))
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 14
    )
}
