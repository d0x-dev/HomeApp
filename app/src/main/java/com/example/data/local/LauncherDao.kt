package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    // Home items
    @Query("SELECT * FROM home_items ORDER BY isDock DESC, pageIndex ASC, position ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items ORDER BY isDock DESC, pageIndex ASC, position ASC")
    suspend fun getHomeItemsOnce(): List<HomeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeItem(item: HomeItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeItems(items: List<HomeItemEntity>)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteHomeItem(id: String)

    @Query("DELETE FROM home_items WHERE componentKey = :componentKey")
    suspend fun deleteHomeItemsByComponent(componentKey: String)

    @Query("DELETE FROM home_items")
    suspend fun clearHomeItems()

    // Folders
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY name ASC")
    suspend fun getFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolders(folders: List<FolderEntity>)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolder(id: String)

    @Query("DELETE FROM folders")
    suspend fun clearFolders()

    // App metadata (overrides, hidden flag, launch count)
    @Query("SELECT * FROM app_meta")
    fun observeAppMeta(): Flow<List<AppMetaEntity>>

    @Query("SELECT * FROM app_meta")
    suspend fun getAppMetaOnce(): List<AppMetaEntity>

    @Query("SELECT * FROM app_meta WHERE componentKey = :componentKey")
    suspend fun getAppMetaByKey(componentKey: String): AppMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppMeta(meta: AppMetaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppMetaList(items: List<AppMetaEntity>)

    @Query("DELETE FROM app_meta")
    suspend fun clearAppMeta()

    // Search history
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT 12")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchQuery(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    // Wallpaper metadata
    @Query("SELECT * FROM wallpaper_meta")
    fun observeWallpaperMeta(): Flow<List<WallpaperMetaEntity>>

    @Query("SELECT * FROM wallpaper_meta")
    suspend fun getWallpaperMetaOnce(): List<WallpaperMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallpaperMeta(meta: WallpaperMetaEntity)

    @Query("DELETE FROM wallpaper_meta WHERE wallpaperId = :id")
    suspend fun deleteWallpaperMeta(id: String)

    // Notification history
    @Query("SELECT * FROM notification_history ORDER BY postTime DESC LIMIT 60")
    fun observeNotificationHistory(): Flow<List<NotificationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationHistory(item: NotificationHistoryEntity)

    @Query("DELETE FROM notification_history")
    suspend fun clearNotificationHistory()

    @Transaction
    suspend fun replaceHomeLayout(items: List<HomeItemEntity>, folders: List<FolderEntity>) {
        clearHomeItems()
        clearFolders()
        upsertFolders(folders)
        upsertHomeItems(items)
    }
}
