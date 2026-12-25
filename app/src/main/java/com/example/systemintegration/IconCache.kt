package com.example.systemintegration

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Memory-efficient icon LRU cache sized conservatively for 2-4 GB RAM devices.
 * Automatically trims on memory pressure via ComponentCallbacks2.
 */
class IconCache(maxMemoryKb: Int = (Runtime.getRuntime().maxMemory() / 1024L / 10L).toInt().coerceIn(4096, 16384)) {

    private val cache = object : LruCache<String, Bitmap>(maxMemoryKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun removePrefix(prefix: String) {
        cache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { cache.remove(it) }
    }

    fun clear() {
        cache.evictAll()
    }

    fun trimHalf() {
        cache.trimToSize(cache.maxSize() / 2)
    }
}
