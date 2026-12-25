package com.example.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.AccentPreset
import com.example.core.AppFontFamily
import com.example.core.IconPackInfo
import com.example.core.IconShapeStyle
import com.example.core.LauncherSettings
import com.example.core.ThemeMode
import com.example.icons.resolveIconShape
import com.example.ui.components.IosGroupCard
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.IosSliderRow
import com.example.ui.components.IosToggleRow

@Composable
fun IconThemeStudioScreen(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    onRefreshIconPacks: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Icons & Theme",
                style = MaterialTheme.typography.displayMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefreshIconPacks) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Scan icon packs")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                IosSectionHeader("Appearance Mode")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ThemeMode.entries) { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }

            item {
                IosSectionHeader("Accent Color")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(AccentPreset.entries) { preset ->
                        val selected = settings.accentPreset == preset
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.darkHex))
                                    .border(
                                        if (selected) 3.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                        CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(accentPreset = preset) } },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.label.split(" ").first(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                IosSectionHeader("Typography")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(AppFontFamily.entries) { font ->
                        FilterChip(
                            selected = settings.fontFamily == font,
                            onClick = { onUpdateSettings { it.copy(fontFamily = font) } },
                            label = { Text(font.label) }
                        )
                    }
                }
            }

            item {
                IosSectionHeader("Icon Shape & Geometry")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(IconShapeStyle.entries) { style ->
                        val selected = settings.iconShape == style
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(resolveIconShape(style, settings.iconCornerPercent))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .clickable { onUpdateSettings { it.copy(iconShape = style) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Palette,
                                    contentDescription = style.label,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(style.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                IosGroupCard {
                    IosSliderRow(
                        title = "Icon Size",
                        valueLabel = "${settings.iconSizeDp.toInt()} dp",
                        value = settings.iconSizeDp,
                        range = 44f..72f,
                        onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v) } }
                    )
                    IosSliderRow(
                        title = "Corner Radius",
                        valueLabel = "${settings.iconCornerPercent.toInt()}%",
                        value = settings.iconCornerPercent,
                        range = 8f..50f,
                        onValueChange = { v -> onUpdateSettings { it.copy(iconCornerPercent = v) } }
                    )
                    IosToggleRow(
                        icon = Icons.Rounded.Palette,
                        iconTint = Color(0xFF5E5CE6),
                        title = "Monochrome Icon Tint",
                        subtitle = "Cohesive dark icon backdrops",
                        checked = settings.iconBackgroundTintEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(iconBackgroundTintEnabled = c) } }
                    )
                }
            }

            item {
                IosSectionHeader("Installed Icon Packs (${iconPacks.size})")
                IosGroupCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(activeIconPackPackage = null) } }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Default System Icons", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (settings.activeIconPackPackage == null) {
                            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    iconPacks.forEach { pack ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(activeIconPackPackage = pack.packageName) } }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.label, style = MaterialTheme.typography.bodyLarge)
                                Text(pack.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (settings.activeIconPackPackage == pack.packageName) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (iconPacks.isEmpty()) {
                        Text(
                            text = "No compatible ADW/Nova icon packs installed. Tap the refresh icon after installing one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
