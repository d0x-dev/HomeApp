package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.WallpaperItem
import com.example.core.WallpaperSourceType
import com.example.ui.theme.LocalAbrarVisualConfig
import com.example.wallpapers.WallpaperCatalog

@Composable
fun WallpaperBackdrop(
    wallpaper: WallpaperItem,
    dimAmount: Float,
    blurDp: Float,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val visual = LocalAbrarVisualConfig.current
    val effectiveBlur = if (visual.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        blurDp.coerceIn(0f, 24f)
    } else 0f

    val blurMod = if (effectiveBlur > 0.5f) {
        Modifier.blur(effectiveBlur.dp)
    } else Modifier

    val scaleMod = if (scale > 1.01f) {
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        when (wallpaper.sourceType) {
            WallpaperSourceType.DRAWABLE -> {
                val resId = WallpaperCatalog.drawableResFor(wallpaper.drawableResName)
                if (resId != null) {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
                    AsyncImage(
                        model = resId,
                        contentDescription = null,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(scaleMod)
                            .then(blurMod)
                    )
                }
            }
            WallpaperSourceType.CUSTOM_URI -> {
                val uri = wallpaper.customUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                if (uri != null) {
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(scaleMod)
                            .then(blurMod)
                    )
                }
            }
            WallpaperSourceType.GRADIENT -> {
                val colors = wallpaper.gradientColors.ifEmpty { listOf(0xFF000000, 0xFF101828) }
                    .map { Color(it) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(scaleMod)
                        .then(blurMod)
                        .background(Brush.verticalGradient(colors))
                )
            }
        }

        if (dimAmount > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAmount.coerceIn(0f, 0.72f)))
            )
        }
    }
}
