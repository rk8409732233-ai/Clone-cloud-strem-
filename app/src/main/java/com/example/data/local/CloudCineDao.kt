package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CloudRepoDao {
    @Query("SELECT * FROM cloud_repos ORDER BY isOfficial DESC, lastSyncedAt DESC")
    fun observeRepos(): Flow<List<CloudRepoEntity>>

    @Query("SELECT * FROM cloud_repos")
    suspend fun getAllReposOnce(): List<CloudRepoEntity>

    @Query("SELECT * FROM cloud_repos WHERE id = :id LIMIT 1")
    suspend fun getRepoById(id: String): CloudRepoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepo(repo: CloudRepoEntity)

    @Query("UPDATE cloud_repos SET isEnabled = :enabled WHERE id = :id")
    suspend fun setRepoEnabled(id: String, enabled: Boolean)

    @Query("DELETE FROM cloud_repos WHERE id = :id")
    suspend fun deleteRepo(id: String)
}

@Dao
interface ExtensionPluginDao {
    @Query("SELECT * FROM extension_plugins ORDER BY isInstalled DESC, isEnabled DESC, priority ASC, name ASC")
    fun observeAllPlugins(): Flow<List<ExtensionPluginEntity>>

    @Query("SELECT * FROM extension_plugins WHERE repoId = :repoId ORDER BY priority ASC, name ASC")
    suspend fun getPluginsByRepo(repoId: String): List<ExtensionPluginEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlugins(plugins: List<ExtensionPluginEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlugin(plugin: ExtensionPluginEntity)

    @Query("UPDATE extension_plugins SET isEnabled = :enabled WHERE id = :id")
    suspend fun setPluginEnabled(id: String, enabled: Boolean)

    @Query("UPDATE extension_plugins SET isInstalled = :installed, isEnabled = :enabled WHERE id = :id")
    suspend fun setPluginInstalled(id: String, installed: Boolean, enabled: Boolean)

    @Query("DELETE FROM extension_plugins WHERE repoId = :repoId")
    suspend fun deletePluginsByRepo(repoId: String)

    @Query("DELETE FROM extension_plugins WHERE id = :id")
    suspend fun deletePluginById(id: String)
}

@Dao
interface MediaItemDao {
    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN extension_plugins p ON m.pluginId = p.id
        INNER JOIN cloud_repos r ON m.repoId = r.id
        WHERE p.isInstalled = 1 AND p.isEnabled = 1 AND r.isEnabled = 1
        ORDER BY m.isFeatured DESC, m.rating DESC, m.year DESC
        """
    )
    fun observeActiveMediaItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaItems(items: List<MediaItemEntity>)

    @Query("DELETE FROM media_items WHERE repoId = :repoId")
    suspend fun deleteMediaByRepo(repoId: String)

    @Query("DELETE FROM media_items WHERE pluginId = :pluginId")
    suspend fun deleteMediaByPlugin(pluginId: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history WHERE positionMs > 0 ORDER BY lastWatchedAt DESC")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE isBookmarked = 1 ORDER BY lastWatchedAt DESC")
    fun observeBookmarks(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getEntry(mediaId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: WatchHistoryEntity)

    @Query("UPDATE watch_history SET positionMs = 0, durationMs = 0 WHERE isBookmarked = 1")
    suspend fun clearProgressForBookmarked()

    @Query("DELETE FROM watch_history WHERE isBookmarked = 0")
    suspend fun deleteNonBookmarkedHistory()
}
