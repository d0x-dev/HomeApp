package com.example.controlcenter

import android.app.Activity
import android.os.Build
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LauncherOverlay
import com.example.core.ThemeMode
import com.example.systemintegration.DeviceTelemetry
import com.example.systemintegration.SystemActions
import com.example.ui.components.GlassSurface

@Composable
fun ControlCenterOverlay(
    telemetry: DeviceTelemetry,
    themeMode: ThemeMode,
    brightnessFraction: Float,
    onToggleTorch: () -> Unit,
    onBrightnessChange: (Activity?, Float) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val hasLiveBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val backdropScrim = if (hasLiveBlur) Color(0x52090C14) else Color(0xD40A0C12)
    val cardAlpha = if (hasLiveBlur) 0.44f else 0.62f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropScrim)
            .clickable(onClick = onClose)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .clickable(enabled = false) {}
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Control Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("control_center_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Control Center", tint = Color.White)
                }
            }

            // Top row: Connectivity Panel + Music Panel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    alphaOverride = cardAlpha,
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            RoundQuickTile(Icons.Rounded.AirplanemodeActive, "Airplane", Color(0xFFFF9F0A), false) {
                                SystemActions.openAirplaneSettings(context)
                            }
                            RoundQuickTile(Icons.Rounded.Wifi, "Wi-Fi", Color(0xFF0A84FF), true) {
                                SystemActions.openWifiPanel(context)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            RoundQuickTile(Icons.Rounded.Bluetooth, "Bluetooth", Color(0xFF0A84FF), false) {
                                SystemActions.openBluetoothSettings(context)
                            }
                            RoundQuickTile(
                                Icons.Rounded.DoNotDisturbOn,
                                "Do Not Disturb",
                                Color(0xFF5E5CE6),
                                telemetry.isDndOn
                            ) {
                                SystemActions.openDndSettings(context)
                            }
                        }
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(26.dp),
                    alphaOverride = cardAlpha,
                    modifier = Modifier
                        .weight(1f)
                        .height(152.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Media Controls",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = Color.White)
                            }
                            IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play or pause", tint = Color.White)
                            }
                            IconButton(onClick = { SystemActions.sendMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT) }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Sleek iOS 18 Capsule Brightness & Volume Sliders
            GlassSurface(
                shape = RoundedCornerShape(26.dp),
                alphaOverride = cardAlpha,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosCapsuleSlider(
                        icon = Icons.Rounded.Brightness6,
                        contentDescription = "Brightness",
                        fraction = ((brightnessFraction - 0.08f) / 0.92f).coerceIn(0f, 1f),
                        onFractionChange = { f -> onBrightnessChange(activity, 0.08f + f * 0.92f) },
                        modifier = Modifier.testTag("control_center_brightness_slider")
                    )
                    val maxVol = telemetry.maxVolume.coerceAtLeast(1)
                    IosCapsuleSlider(
                        icon = Icons.Rounded.VolumeUp,
                        contentDescription = "Volume",
                        fraction = (telemetry.currentVolume.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f),
                        onFractionChange = { f -> onVolumeChange((f * maxVol).toInt().coerceIn(0, maxVol)) },
                        onIconClick = { SystemActions.openVolumePanel(context) },
                        modifier = Modifier.testTag("control_center_volume_slider")
                    )
                }
            }

            // Quick Toggle Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ActionSquareTile(
                    icon = Icons.Rounded.FlashlightOn,
                    label = if (telemetry.isTorchOn) "Torch On" else "Flashlight",
                    active = telemetry.isTorchOn,
                    activeColor = Color(0xFFFFD60A),
                    inactiveAlpha = cardAlpha,
                    onClick = onToggleTorch,
                    modifier = Modifier.weight(1f)
                )
                ActionSquareTile(
                    icon = Icons.Rounded.ScreenRotation,
                    label = if (telemetry.isAutoRotateOn) "Rotate On" else "Rotate Off",
                    active = telemetry.isAutoRotateOn,
                    activeColor = Color(0xFFFF3B30),
                    inactiveAlpha = cardAlpha,
                    onClick = onToggleAutoRotate,
                    modifier = Modifier.weight(1f)
                )
                ActionSquareTile(
                    icon = Icons.Rounded.DarkMode,
                    label = if (themeMode == ThemeMode.DARK) "Dark Mode" else "Appearance",
                    active = themeMode == ThemeMode.DARK,
                    activeColor = Color(0xFF5E5CE6),
                    inactiveAlpha = cardAlpha,
                    onClick = onToggleTheme,
                    modifier = Modifier.weight(1f)
                )
                ActionSquareTile(
                    icon = Icons.Rounded.CameraAlt,
                    label = "Camera",
                    active = false,
                    activeColor = Color(0xFF0A84FF),
                    inactiveAlpha = cardAlpha,
                    onClick = { SystemActions.openCamera(context); onClose() },
                    modifier = Modifier.weight(1f)
                )
            }

            // Battery & System Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    alphaOverride = cardAlpha,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(78.dp)
                        .clickable { SystemActions.openBatterySettings(context) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = if (telemetry.batteryPercent <= 20) Color(0xFFFF453A) else Color(0xFF30D158),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "${telemetry.batteryPercent}%",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (telemetry.isCharging) "Charging" else "Battery Details",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                ActionSquareTile(
                    icon = Icons.Rounded.Screenshot,
                    label = "System",
                    active = false,
                    activeColor = Color(0xFF0A84FF),
                    inactiveAlpha = cardAlpha,
                    onClick = { SystemActions.openSystemSettings(context); onClose() },
                    modifier = Modifier.weight(1f)
                )
                ActionSquareTile(
                    icon = Icons.Rounded.Settings,
                    label = "Abrar",
                    active = false,
                    activeColor = Color(0xFF0A84FF),
                    inactiveAlpha = cardAlpha,
                    onClick = { onOpenOverlay(LauncherOverlay.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Honest Android capability note
            GlassSurface(
                shape = RoundedCornerShape(18.dp),
                alphaOverride = if (hasLiveBlur) 0.34f else 0.48f,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Connectivity & system capture use native Android panels (Wi-Fi, Bluetooth, Volume, Display) because Android restricts direct third-party toggles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                }
            }
        }
    }
}

@Composable
private fun IosCapsuleSlider(
    icon: ImageVector,
    contentDescription: String,
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    onIconClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val clamped = fraction.coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    currentOnChange((offset.x / w).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    currentOnChange((change.position.x / w).coerceIn(0f, 1f))
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(clamped)
                .background(Color.White.copy(alpha = 0.94f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .then(
                    if (onIconClick != null) Modifier.clickable(onClick = onIconClick) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (clamped > 0.12f) Color(0xFF1C1C1E) else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RoundQuickTile(
    icon: ImageVector,
    contentDescription: String,
    activeColor: Color,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(if (active) activeColor else Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ActionSquareTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    inactiveAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        alphaOverride = if (active) 0.90f else inactiveAlpha,
        modifier = modifier
            .height(78.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (active) activeColor.copy(alpha = 0.85f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active && activeColor == Color(0xFFFFD60A)) Color.Black else Color.White
                )
            }
        }
    }
}
