package com.example.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.LauncherSettings
import com.example.core.WallpaperCategory
import com.example.core.WallpaperItem
import com.example.core.WallpaperSourceType
import com.example.ui.components.IosSliderRow
import com.example.wallpapers.WallpaperCatalog
import com.example.wallpapers.WallpaperTarget

@Composable
fun WallpaperStudioScreen(
    wallpapers: List<WallpaperItem>,
    settings: LauncherSettings,
    onSelectLauncherWallpaper: (WallpaperItem) -> Unit,
    onApplySystemWallpaper: (WallpaperItem, WallpaperTarget) -> Unit,
    onImportCustomUri: (String) -> Unit,
    onToggleFavorite: (WallpaperItem) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(WallpaperCategory.ALL) }
    var previewItem by remember { mutableStateOf<WallpaperItem?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onImportCustomUri(it.toString())
        }
    }

    val filtered by remember(wallpapers, selectedCategory) {
        derivedStateOf {
            when (selectedCategory) {
                WallpaperCategory.ALL -> wallpapers
                WallpaperCategory.FAVORITES -> wallpapers.filter { it.isFavorite }
                else -> wallpapers.filter { it.category == selectedCategory }
            }
        }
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
                text = "Wallpapers",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Import wallpaper from gallery")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close Wallpapers")
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WallpaperCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat.label) }
                )
            }
        }

        // Adjustments
        IosSliderRow(
            title = "Dim Overlay",
            valueLabel = "${(settings.wallpaperDim * 100).toInt()}%",
            value = settings.wallpaperDim,
            range = 0f..0.65f,
            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDim = v) } }
        )
        IosSliderRow(
            title = "Scale / Crop Zoom",
            valueLabel = "%.2fx".format(settings.wallpaperScale),
            value = settings.wallpaperScale,
            range = 1f..1.3f,
            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperScale = v) } }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.id }) { wp ->
                val isActive = settings.activeWallpaperId == wp.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(9f / 15f)
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = if (isActive) 3.dp else 1.dp,
                            color = if (isActive) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable { previewItem = wp }
                ) {
                    WallpaperThumb(wp)

                    if (isActive) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Active wallpaper",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = { onToggleFavorite(wp) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = if (wp.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (wp.isFavorite) Color(0xFFFF3B30) else Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = wp.title,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    val preview = previewItem
    if (preview != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            WallpaperThumb(preview, modifier = Modifier.fillMaxSize())
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .navigationBarsPadding()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        preview.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    if (preview.sourceType == WallpaperSourceType.CUSTOM_URI) {
                        IconButton(onClick = {
                            onDeleteCustom(preview.id)
                            previewItem = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete custom wallpaper", tint = Color(0xFFFF453A))
                        }
                    }
                    IconButton(onClick = { previewItem = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
                Button(
                    onClick = {
                        onSelectLauncherWallpaper(preview)
                        previewItem = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Use in Abrar Launcher")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onApplySystemWallpaper(preview, WallpaperTarget.HOME)
                            previewItem = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("System Home", color = Color.White) }
                    OutlinedButton(
                        onClick = {
                            onApplySystemWallpaper(preview, WallpaperTarget.LOCK)
                            previewItem = null
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Lock Screen", color = Color.White) }
                }
            }
        }
    }
}

@Composable
private fun WallpaperThumb(wp: WallpaperItem, modifier: Modifier = Modifier.fillMaxSize()) {
    when (wp.sourceType) {
        WallpaperSourceType.DRAWABLE -> {
            val resId = WallpaperCatalog.drawableResFor(wp.drawableResName)
            if (resId != null) {
                AsyncImage(
                    model = resId,
                    contentDescription = wp.title,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            }
        }
        WallpaperSourceType.CUSTOM_URI -> {
            val uri = wp.customUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            if (uri != null) {
                AsyncImage(
                    model = uri,
                    contentDescription = wp.title,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            }
        }
        WallpaperSourceType.GRADIENT -> {
            Box(
                modifier = modifier.background(
                    Brush.verticalGradient(wp.gradientColors.map { Color(it) })
                )
            )
        }
    }
}
