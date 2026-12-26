package com.example.icons

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.IconShapeStyle
import com.example.core.InstalledApp
import com.example.core.PerformanceMode
import com.example.systemintegration.AppCatalogManager
import com.example.ui.theme.LocalAbrarVisualConfig

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: InstalledApp,
    appCatalog: AppCatalogManager,
    activeIconPack: String?,
    iconSize: Dp,
    iconShapeStyle: IconShapeStyle,
    cornerPercent: Float,
    showLabel: Boolean,
    labelSizeSp: Float,
    enablePressAnimation: Boolean,
    isEditMode: Boolean,
    iconTintBgEnabled: Boolean = false,
    iconTintBgHex: Long = 0xFF1C1C1E,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRemoveClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val visual = LocalAbrarVisualConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enablePressAnimation && !visual.reducedMotion) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "icon_press_scale"
    )

    val jiggleAngle = if (isEditMode && !visual.reducedMotion) {
        val transition = rememberInfiniteTransition(label = "jiggle")
        transition.animateFloat(
            initialValue = -1.8f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 150),
                repeatMode = RepeatMode.Reverse
            ),
            label = "jiggle_angle"
        ).value
    } else 0f

    var bitmap by remember(
        app.componentKey,
        activeIconPack,
        app.customIconUri,
        visual.activeDownloadedPackId,
        visual.autoFrameRoundedSquare,
        visual.useBuiltInIosCoreIcons,
        visual.iosGlossOverlay
    ) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(
        app.componentKey,
        activeIconPack,
        app.customIconUri,
        visual.activeDownloadedPackId,
        visual.autoFrameRoundedSquare,
        visual.useBuiltInIosCoreIcons,
        visual.iosGlossOverlay
    ) {
        bitmap = appCatalog.getOrLoadIcon(
            app = app,
            activeIconPack = activeIconPack,
            activeDownloadedPackId = visual.activeDownloadedPackId,
            autoFrameRoundedSquare = visual.autoFrameRoundedSquare,
            useBuiltInIosCoreIcons = visual.useBuiltInIosCoreIcons,
            iosGlossOverlay = visual.iosGlossOverlay
        )
    }

    val shape = remember(iconShapeStyle, cornerPercent) {
        resolveIconShape(iconShapeStyle, cornerPercent)
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                rotationZ = jiggleAngle
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            val shadowMod = if (visual.performanceMode == PerformanceMode.PREMIUM) {
                Modifier.shadow(6.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f))
            } else Modifier

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(shadowMod)
                    .clip(shape)
                    .background(
                        if (iconTintBgEnabled) Color(iconTintBgHex)
                        else Color.White.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = app.displayLabel,
                        contentScale = ContentScale.Crop,
                        colorFilter = if (iconTintBgEnabled) ColorFilter.tint(Color.White.copy(alpha = 0.92f)) else null,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (iconTintBgEnabled) 8.dp else 0.dp)
                    )
                } else {
                    // Clean lightweight initial glyph while icon loads from PackageManager
                    Text(
                        text = app.displayLabel.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }

            if (isEditMode && onRemoveClick != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-6).dp, y = (-6).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .combinedClickable(onClick = onRemoveClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Remove ${app.displayLabel}",
                        tint = Color.Black,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = labelSizeSp.sp,
                    lineHeight = (labelSizeSp + 2f).sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = iconSize + 18.dp)
            )
        }
    }
}
