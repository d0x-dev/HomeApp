package com.example.widgets

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.systemintegration.AbrarAppWidgetHost
import com.example.ui.components.GlassSurface

@Composable
fun AndroidWidgetHostCard(
    appWidgetId: Int,
    widgetHost: AbrarAppWidgetHost,
    spanY: Int,
    isEditMode: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val info: AppWidgetProviderInfo? = remember(appWidgetId) {
        runCatching { widgetHost.widgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }
    val heightDp = (spanY * 82).coerceIn(82, 260).dp

    Box(modifier = modifier.fillMaxWidth()) {
        if (info != null) {
            GlassSurface(
                shape = RoundedCornerShape(24.dp),
                darkTint = true,
                alphaOverride = 0.35f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heightDp)
            ) {
                AndroidView(
                    factory = { ctx ->
                        widgetHost.widgetHost.createView(ctx, appWidgetId, info).apply {
                            setAppWidget(appWidgetId, info)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heightDp)
                )
            }
        } else {
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                darkTint = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(84.dp)) {
                    Text(
                        text = "Widget unavailable (provider removed)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }

        if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove Android widget", tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
    }
}
