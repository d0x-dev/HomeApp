package com.example.settings

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AccentPreset
import com.example.core.AppFontFamily
import com.example.core.DownloadedIconPackInfo
import com.example.core.IconPackDownloadState
import com.example.core.IconPackInfo
import com.example.core.IconShapeStyle
import com.example.core.LauncherSettings
import com.example.core.ThemeMode
import com.example.icons.IosIconCompositor
import com.example.icons.resolveIconShape
import com.example.systemintegration.SystemActions
import com.example.ui.components.IosGroupCard
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.IosSliderRow
import com.example.ui.components.IosToggleRow
import java.util.Locale

private data class CommunityPackLink(
    val title: String,
    val subtitle: String,
    val url: String
)

private val communityPackLinks = listOf(
    CommunityPackLink(
        title = "SysAdminDoc / iOSIconPack",
        subtitle = "Open-source iOS-styled Android icon pack repository",
        url = "https://github.com/SysAdminDoc/iOSIconPack"
    ),
    CommunityPackLink(
        title = "Delta Icons",
        subtitle = "Community-maintained clean rounded icon library",
        url = "https://github.com/Delta-Icons/android"
    ),
    CommunityPackLink(
        title = "Lawnicons",
        subtitle = "Large open-source Android launcher icon collection",
        url = "https://github.com/LawnchairLauncher/lawnicons"
    )
)

