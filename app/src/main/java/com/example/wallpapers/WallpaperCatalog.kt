package com.example.wallpapers

import androidx.annotation.DrawableRes
import com.example.R
import com.example.core.WallpaperCategory
import com.example.core.WallpaperItem
import com.example.core.WallpaperSourceType

object WallpaperCatalog {

    val bundledWallpapers: List<WallpaperItem> = listOf(
        WallpaperItem(
            id = "wp_aurora",
            title = "Midnight Aurora",
            category = WallpaperCategory.FEATURED,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableResName = "img_wallpaper_aurora"
        ),
        WallpaperItem(
            id = "wp_dusk",
            title = "Twilight Silk",
            category = WallpaperCategory.ABSTRACT,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableResName = "img_wallpaper_dusk"
        ),
        WallpaperItem(
            id = "wp_dunes",
            title = "Blue Hour Dunes",
            category = WallpaperCategory.NATURE,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableResName = "img_wallpaper_dunes"
        ),
        WallpaperItem(
            id = "wp_emerald",
            title = "Emerald Glass",
            category = WallpaperCategory.FEATURED,
            sourceType = WallpaperSourceType.DRAWABLE,
            drawableResName = "img_wallpaper_emerald"
        ),
        WallpaperItem(
            id = "wp_amoled_void",
            title = "AMOLED Obsidian",
            category = WallpaperCategory.AMOLED,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF000000, 0xFF05070B, 0xFF000000)
        ),
        WallpaperItem(
            id = "wp_amoled_midnight",
            title = "Deep Sapphire Glow",
            category = WallpaperCategory.AMOLED,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF000000, 0xFF071B36, 0xFF000000)
        ),
        WallpaperItem(
            id = "wp_grad_glacier",
            title = "Glacier Horizon",
            category = WallpaperCategory.GRADIENT,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF0F2027, 0xFF203A43, 0xFF2C5364)
        ),
        WallpaperItem(
            id = "wp_grad_sunset",
            title = "Pacific Ember",
            category = WallpaperCategory.GRADIENT,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF1F1C2C, 0xFF5D4157, 0xFFA86F5B)
        ),
        WallpaperItem(
            id = "wp_grad_lagoon",
            title = "Calm Lagoon",
            category = WallpaperCategory.GRADIENT,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF0B2545, 0xFF134074, 0xFF1E6F78)
        ),
        WallpaperItem(
            id = "wp_min_slate",
            title = "Titanium Slate",
            category = WallpaperCategory.MINIMAL,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF181A1F, 0xFF262A34, 0xFF131519)
        ),
        WallpaperItem(
            id = "wp_min_sand",
            title = "Warm Mist",
            category = WallpaperCategory.MINIMAL,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF2F343D, 0xFF515661, 0xFF7D7872)
        ),
        WallpaperItem(
            id = "wp_dyn_cobalt",
            title = "Dynamic Cobalt",
            category = WallpaperCategory.DYNAMIC,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF040D21, 0xFF0A3977, 0xFF0E6BA8)
        ),
        WallpaperItem(
            id = "wp_dyn_forest",
            title = "Dynamic Pine",
            category = WallpaperCategory.DYNAMIC,
            sourceType = WallpaperSourceType.GRADIENT,
            gradientColors = listOf(0xFF071612, 0xFF0E3D31, 0xFF1C6B57)
        )
    )

    @DrawableRes
    fun drawableResFor(name: String?): Int? = when (name) {
        "img_wallpaper_aurora" -> R.drawable.img_wallpaper_aurora
        "img_wallpaper_dusk" -> R.drawable.img_wallpaper_dusk
        "img_wallpaper_dunes" -> R.drawable.img_wallpaper_dunes
        "img_wallpaper_emerald" -> R.drawable.img_wallpaper_emerald
        else -> null
    }
}
