package com.example.dock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.HomeItem
import com.example.core.InstalledApp
import com.example.core.LauncherSettings
import com.example.icons.AppIconTile
import com.example.systemintegration.AppCatalogManager
import com.example.ui.components.GlassSurface

@Composable
fun DockBar(
    dockItems: List<HomeItem>,
    appsByKey: Map<String, InstalledApp>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    isEditMode: Boolean,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (HomeItem, InstalledApp) -> Unit,
    onRemoveClick: (HomeItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleDock = dockItems.sortedBy { it.position }.take(settings.dockMaxIcons)
    if (visibleDock.isEmpty()) return

    GlassSurface(
        shape = RoundedCornerShape(30.dp),
        darkTint = true,
        alphaOverride = (1f - settings.dockTransparency).coerceIn(0.18f, 0.85f),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(settings.dockHeightDp.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            visibleDock.forEach { item ->
                val app = item.componentKey?.let { appsByKey[it] } ?: return@forEach
                AppIconTile(
                    app = app,
                    appCatalog = appCatalog,
                    activeIconPack = settings.activeIconPackPackage,
                    iconSize = (settings.iconSizeDp - if (settings.dockShowLabels) 6f else 2f).coerceAtLeast(42f).dp,
                    iconShapeStyle = settings.iconShape,
                    cornerPercent = settings.iconCornerPercent,
                    showLabel = settings.dockShowLabels,
                    labelSizeSp = (settings.iconLabelSizeSp - 0.5f).coerceAtLeast(9.5f),
                    enablePressAnimation = settings.enableIconPressAnimation,
                    isEditMode = isEditMode,
                    iconTintBgEnabled = settings.iconBackgroundTintEnabled,
                    iconTintBgHex = settings.iconBackgroundTintHex,
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(item, app) },
                    onRemoveClick = { onRemoveClick(item) }
                )
            }
        }
    }
}
