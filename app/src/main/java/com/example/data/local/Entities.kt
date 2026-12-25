package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey val id: String,
    val type: String,
    val pageIndex: Int,
    val position: Int,
    val isDock: Boolean,
    val spanX: Int,
    val spanY: Int,
    val componentKey: String?,
    val folderId: String?,
    val widgetType: String?,
    val appWidgetId: Int?
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val isPrivate: Boolean,
    val memberKeysCsv: String
)

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val componentKey: String,
    val packageName: String,
    val customLabel: String?,
    val customIconUri: String?,
    val customCategory: String?,
    val isHidden: Boolean,
    val launchCount: Int,
    val lastLaunchedAt: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val timestamp: Long
)

@Entity(tableName = "wallpaper_meta")
data class WallpaperMetaEntity(
    @PrimaryKey val wallpaperId: String,
    val title: String,
    val customUri: String?,
    val isFavorite: Boolean,
    val lastUsedAt: Long
)

@Entity(tableName = "notification_history")
data class NotificationHistoryEntity(
    @PrimaryKey val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val subText: String?,
    val postTime: Long,
    val groupKey: String
)
