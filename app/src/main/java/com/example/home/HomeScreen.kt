package com.example.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.core.FolderModel
import com.example.core.GestureTrigger
import com.example.core.HomeItem
import com.example.core.HomeSlotType
import com.example.core.InstalledApp
import com.example.core.LauncherOverlay
import com.example.core.LauncherSettings
import com.example.core.PageTransitionStyle
import com.example.dock.DockBar
import com.example.folders.FolderIconTile
import com.example.icons.AppIconTile
import com.example.systemintegration.AbrarAppWidgetHost
import com.example.systemintegration.AppCatalogManager
import com.example.systemintegration.DeviceTelemetry
import com.example.ui.components.GlassSurface
import com.example.widgets.AndroidWidgetHostCard
import com.example.widgets.BuiltInWidgetCard
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeItems: List<HomeItem>,
    appsByKey: Map<String, InstalledApp>,
    folders: List<FolderModel>,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    appCatalog: AppCatalogManager,
    widgetHost: AbrarAppWidgetHost,
    isEditMode: Boolean,
    onSetEditMode: (Boolean) -> Unit,
    onPageChanged: (Int) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (HomeItem?, InstalledApp) -> Unit,
    onFolderClick: (FolderModel) -> Unit,
    onRemoveHomeItem: (HomeItem) -> Unit,
    onSwapItems: (HomeItem, HomeItem) -> Unit,
    onMoveItemToPage: (HomeItem, Int) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onGesture: (GestureTrigger) -> Unit,
    modifier: Modifier = Modifier
) {
    val nonDockItems by remember(homeItems) {
        derivedStateOf { homeItems.filter { !it.isDock } }
    }
    val dockItems by remember(homeItems) {
        derivedStateOf { homeItems.filter { it.isDock } }
    }
    val pageCount by remember(nonDockItems) {
        derivedStateOf {
            val maxIdx = nonDockItems.maxOfOrNull { it.pageIndex } ?: 0
            (maxIdx + 1).coerceAtLeast(1)
        }
    }

    val pagerState = rememberPagerState(pageCount = { pageCount })
    var selectedForMove by remember { mutableStateOf<HomeItem?>(null) }

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }

    LaunchedEffect(isEditMode) {
        if (!isEditMode) selectedForMove = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onGesture(GestureTrigger.DOUBLE_TAP) },
                    onLongPress = { onGesture(GestureTrigger.LONG_PRESS_EMPTY) }
                )
            }
    ) {
        // Edit-mode or ultra-clean top action bar
        AnimatedVisibility(visible = isEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassSurface(
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable { onOpenOverlay(LauncherOverlay.WIDGET_PICKER) }
                        .testTag("home_add_widget_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Widget", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
                GlassSurface(
                    shape = CircleShape,
                    modifier = Modifier
                        .clickable { onSetEditMode(false) }
                        .testTag("home_done_edit_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Done", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

        // Subtle quick corner pills (non-intrusive, respects hidden vault entry toggle)
        AnimatedVisibility(visible = !isEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuickCornerChip(Icons.Rounded.Tune, "Control Center", "quick_control_center_btn") {
                        onOpenOverlay(LauncherOverlay.CONTROL_CENTER)
                    }
                    QuickCornerChip(Icons.Rounded.Settings, "Settings", "quick_settings_btn") {
                        onOpenOverlay(LauncherOverlay.SETTINGS)
                    }
                }
            }
        }

        if (isEditMode && selectedForMove != null) {
            Text(
                text = "Tap another icon to swap, or switch page & tap Move Here",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
            TextButton(
                onClick = {
                    selectedForMove?.let { onMoveItemToPage(it, pagerState.currentPage) }
                    selectedForMove = null
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Move to Page ${pagerState.currentPage + 1}", color = Color(0xFF0A84FF))
            }
        }

        // Main paged workspace
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            val pageItems = nonDockItems.filter { it.pageIndex == page }.sortedBy { it.position }
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)

            val pageTransform = Modifier.graphicsLayer {
                when (settings.pageTransition) {
                    PageTransitionStyle.SLIDE -> Unit
                    PageTransitionStyle.DEPTH -> {
                        val scale = lerp(0.88f, 1f, 1f - pageOffset.absoluteValue.coerceIn(0f, 1f))
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(0.55f, 1f, 1f - pageOffset.absoluteValue.coerceIn(0f, 1f))
                    }
                    PageTransitionStyle.FADE -> {
                        alpha = lerp(0.25f, 1f, 1f - pageOffset.absoluteValue.coerceIn(0f, 1f))
                    }
                    PageTransitionStyle.CUBE -> {
                        rotationY = pageOffset * -18f
                        cameraDistance = 14f * density
                    }
                }
            }

            HomePageContent(
                items = pageItems,
                appsByKey = appsByKey,
                folders = folders,
                settings = settings,
                telemetry = telemetry,
                appCatalog = appCatalog,
                widgetHost = widgetHost,
                isEditMode = isEditMode,
                selectedMoveId = selectedForMove?.id,
                onItemTap = { item ->
                    if (isEditMode) {
                        val currentSel = selectedForMove
                        if (currentSel == null) {
                            selectedForMove = item
                        } else if (currentSel.id == item.id) {
                            selectedForMove = null
                        } else {
                            onSwapItems(currentSel, item)
                            selectedForMove = null
                        }
                    } else {
                        when (item.type) {
                            HomeSlotType.APP -> item.componentKey?.let { appsByKey[it] }?.let(onAppClick)
                            HomeSlotType.FOLDER -> folders.firstOrNull { it.id == item.folderId }?.let(onFolderClick)
                            else -> Unit
                        }
                    }
                },
                onItemLongClick = { item ->
                    when (item.type) {
                        HomeSlotType.APP -> {
                            val app = item.componentKey?.let { appsByKey[it] }
                            if (app != null) onAppLongClick(item, app)
                        }
                        HomeSlotType.FOLDER -> {
                            onSetEditMode(true)
                        }
                        else -> onSetEditMode(true)
                    }
                },
                onRemoveItem = onRemoveHomeItem,
                modifier = pageTransform
            )
        }

        // iOS-style Spotlight Search pill & Page Indicator dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassSurface(
                shape = CircleShape,
                alphaOverride = 0.34f,
                modifier = Modifier
                    .clickable { onOpenOverlay(LauncherOverlay.SEARCH) }
                    .testTag("home_search_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.animateContentSize()
            ) {
                repeat(pageCount) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(if (active) 7.dp else 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (active) 0.96f else 0.42f))
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            GlassSurface(
                shape = CircleShape,
                alphaOverride = 0.34f,
                modifier = Modifier
                    .clickable { onOpenOverlay(LauncherOverlay.APP_LIBRARY) }
                    .testTag("home_library_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GridView,
                        contentDescription = "App Library",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Library",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Translucent iOS Dock
        DockBar(
            dockItems = dockItems,
            appsByKey = appsByKey,
            settings = settings,
            appCatalog = appCatalog,
            isEditMode = isEditMode,
            onAppClick = onAppClick,
            onAppLongClick = { item, app -> onAppLongClick(item, app) },
            onRemoveClick = onRemoveHomeItem
        )
    }
}

@Composable
private fun QuickCornerChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    GlassSurface(
        shape = CircleShape,
        alphaOverride = 0.30f,
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HomePageContent(
    items: List<HomeItem>,
    appsByKey: Map<String, InstalledApp>,
    folders: List<FolderModel>,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    appCatalog: AppCatalogManager,
    widgetHost: AbrarAppWidgetHost,
    isEditMode: Boolean,
    selectedMoveId: String?,
    onItemTap: (HomeItem) -> Unit,
    onItemLongClick: (HomeItem) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val widgetItems = items.filter { it.type == HomeSlotType.BUILTIN_WIDGET || it.type == HomeSlotType.ANDROID_WIDGET }
    val gridItems = items.filter { it.type == HomeSlotType.APP || it.type == HomeSlotType.FOLDER }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(settings.verticalSpacingDp.dp)
    ) {
        // Render paired 2-column widgets neatly at top just like iOS
        if (widgetItems.isNotEmpty()) {
            val paired = widgetItems.chunked(2)
            paired.forEach { rowWidgets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowWidgets.forEach { wItem ->
                        val weight = if (wItem.spanX >= 3 && rowWidgets.size == 1) 1f else 1f
                        Box(modifier = Modifier.weight(weight)) {
                            if (wItem.type == HomeSlotType.BUILTIN_WIDGET && wItem.widgetType != null) {
                                BuiltInWidgetCard(
                                    type = wItem.widgetType,
                                    telemetry = telemetry,
                                    isEditMode = isEditMode,
                                    onRemove = { onRemoveItem(wItem) }
                                )
                            } else if (wItem.type == HomeSlotType.ANDROID_WIDGET && wItem.appWidgetId != null) {
                                AndroidWidgetHostCard(
                                    appWidgetId = wItem.appWidgetId,
                                    widgetHost = widgetHost,
                                    spanY = wItem.spanY,
                                    isEditMode = isEditMode,
                                    onRemove = { onRemoveItem(wItem) }
                                )
                            }
                        }
                    }
                    if (rowWidgets.size == 1 && rowWidgets.first().spanX <= 2) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // App & Folder grid honoring user's column count & spacing
        val cols = settings.gridColumns.coerceIn(3, 6)
        gridItems.chunked(cols).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(settings.horizontalSpacingDp.dp)
            ) {
                rowItems.forEach { item ->
                    val isSelected = selectedMoveId == item.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isSelected) Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (item.type) {
                            HomeSlotType.APP -> {
                                val app = item.componentKey?.let { appsByKey[it] }
                                if (app != null) {
                                    AppIconTile(
                                        app = app,
                                        appCatalog = appCatalog,
                                        activeIconPack = settings.activeIconPackPackage,
                                        iconSize = settings.iconSizeDp.dp,
                                        iconShapeStyle = settings.iconShape,
                                        cornerPercent = settings.iconCornerPercent,
                                        showLabel = settings.showIconLabels,
                                        labelSizeSp = settings.iconLabelSizeSp,
                                        enablePressAnimation = settings.enableIconPressAnimation,
                                        isEditMode = isEditMode,
                                        iconTintBgEnabled = settings.iconBackgroundTintEnabled,
                                        iconTintBgHex = settings.iconBackgroundTintHex,
                                        onClick = { onItemTap(item) },
                                        onLongClick = { onItemLongClick(item) },
                                        onRemoveClick = { onRemoveItem(item) }
                                    )
                                }
                            }
                            HomeSlotType.FOLDER -> {
                                val folder = folders.firstOrNull { it.id == item.folderId }
                                if (folder != null) {
                                    FolderIconTile(
                                        folder = folder,
                                        appsByKey = appsByKey,
                                        appCatalog = appCatalog,
                                        settings = settings,
                                        iconSize = settings.iconSizeDp.dp,
                                        onClick = { onItemTap(item) },
                                        onLongClick = { onItemLongClick(item) }
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }
                repeat((cols - rowItems.size).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
