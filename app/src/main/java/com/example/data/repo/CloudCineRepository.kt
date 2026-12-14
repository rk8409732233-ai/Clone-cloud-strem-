package com.example.data.repo

import com.example.data.local.CloudCineDatabase
import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.AspectRatioMode
import com.example.data.model.CatalogMediaItem
import com.example.data.model.DecoderMode
import com.example.data.model.PlayerPrefs
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleStylePrefs
import com.example.data.model.SubtitleTrack
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CloudCineRepository(
    private val database: CloudCineDatabase,
    private val prefsStore: PlayerPreferencesStore,
    private val repoParser: CloudRepoParser = CloudRepoParser()
) {
    private val addonClient = DeclarativeAddonClient(repoParser)
    private val repoDao = database.cloudRepoDao()
    private val pluginDao = database.extensionPluginDao()
    private val mediaDao = database.mediaItemDao()
    private val historyDao = database.watchHistoryDao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val sourcesAdapter = moshi.adapter<List<StreamSource>>(
        Types.newParameterizedType(List::class.java, StreamSource::class.java)
    )
    private val subtitlesAdapter = moshi.adapter<List<SubtitleTrack>>(
        Types.newParameterizedType(List::class.java, SubtitleTrack::class.java)
    )

    val reposFlow: Flow<List<CloudRepoEntity>> = repoDao.observeRepos()
    val pluginsFlow: Flow<List<ExtensionPluginEntity>> = pluginDao.observeAllPlugins()
    val activeCatalogFlow: Flow<List<CatalogMediaItem>> = mediaDao.observeActiveMediaItems()
        .map { list -> list.map { it.toDomain() } }
    val watchHistoryFlow: Flow<List<WatchHistoryEntity>> = historyDao.observeWatchHistory()
    val bookmarksFlow: Flow<List<WatchHistoryEntity>> = historyDao.observeBookmarks()
    val playerPrefsFlow: Flow<PlayerPrefs> = prefsStore.playerPrefsFlow

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existingRepos = repoDao.getAllReposOnce()
        if (existingRepos.isEmpty()) {
            BuiltInOpenCatalog.seedRepos().forEach { repoDao.upsertRepo(it) }
            pluginDao.upsertPlugins(BuiltInOpenCatalog.seedPlugins())
            mediaDao.upsertMediaItems(BuiltInOpenCatalog.seedMediaItems().map { it.toEntity() })
        }
    }

    suspend fun getMediaById(mediaId: String): CatalogMediaItem? = withContext(Dispatchers.IO) {
        mediaDao.getMediaById(mediaId)?.toDomain()
    }

    suspend fun getWatchEntry(mediaId: String): WatchHistoryEntity? = withContext(Dispatchers.IO) {
        historyDao.getEntry(mediaId)
    }

    suspend fun addRemoteRepository(url: String, customName: String?): Result<String> =
        withContext(Dispatchers.IO) {
            val prefs = prefsStore.playerPrefsFlow.first()
            val parsedResult = repoParser.fetchAndParseRepository(
                repoUrl = url,
                customName = customName,
                adShieldEnabled = prefs.adShieldEnabled
            )
            parsedResult.map { bundle ->
                persistParsedBundle(bundle)
                bundle.notice
            }
        }

    suspend fun importLocalCatalogFile(fileName: String, rawText: String): Result<String> =
        withContext(Dispatchers.IO) {
            val prefs = prefsStore.playerPrefsFlow.first()
            val parsedResult = repoParser.parseLocalFileContent(
                fileName = fileName,
                rawText = rawText,
                adShieldEnabled = prefs.adShieldEnabled
            )
            parsedResult.map { bundle ->
                persistParsedBundle(bundle)
                bundle.notice
            }
        }

    suspend fun connectJellyfinServer(
        serverUrl: String,
        apiKey: String,
        userId: String?,
        customName: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        val prefs = prefsStore.playerPrefsFlow.first()
        val parsedResult = addonClient.fetchJellyfinLibrary(
            serverUrl = serverUrl,
            apiKey = apiKey,
            userIdInput = userId,
            customName = customName,
            adShieldEnabled = prefs.adShieldEnabled
        )
        parsedResult.map { bundle ->
            persistParsedBundle(bundle)
            bundle.notice
        }
    }

    suspend fun resolveLiveAddonMedia(item: CatalogMediaItem): Result<CatalogMediaItem> =
        withContext(Dispatchers.IO) {
            val prefs = prefsStore.playerPrefsFlow.first()
            addonClient.resolveStremioStreams(item, prefs.adShieldEnabled).map { resolved ->
                val updated = item.copy(
                    synopsis = resolved.synopsis ?: item.synopsis,
                    backdropUrl = resolved.backdropUrl ?: item.backdropUrl,
                    sources = resolved.streams.ifEmpty { item.sources },
                    subtitles = (item.subtitles + resolved.subtitles).distinctBy { it.url.ifBlank { it.id } }
                )
                mediaDao.upsertMediaItems(listOf(updated.toEntity()))
                updated
            }
        }

    private suspend fun persistParsedBundle(bundle: ParsedRepoBundle) {
        repoDao.upsertRepo(bundle.repo)
        pluginDao.deletePluginsByRepo(bundle.repo.id)
        pluginDao.upsertPlugins(bundle.plugins)
        mediaDao.deleteMediaByRepo(bundle.repo.id)
        mediaDao.upsertMediaItems(bundle.items.map { it.toEntity() })
    }

    suspend fun syncRepository(repo: CloudRepoEntity): Result<String> = withContext(Dispatchers.IO) {
        when {
            repo.isOfficial -> {
                val builtInPlugins = BuiltInOpenCatalog.seedPlugins().filter { it.repoId == repo.id }
                val currentPlugins = pluginDao.getPluginsByRepo(repo.id).associateBy { it.id }
                val mergedPlugins = builtInPlugins.map { seed ->
                    val existing = currentPlugins[seed.id]
                    if (existing != null) {
                        seed.copy(isInstalled = existing.isInstalled, isEnabled = existing.isEnabled)
                    } else {
                        seed
                    }
                }
                pluginDao.upsertPlugins(mergedPlugins)
                val builtInItems = BuiltInOpenCatalog.seedMediaItems().filter { it.repoId == repo.id }
                mediaDao.upsertMediaItems(builtInItems.map { it.toEntity() })
                repoDao.upsertRepo(
                    repo.copy(
                        lastSyncedAt = System.currentTimeMillis(),
                        statusMessage = "Verified • Refreshed"
                    )
                )
                Result.success("Refreshed ${repo.name} (${builtInItems.size} streams ready)")
            }

            repo.sourceType == "JELLYFIN" -> {
                connectJellyfinServer(
                    serverUrl = repo.url,
                    apiKey = repo.apiKey,
                    userId = null,
                    customName = repo.name
                )
            }

            repo.url.startsWith("local://") -> {
                Result.success("Local file '${repo.name}' is stored offline.")
            }

            else -> addRemoteRepository(repo.url, repo.name)
        }
    }

    suspend fun setRepoEnabled(repoId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        repoDao.setRepoEnabled(repoId, enabled)
    }

    suspend fun deleteRepository(repoId: String) = withContext(Dispatchers.IO) {
        mediaDao.deleteMediaByRepo(repoId)
        pluginDao.deletePluginsByRepo(repoId)
        repoDao.deleteRepo(repoId)
    }

    suspend fun setPluginEnabled(pluginId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        pluginDao.setPluginEnabled(pluginId, enabled)
    }

    suspend fun setPluginInstalled(pluginId: String, installed: Boolean) =
        withContext(Dispatchers.IO) {
            pluginDao.setPluginInstalled(pluginId, installed = installed, enabled = installed)
        }

    suspend fun toggleBookmark(item: CatalogMediaItem) = withContext(Dispatchers.IO) {
        val current = historyDao.getEntry(item.id)
        if (current == null) {
            historyDao.upsertEntry(
                WatchHistoryEntity(
                    mediaId = item.id,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    pluginName = item.pluginName,
                    sourceUrl = item.sources.firstOrNull()?.url.orEmpty(),
                    positionMs = 0L,
                    durationMs = item.durationMinutes * 60_000L,
                    lastWatchedAt = System.currentTimeMillis(),
                    isBookmarked = true
                )
            )
        } else {
            historyDao.upsertEntry(
                current.copy(
                    isBookmarked = !current.isBookmarked,
                    lastWatchedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveWatchProgress(
        mediaId: String,
        title: String,
        posterUrl: String,
        pluginName: String,
        sourceUrl: String,
        positionMs: Long,
        durationMs: Long
    ) = withContext(Dispatchers.IO) {
        if (positionMs < 1500L) return@withContext
        val existing = historyDao.getEntry(mediaId)
        historyDao.upsertEntry(
            WatchHistoryEntity(
                mediaId = mediaId,
                title = title,
                posterUrl = posterUrl,
                pluginName = pluginName,
                sourceUrl = sourceUrl,
                positionMs = positionMs,
                durationMs = durationMs.coerceAtLeast(positionMs),
                lastWatchedAt = System.currentTimeMillis(),
                isBookmarked = existing?.isBookmarked ?: false
            )
        )
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        historyDao.clearProgressForBookmarked()
        historyDao.deleteNonBookmarkedHistory()
    }

    suspend fun fetchSubtitleTextFromUrl(url: String, headers: Map<String, String> = emptyMap()): Result<String> {
        return repoParser.fetchRawText(url, headers)
    }

    suspend fun updateDecoderMode(mode: DecoderMode) = prefsStore.updateDecoderMode(mode)
    suspend fun updateAspectRatio(mode: AspectRatioMode) = prefsStore.updateAspectRatio(mode)
    suspend fun updateDoubleTapSeconds(seconds: Int) = prefsStore.updateDoubleTapSeconds(seconds)
    suspend fun updateAutoLandscape(enabled: Boolean) = prefsStore.updateAutoLandscape(enabled)
    suspend fun updateAdShield(enabled: Boolean) = prefsStore.updateAdShield(enabled)
    suspend fun updateShowTelemetry(enabled: Boolean) = prefsStore.updateShowTelemetry(enabled)
    suspend fun updateSubtitleStyle(style: SubtitleStylePrefs) = prefsStore.updateSubtitleStyle(style)

    private fun CatalogMediaItem.toEntity(): MediaItemEntity = MediaItemEntity(
        id = id,
        pluginId = pluginId,
        pluginName = pluginName,
        repoId = repoId,
        title = title,
        year = year,
        durationMinutes = durationMinutes,
        rating = rating,
        genresCsv = genres.joinToString("|"),
        synopsis = synopsis,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        qualityBadge = qualityBadge,
        language = language,
        sourcesJson = sourcesAdapter.toJson(sources),
        subtitlesJson = subtitlesAdapter.toJson(subtitles),
        isFeatured = isFeatured,
        mediaType = mediaType,
        addonBaseUrl = addonBaseUrl,
        externalId = externalId
    )

    private fun MediaItemEntity.toDomain(): CatalogMediaItem = CatalogMediaItem(
        id = id,
        pluginId = pluginId,
        pluginName = pluginName,
        repoId = repoId,
        title = title,
        year = year,
        durationMinutes = durationMinutes,
        rating = rating,
        genres = genresCsv.split("|").filter { it.isNotBlank() },
        synopsis = synopsis,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        qualityBadge = qualityBadge,
        language = language,
        sources = runCatching { sourcesAdapter.fromJson(sourcesJson) }.getOrNull().orEmpty(),
        subtitles = runCatching { subtitlesAdapter.fromJson(subtitlesJson) }.getOrNull().orEmpty(),
        isFeatured = isFeatured,
        mediaType = mediaType,
        addonBaseUrl = addonBaseUrl,
        externalId = externalId
    )
}
