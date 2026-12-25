package com.example.hiddenapps

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FolderModel
import com.example.core.InstalledApp
import com.example.core.LauncherSettings
import com.example.folders.FolderIconTile
import com.example.icons.AppIconTile
import com.example.systemintegration.AppCatalogManager
import com.example.ui.components.GlassSurface

@Composable
fun HiddenAppsScreen(
    hiddenApps: List<InstalledApp>,
    allVisibleApps: List<InstalledApp>,
    privateFolders: List<FolderModel>,
    appsByKey: Map<String, InstalledApp>,
    settings: LauncherSettings,
    appCatalog: AppCatalogManager,
    onLaunchApp: (InstalledApp) -> Unit,
    onHideMultiple: (List<InstalledApp>) -> Unit,
    onRestoreApp: (InstalledApp) -> Unit,
    onCreatePrivateFolder: (String, List<String>) -> Unit,
    onOpenFolder: (FolderModel) -> Unit,
    onLockAndClose: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showHidePicker by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }

    val filteredHidden = remember(hiddenApps, query) {
        if (query.isBlank()) hiddenApps
        else hiddenApps.filter { it.displayLabel.contains(query, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF50A0C12))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF0A84FF))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Hidden Vault",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { showFolderDialog = true }) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New private folder", tint = Color.White)
            }
            IconButton(onClick = { showHidePicker = true }, modifier = Modifier.testTag("vault_add_hidden_apps_btn")) {
                Icon(Icons.Rounded.Add, contentDescription = "Hide apps", tint = Color.White)
            }
            IconButton(onClick = onLockAndClose, modifier = Modifier.testTag("vault_lock_button")) {
                Icon(Icons.Rounded.Close, contentDescription = "Lock and close vault", tint = Color.White)
            }
        }

        // Honest Android privacy notice
        GlassSurface(
            shape = RoundedCornerShape(16.dp),
            alphaOverride = 0.42f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Hidden apps are removed from Abrar's Home Screen, folders, App Library, and Spotlight search. Android still lists installed apps inside System Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search hidden apps", color = Color.White.copy(alpha = 0.55f)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White.copy(alpha = 0.4f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                focusedContainerColor = Color.White.copy(alpha = 0.1f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (filteredHidden.isEmpty() && privateFolders.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No hidden apps yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap + to select multiple apps to hide privately.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(privateFolders, key = { it.id }) { folder ->
                    FolderIconTile(
                        folder = folder,
                        appsByKey = appsByKey,
                        appCatalog = appCatalog,
                        settings = settings,
                        iconSize = 56.dp,
                        onClick = { onOpenFolder(folder) },
                        onLongClick = { onOpenFolder(folder) }
                    )
                }
                items(filteredHidden, key = { it.componentKey }) { app ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AppIconTile(
                            app = app,
                            appCatalog = appCatalog,
                            activeIconPack = settings.activeIconPackPackage,
                            iconSize = 56.dp,
                            iconShapeStyle = settings.iconShape,
                            cornerPercent = settings.iconCornerPercent,
                            showLabel = true,
                            labelSizeSp = 11.5f,
                            enablePressAnimation = true,
                            isEditMode = false,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onRestoreApp(app) }
                        )
                        TextButton(onClick = { onRestoreApp(app) }) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Restore", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = { onLockAndClose() }) {
                Text("Lock Vault", color = Color(0xFFFF453A), fontWeight = FontWeight.SemiBold)
            }
            TextButton(onClick = onClose) {
                Text("Back to Home", color = Color.White)
            }
        }
    }

    if (showHidePicker) {
        var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
        var pickerQuery by remember { mutableStateOf("") }
        val candidates = remember(allVisibleApps, pickerQuery) {
            if (pickerQuery.isBlank()) allVisibleApps
            else allVisibleApps.filter { it.displayLabel.contains(pickerQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showHidePicker = false },
            title = { Text("Hide Applications") },
            text = {
                Column(modifier = Modifier.height(340.dp)) {
                    OutlinedTextField(
                        value = pickerQuery,
                        onValueChange = { pickerQuery = it },
                        placeholder = { Text("Filter apps") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(candidates, key = { it.componentKey }) { app ->
                            val checked = app.componentKey in selectedKeys
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedKeys = if (checked) selectedKeys - app.componentKey
                                        else selectedKeys + app.componentKey
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedKeys = if (it) selectedKeys + app.componentKey
                                        else selectedKeys - app.componentKey
                                    }
                                )
                                Text(app.displayLabel, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val toHide = allVisibleApps.filter { it.componentKey in selectedKeys }
                        if (toHide.isNotEmpty()) onHideMultiple(toHide)
                        showHidePicker = false
                    }
                ) { Text("Hide (${selectedKeys.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showHidePicker = false }) { Text("Cancel") }
            }
        )
    }

    if (showFolderDialog) {
        var folderName by remember { mutableStateOf("Private") }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("New Private Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreatePrivateFolder(folderName.ifBlank { "Private" }, hiddenApps.take(4).map { it.componentKey })
                    showFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}