@Composable
fun IconThemeStudioScreen(
    settings: LauncherSettings,
    iconPacks: List<IconPackInfo>,
    downloadedPacks: List<DownloadedIconPackInfo>,
    downloadState: IconPackDownloadState,
    onRefreshIconPacks: () -> Unit,
    onDownloadPackFromUrl: (String) -> Unit,
    onImportPackZip: (Uri, String) -> Unit,
    onSelectDownloadedPack: (String?) -> Unit,
    onDeleteDownloadedPack: (String) -> Unit,
    onClearDownloadStatus: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var urlInput by rememberSaveable { mutableStateOf("") }

    val zipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri)
                ?.removeSuffix(".zip")
                ?.replace('-', ' ')
                ?.replace('_', ' ')
                ?.ifBlank { "Imported Icon Pack" }
                ?: "Imported Icon Pack"
            onImportPackZip(uri, fileName)
        }
    }

    val previewBitmaps = remember(settings.iosGlossOverlay) {
        IosIconCompositor.renderPreviewTiles(sizePx = 128, withGloss = settings.iosGlossOverlay)
    }
    val previewShape = remember(settings.iconShape, settings.iconCornerPercent) {
        resolveIconShape(settings.iconShape, settings.iconCornerPercent)
    }

    val activeSourceLabel = when {
        settings.activeDownloadedPackId != null -> {
            downloadedPacks.firstOrNull { it.id == settings.activeDownloadedPackId }?.name
                ?: "Downloaded Pack"
        }
        settings.activeIconPackPackage != null -> {
            iconPacks.firstOrNull { it.packageName == settings.activeIconPackPackage }?.label
                ?: "Installed Pack"
        }
        settings.useBuiltInIosCoreIcons -> "Classic Colorful iOS 18"
        else -> "Default System Icons"
    }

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
            IconButton(
                onClick = onRefreshIconPacks,
                modifier = Modifier.testTag("refresh_icon_packs_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Scan icon packs")
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_icon_theme_studio_button")
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Live Classic iOS 18 Rounded-Square Preview Strip
            item {
                IosSectionHeader("Live Rounded-Square Preview")
                IosGroupCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            previewBitmaps.forEachIndexed { idx, bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Preview icon ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(previewShape)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Active style: $activeSourceLabel · Corner ${settings.iconCornerPercent.toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Classic iOS 18 Framing Controls
            item {
                IosSectionHeader("Classic iOS 18 Styling")
                IosGroupCard {
                    IosToggleRow(
                        icon = Icons.Rounded.CropSquare,
                        iconTint = Color(0xFF0A84FF),
                        title = "Auto-Frame Rounded-Square",
                        subtitle = "Frame every unmatched app into full rounded-square",
                        checked = settings.autoFrameRoundedSquare,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(autoFrameRoundedSquare = c) } }
                    )
                    IosToggleRow(
                        icon = Icons.Rounded.Style,
                        iconTint = Color(0xFF34C759),
                        title = "Classic iOS 18 Core Icons",
                        subtitle = "Colorful built-in Phone, Messages, Camera, Music & more",
                        checked = settings.useBuiltInIosCoreIcons,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(useBuiltInIosCoreIcons = c) } }
                    )
                    IosToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = Color(0xFFFF9F0A),
                        title = "Subtle Gloss Highlight",
                        subtitle = "Soft top sheen across rounded-square icons",
                        checked = settings.iosGlossOverlay,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(iosGlossOverlay = c) } }
                    )
                }
            }

            // Online Icon Pack URL Downloader & Local ZIP Import
            item {
                IosSectionHeader("Download Online Icon Pack")
                IosGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Enter an https:// link to a static JSON icon manifest or a PNG/WebP icon pack ZIP. Images are validated and cached offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("Icon Pack HTTPS URL") },
                            placeholder = { Text("https://example.com/ios-icons.zip") },
                            singleLine = true,
                            enabled = !downloadState.isDownloading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("icon_pack_url_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onDownloadPackFromUrl(urlInput) },
                                enabled = !downloadState.isDownloading && urlInput.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_icon_pack_button")
                            ) {
                                Icon(
                                    Icons.Rounded.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download")
                            }
                            OutlinedButton(
                                onClick = {
                                    zipPicker.launch(
                                        arrayOf(
                                            "application/zip",
                                            "application/x-zip-compressed",
                                            "application/octet-stream"
                                        )
                                    )
                                },
                                enabled = !downloadState.isDownloading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_icon_pack_zip_button")
                            ) {
                                Icon(
                                    Icons.Rounded.FolderZip,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import ZIP")
                            }
                        }

                        if (downloadState.isDownloading) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            downloadState.statusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else if (downloadState.errorMessage != null || downloadState.statusMessage != null) {
                            val isError = downloadState.errorMessage != null
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    )
                                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = downloadState.errorMessage ?: downloadState.statusMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onClearDownloadStatus) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Dismiss status",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Downloaded Offline Packs
            if (downloadedPacks.isNotEmpty()) {
                item {
                    IosSectionHeader("Downloaded Packs (${downloadedPacks.size})")
                    IosGroupCard {
                        downloadedPacks.forEach { pack ->
                            val isSelected = settings.activeDownloadedPackId == pack.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectDownloadedPack(if (isSelected) null else pack.id)
                                    }
                                    .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pack.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${pack.iconCount} icons · ${formatPackSize(pack.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Active pack",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(end = 6.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteDownloadedPack(pack.id) },
                                    modifier = Modifier.testTag("delete_downloaded_pack_${pack.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${pack.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Open-Source Community Icon Pack Sources
            item {
                IosSectionHeader("Open-Source Pack Sources")
                IosGroupCard {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            text = "JSON manifests use \"name\" and \"icons\": { \"com.pkg\": \"https://.../icon.png\" }. ZIP packs support appfilter.xml or package-named PNG/WebP icons.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    communityPackLinks.forEach { link ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    SystemActions.startSafely(
                                        context,
                                        Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.title, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    link.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open ${link.title}",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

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
                                    .size(48.dp)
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
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = preset.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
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
                    val isDefaultSelected = settings.activeIconPackPackage == null &&
                        settings.activeDownloadedPackId == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSettings {
                                    it.copy(
                                        activeIconPackPackage = null,
                                        activeDownloadedPackId = null
                                    )
                                }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Built-In Classic iOS 18 / System", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Uses built-in rounded-square glyphs and auto-framing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isDefaultSelected) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    iconPacks.forEach { pack ->
                        val isPackSelected = settings.activeIconPackPackage == pack.packageName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings {
                                        it.copy(
                                            activeIconPackPackage = pack.packageName,
                                            activeDownloadedPackId = null
                                        )
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    pack.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isPackSelected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    if (iconPacks.isEmpty()) {
                        Text(
                            text = "No compatible ADW/Nova icon packs installed. Use the online downloader above or tap refresh after installing one.",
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

private fun formatPackSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()
