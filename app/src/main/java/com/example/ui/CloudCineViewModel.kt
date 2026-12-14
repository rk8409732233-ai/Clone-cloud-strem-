package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CloudCineDatabase
import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.AspectRatioMode
import com.example.data.model.CatalogMediaItem
import com.example.data.model.DecoderMode
import com.example.data.model.PlayerPrefs
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleStylePrefs
import com.example.data.model.SubtitleTrack
import com.example.data.repo.CloudCineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PlaybackSession(
    val mediaId: String,
    val title: String,
    val pluginName: String,
    val posterUrl: String,
    val sources: List<StreamSource>,
    val initialSourceIndex: Int = 0,
    val subtitles: List<SubtitleTrack> = emptyList(),
    val initialPositionMs: Long = 0L
)

data class CloudCineUiState(
    val repos: List<CloudRepoEntity> = emptyList(),
    val plugins: List<ExtensionPluginEntity> = emptyList(),
    val activeCatalog: List<CatalogMediaItem> = emptyList(),
    val watchHistory: List<WatchHistoryEntity> = emptyList(),
    val bookmarks: List<WatchHistoryEntity> = emptyList(),
    val playerPrefs: PlayerPrefs = PlayerPrefs(),
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val selectedPluginFilterId: String? = null,
    val isSyncingRepo: Boolean = false,
    val isResolvingStreams: Boolean = false,
    val statusBanner: String? = null,
    val activeDetailMedia: CatalogMediaItem? = null,
    val activePlayback: PlaybackSession? = null
) {
    val bookmarkedIds: Set<String>
        get() = bookmarks.map { it.mediaId }.toSet()

    val availableCategories: List<String>
        get() {
            val dynamicGenres = activeCatalog
                .flatMap { it.genres }
                .distinct()
                .sorted()
            return listOf("All") + dynamicGenres
        }

    val filteredDiscoverCatalog: List<CatalogMediaItem>
        get() = if (selectedCategory == "All") {
            activeCatalog
        } else {
            activeCatalog.filter { item ->
                item.genres.any { it.equals(selectedCategory, ignoreCase = true) }
            }
        }

    val searchResults: List<CatalogMediaItem>
        get() {
            val q = searchQuery.trim()
            return activeCatalog.filter { item ->
                val matchesPlugin = selectedPluginFilterId == null || item.pluginId == selectedPluginFilterId
                val matchesQuery = q.isEmpty() ||
                    item.title.contains(q, ignoreCase = true) ||
                    item.synopsis.contains(q, ignoreCase = true) ||
                    item.pluginName.contains(q, ignoreCase = true) ||
                    item.genres.any { it.contains(q, ignoreCase = true) }
                matchesPlugin && matchesQuery
            }
        }

    val enabledPluginsCount: Int
        get() = plugins.count { it.isInstalled && it.isEnabled }
}

private data class TransientUiState(
    val selectedCategory: String = "All",
    val searchQuery: String = "",
    val selectedPluginFilterId: String? = null,
    val isSyncingRepo: Boolean = false,
    val isResolvingStreams: Boolean = false,
    val statusBanner: String? = null,
    val activeDetailMedia: CatalogMediaItem? = null,
    val activePlayback: PlaybackSession? = null
)

class CloudCineViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CloudCineDatabase.getInstance(application)
    private val prefsStore = PlayerPreferencesStore(application)
    val repository = CloudCineRepository(database, prefsStore)

    private val transientState = MutableStateFlow(TransientUiState())

    private val coreDataFlow = combine(
        repository.reposFlow,
        repository.pluginsFlow,
        repository.activeCatalogFlow,
        repository.watchHistoryFlow,
        repository.bookmarksFlow
    ) { repos, plugins, catalog, history, bookmarks ->
        CoreDataBundle(repos, plugins, catalog, history, bookmarks)
    }

    val uiState: StateFlow<CloudCineUiState> = combine(
        coreDataFlow,
        repository.playerPrefsFlow,
        transientState
    ) { core, prefs, ui ->
        CloudCineUiState(
            repos = core.repos,
            plugins = core.plugins,
            activeCatalog = core.catalog,
            watchHistory = core.history,
            bookmarks = core.bookmarks,
            playerPrefs = prefs,
            selectedCategory = ui.selectedCategory,
            searchQuery = ui.searchQuery,
            selectedPluginFilterId = ui.selectedPluginFilterId,
            isSyncingRepo = ui.isSyncingRepo,
            isResolvingStreams = ui.isResolvingStreams,
            statusBanner = ui.statusBanner,
            activeDetailMedia = ui.activeDetailMedia,
            activePlayback = ui.activePlayback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CloudCineUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectCategory(category: String) {
        transientState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        transientState.update { it.copy(searchQuery = query) }
    }

    fun selectPluginFilter(pluginId: String?) {
        transientState.update { it.copy(selectedPluginFilterId = pluginId) }
    }

    fun dismissBanner() {
        transientState.update { it.copy(statusBanner = null) }
    }

    fun openMediaDetail(item: CatalogMediaItem) {
        transientState.update { it.copy(activeDetailMedia = item) }
        if (item.addonBaseUrl.isNotBlank() && item.sources.isEmpty()) {
            resolveDetailStreams(item)
        }
    }

    fun openMediaDetailById(mediaId: String) {
        viewModelScope.launch {
            val media = repository.getMediaById(mediaId)
            if (media != null) {
                openMediaDetail(media)
            }
        }
    }

    fun resolveDetailStreams(item: CatalogMediaItem) {
        if (item.addonBaseUrl.isBlank()) return
        viewModelScope.launch {
            transientState.update { it.copy(isResolvingStreams = true) }
            val result = repository.resolveLiveAddonMedia(item)
            transientState.update { state ->
                result.fold(
                    onSuccess = { updated ->
                        val banner = if (updated.sources.isEmpty()) {
                            "No direct playable streams returned by addon for ${updated.title}."
                        } else {
                            null
                        }
                        state.copy(
                            isResolvingStreams = false,
                            activeDetailMedia = if (state.activeDetailMedia?.id == updated.id) updated else state.activeDetailMedia,
                            statusBanner = banner
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            isResolvingStreams = false,
                            statusBanner = err.message ?: "Unable to resolve addon streams."
                        )
                    }
                )
            }
        }
    }

    fun closeMediaDetail() {
        transientState.update { it.copy(activeDetailMedia = null, isResolvingStreams = false) }
    }

    fun startPlayback(
        item: CatalogMediaItem,
        sourceIndex: Int = 0,
        extraSubtitles: List<SubtitleTrack> = emptyList(),
        resumeFromSaved: Boolean = true
    ) {
        if (item.sources.isEmpty()) {
            openMediaDetail(item)
            return
        }
        viewModelScope.launch {
            val savedPosition = if (resumeFromSaved) {
                val entry = repository.getWatchEntry(item.id)
                if (entry != null && entry.durationMs > 0 && entry.positionMs < entry.durationMs - 10_000L) {
                    entry.positionMs
                } else {
                    0L
                }
            } else {
                0L
            }
            transientState.update {
                it.copy(
                    activePlayback = PlaybackSession(
                        mediaId = item.id,
                        title = item.title,
                        pluginName = item.pluginName,
                        posterUrl = item.posterUrl,
                        sources = item.sources,
                        initialSourceIndex = sourceIndex.coerceIn(0, (item.sources.size - 1).coerceAtLeast(0)),
                        subtitles = item.subtitles + extraSubtitles,
                        initialPositionMs = savedPosition
                    )
                )
            }
        }
    }

    fun startDirectStream(
        title: String,
        streamUrl: String,
        referer: String,
        userAgent: String,
        subtitleUrl: String
    ) {
        val cleanUrl = streamUrl.trim()
        if (cleanUrl.isEmpty()) return
        val headers = buildMap {
            if (referer.isNotBlank()) put("Referer", referer.trim())
            if (userAgent.isNotBlank()) put("User-Agent", userAgent.trim())
        }
        val subs = if (subtitleUrl.isNotBlank()) {
            listOf(
                SubtitleTrack(
                    id = "direct_sub_${UUID.randomUUID().toString().take(6)}",
                    label = "Custom External Subtitle",
                    language = "custom",
                    url = subtitleUrl.trim(),
                    mimeType = if (subtitleUrl.trim().endsWith(".srt", true)) {
                        "application/x-subrip"
                    } else {
                        "text/vtt"
                    }
                )
            )
        } else {
            emptyList()
        }
        val format = when {
            cleanUrl.contains(".m3u8", true) -> "HLS"
            cleanUrl.contains(".mpd", true) -> "DASH"
            cleanUrl.contains(".mkv", true) -> "MKV"
            else -> "MP4"
        }
        val displayTitle = title.trim().ifBlank { "Direct Cloud Stream" }
        transientState.update {
            it.copy(
                activePlayback = PlaybackSession(
                    mediaId = "direct_${cleanUrl.hashCode()}",
                    title = displayTitle,
                    pluginName = "Direct Network Stream",
                    posterUrl = "",
                    sources = listOf(
                        StreamSource(
                            label = "Direct $format",
                            url = cleanUrl,
                            quality = "Source",
                            format = format,
                            headers = headers
                        )
                    ),
                    initialSourceIndex = 0,
                    subtitles = subs,
                    initialPositionMs = 0L
                )
            )
        }
    }

    fun closePlayer() {
        transientState.update { it.copy(activePlayback = null) }
    }

    fun savePlaybackProgress(session: PlaybackSession, sourceUrl: String, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveWatchProgress(
                mediaId = session.mediaId,
                title = session.title,
                posterUrl = session.posterUrl,
                pluginName = session.pluginName,
                sourceUrl = sourceUrl,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    fun toggleBookmark(item: CatalogMediaItem) {
        viewModelScope.launch {
            repository.toggleBookmark(item)
        }
    }

    fun addCloudRepository(url: String, name: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) {
            transientState.update { it.copy(statusBanner = "Please enter a valid HTTPS repository or addon URL.") }
            return
        }
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingRepo = true, statusBanner = null) }
            val result = repository.addRemoteRepository(trimmed, name.trim().ifBlank { null })
            transientState.update {
                it.copy(
                    isSyncingRepo = false,
                    statusBanner = result.fold(
                        onSuccess = { msg -> msg },
                        onFailure = { err -> err.message ?: "Failed to import repository." }
                    )
                )
            }
        }
    }

    fun connectJellyfinServer(serverUrl: String, apiKey: String, userId: String, name: String) {
        if (serverUrl.trim().isEmpty() || apiKey.trim().isEmpty()) {
            transientState.update { it.copy(statusBanner = "Server URL and API Key are required.") }
            return
        }
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingRepo = true, statusBanner = null) }
            val result = repository.connectJellyfinServer(
                serverUrl = serverUrl,
                apiKey = apiKey,
                userId = userId.trim().ifBlank { null },
                customName = name.trim().ifBlank { null }
            )
            transientState.update {
                it.copy(
                    isSyncingRepo = false,
                    statusBanner = result.fold(
                        onSuccess = { it },
                        onFailure = { err -> err.message ?: "Failed to connect Jellyfin server." }
                    )
                )
            }
        }
    }

    fun importLocalCatalogFile(fileName: String, rawText: String) {
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingRepo = true, statusBanner = null) }
            val result = repository.importLocalCatalogFile(fileName, rawText)
            transientState.update {
                it.copy(
                    isSyncingRepo = false,
                    statusBanner = result.fold(
                        onSuccess = { it },
                        onFailure = { err -> err.message ?: "Failed to parse local catalog file." }
                    )
                )
            }
        }
    }

    fun syncRepository(repo: CloudRepoEntity) {
        viewModelScope.launch {
            transientState.update { it.copy(isSyncingRepo = true) }
            val result = repository.syncRepository(repo)
            transientState.update {
                it.copy(
                    isSyncingRepo = false,
                    statusBanner = result.fold(
                        onSuccess = { it },
                        onFailure = { err -> err.message ?: "Sync failed." }
                    )
                )
            }
        }
    }

    fun setRepoEnabled(repoId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setRepoEnabled(repoId, enabled) }
    }

    fun deleteRepository(repoId: String) {
        viewModelScope.launch {
            repository.deleteRepository(repoId)
            transientState.update { it.copy(statusBanner = "Repository removed.") }
        }
    }

    fun setPluginEnabled(pluginId: String, enabled: Boolean) {
        viewModelScope.launch { repository.setPluginEnabled(pluginId, enabled) }
    }

    fun setPluginInstalled(pluginId: String, installed: Boolean) {
        viewModelScope.launch { repository.setPluginInstalled(pluginId, installed) }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            transientState.update { it.copy(statusBanner = "Watch history cleared.") }
        }
    }

    fun updateDecoderMode(mode: DecoderMode) {
        viewModelScope.launch { repository.updateDecoderMode(mode) }
    }

    fun updateAspectRatio(mode: AspectRatioMode) {
        viewModelScope.launch { repository.updateAspectRatio(mode) }
    }

    fun updateDoubleTapSeconds(seconds: Int) {
        viewModelScope.launch { repository.updateDoubleTapSeconds(seconds) }
    }

    fun updateAutoLandscape(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoLandscape(enabled) }
    }

    fun updateAdShield(enabled: Boolean) {
        viewModelScope.launch { repository.updateAdShield(enabled) }
    }

    fun updateShowTelemetry(enabled: Boolean) {
        viewModelScope.launch { repository.updateShowTelemetry(enabled) }
    }

    fun updateSubtitleStyle(style: SubtitleStylePrefs) {
        viewModelScope.launch { repository.updateSubtitleStyle(style) }
    }

    private data class CoreDataBundle(
        val repos: List<CloudRepoEntity>,
        val plugins: List<ExtensionPluginEntity>,
        val catalog: List<CatalogMediaItem>,
        val history: List<WatchHistoryEntity>,
        val bookmarks: List<WatchHistoryEntity>
    )
}
