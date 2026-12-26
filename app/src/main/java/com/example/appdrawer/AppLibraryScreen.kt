package com.example.appdrawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppSortOrder
import com.example.core.InstalledApp
import com.example.core.LauncherSettings
import com.example.icons.AppIconTile
import com.example.systemintegration.AppCatalogManager
import com.example.ui.components.GlassSurface
import kotlinx.coroutines.launch

@Composable
fun AppLibraryScreen(
    visibleApps: List<InstalledApp>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onOpenVault: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var listMode by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showCreateCategory by remember { mutableStateOf(false) }

    val sortedApps by remember(visibleApps, query, settings.appSortOrder) {
        derivedStateOf {
            val filtered = if (query.isBlank()) visibleApps else visibleApps.filter {
                it.displayLabel.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true)
            }
            when (settings.appSortOrder) {
                AppSortOrder.ALPHABETICAL -> filtered.sortedBy { it.displayLabel.lowercase() }
                AppSortOrder.RECENTLY_INSTALLED -> filtered.sortedByDescending { it.firstInstallTime }
                AppSortOrder.MOST_USED -> filtered.sortedByDescending { it.launchCount }
            }
        }
    }

    val categoryGroups by remember(visibleApps, settings.customCategories) {
        derivedStateOf {
            val map = linkedMapOf<String, List<InstalledApp>>()
            val recent = visibleApps.sortedByDescending { it.firstInstallTime }.take(8)
            val frequent = visibleApps.filter { it.launchCount > 0 }.sortedByDescending { it.launchCount }.take(8)
            if (frequent.isNotEmpty()) map["Suggestions"] = frequent
            if (recent.isNotEmpty()) map["Recently Added"] = recent
            settings.customCategories.forEach { custom ->
                map[custom] = visibleApps.filter { it.category.equals(custom, ignoreCase = true) }
            }
            visibleApps.groupBy { it.category }.toSortedMap().forEach { (cat, list) ->
                if (!map.containsKey(cat)) map[cat] = list
            }
            map
        }
    }

    val appLibScrim = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Color(0x660B0D14)
    } else Color(0xD90B0D14)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appLibScrim)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedCategory ?: "App Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                if (!settings.hideVaultEntryFromUi) {
                    IconButton(onClick = onOpenVault) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Hidden Apps Vault", tint = Color.White)
                    }
                }
                IconButton(onClick = { showCreateCategory = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New category", tint = Color.White)
                }
                IconButton(onClick = { listMode = !listMode }) {
                    Icon(
                        imageVector = if (listMode) Icons.Rounded.GridView else Icons.Rounded.FormatListBulleted,
                        contentDescription = "Toggle list or category view",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = {
                        if (selectedCategory != null) selectedCategory = null else onClose()
                    },
                    modifier = Modifier.testTag("app_library_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close App Library", tint = Color.White)
                }
            }

            // Search bar
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search App Library", color = Color.White.copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.White)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedContainerColor = Color.White.copy(alpha = 0.12f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.10f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("app_library_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            when {
                selectedCategory != null -> {
                    val catApps = categoryGroups[selectedCategory].orEmpty()
                        .filter { query.isBlank() || it.displayLabel.contains(query, ignoreCase = true) }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(catApps, key = { it.componentKey }) { app ->
                            AppIconTile(
                                app = app,
                                appCatalog = appCatalog,
                                activeIconPack = settings.activeIconPackPackage,
                                iconSize = settings.drawerIconSizeDp.dp,
                                iconShapeStyle = settings.iconShape,
                                cornerPercent = settings.iconCornerPercent,
                                showLabel = true,
                                labelSizeSp = 11.5f,
                                enablePressAnimation = settings.enableIconPressAnimation,
                                isEditMode = false,
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }

                listMode || query.isNotBlank() -> {
                    AlphabeticalAppList(
                        apps = sortedApps,
                        settings = settings,
                        appCatalog = appCatalog,
                        onAppClick = onAppClick,
                        onAppLongClick = onAppLongClick
                    )
                }

                else -> {
                    val entries = categoryGroups.entries.toList()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(entries, key = { it.key }) { (category, apps) ->
                            CategoryPodCard(
                                title = category,
                                apps = apps,
                                settings = settings,
                                appCatalog = appCatalog,
                                onOpenCategory = { selectedCategory = category },
                                onAppClick = onAppClick,
                                onAppLongClick = onAppLongClick
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateCategory) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCategory = false },
            title = { Text("New Category") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddCustomCategory(name)
                    showCreateCategory = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCategory = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CategoryPodCard(
    title: String,
    apps: List<InstalledApp>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    onOpenCategory: () -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            shape = RoundedCornerShape(28.dp),
            darkTint = true,
            alphaOverride = 0.50f,
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
                .clickable(onClick = onOpenCategory)
        ) {
            if (apps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Empty",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    val top3 = apps.take(3)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (i in 0..1) {
                            val app = top3.getOrNull(i)
                            if (app != null) {
                                AppIconTile(
                                    app = app,
                                    appCatalog = appCatalog,
                                    activeIconPack = settings.activeIconPackPackage,
                                    iconSize = 54.dp,
                                    iconShapeStyle = settings.iconShape,
                                    cornerPercent = settings.iconCornerPercent,
                                    showLabel = false,
                                    labelSizeSp = 10f,
                                    enablePressAnimation = settings.enableIconPressAnimation,
                                    isEditMode = false,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { onAppLongClick(app) }
                                )
                            } else {
                                Spacer(modifier = Modifier.size(54.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val third = top3.getOrNull(2)
                        if (third != null) {
                            AppIconTile(
                                app = third,
                                appCatalog = appCatalog,
                                activeIconPack = settings.activeIconPackPackage,
                                iconSize = 54.dp,
                                iconShapeStyle = settings.iconShape,
                                cornerPercent = settings.iconCornerPercent,
                                showLabel = false,
                                labelSizeSp = 10f,
                                enablePressAnimation = settings.enableIconPressAnimation,
                                isEditMode = false,
                                onClick = { onAppClick(third) },
                                onLongClick = { onAppLongClick(third) }
                            )
                        } else {
                            Spacer(modifier = Modifier.size(54.dp))
                        }

                        // Mini 2x2 overflow pod just like iOS App Library
                        if (apps.size > 3) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable(onClick = onOpenCategory),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${apps.size - 3}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(54.dp))
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AlphabeticalAppList(
    apps: List<InstalledApp>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit
) {
    val grouped = remember(apps) {
        apps.groupBy {
            val ch = it.displayLabel.firstOrNull()?.uppercaseChar() ?: '#'
            if (ch in 'A'..'Z') ch.toString() else "#"
        }.toSortedMap()
    }
    val letters = remember(grouped) { grouped.keys.toList() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val letterIndexMap = remember(grouped) {
        var idx = 0
        buildMap {
            grouped.forEach { (letter, list) ->
                put(letter, idx)
                idx += 1 + list.size
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 8.dp, bottom = 24.dp),
            modifier = Modifier.weight(1f)
        ) {
            grouped.forEach { (letter, list) ->
                item(key = "hdr_$letter") {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(list, key = { it.componentKey }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onAppClick(app) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconTile(
                            app = app,
                            appCatalog = appCatalog,
                            activeIconPack = settings.activeIconPackPackage,
                            iconSize = 44.dp,
                            iconShapeStyle = settings.iconShape,
                            cornerPercent = settings.iconCornerPercent,
                            showLabel = false,
                            labelSizeSp = 10f,
                            enablePressAnimation = false,
                            isEditMode = false,
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.displayLabel, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                            Text(app.category, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }

        // Fast A-Z scrubber
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(26.dp)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            letters.forEach { letter ->
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            letterIndexMap[letter]?.let { pos ->
                                scope.launch { listState.animateScrollToItem(pos) }
                            }
                        }
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                )
            }
        }
    }
}
