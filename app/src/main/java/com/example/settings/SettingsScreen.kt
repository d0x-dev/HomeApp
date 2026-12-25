package com.example.settings

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.AppSortOrder
import com.example.core.GestureAction
import com.example.core.GestureTrigger
import com.example.core.LauncherOverlay
import com.example.core.LauncherSettings
import com.example.core.PageTransitionStyle
import com.example.core.PerformanceMode
import com.example.core.SettingsSection
import com.example.performance.DeviceResourceProfile
import com.example.systemintegration.DeviceTelemetry
import com.example.systemintegration.SystemActions
import com.example.ui.components.IosDivider
import com.example.ui.components.IosGroupCard
import com.example.ui.components.IosNavigationRow
import com.example.ui.components.IosSectionFooter
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.IosSliderRow
import com.example.ui.components.IosToggleRow
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    section: SettingsSection,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    deviceProfile: DeviceResourceProfile?,
    hasConfiguredPin: Boolean,
    hiddenAppsCount: Int,
    onNavigateSection: (SettingsSection) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onRequestHiddenVault: () -> Unit,
    onResetPin: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreBackupJson: (String) -> Unit,
    onResetAllSettings: () -> Unit,
    onEmitToast: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showResetConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (section == SettingsSection.ROOT) onClose() else onNavigateSection(SettingsSection.ROOT)
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onEmitToast("Backup exported (PIN excluded)")
            }.onFailure {
                onEmitToast("Could not export backup")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Empty file")
                onRestoreBackupJson(json)
            }.onFailure {
                onEmitToast("Could not read backup file")
            }
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdateSettings { it.copy(contactSearchEnabled = granted) }
        onEmitToast(if (granted) "Contact search enabled" else "Contact permission denied")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (section != SettingsSection.ROOT) {
                IconButton(onClick = { onNavigateSection(SettingsSection.ROOT) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Text(
                text = section.label,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (section == SettingsSection.ROOT) 12.dp else 4.dp)
            )
            IconButton(onClick = onClose, modifier = Modifier.testTag("settings_close_btn")) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Settings")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            when (section) {
                SettingsSection.ROOT -> {
                    item {
                        IosSectionHeader("Abrar Launcher")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Settings,
                                iconTint = Color(0xFF8E8E93),
                                title = "General",
                                subtitle = if (telemetry.isDefaultLauncher) "Default launcher active" else "Tap to set as default",
                                onClick = { onNavigateSection(SettingsSection.GENERAL) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Home,
                                iconTint = Color(0xFF0A84FF),
                                title = "Home Screen & Dock",
                                valueText = "${settings.gridColumns}×${settings.gridRows}",
                                onClick = { onNavigateSection(SettingsSection.HOME_SCREEN) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Palette,
                                iconTint = Color(0xFF5E5CE6),
                                title = "Appearance & Theme",
                                valueText = settings.themeMode.label,
                                onClick = { onNavigateSection(SettingsSection.APPEARANCE) }
                            )
                        }
                    }
                    item {
                        IosSectionHeader("Personalization")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Apps,
                                iconTint = Color(0xFFFF9F0A),
                                title = "Applications & Search",
                                valueText = settings.appSortOrder.label,
                                onClick = { onNavigateSection(SettingsSection.APPLICATIONS) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Gesture,
                                iconTint = Color(0xFF32ADE6),
                                title = "Gestures",
                                valueText = "9 actions",
                                onClick = { onNavigateSection(SettingsSection.GESTURES) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Speed,
                                iconTint = Color(0xFF30D158),
                                title = "Animations & Performance",
                                valueText = settings.performanceMode.label,
                                onClick = { onNavigateSection(SettingsSection.ANIMATIONS) }
                            )
                        }
                    }
                    item {
                        IosSectionHeader("Security & Info")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Lock,
                                iconTint = Color(0xFFFF3B30),
                                title = "Privacy & Hidden Apps",
                                valueText = "$hiddenAppsCount hidden",
                                onClick = { onNavigateSection(SettingsSection.PRIVACY) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Info,
                                iconTint = Color(0xFF636366),
                                title = "About Abrar",
                                valueText = "v${BuildConfig.VERSION_NAME}",
                                onClick = { onNavigateSection(SettingsSection.ABOUT) }
                            )
                        }
                    }
                }

                SettingsSection.GENERAL -> {
                    item {
                        IosSectionHeader("Launcher Role")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Home,
                                iconTint = Color(0xFF0A84FF),
                                title = "Set as Default Launcher",
                                valueText = if (telemetry.isDefaultLauncher) "Active" else "Setup",
                                onClick = { SystemActions.openDefaultLauncherPicker(context) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Notifications,
                                iconTint = Color(0xFFFF453A),
                                title = "Notification Access",
                                valueText = if (telemetry.isNotificationAccessGranted) "Granted" else "Enable",
                                onClick = { SystemActions.openNotificationAccessSettings(context) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Widgets,
                                iconTint = Color(0xFF30D158),
                                title = "Add Widgets",
                                onClick = { onOpenOverlay(LauncherOverlay.WIDGET_PICKER) }
                            )
                        }
                    }
                    item {
                        IosSectionHeader("Backup & Restore")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Backup,
                                iconTint = Color(0xFF0A84FF),
                                title = "Export Settings to JSON",
                                subtitle = "Layout, folders, gestures, theme (no PINs)",
                                onClick = { exportLauncher.launch("abrar_launcher_backup.json") }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Restore,
                                iconTint = Color(0xFF5E5CE6),
                                title = "Import Backup JSON",
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.RestartAlt,
                                iconTint = Color(0xFFFF9F0A),
                                title = "Reset All Settings",
                                onClick = { showResetConfirm = true }
                            )
                        }
                        IosSectionFooter("PIN hashes and biometric keys are never exported inside backups for your security.")
                    }
                }

                SettingsSection.HOME_SCREEN -> {
                    item {
                        IosSectionHeader("Grid Layout")
                        IosGroupCard {
                            IosSliderRow(
                                title = "Columns",
                                valueLabel = "${settings.gridColumns}",
                                value = settings.gridColumns.toFloat(),
                                range = 3f..6f,
                                steps = 2,
                                onValueChange = { v -> onUpdateSettings { it.copy(gridColumns = v.toInt()) } }
                            )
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
                            IosSliderRow(
                                title = "Horizontal Spacing",
                                valueLabel = "${settings.horizontalSpacingDp.toInt()} dp",
                                value = settings.horizontalSpacingDp,
                                range = 6f..22f,
                                onValueChange = { v -> onUpdateSettings { it.copy(horizontalSpacingDp = v) } }
                            )
                            IosSliderRow(
                                title = "Vertical Spacing",
                                valueLabel = "${settings.verticalSpacingDp.toInt()} dp",
                                value = settings.verticalSpacingDp,
                                range = 6f..26f,
                                onValueChange = { v -> onUpdateSettings { it.copy(verticalSpacingDp = v) } }
                            )
                            IosToggleRow(
                                icon = Icons.Rounded.GridOn,
                                iconTint = Color(0xFF0A84FF),
                                title = "Show App Labels",
                                checked = settings.showIconLabels,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(showIconLabels = c) } }
                            )
                        }
                    }
                    item {
                        IosSectionHeader("Page Transition")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PageTransitionStyle.entries) { style ->
                                FilterChip(
                                    selected = settings.pageTransition == style,
                                    onClick = { onUpdateSettings { it.copy(pageTransition = style) } },
                                    label = { Text(style.label) }
                                )
                            }
                        }
                    }
                    item {
                        IosSectionHeader("Dock")
                        IosGroupCard {
                            IosSliderRow(
                                title = "Dock Max Icons",
                                valueLabel = "${settings.dockMaxIcons}",
                                value = settings.dockMaxIcons.toFloat(),
                                range = 3f..6f,
                                steps = 2,
                                onValueChange = { v -> onUpdateSettings { it.copy(dockMaxIcons = v.toInt()) } }
                            )
                            IosSliderRow(
                                title = "Dock Height",
                                valueLabel = "${settings.dockHeightDp.toInt()} dp",
                                value = settings.dockHeightDp,
                                range = 68f..104f,
                                onValueChange = { v -> onUpdateSettings { it.copy(dockHeightDp = v) } }
                            )
                            IosSliderRow(
                                title = "Dock Transparency",
                                valueLabel = "${(settings.dockTransparency * 100).toInt()}%",
                                value = settings.dockTransparency,
                                range = 0.05f..0.80f,
                                onValueChange = { v -> onUpdateSettings { it.copy(dockTransparency = v) } }
                            )
                            IosToggleRow(
                                icon = Icons.Rounded.Home,
                                iconTint = Color(0xFF5E5CE6),
                                title = "Show Dock Labels",
                                checked = settings.dockShowLabels,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(dockShowLabels = c) } }
                            )
                        }
                    }
                }

                SettingsSection.APPEARANCE -> {
                    item {
                        IosSectionHeader("Studios")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Wallpaper,
                                iconTint = Color(0xFF32ADE6),
                                title = "Wallpaper Gallery & Import",
                                subtitle = "Bundled art, AMOLED, Photo Picker",
                                onClick = { onOpenOverlay(LauncherOverlay.WALLPAPER_STUDIO) }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Palette,
                                iconTint = Color(0xFF5E5CE6),
                                title = "Icons, Fonts & Theme Studio",
                                valueText = settings.accentPreset.label,
                                onClick = { onOpenOverlay(LauncherOverlay.ICON_THEME_STUDIO) }
                            )
                        }
                    }
                }

                SettingsSection.APPLICATIONS -> {
                    item {
                        IosSectionHeader("App Library Sorting")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(AppSortOrder.entries) { order ->
                                FilterChip(
                                    selected = settings.appSortOrder == order,
                                    onClick = { onUpdateSettings { it.copy(appSortOrder = order) } },
                                    label = { Text(order.label) }
                                )
                            }
                        }
                    }
                    item {
                        IosSectionHeader("Spotlight Search")
                        IosGroupCard {
                            IosToggleRow(
                                icon = Icons.Rounded.Search,
                                iconTint = Color(0xFF0A84FF),
                                title = "Save Search History",
                                checked = settings.searchHistoryEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(searchHistoryEnabled = c) } }
                            )
                            IosDivider()
                            IosToggleRow(
                                icon = Icons.Rounded.Contacts,
                                iconTint = Color(0xFF30D158),
                                title = "Search Contacts",
                                subtitle = "Requires READ_CONTACTS permission",
                                checked = settings.contactSearchEnabled,
                                onCheckedChange = { c ->
                                    if (c) contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    else onUpdateSettings { it.copy(contactSearchEnabled = false) }
                                }
                            )
                            IosDivider()
                            IosNavigationRow(
                                icon = Icons.Rounded.Refresh,
                                iconTint = Color(0xFFFF3B30),
                                title = "Clear Search History",
                                onClick = onClearSearchHistory
                            )
                        }
                    }
                }

                SettingsSection.GESTURES -> {
                    item {
                        IosSectionHeader("Gesture Assignments")
                        IosSectionFooter("Double-tap and two-finger swipe unlock the Hidden Apps Vault by default.")
                    }
                    items(GestureTrigger.entries) { trigger ->
                        var expanded by remember { mutableStateOf(false) }
                        val currentAction = settings.actionFor(trigger)
                        IosGroupCard(modifier = Modifier.padding(vertical = 3.dp)) {
                            IosNavigationRow(
                                icon = Icons.Rounded.TouchApp,
                                iconTint = Color(0xFF32ADE6),
                                title = trigger.label,
                                valueText = currentAction.label,
                                onClick = { expanded = !expanded }
                            )
                            if (expanded) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    GestureAction.entries.filter { it != GestureAction.LAUNCH_APP }.forEach { action ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onUpdateSettings { s ->
                                                        when (trigger) {
                                                            GestureTrigger.SWIPE_UP -> s.copy(gestureSwipeUp = action)
                                                            GestureTrigger.SWIPE_DOWN -> s.copy(gestureSwipeDown = action)
                                                            GestureTrigger.SWIPE_TOP_LEFT -> s.copy(gestureSwipeTopLeft = action)
                                                            GestureTrigger.SWIPE_TOP_RIGHT -> s.copy(gestureSwipeTopRight = action)
                                                            GestureTrigger.DOUBLE_TAP -> s.copy(gestureDoubleTap = action)
                                                            GestureTrigger.TWO_FINGER_SWIPE -> s.copy(gestureTwoFingerSwipe = action)
                                                            GestureTrigger.LONG_PRESS_EMPTY -> s.copy(gestureLongPressEmpty = action)
                                                            GestureTrigger.PINCH_IN -> s.copy(gesturePinchIn = action)
                                                            GestureTrigger.PINCH_OUT -> s.copy(gesturePinchOut = action)
                                                        }
                                                    }
                                                    expanded = false
                                                }
                                                .padding(vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(action.label, style = MaterialTheme.typography.bodyMedium)
                                            if (currentAction == action) {
                                                Text("Selected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.ANIMATIONS -> {
                    item {
                        IosSectionHeader("Performance Mode")
                        deviceProfile?.let { profile ->
                            IosSectionFooter(profile.summary)
                        }
                        IosGroupCard {
                            PerformanceMode.entries.forEachIndexed { idx, mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdateSettings {
                                                it.copy(
                                                    performanceMode = mode,
                                                    enableBlurEffects = mode == PerformanceMode.PREMIUM
                                                )
                                            }
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (settings.performanceMode == mode) {
                                        Text("Active", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                                if (idx < PerformanceMode.entries.lastIndex) IosDivider()
                            }
                        }
                    }
                    item {
                        IosSectionHeader("Motion Tuning")
                        IosGroupCard {
                            IosSliderRow(
                                title = "Animation Speed",
                                valueLabel = "%.1fx".format(settings.animationSpeed),
                                value = settings.animationSpeed,
                                range = 0.5f..1.8f,
                                onValueChange = { v -> onUpdateSettings { it.copy(animationSpeed = v) } }
                            )
                            IosToggleRow(
                                icon = Icons.Rounded.Animation,
                                iconTint = Color(0xFF0A84FF),
                                title = "Icon Press Animation",
                                checked = settings.enableIconPressAnimation,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(enableIconPressAnimation = c) } }
                            )
                            IosDivider()
                            IosToggleRow(
                                icon = Icons.Rounded.Speed,
                                iconTint = Color(0xFF30D158),
                                title = "Reduced Motion",
                                subtitle = "Disable scaling & jiggle animations",
                                checked = settings.reducedMotion,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(reducedMotion = c) } }
                            )
                        }
                    }
                }

                SettingsSection.PRIVACY -> {
                    item {
                        IosSectionHeader("Hidden Apps Vault")
                        IosGroupCard {
                            IosNavigationRow(
                                icon = Icons.Rounded.Lock,
                                iconTint = Color(0xFFFF3B30),
                                title = "Open Hidden Apps Vault",
                                valueText = "$hiddenAppsCount hidden",
                                onClick = onRequestHiddenVault
                            )
                            IosDivider()
                            IosToggleRow(
                                icon = Icons.Rounded.VisibilityOff,
                                iconTint = Color(0xFF5E5CE6),
                                title = "Hide Vault Entry from UI",
                                subtitle = "Access only via gestures or this menu",
                                checked = settings.hideVaultEntryFromUi,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(hideVaultEntryFromUi = c) } }
                            )
                            IosDivider()
                            IosToggleRow(
                                icon = Icons.Rounded.Shield,
                                iconTint = Color(0xFF30D158),
                                title = "Auto-Lock on Exit",
                                checked = settings.autoLockVaultOnExit,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(autoLockVaultOnExit = c) } }
                            )
                            IosDivider()
                            IosToggleRow(
                                icon = Icons.Rounded.Fingerprint,
                                iconTint = Color(0xFF0A84FF),
                                title = "Biometric Unlock",
                                checked = settings.biometricEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(biometricEnabled = c) } }
                            )
                            if (hasConfiguredPin) {
                                IosDivider()
                                IosNavigationRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    iconTint = Color(0xFFFF9F0A),
                                    title = "Reset Vault PIN",
                                    onClick = onResetPin
                                )
                            }
                        }
                        IosSectionFooter("Your PIN is stored strictly as a salted PBKDF2 hash sealed by Android Keystore. Abrar contains zero ads, zero trackers, and zero cloud transmission.")
                    }
                }

                SettingsSection.ABOUT -> {
                    item {
                        IosSectionHeader("Abrar Launcher")
                        IosGroupCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Abrar", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    "Version ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "A lightweight, privacy-first, iOS-inspired Android home launcher built natively with Kotlin, Jetpack Compose, Room, DataStore, and AndroidX Biometric.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Zero ads • Zero analytics • 100% on-device data",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Launcher Settings?") },
            text = { Text("All appearance, grid, gesture, and dock preferences will revert to defaults. Your apps and hidden vault PIN remain untouched.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetAllSettings()
                    showResetConfirm = false
                }) { Text("Reset", color = Color(0xFFFF3B30)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
