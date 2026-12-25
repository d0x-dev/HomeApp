package com.example.wallpapers

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import com.example.core.WallpaperItem
import com.example.core.WallpaperSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH
}

object WallpaperEngine {

    suspend fun applySystemWallpaper(
        context: Context,
        wallpaper: WallpaperItem,
        target: WallpaperTarget
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val dm = context.resources.displayMetrics
            val w = dm.widthPixels.coerceIn(720, 1440)
            val h = dm.heightPixels.coerceIn(1280, 3200)
            val bmp = renderWallpaperBitmap(context, wallpaper, w, h)
                ?: error("Unable to decode wallpaper image.")

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val flags = when (target) {
                        WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                        WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                        WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    }
                    wm.setBitmap(bmp, null, true, flags)
                } else {
                    wm.setBitmap(bmp)
                }
            } finally {
                if (!bmp.isRecycled) bmp.recycle()
            }
            Unit
        }
    }

    private fun renderWallpaperBitmap(
        context: Context,
        wallpaper: WallpaperItem,
        targetW: Int,
        targetH: Int
    ): Bitmap? {
        return when (wallpaper.sourceType) {
            WallpaperSourceType.DRAWABLE -> {
                val resId = WallpaperCatalog.drawableResFor(wallpaper.drawableResName) ?: return null
                decodeScaledDrawable(context, resId, targetW, targetH)
            }
            WallpaperSourceType.CUSTOM_URI -> {
                val uriStr = wallpaper.customUri ?: return null
                decodeScaledUri(context, Uri.parse(uriStr), targetW, targetH)
            }
            WallpaperSourceType.GRADIENT -> {
                val colors = wallpaper.gradientColors.ifEmpty { listOf(0xFF000000, 0xFF101828) }
                    .map { it.toInt() }.toIntArray()
                Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    val paint = Paint(Paint.DITHER_FLAG).apply {
                        shader = LinearGradient(
                            0f, 0f, targetW.toFloat() * 0.4f, targetH.toFloat(),
                            colors, null, Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawRect(0f, 0f, targetW.toFloat(), targetH.toFloat(), paint)
                }
            }
        }
    }

    private fun decodeScaledDrawable(context: Context, resId: Int, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = computeInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun decodeScaledUri(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
        opts.inSampleSize = computeInSampleSize(opts.outWidth, opts.outHeight, reqW, reqH)
        opts.inJustDecodeBounds = false
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    private fun computeInSampleSize(outW: Int, outH: Int, reqW: Int, reqH: Int): Int {
        var inSample = 1
        if (outH > reqH || outW > reqW) {
            val halfH = outH / 2
            val halfW = outW / 2
            while (halfH / inSample >= reqH && halfW / inSample >= reqW) {
                inSample *= 2
            }
        }
        return inSample
    }
}
