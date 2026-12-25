package com.example.systemintegration

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import com.example.core.IconPackInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/**
 * Discovers installed ADW/Nova/Apex/Go compatible icon packs and maps component names
 * from their appfilter.xml without executing any external code.
 */
class IconPackLoader(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private var loadedPackage: String? = null
    private var iconMap: Map<String, String> = emptyMap()
    private var packResources: Resources? = null

    suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME"
        )
        val found = linkedMapOf<String, IconPackInfo>()
        actions.forEach { action ->
            val intent = Intent(action)
            val resolved = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
            resolved.forEach { ri ->
                val pkg = ri.activityInfo.packageName
                if (pkg != context.packageName && !found.containsKey(pkg)) {
                    found[pkg] = IconPackInfo(
                        packageName = pkg,
                        label = ri.loadLabel(pm).toString()
                    )
                }
            }
        }
        found.values.sortedBy { it.label.lowercase() }
    }

    suspend fun activatePack(packageName: String?) = withContext(Dispatchers.IO) {
        if (packageName.isNullOrBlank()) {
            loadedPackage = null
            iconMap = emptyMap()
            packResources = null
            return@withContext
        }
        if (loadedPackage == packageName) return@withContext
        runCatching {
            val res = pm.getResourcesForApplication(packageName)
            val map = parseAppFilter(res, packageName)
            packResources = res
            iconMap = map
            loadedPackage = packageName
        }.onFailure {
            loadedPackage = null
            iconMap = emptyMap()
            packResources = null
        }
    }

    @SuppressLint("DiscouragedApi")
    fun loadIconFor(componentKey: String): Drawable? {
        val pkg = loadedPackage ?: return null
        val res = packResources ?: return null
        val normalized = "ComponentInfo{$componentKey}"
        val drawableName = iconMap[normalized] ?: iconMap[componentKey] ?: return null
        val id = res.getIdentifier(drawableName, "drawable", pkg)
        if (id == 0) return null
        return runCatching { res.getDrawable(id, null) }.getOrNull()
    }

    @SuppressLint("DiscouragedApi")
    private fun parseAppFilter(res: Resources, packageName: String): Map<String, String> {
        val result = HashMap<String, String>(256)
        val xmlId = res.getIdentifier("appfilter", "xml", packageName)
        if (xmlId != 0) {
            runCatching {
                res.getXml(xmlId).use { parser ->
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        if (event == XmlPullParser.START_TAG && parser.name == "item") {
                            val component = parser.getAttributeValue(null, "component")
                            val drawable = parser.getAttributeValue(null, "drawable")
                            if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                result[component] = drawable
                            }
                        }
                        event = parser.next()
                    }
                }
            }
        }
        return result
    }
}
