package com.example.systemintegration

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.core.DownloadedIconPackInfo
import com.example.core.IconPackDownloadState
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.zip.ZipInputStream

@JsonClass(generateAdapter = true)
data class RemoteIconManifest(
    val name: String = "Downloaded Icon Pack",
    val version: String = "1.0",
    val icons: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class StoredIconPackIndex(
    val packs: List<StoredIconPackRecord> = emptyList()
)

@JsonClass(generateAdapter = true)
data class StoredIconPackRecord(
    val id: String,
    val name: String,
    val sourceUrl: String,
    val iconCount: Int,
    val sizeBytes: Long,
    val downloadedAt: Long,
    val iconFiles: Map<String, String> = emptyMap()
)

/**
 * Safely downloads, validates, extracts, and caches static image icon packs
 * (HTTPS JSON manifest or static PNG/WebP ZIP). Strictly rejects non-HTTPS URLs,
 * path-traversal entries, and any executable files (.apk/.dex/.so/.jar).
 */
class OnlineIconPackManager(private val context: Context) {

    private val rootDir: File = File(context.filesDir, "icon_packs").apply { mkdirs() }
    private val indexFile: File = File(rootDir, "index.json")

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val indexAdapter = moshi.adapter(StoredIconPackIndex::class.java)
    private val manifestAdapter = moshi.adapter(RemoteIconManifest::class.java)

    private var records: List<StoredIconPackRecord> = emptyList()
    private var activeRecord: StoredIconPackRecord? = null

    private val _packsFlow = MutableStateFlow<List<DownloadedIconPackInfo>>(emptyList())
    val packsFlow: StateFlow<List<DownloadedIconPackInfo>> = _packsFlow.asStateFlow()

    private val _downloadState = MutableStateFlow(IconPackDownloadState())
    val downloadState: StateFlow<IconPackDownloadState> = _downloadState.asStateFlow()

    init {
        loadIndex()
    }

    fun activatePack(packId: String?) {
        activeRecord = packId?.let { id -> records.firstOrNull { it.id == id } }
    }

    fun loadIconBitmap(componentKey: String, packageName: String): Bitmap? {
        val pack = activeRecord ?: return null
        val fileName = pack.iconFiles[componentKey]
            ?: pack.iconFiles[packageName]
            ?: pack.iconFiles[packageName.replace('.', '_')]
            ?: return null
        val file = File(File(rootDir, pack.id), fileName)
        if (!file.exists() || !file.isFile) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun clearDownloadStatus() {
        _downloadState.value = IconPackDownloadState()
    }

    suspend fun downloadFromUrl(rawUrl: String): Result<DownloadedIconPackInfo> = withContext(Dispatchers.IO) {
        val urlString = rawUrl.trim()
        if (!urlString.startsWith("https://", ignoreCase = true)) {
            val msg = "Only secure https:// icon pack URLs are supported."
            _downloadState.value = IconPackDownloadState(errorMessage = msg)
            return@withContext Result.failure(IllegalArgumentException(msg))
        }

        _downloadState.value = IconPackDownloadState(
            isDownloading = true,
            progress = 0.08f,
            statusMessage = "Connecting to icon pack source…"
        )

        runCatching {
            val lower = urlString.lowercase()
            if (lower.endsWith(".zip") || lower.contains(".zip?")) {
                downloadZipFromUrl(urlString)
            } else {
                downloadManifestFromUrl(urlString)
            }
        }.onSuccess { info ->
            _downloadState.value = IconPackDownloadState(
                isDownloading = false,
                progress = 1f,
                statusMessage = "Downloaded \"${info.name}\" (${info.iconCount} icons)"
            )
        }.onFailure { err ->
            _downloadState.value = IconPackDownloadState(
                isDownloading = false,
                progress = 0f,
                errorMessage = err.message ?: "Failed to download icon pack."
            )
        }
    }

    suspend fun importLocalZip(uri: Uri, fallbackName: String = "Imported Icon Pack"): Result<DownloadedIconPackInfo> =
        withContext(Dispatchers.IO) {
            _downloadState.value = IconPackDownloadState(
                isDownloading = true,
                progress = 0.1f,
                statusMessage = "Reading icon pack ZIP…"
            )
            runCatching {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open selected ZIP file.")
                stream.use { extractZipPack(it, fallbackName, "local_zip") }
            }.onSuccess { info ->
                _downloadState.value = IconPackDownloadState(
                    isDownloading = false,
                    progress = 1f,
                    statusMessage = "Imported \"${info.name}\" (${info.iconCount} icons)"
                )
            }.onFailure { err ->
                _downloadState.value = IconPackDownloadState(
                    isDownloading = false,
                    progress = 0f,
                    errorMessage = err.message ?: "Could not read icon pack ZIP."
                )
            }
        }

    suspend fun deletePack(packId: String) = withContext(Dispatchers.IO) {
        val dir = File(rootDir, packId)
        if (dir.exists()) dir.deleteRecursively()
        records = records.filterNot { it.id == packId }
        if (activeRecord?.id == packId) activeRecord = null
        saveIndex()
    }

    private fun downloadManifestFromUrl(urlString: String): DownloadedIconPackInfo {
        val jsonText = fetchText(urlString)
        val manifest = manifestAdapter.fromJson(jsonText)
            ?: error("Invalid icon pack JSON manifest.")
        if (manifest.icons.isEmpty()) {
            error("Manifest contains no icons.")
        }

        val packId = "pack_${UUID.randomUUID().toString().take(8)}"
        val packDir = File(rootDir, packId).apply { mkdirs() }
        val iconMap = linkedMapOf<String, String>()
        var totalBytes = 0L

        val entries = manifest.icons.entries.take(MAX_ICONS_PER_PACK)
        entries.forEachIndexed { idx, (key, iconUrl) ->
            if (!iconUrl.startsWith("https://", ignoreCase = true)) return@forEachIndexed
            _downloadState.value = IconPackDownloadState(
                isDownloading = true,
                progress = 0.15f + 0.8f * (idx.toFloat() / entries.size.coerceAtLeast(1)),
                statusMessage = "Downloading icons (${idx + 1}/${entries.size})…"
            )
            val saved = runCatching {
                val bytes = fetchBytes(iconUrl, MAX_SINGLE_ICON_BYTES)
                val safeName = "ic_${idx}.png"
                val written = writeNormalizedPng(bytes, File(packDir, safeName))
                if (written > 0L) {
                    iconMap[key.trim()] = safeName
                    totalBytes += written
                }
            }
            if (saved.isFailure) Unit
        }

        if (iconMap.isEmpty()) {
            packDir.deleteRecursively()
            error("No valid PNG/WebP icons could be downloaded.")
        }

        val record = StoredIconPackRecord(
            id = packId,
            name = manifest.name.ifBlank { "Online iOS Pack" },
            sourceUrl = urlString,
            iconCount = iconMap.size,
            sizeBytes = totalBytes,
            downloadedAt = System.currentTimeMillis(),
            iconFiles = iconMap
        )
        records = listOf(record) + records
        saveIndex()
        return record.toInfo()
    }

    private fun downloadZipFromUrl(urlString: String): DownloadedIconPackInfo {
        val conn = openHttpsConnection(urlString)
        try {
            val contentLength = conn.contentLengthLong
            if (contentLength > MAX_ZIP_BYTES) {
                error("Icon pack ZIP exceeds the 25 MB safety limit.")
            }
            val guessedName = urlString.substringAfterLast('/').substringBefore('?')
                .removeSuffix(".zip").replace('-', ' ').replace('_', ' ')
                .ifBlank { "Online Icon Pack" }
            return BufferedInputStream(conn.inputStream).use { stream ->
                extractZipPack(stream, guessedName, urlString)
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun extractZipPack(input: InputStream, packName: String, sourceUrl: String): DownloadedIconPackInfo {
        val packId = "pack_${UUID.randomUUID().toString().take(8)}"
        val packDir = File(rootDir, packId).apply { mkdirs() }
        val componentToDrawable = mutableListOf<Pair<String, String>>()
        val savedByBaseName = mutableMapOf<String, String>()
        var totalBytes = 0L
        var imageCount = 0

        try {
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                while (entry != null && imageCount < MAX_ICONS_PER_PACK) {
                    val rawName = entry.name
                    if (!entry.isDirectory && !rawName.contains("..") && !rawName.startsWith("/")) {
                        val fileNameOnly = rawName.substringAfterLast('/')
                        val lower = fileNameOnly.lowercase()
                        when {
                            lower == "appfilter.xml" -> {
                                val xmlBytes = readBounded(zis, MAX_SINGLE_ICON_BYTES)
                                componentToDrawable.addAll(parseAppFilterBytes(xmlBytes))
                            }
                            lower.endsWith(".png") || lower.endsWith(".webp") -> {
                                val imgBytes = readBounded(zis, MAX_SINGLE_ICON_BYTES)
                                if (totalBytes + imgBytes.size <= MAX_ZIP_BYTES) {
                                    val baseName = fileNameOnly.substringBeforeLast('.').lowercase()
                                    val safeFileName = "z_${imageCount}.png"
                                    val written = writeNormalizedPng(imgBytes, File(packDir, safeFileName))
                                    if (written > 0L) {
                                        savedByBaseName[baseName] = safeFileName
                                        totalBytes += written
                                        imageCount++
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            packDir.deleteRecursively()
            throw e
        }

        val resolvedMap = linkedMapOf<String, String>()
        // Map appfilter entries first
        componentToDrawable.forEach { (componentKey, drawableName) ->
            val file = savedByBaseName[drawableName.lowercase()] ?: return@forEach
            resolvedMap[componentKey] = file
            val pkg = componentKey.substringBefore('/')
            if (pkg.isNotBlank() && !resolvedMap.containsKey(pkg)) resolvedMap[pkg] = file
        }
        // Also support direct filename matching (e.g. com_android_chrome.png)
        savedByBaseName.forEach { (base, file) ->
            if (!resolvedMap.containsKey(base)) resolvedMap[base] = file
        }

        if (resolvedMap.isEmpty()) {
            packDir.deleteRecursively()
            error("ZIP contained no valid PNG/WebP icon images.")
        }

        val record = StoredIconPackRecord(
            id = packId,
            name = packName,
            sourceUrl = sourceUrl,
            iconCount = imageCount,
            sizeBytes = totalBytes,
            downloadedAt = System.currentTimeMillis(),
            iconFiles = resolvedMap
        )
        records = listOf(record) + records
        saveIndex()
        return record.toInfo()
    }

    private fun parseAppFilterBytes(bytes: ByteArray): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        runCatching {
            val factory = org.xmlpull.v1.XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component")
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (!comp.isNullOrBlank() && !drawable.isNullOrBlank()) {
                        val clean = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                        result.add(clean to drawable)
                    }
                }
                event = parser.next()
            }
        }
        return result
    }

    private fun writeNormalizedPng(bytes: ByteArray, dest: File): Long {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 0L

        var sample = 1
        while (bounds.outWidth / sample > TARGET_ICON_PX * 2 && bounds.outHeight / sample > TARGET_ICON_PX * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return 0L
        val scaled = if (decoded.width != TARGET_ICON_PX || decoded.height != TARGET_ICON_PX) {
            Bitmap.createScaledBitmap(decoded, TARGET_ICON_PX, TARGET_ICON_PX, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else decoded

        return try {
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            dest.length()
        } finally {
            if (!scaled.isRecycled) scaled.recycle()
        }
    }

    private fun openHttpsConnection(urlString: String): HttpURLConnection {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AbrarLauncher/1.0")
        }
        val code = conn.responseCode
        if (!conn.url.protocol.equals("https", ignoreCase = true)) {
            conn.disconnect()
            error("Redirected to an insecure non-HTTPS URL.")
        }
        if (code !in 200..299) {
            conn.disconnect()
            error("Server responded with HTTP $code")
        }
        return conn
    }

    private fun fetchText(urlString: String): String {
        val conn = openHttpsConnection(urlString)
        return try {
            val bytes = readBounded(conn.inputStream, MAX_MANIFEST_BYTES)
            bytes.toString(Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchBytes(urlString: String, maxBytes: Int): ByteArray {
        val conn = openHttpsConnection(urlString)
        return try {
            readBounded(conn.inputStream, maxBytes)
        } finally {
            conn.disconnect()
        }
    }

    private fun readBounded(stream: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(8192)
        val out = java.io.ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) error("File exceeds maximum allowed size.")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun loadIndex() {
        if (!indexFile.exists()) return
        runCatching {
            val text = indexFile.readText(Charsets.UTF_8)
            records = indexAdapter.fromJson(text)?.packs.orEmpty()
            _packsFlow.value = records.map { it.toInfo() }
        }
    }

    private fun saveIndex() {
        runCatching {
            val json = indexAdapter.toJson(StoredIconPackIndex(records))
            indexFile.writeText(json, Charsets.UTF_8)
            _packsFlow.value = records.map { it.toInfo() }
        }
    }

    private fun StoredIconPackRecord.toInfo() = DownloadedIconPackInfo(
        id = id,
        name = name,
        sourceUrl = sourceUrl,
        iconCount = iconCount,
        sizeBytes = sizeBytes,
        downloadedAt = downloadedAt
    )

    companion object {
        private const val TARGET_ICON_PX = 192
        private const val MAX_ICONS_PER_PACK = 250
        private const val MAX_SINGLE_ICON_BYTES = 1_500_000
        private const val MAX_MANIFEST_BYTES = 1_000_000
        private const val MAX_ZIP_BYTES = 25_000_000
    }
}
