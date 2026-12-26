package com.example.systemintegration

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import com.example.core.AbrarBuiltIns
import com.example.core.InstalledApp
import com.example.icons.IosIconCompositor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Discovers real installed launchable applications using LauncherApps/PackageManager,
 * renders crisp icons into our bounded LruCache, and retrieves pinned/dynamic shortcuts.
 */
class AppCatalogManager(
    private val context: Context,
    private val iconCache: IconCache,
    private val iconPackLoader: IconPackLoader,
    private val onlineIconPackManager: OnlineIconPackManager
) {
    private val pm: PackageManager = context.packageManager
    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)

    suspend fun loadInstalledApps(): List<RawAppInfo> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        resolveInfos.mapNotNull { ri ->
            val ai = ri.activityInfo ?: return@mapNotNull null
            val pkg = ai.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val act = ai.name ?: return@mapNotNull null
            val componentKey = "$pkg/$act"
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val pkgInfo = runCatching { pm.getPackageInfo(pkg, 0) }.getOrNull()
            val category = resolveCategory(appInfo, pkg, label)
            val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            RawAppInfo(
                packageName = pkg,
                activityName = act,
                componentKey = componentKey,
                label = label,
                category = category,
                firstInstallTime = pkgInfo?.firstInstallTime ?: 0L,
                lastUpdateTime = pkgInfo?.lastUpdateTime ?: 0L,
                isSystemApp = isSystem
            )
        }.distinctBy { it.componentKey }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun getOrLoadIcon(
        app: InstalledApp,
        activeIconPack: String?,
        sizePx: Int = 168,
        activeDownloadedPackId: String? = null,
        autoFrameRoundedSquare: Boolean = true,
        useBuiltInIosCoreIcons: Boolean = true,
        iosGlossOverlay: Boolean = true
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = buildString {
            append(app.componentKey).append('|')
            append(activeIconPack.orEmpty()).append('|')
            append(activeDownloadedPackId.orEmpty()).append('|')
            append(app.customIconUri.orEmpty()).append('|')
            append(if (autoFrameRoundedSquare) '1' else '0')
            append(if (useBuiltInIosCoreIcons) '1' else '0')
            append(if (iosGlossOverlay) '1' else '0')
        }
        iconCache.get(cacheKey)?.let { return@withContext it }

        val customBmp = loadCustomIconBitmap(app.customIconUri, sizePx)
            ?.let { IosIconCompositor.applyGlossIfNeeded(it, sizePx, iosGlossOverlay) }

        val builtInBmp = if (customBmp == null && app.componentKey == AbrarBuiltIns.COMPONENT_CONTROL_SETTINGS) {
            IosIconCompositor.renderControlSettingsIcon(sizePx, iosGlossOverlay)
        } else null

        val downloadedBmp = if (customBmp == null && builtInBmp == null && !activeDownloadedPackId.isNullOrBlank()) {
            onlineIconPackManager.loadIconBitmap(app.componentKey, app.packageName)
                ?.let { IosIconCompositor.applyGlossIfNeeded(it, sizePx, iosGlossOverlay) }
        } else null

        val installedPackBmp = if (customBmp == null && builtInBmp == null && downloadedBmp == null && !activeIconPack.isNullOrBlank()) {
            loadDrawableAsBitmap(iconPackLoader.loadIconFor(app.componentKey), sizePx)
                ?.let { IosIconCompositor.applyGlossIfNeeded(it, sizePx, iosGlossOverlay) }
        } else null

        val coreIosBmp = if (customBmp == null && builtInBmp == null && downloadedBmp == null && installedPackBmp == null && useBuiltInIosCoreIcons) {
            IosIconCompositor.matchCoreIcon(app.packageName, app.originalLabel, sizePx, iosGlossOverlay)
        } else null

        val fallbackBmp = if (customBmp == null && builtInBmp == null && downloadedBmp == null && installedPackBmp == null && coreIosBmp == null) {
            loadAppActivityIconBitmap(app.packageName, app.activityName, sizePx, autoFrameRoundedSquare, iosGlossOverlay)
        } else null

        val bitmap = customBmp ?: builtInBmp ?: downloadedBmp ?: installedPackBmp ?: coreIosBmp ?: fallbackBmp
        bitmap?.also { iconCache.put(cacheKey, it) }
    }

    fun getAppShortcuts(packageName: String): List<ShortcutInfo> {
        if (packageName == AbrarBuiltIns.PACKAGE) return emptyList()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        val la = launcherApps ?: return emptyList()
        if (!la.hasShortcutHostPermission()) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            la.getShortcuts(query, Process.myUserHandle()).orEmpty().take(5)
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: ShortcutInfo): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return runCatching {
            launcherApps?.startShortcut(shortcut, null, null)
            true
        }.getOrDefault(false)
    }

    private fun loadCustomIconBitmap(uriString: String?, targetSize: Int): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        return runCatching {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > targetSize * 2 && bounds.outHeight / sample > targetSize * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            Bitmap.createScaledBitmap(decoded, targetSize, targetSize, true)
        }.getOrNull()
    }

    private fun loadAppActivityIconBitmap(
        pkg: String,
        activity: String,
        sizePx: Int,
        autoFrameRoundedSquare: Boolean,
        iosGlossOverlay: Boolean
    ): Bitmap? {
        val drawable = runCatching {
            pm.getActivityIcon(ComponentName(pkg, activity))
        }.getOrNull() ?: runCatching {
            pm.getApplicationIcon(pkg)
        }.getOrNull() ?: return null
        return if (autoFrameRoundedSquare) {
            runCatching { IosIconCompositor.autoFrameDrawable(drawable, sizePx, iosGlossOverlay) }.getOrNull()
        } else {
            loadDrawableAsBitmap(drawable, sizePx)
        }
    }

    private fun loadDrawableAsBitmap(drawable: Drawable?, sizePx: Int): Bitmap? {
        drawable ?: return null
        return runCatching {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    private fun resolveCategory(appInfo: ApplicationInfo?, pkg: String, label: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
                ApplicationInfo.CATEGORY_GAME -> return "Games"
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> return "Media"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivity"
                ApplicationInfo.CATEGORY_NEWS -> return "Reading"
                ApplicationInfo.CATEGORY_MAPS -> return "Travel"
                ApplicationInfo.CATEGORY_ACCESSIBILITY -> return "Utilities"
            }
        }
        val key = "$pkg $label".lowercase()
        return when {
            listOf("phone", "dialer", "message", "sms", "whatsapp", "telegram", "instagram", "facebook", "snap", "twitter", "discord", "mail", "gmail").any { it in key } -> "Social"
            listOf("camera", "photo", "gallery", "music", "spotify", "youtube", "netflix", "video", "media", "podcast").any { it in key } -> "Media"
            listOf("note", "calendar", "doc", "sheet", "drive", "task", "keep", "office", "pdf", "todo", "notion").any { it in key } -> "Productivity"
            listOf("map", "uber", "lyft", "flight", "travel", "nav", "waze").any { it in key } -> "Travel"
            listOf("game", "play", "chess", "puzzle", "clash").any { it in key } -> "Games"
            listOf("bank", "pay", "wallet", "shop", "amazon", "store", "market").any { it in key } -> "Finance"
            listOf("chrome", "browser", "firefox", "opera", "edge", "search").any { it in key } -> "Internet"
            else -> "Utilities"
        }
    }
}

data class RawAppInfo(
    val packageName: String,
    val activityName: String,
    val componentKey: String,
    val label: String,
    val category: String,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val isSystemApp: Boolean
)
