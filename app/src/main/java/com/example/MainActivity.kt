package com.example

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.appdrawer.AppLibraryScreen
import com.example.controlcenter.ControlCenterOverlay
import com.example.core.HomeItem
import com.example.core.InstalledApp
import com.example.core.LauncherOverlay
import com.example.core.ThemeMode
import com.example.folders.FolderOverlayDialog
import com.example.gestures.launcherGestureRouter
import com.example.hiddenapps.HiddenAppsScreen
import com.example.hiddenapps.PinGateOverlay
import com.example.home.AppContextMenuDialog
import com.example.home.HomeScreen
import com.example.notifications.NotificationCenterOverlay
import com.example.search.SpotlightSearchScreen
import com.example.settings.IconThemeStudioScreen
import com.example.settings.SettingsScreen
import com.example.settings.WallpaperStudioScreen
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.state.LauncherViewModel
import com.example.ui.theme.AbrarTheme
import com.example.widgets.WidgetPickerScreen

class MainActivity : FragmentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AbrarLauncherRoot(viewModel = viewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.container.widgetHost.startListening()
        viewModel.refreshTelemetry()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTelemetry()
    }

    override fun onStop() {
        super.onStop()
        viewModel.container.widgetHost.stopListening()
        viewModel.onAppBackgrounded()
    }
}

