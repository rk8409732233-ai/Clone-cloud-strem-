package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cloud_repos")
data class CloudRepoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val description: String,
    val author: String,
    val sourceType: String = "JSON_REPO",
    val apiKey: String = "",
    val isOfficial: Boolean = false,
    val isEnabled: Boolean = true,
    val pluginCount: Int = 0,
    val lastSyncedAt: Long = System.currentTimeMillis(),
    val statusMessage: String = "Synced"
)

@Entity(tableName = "extension_plugins")
data class ExtensionPluginEntity(
    @PrimaryKey val id: String,
    val repoId: String,
    val name: String,
    val version: String,
    val author: String,
    val language: String,
    val category: String,
    val description: String,
    val catalogUrl: String,
    val supportedFormats: String,
    val isInstalled: Boolean = true,
    val isEnabled: Boolean = true,
    val itemCount: Int = 0,
    val priority: Int = 0,
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val pluginId: String,
    val pluginName: String,
    val repoId: String,
    val title: String,
    val year: Int,
    val durationMinutes: Int,
    val rating: Float,
    val genresCsv: String,
    val synopsis: String,
    val posterUrl: String,
    val backdropUrl: String,
    val qualityBadge: String,
    val language: String,
    val sourcesJson: String,
    val subtitlesJson: String,
    val isFeatured: Boolean = false,
    val mediaType: String = "movie",
    val addonBaseUrl: String = "",
    val externalId: String = ""
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val mediaId: String,
    val title: String,
    val posterUrl: String,
    val pluginName: String,
    val sourceUrl: String,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastWatchedAt: Long = System.currentTimeMillis(),
    val isBookmarked: Boolean = false
)
