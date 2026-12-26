package com.example.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.AbrarBuiltIns
import com.example.core.FolderModel
import com.example.core.HomeItem
import com.example.core.InstalledApp
import com.example.systemintegration.AppCatalogManager
import com.example.systemintegration.SystemActions

@Composable
fun AppContextMenuDialog(
    app: InstalledApp,
    homeItem: HomeItem?,
    folders: List<FolderModel>,
    appCatalog: AppCatalogManager,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEditMode: () -> Unit,
    onHide: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onAddToHome: () -> Unit,
    onAddToDock: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onMoveToFolder: (FolderModel) -> Unit,
    onCustomize: (label: String?, iconUri: String?, category: String?) -> Unit
) {
    val context = LocalContext.current
    val shortcuts = remember(app.packageName) { appCatalog.getAppShortcuts(app.packageName) }
    var showCustomize by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = app.displayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
                HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                ContextRow(Icons.AutoMirrored.Rounded.OpenInNew, "Open App") {
                    onOpen(); onDismiss()
                }
                if (shortcuts.isNotEmpty()) {
                    shortcuts.forEach { sc ->
                        val title = sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: return@forEach
                        ContextRow(Icons.Rounded.Shortcut, title) {
                            appCatalog.launchShortcut(sc)
                            onDismiss()
                        }
                    }
                }
                if (app.packageName != AbrarBuiltIns.PACKAGE) {
                    ContextRow(Icons.Rounded.Info, "App Info") {
                        SystemActions.openAppInfo(context, app.packageName); onDismiss()
                    }
                }
                ContextRow(Icons.Rounded.Edit, "Edit Name, Icon & Category") {
                    showCustomize = true
                }
                ContextRow(Icons.Rounded.CreateNewFolder, "Move / Create Folder") {
                    showFolderDialog = true
                }
                if (homeItem != null) {
                    ContextRow(Icons.Rounded.RemoveCircleOutline, "Remove from Home Screen") {
                        onRemoveFromHome(); onDismiss()
                    }
                    ContextRow(Icons.Rounded.Edit, "Rearrange Home Screen") {
                        onEditMode(); onDismiss()
                    }
                } else {
                    ContextRow(Icons.Rounded.AddToHomeScreen, "Add to Home Screen") {
                        onAddToHome(); onDismiss()
                    }
                    ContextRow(Icons.Rounded.AddToHomeScreen, "Pin to Dock") {
                        onAddToDock(); onDismiss()
                    }
                }
                ContextRow(Icons.Rounded.VisibilityOff, "Hide App (Vault)") {
                    onHide(); onDismiss()
                }
                if (!app.isSystemApp) {
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    ContextRow(Icons.Rounded.DeleteOutline, "Uninstall", tint = Color(0xFFFF3B30)) {
                        SystemActions.uninstallApp(context, app.packageName); onDismiss()
                    }
                }
            }
        }
    }

    if (showCustomize) {
        var labelText by remember { mutableStateOf(app.displayLabel) }
        var categoryText by remember { mutableStateOf(app.category) }
        var pickedIconUri by remember { mutableStateOf(app.customIconUri) }
        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            uri?.let {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        it,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                pickedIconUri = it.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showCustomize = false },
            title = { Text("Customize App") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = categoryText,
                        onValueChange = { categoryText = it },
                        label = { Text("Category") },
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pickedIconUri != null) "Custom Icon Selected" else "Pick Custom Icon")
                    }
                    if (pickedIconUri != null) {
                        TextButton(onClick = { pickedIconUri = null }) {
                            Text("Reset to Default Icon")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCustomize(
                        if (labelText == app.originalLabel) null else labelText,
                        pickedIconUri,
                        categoryText
                    )
                    showCustomize = false
                    onDismiss()
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomize = false }) { Text("Cancel") }
            }
        )
    }

    if (showFolderDialog) {
        var newName by remember { mutableStateOf("New Folder") }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Create new folder") },
                        singleLine = true
                    )
                    val publicFolders = folders.filter { !it.isPrivate }
                    if (publicFolders.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Existing folders", style = MaterialTheme.typography.labelMedium)
                        publicFolders.forEach { f ->
                            TextButton(
                                onClick = {
                                    onMoveToFolder(f)
                                    showFolderDialog = false
                                    onDismiss()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(f.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateFolder(newName.ifBlank { "Folder" })
                    showFolderDialog = false
                    onDismiss()
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ContextRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}
