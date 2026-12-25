package com.example.widgets

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BuiltInWidgetType
import com.example.systemintegration.DeviceTelemetry
import com.example.systemintegration.SystemActions
import com.example.ui.components.GlassSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BuiltInWidgetCard(
    type: BuiltInWidgetType,
    telemetry: DeviceTelemetry,
    isEditMode: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // Battery-friendly minute tick only while visible
    LaunchedEffect(type) {
        if (type == BuiltInWidgetType.CLOCK || type == BuiltInWidgetType.DATE || type == BuiltInWidgetType.CALENDAR) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                val msToNextMinute = 60_000L - (nowMillis % 60_000L)
                delay(msToNextMinute.coerceIn(1_000L, 60_000L))
            }
        }
    }

    val date = remember(nowMillis) { Date(nowMillis) }
    val timeText = remember(nowMillis) { SimpleDateFormat("h:mm", Locale.getDefault()).format(date) }
    val amPm = remember(nowMillis) { SimpleDateFormat("a", Locale.getDefault()).format(date) }
    val dayName = remember(nowMillis) { SimpleDateFormat("EEEE", Locale.getDefault()).format(date) }
    val monthShort = remember(nowMillis) { SimpleDateFormat("MMM", Locale.getDefault()).format(date).uppercase() }
    val dayNumber = remember(nowMillis) { SimpleDateFormat("d", Locale.getDefault()).format(date) }

    Box(modifier = modifier) {
        when (type) {
            BuiltInWidgetType.CLOCK -> {
                GlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    darkTint = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clickable { SystemActions.openClockApp(context) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "LOCAL",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = amPm,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFF9F0A)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 44.sp,
                                lineHeight = 46.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White
                        )
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            BuiltInWidgetType.CALENDAR -> {
                GlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    darkTint = false,
                    alphaOverride = 0.90f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clickable { SystemActions.openCalendarApp(context) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${dayName.take(3).uppercase()}  •  $monthShort",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFF3B30)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dayNumber,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp, lineHeight = 50.sp),
                            color = Color(0xFF1C1C1E)
                        )
                        Text(
                            text = "Tap to open Calendar",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF6C6C70)
                        )
                    }
                }
            }

            BuiltInWidgetType.DATE -> {
                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    darkTint = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clickable { SystemActions.openCalendarApp(context) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$monthShort $dayNumber",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }

            BuiltInWidgetType.WEATHER -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF19549E), Color(0xFF3E84C9))
                            )
                        )
                        .clickable { SystemActions.openWeatherOrSearch(context) }
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "Weather",
                                tint = Color(0xFFFFD60A),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Weather",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Live Forecast",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Tap for local weather",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            BuiltInWidgetType.BATTERY -> {
                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    darkTint = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clickable { SystemActions.openBatterySettings(context) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = "Battery",
                                tint = if (telemetry.batteryPercent <= 20) Color(0xFFFF453A) else Color(0xFF30D158),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = if (telemetry.isCharging) "Charging" else "Device",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (telemetry.batteryPercent / 100f).coerceIn(0f, 1f) },
                            color = if (telemetry.batteryPercent <= 20) Color(0xFFFF453A) else Color(0xFF30D158),
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            BuiltInWidgetType.MUSIC -> {
                GlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    darkTint = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFFA2D48), Color(0xFFFF6B6B)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Media Controls", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("System playback", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.65f))
                        }
                        IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                        }
                        IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play or pause", tint = Color.White)
                        }
                        IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                        }
                    }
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
                Icon(Icons.Rounded.Close, contentDescription = "Remove widget", tint = Color.Black, modifier = Modifier.size(14.dp))
            }
        }
    }
}
