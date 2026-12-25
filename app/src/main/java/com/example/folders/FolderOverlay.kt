package com.example.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.FolderModel
import com.example.core.InstalledApp
import com.example.core.LauncherSettings
import com.example.icons.AppIconTile
import com.example.icons.resolveIconShape
import com.example.systemintegration.AppCatalogManager
import com.example.ui.components.GlassSurface

private val FolderTintOptions = listOf(
    0x33FFFFFFL,
    0x551C1C1EL,
    0x440A84FFL,
    0x4430D158L,
    0x44FF9F0AL,
    0x445E5CE6L
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconTile(
    folder: FolderModel,
    appsByKey: Map<String, InstalledApp>,
    appCatalog: AppCatalogManager,
    settings: LauncherSettings,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = resolveIconShape(settings.iconShape, settings.iconCornerPercent)
    val members = folder.memberKeys.mapNotNull { appsByKey[it] }.take(4)

    Column(
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .background(Color(folder.colorHex))
                .border(0.8.dp, Color.White.copy(alpha = 0.22f), shape)
                .padding(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                for (row in 0..1) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (col in 0..1) {
                            val app = members.getOrNull(row * 2 + col)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (app != null) Color.White.copy(alpha = 0.2f) else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                if (app != null) {
                                    AppIconTile(
                                        app = app,
                                        appCatalog = appCatalog,
                                        activeIconPack = settings.activeIconPackPackage,
                                        iconSize = (iconSize.value * 0.34f).dp,
                                        iconShapeStyle = settings.iconShape,
                                        cornerPercent = 22f,
                                        showLabel = false,
                                        labelSizeSp = 9f,
                                        enablePressAnimation = false,
                                        isEditMode = false,
                                        onClick = onClick,
                                        onLongClick = onLongClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (settings.showIconLabels) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = settings.iconLabelSizeSp.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = iconSize + 18.dp)
            )
        }
    }
}

@Composable
fun FolderOverlayDialog(
    folder: FolderModel,
    appsByKey: Map<String, InstalledApp>,
    candidateApps: List<InstalledApp>,
    appCatalog: AppCatalogManager,
    settings: LauncherSettings,
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onRename: (String) -> Unit,
    onColorChange: (Long) -> Unit,
    onAddApp: (InstalledApp) -> Unit,
    onRemoveApp: (String) -> Unit,
    onDeleteFolder: () -> Unit
) {
    var editingName by remember { mutableStateOf(false) }
    var nameInput by remember(folder.id) { mutableStateOf(folder.name) }
    var showAddPicker by remember { mutableStateOf(false) }
    val memberApps = folder.memberKeys.mapNotNull { appsByKey[it] }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 380.dp)
                    .padding(horizontal = 24.dp)
                    .clickable(enabled = false) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        modifier = Modifier.clickable { editingName = true }
                    )
                    IconButton(onClick = { editingName = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename folder",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                GlassSurface(
                    shape = RoundedCornerShape(30.dp),
                    darkTint = true,
                    alphaOverride = 0.78f,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                        ) {
                            items(memberApps, key = { it.componentKey }) { app ->
                                AppIconTile(
                                    app = app,
                                    appCatalog = appCatalog,
                                    activeIconPack = settings.activeIconPackPackage,
                                    iconSize = 56.dp,
                                    iconShapeStyle = settings.iconShape,
                                    cornerPercent = settings.iconCornerPercent,
                                    showLabel = true,
                                    labelSizeSp = 11.5f,
                                    enablePressAnimation = settings.enableIconPressAnimation,
                                    isEditMode = true,
                                    onClick = {
                                        onLaunchApp(app)
                                        onDismiss()
                                    },
                                    onLongClick = { onRemoveApp(app.componentKey) },
                                    onRemoveClick = { onRemoveApp(app.componentKey) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Folder color customization
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FolderTintOptions.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (folder.colorHex == hex) 2.dp else 1.dp,
                                            color = if (folder.colorHex == hex) Color.White else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable { onColorChange(hex) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(
                                onClick = { showAddPicker = true },
                                modifier = Modifier.testTag("folder_add_app_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("Add Apps", modifier = Modifier.padding(start = 4.dp))
                            }
                            TextButton(
                                onClick = onDeleteFolder,
                                modifier = Modifier.testTag("folder_delete_button")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color(0xFFFF453A), modifier = Modifier.size(18.dp))
                                Text("Ungroup", color = Color(0xFFFF453A), modifier = Modifier.padding(start = 4.dp))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close folder", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingName) {
        AlertDialog(
            onDismissRequest = { editingName = false },
            title = { Text("Rename Folder") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    label = { Text("Folder name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(nameInput)
                    editingName = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddPicker) {
        val available = candidateApps.filter { it.componentKey !in folder.memberKeys }
        AlertDialog(
            onDismissRequest = { showAddPicker = false },
            title = { Text("Add to ${folder.name}") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(available, key = { it.componentKey }) { app ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAddApp(app)
                                    showAddPicker = false
                                }
                                .padding(6.dp)
                        ) {
                            AppIconTile(
                                app = app,
                                appCatalog = appCatalog,
                                activeIconPack = settings.activeIconPackPackage,
                                iconSize = 44.dp,
                                iconShapeStyle = settings.iconShape,
                                cornerPercent = settings.iconCornerPercent,
                                showLabel = true,
                                labelSizeSp = 10.5f,
                                enablePressAnimation = false,
                                isEditMode = false,
                                onClick = {
                                    onAddApp(app)
                                    showAddPicker = false
                                },
                                onLongClick = {}
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPicker = false }) { Text("Done") }
            }
        )
    }
}
