package com.example.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.core.ContactResult
import com.example.core.InstalledApp
import com.example.core.LauncherOverlay
import com.example.core.LauncherSettings
import com.example.icons.AppIconTile
import com.example.systemintegration.AppCatalogManager
import com.example.systemintegration.SystemActions
import com.example.ui.components.GlassSurface

@Composable
fun SpotlightSearchScreen(
    visibleApps: List<InstalledApp>,
    searchHistory: List<String>,
    contactResults: List<ContactResult>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    onQueryChange: (String) -> Unit,
    onCommitQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onOpenOverlay: (LauncherOverlay) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val matchingApps by remember(visibleApps, query) {
        derivedStateOf {
            if (query.isBlank()) emptyList()
            else visibleApps.filter {
                it.displayLabel.contains(query, ignoreCase = true) ||
                    it.category.contains(query, ignoreCase = true)
            }.take(12)
        }
    }

    val recentApps by remember(visibleApps) {
        derivedStateOf {
            visibleApps.sortedByDescending { maxOf(it.lastLaunchedAt, it.launchCount.toLong()) }.take(8)
        }
    }

    val quickActions = remember {
        listOf(
            Triple("Launcher Settings", Icons.Rounded.Settings, LauncherOverlay.SETTINGS),
            Triple("Wallpapers", Icons.Rounded.Wallpaper, LauncherOverlay.WALLPAPER_STUDIO),
            Triple("Widgets", Icons.Rounded.Widgets, LauncherOverlay.WIDGET_PICKER)
        )
    }

    val matchingActions = remember(query) {
        if (query.isBlank()) quickActions
        else quickActions.filter { it.first.contains(query, ignoreCase = true) }
    }

    val searchScrim = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
        Color(0x6E0C0E15)
    } else Color(0xE00C0E15)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(searchScrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChange(it)
                },
                placeholder = { Text("Search apps, settings, contacts", color = Color.White.copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = ""; onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onCommitQuery(query)
                    matchingApps.firstOrNull()?.let { onAppClick(it); onClose() }
                }),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.45f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                    focusedContainerColor = Color.White.copy(alpha = 0.14f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.10f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .testTag("spotlight_search_input")
            )
            TextButton(onClick = onClose, modifier = Modifier.testTag("spotlight_cancel_button")) {
                Text("Cancel", color = Color(0xFF0A84FF))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (query.isBlank()) {
                item {
                    Text(
                        text = "Siri-Style Suggestions",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyRow(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recentApps, key = { it.componentKey }) { app ->
                                AppIconTile(
                                    app = app,
                                    appCatalog = appCatalog,
                                    activeIconPack = settings.activeIconPackPackage,
                                    iconSize = 52.dp,
                                    iconShapeStyle = settings.iconShape,
                                    cornerPercent = settings.iconCornerPercent,
                                    showLabel = true,
                                    labelSizeSp = 11f,
                                    enablePressAnimation = true,
                                    isEditMode = false,
                                    onClick = { onAppClick(app); onClose() },
                                    onLongClick = {}
                                )
                            }
                        }
                    }
                }

                if (searchHistory.isNotEmpty() && settings.searchHistoryEnabled) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Recent Searches",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.7f)
                            )
                            TextButton(onClick = onClearHistory) {
                                Text("Clear", color = Color(0xFF0A84FF))
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(searchHistory) { item ->
                                AssistChip(
                                    onClick = { query = item; onQueryChange(item) },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text(item) }
                                )
                            }
                        }
                    }
                }
            }

            if (matchingApps.isNotEmpty()) {
                item {
                    Text(
                        "Applications",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                items(matchingApps, key = { it.componentKey }) { app ->
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        alphaOverride = 0.45f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onCommitQuery(query)
                                onAppClick(app)
                                onClose()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                onClick = {
                                    onCommitQuery(query)
                                    onAppClick(app)
                                    onClose()
                                },
                                onLongClick = {}
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(app.displayLabel, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                Text(app.category, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            if (contactResults.isNotEmpty() && settings.contactSearchEnabled) {
                item {
                    Text(
                        "Contacts",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                items(contactResults, key = { it.id }) { contact ->
                    GlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        alphaOverride = 0.42f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                contact.phoneNumber?.let { SystemActions.dialContact(context, it) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, tint = Color(0xFF30D158))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(contact.displayName, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                                contact.phoneNumber?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            if (matchingActions.isNotEmpty()) {
                item {
                    Text(
                        "Quick Actions",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                items(matchingActions) { (label, icon, overlay) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable { onOpenOverlay(overlay) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icon, contentDescription = null, tint = Color(0xFF0A84FF))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                    }
                }
            }

            if (query.isNotBlank() && matchingApps.isEmpty() && contactResults.isEmpty() && matchingActions.isEmpty()) {
                item {
                    Text(
                        text = "No results found for \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