@Composable
private fun AbrarLauncherRoot(viewModel: LauncherViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var contextMenuTarget by remember { mutableStateOf<Pair<HomeItem?, InstalledApp>?>(null) }
    var pendingWidgetId by remember { mutableIntStateOf(-1) }
    var pendingWidgetInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        pendingWidgetId = -1
        pendingWidgetInfo = null
        if (result.resultCode == FragmentActivity.RESULT_OK && id >= 0) {
            val spanX = if (info != null && info.minWidth > 220) 4 else 2
            val spanY = if (info != null && info.minHeight > 130) 2 else 1
            viewModel.addAndroidWidget(id, spanX, spanY)
        } else if (id >= 0) {
            viewModel.container.widgetHost.deleteId(id)
        }
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == FragmentActivity.RESULT_OK && id >= 0 && info != null) {
            if (info.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                runCatching { widgetConfigureLauncher.launch(cfgIntent) }.onFailure {
                    viewModel.addAndroidWidget(id, 4, 2)
                }
            } else {
                pendingWidgetId = -1
                pendingWidgetInfo = null
                val spanX = if (info.minWidth > 220) 4 else 2
                val spanY = if (info.minHeight > 130) 2 else 1
                viewModel.addAndroidWidget(id, spanX, spanY)
            }
        } else {
            if (id >= 0) viewModel.container.widgetHost.deleteId(id)
            pendingWidgetId = -1
            pendingWidgetInfo = null
        }
    }

    fun startBindAndroidWidget(info: AppWidgetProviderInfo) {
        val host = viewModel.container.widgetHost
        val id = host.allocateId()
        pendingWidgetId = id
        pendingWidgetInfo = info
        val bound = runCatching { host.widgetManager.bindAppWidgetIdIfAllowed(id, info.provider) }.getOrDefault(false)
        if (bound) {
            if (info.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                }
                runCatching { widgetConfigureLauncher.launch(cfgIntent) }.onFailure {
                    viewModel.addAndroidWidget(id, 4, 2)
                }
            } else {
                pendingWidgetId = -1
                pendingWidgetInfo = null
                val spanX = if (info.minWidth > 220) 4 else 2
                val spanY = if (info.minHeight > 130) 2 else 1
                viewModel.addAndroidWidget(id, spanX, spanY)
            }
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
            runCatching { widgetBindLauncher.launch(bindIntent) }.onFailure {
                host.deleteId(id)
                viewModel.emitToast("Could not bind widget on this device")
            }
        }
    }

    // Intercept Back press on overlays/folders/edit mode so launcher stays on Home
    BackHandler(
        enabled = state.showPinGate ||
            state.openFolderId != null ||
            state.currentOverlay != LauncherOverlay.NONE ||
            state.isEditMode
    ) {
        when {
            state.showPinGate -> viewModel.dismissPinGate()
            state.openFolderId != null -> viewModel.openFolder(null)
            state.currentOverlay != LauncherOverlay.NONE -> viewModel.closeOverlay()
            state.isEditMode -> viewModel.setEditMode(false)
        }
    }

    AbrarTheme(
        themeMode = state.settings.themeMode,
        accentPreset = state.settings.accentPreset,
        fontFamily = state.settings.fontFamily,
        performanceMode = state.settings.performanceMode,
        blurEnabled = state.settings.effectiveBlurEnabled,
        reducedMotion = state.settings.reducedMotion,
        animationSpeed = state.settings.animationSpeed,
        activeDownloadedPackId = state.settings.activeDownloadedPackId,
        autoFrameRoundedSquare = state.settings.autoFrameRoundedSquare,
        useBuiltInIosCoreIcons = state.settings.useBuiltInIosCoreIcons,
        iosGlossOverlay = state.settings.iosGlossOverlay
    ) {
        val animDurationMs = if (state.settings.reducedMotion) 80
        else (220f / state.settings.animationSpeed.coerceIn(0.5f, 1.8f)).toInt().coerceIn(90, 360)

        val shouldBlurBackdrop = state.currentOverlay in setOf(
            LauncherOverlay.CONTROL_CENTER,
            LauncherOverlay.NOTIFICATIONS,
            LauncherOverlay.APP_LIBRARY,
            LauncherOverlay.SEARCH,
            LauncherOverlay.HIDDEN_APPS
        ) || state.openFolderId != null || state.showPinGate

        val overlayBlurDp by animateDpAsState(
            targetValue = if (shouldBlurBackdrop && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 28.dp else 0.dp,
            animationSpec = tween(durationMillis = animDurationMs),
            label = "overlay_backdrop_blur"
        )
        val backdropBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && overlayBlurDp > 0.dp) {
            Modifier.blur(radius = overlayBlurDp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
        } else Modifier

        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Live Wallpaper Backdrop + Home Screen (blurred smoothly behind overlays)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(backdropBlurModifier)
            ) {
                WallpaperBackdrop(
                    wallpaper = state.activeWallpaper,
                    dimAmount = state.settings.wallpaperDim,
                    blurDp = state.settings.wallpaperBlurDp,
                    scale = state.settings.wallpaperScale
                )

                // 2. Home Screen + Conflict-Safe Gesture Router
                HomeScreen(
                    homeItems = state.homeItems,
                    appsByKey = state.appsByKey,
                    folders = state.folders,
                    settings = state.settings,
                    telemetry = state.telemetry,
                    appCatalog = viewModel.container.appCatalog,
                    widgetHost = viewModel.container.widgetHost,
                    isEditMode = state.isEditMode,
                    onSetEditMode = viewModel::setEditMode,
                    onPageChanged = viewModel::setCurrentHomePage,
                    onAppClick = viewModel::launchApp,
                    onAppLongClick = { item, app -> contextMenuTarget = item to app },
                    onFolderClick = { viewModel.openFolder(it.id) },
                    onRemoveHomeItem = viewModel::removeHomeItem,
                    onSwapItems = viewModel::swapHomeItems,
                    onMoveItemToPage = { item, page ->
                        viewModel.moveHomeItem(item, page, item.position, false)
                    },
                    onOpenOverlay = viewModel::openOverlay,
                    onGesture = viewModel::handleGesture,
                    modifier = Modifier.launcherGestureRouter(
                        enabled = state.currentOverlay == LauncherOverlay.NONE &&
                            state.openFolderId == null &&
                            !state.showPinGate &&
                            !state.isEditMode,
                        onGesture = viewModel::handleGesture
                    )
                )
            }

            // 3. Fullscreen Overlays with Performance-Aware Transitions
            AnimatedContent(
                targetState = state.currentOverlay,
                transitionSpec = {
                    if (targetState == LauncherOverlay.NONE) {
                        fadeIn(tween(animDurationMs / 2)) togetherWith
                            (fadeOut(tween(animDurationMs)) + slideOutVertically(tween(animDurationMs)) { it / 12 })
                    } else {
                        (fadeIn(tween(animDurationMs)) + slideInVertically(tween(animDurationMs)) { it / 12 }) togetherWith
                            fadeOut(tween(animDurationMs / 2))
                    }
                },
                label = "overlay_transition"
            ) { overlay ->
                when (overlay) {
                    LauncherOverlay.NONE -> Unit

                    LauncherOverlay.APP_LIBRARY -> AppLibraryScreen(
                        visibleApps = state.visibleApps,
                        settings = state.settings,
                        appCatalog = viewModel.container.appCatalog,
                        onAppClick = viewModel::launchApp,
                        onAppLongClick = { app -> contextMenuTarget = null to app },
                        onAddCustomCategory = viewModel::addCustomCategory,
                        onOpenVault = viewModel::requestOpenHiddenApps,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.SEARCH -> SpotlightSearchScreen(
                        visibleApps = state.visibleApps,
                        searchHistory = state.searchHistory,
                        contactResults = state.contactResults,
                        settings = state.settings,
                        appCatalog = viewModel.container.appCatalog,
                        onQueryChange = viewModel::searchContactsIfEnabled,
                        onCommitQuery = viewModel::recordSearch,
                        onClearHistory = viewModel::clearSearchHistory,
                        onAppClick = viewModel::launchApp,
                        onOpenOverlay = viewModel::openOverlay,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.CONTROL_CENTER -> ControlCenterOverlay(
                        telemetry = state.telemetry,
                        themeMode = state.settings.themeMode,
                        brightnessFraction = state.brightnessFraction,
                        onToggleTorch = viewModel::toggleTorch,
                        onBrightnessChange = viewModel::setBrightness,
                        onVolumeChange = viewModel::setMediaVolume,
                        onToggleAutoRotate = viewModel::toggleAutoRotate,
                        onToggleTheme = {
                            val next = when (state.settings.themeMode) {
                                ThemeMode.DARK -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.AUTO -> ThemeMode.DARK
                            }
                            viewModel.updateSettings { it.copy(themeMode = next) }
                        },
                        onOpenOverlay = viewModel::openOverlay,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.NOTIFICATIONS -> NotificationCenterOverlay(
                        isAccessGranted = state.telemetry.isNotificationAccessGranted,
                        activeNotifications = state.activeNotifications,
                        historyNotifications = state.notificationHistory,
                        onClearHistory = viewModel::clearNotificationHistory,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.HIDDEN_APPS -> HiddenAppsScreen(
                        hiddenApps = state.hiddenApps,
                        allVisibleApps = state.visibleApps,
                        privateFolders = state.folders.filter { it.isPrivate },
                        appsByKey = state.appsByKey,
                        settings = state.settings,
                        appCatalog = viewModel.container.appCatalog,
                        onLaunchApp = viewModel::launchApp,
                        onHideMultiple = viewModel::hideApps,
                        onRestoreApp = { viewModel.restoreApps(listOf(it)) },
                        onCreatePrivateFolder = { name, keys ->
                            viewModel.createFolder(name, keys, state.currentHomePage, isPrivate = true)
                        },
                        onOpenFolder = { viewModel.openFolder(it.id) },
                        onLockAndClose = viewModel::lockVaultNow,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.SETTINGS -> SettingsScreen(
                        section = state.settingsSection,
                        settings = state.settings,
                        telemetry = state.telemetry,
                        deviceProfile = state.deviceProfile,
                        hasConfiguredPin = state.hasConfiguredPin,
                        hiddenAppsCount = state.hiddenApps.size,
                        onNavigateSection = viewModel::navigateSettings,
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenOverlay = viewModel::openOverlay,
                        onRequestHiddenVault = viewModel::requestOpenHiddenApps,
                        onResetPin = viewModel::resetPin,
                        onClearSearchHistory = viewModel::clearSearchHistory,
                        onBuildBackupJson = viewModel::buildBackupJson,
                        onRestoreBackupJson = viewModel::restoreBackupJson,
                        onResetAllSettings = viewModel::resetSettings,
                        onEmitToast = viewModel::emitToast,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.WALLPAPER_STUDIO -> WallpaperStudioScreen(
                        wallpapers = state.wallpapers,
                        settings = state.settings,
                        onSelectLauncherWallpaper = viewModel::selectWallpaper,
                        onApplySystemWallpaper = viewModel::applySystemWallpaper,
                        onImportCustomUri = viewModel::importCustomWallpaper,
                        onToggleFavorite = viewModel::toggleWallpaperFavorite,
                        onDeleteCustom = viewModel::deleteCustomWallpaper,
                        onUpdateSettings = viewModel::updateSettings,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.ICON_THEME_STUDIO -> IconThemeStudioScreen(
                        settings = state.settings,
                        iconPacks = state.iconPacks,
                        downloadedPacks = state.downloadedIconPacks,
                        downloadState = state.iconPackDownloadState,
                        onRefreshIconPacks = viewModel::refreshIconPacks,
                        onDownloadPackFromUrl = viewModel::downloadIconPackFromUrl,
                        onImportPackZip = viewModel::importIconPackZip,
                        onSelectDownloadedPack = viewModel::selectDownloadedIconPack,
                        onDeleteDownloadedPack = viewModel::deleteDownloadedIconPack,
                        onClearDownloadStatus = viewModel::clearIconPackDownloadStatus,
                        onUpdateSettings = viewModel::updateSettings,
                        onClose = viewModel::closeOverlay
                    )

                    LauncherOverlay.WIDGET_PICKER -> WidgetPickerScreen(
                        widgetHost = viewModel.container.widgetHost,
                        onAddBuiltIn = viewModel::addBuiltInWidget,
                        onPickAndroidWidget = ::startBindAndroidWidget,
                        onClose = viewModel::closeOverlay
                    )
                }
            }

            // 4. Folder Zoom Dialog
            state.openFolder?.let { folder ->
                FolderOverlayDialog(
                    folder = folder,
                    appsByKey = state.appsByKey,
                    candidateApps = if (folder.isPrivate) state.hiddenApps else state.visibleApps,
                    appCatalog = viewModel.container.appCatalog,
                    settings = state.settings,
                    onDismiss = { viewModel.openFolder(null) },
                    onLaunchApp = viewModel::launchApp,
                    onRename = { viewModel.renameFolder(folder, it) },
                    onColorChange = { viewModel.updateFolderColor(folder, it) },
                    onAddApp = { viewModel.addAppToFolder(folder, it.componentKey, !folder.isPrivate) },
                    onRemoveApp = { viewModel.removeAppFromFolder(folder, it, !folder.isPrivate) },
                    onDeleteFolder = { viewModel.deleteFolder(folder) }
                )
            }

            // 5. Long-Press App Context Menu
            contextMenuTarget?.let { (homeItem, app) ->
                AppContextMenuDialog(
                    app = app,
                    homeItem = homeItem,
                    folders = state.folders,
                    appCatalog = viewModel.container.appCatalog,
                    onDismiss = { contextMenuTarget = null },
                    onOpen = { viewModel.launchApp(app) },
                    onEditMode = { viewModel.setEditMode(true) },
                    onHide = { viewModel.hideApps(listOf(app)) },
                    onRemoveFromHome = { homeItem?.let(viewModel::removeHomeItem) },
                    onAddToHome = { viewModel.addAppToHome(app, state.currentHomePage, false) },
                    onAddToDock = { viewModel.addAppToHome(app, 0, true) },
                    onCreateFolder = { name -> viewModel.createFolder(name, listOf(app.componentKey)) },
                    onMoveToFolder = { folder -> viewModel.addAppToFolder(folder, app.componentKey, true) },
                    onCustomize = { label, iconUri, cat -> viewModel.customizeApp(app, label, iconUri, cat) }
                )
            }

            // 6. PIN / Biometric Gate for Hidden Apps Vault
            AnimatedVisibility(
                visible = state.showPinGate,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150))
            ) {
                PinGateOverlay(
                    hasConfiguredPin = state.hasConfiguredPin,
                    biometricEnabled = state.settings.biometricEnabled,
                    onVerifyPin = viewModel::verifyPin,
                    onSetupPin = viewModel::setupPin,
                    onBiometricSuccess = viewModel::onBiometricSuccess,
                    onDismiss = viewModel::dismissPinGate
                )
            }

            // 7. Toast / Feedback Snackbar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp)
            )
        }
    }
}
