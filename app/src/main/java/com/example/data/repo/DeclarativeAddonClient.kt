package com.example.data.repo

import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.data.model.CatalogMediaItem
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

data class ResolvedAddonMedia(
    val synopsis: String?,
    val backdropUrl: String?,
    val streams: List<StreamSource>,
    val subtitles: List<SubtitleTrack>,
    val notice: String? = null
)

/**
 * Purely declarative HTTPS JSON client for:
 * 1) Stremio-compatible HTTP JSON Addons (/manifest.json, /catalog/, /meta/, /stream/)
 * 2) Self-hosted Jellyfin personal media servers (/Users, /Items, /Videos)
 *
 * Strictly zero Dynamic Code Loading (no .dex/.jar/.cs3 execution).
 */
class DeclarativeAddonClient(
    private val repoParser: CloudRepoParser
) {

    suspend fun parseStremioAddonManifest(
        repoId: String,
        manifestUrl: String,
        customName: String?,
        root: JSONObject,
        adShieldEnabled: Boolean
    ): ParsedRepoBundle = withContext(Dispatchers.IO) {
        val baseUrl = manifestUrl.trim()
            .removeSuffix("/manifest.json")
            .removeSuffix("/")

        val addonName = customName?.takeIf { it.isNotBlank() }
            ?: root.optString("name").takeIf { it.isNotBlank() }
            ?: "HTTP JSON Addon"
        val version = root.optString("version", "1.0.0")
        val description = root.optString("description", "Stremio-compatible declarative HTTP JSON Addon")
        val catalogsArr = root.optJSONArray("catalogs") ?: JSONArray()

        val plugins = mutableListOf<ExtensionPluginEntity>()
        val allItems = mutableListOf<CatalogMediaItem>()

        val maxCatalogs = minOf(catalogsArr.length(), 8)
        for (i in 0 until maxCatalogs) {
            val catObj = catalogsArr.optJSONObject(i) ?: continue
            val catType = catObj.optString("type", "movie").ifBlank { "movie" }
            val catId = catObj.optString("id").trim()
            if (catId.isEmpty()) continue
            val catDisplayName = catObj.optString("name").ifBlank {
                "$addonName • ${catType.replaceFirstChar { it.uppercase() }}"
            }

            // Skip catalogs that strictly require search input without default browse list
            val extraArr = catObj.optJSONArray("extra")
            val searchRequired = (0 until (extraArr?.length() ?: 0)).any { idx ->
                val e = extraArr?.optJSONObject(idx)
                e?.optString("name") == "search" && e.optBoolean("isRequired", false)
            }
            if (searchRequired) continue

            val encodedId = URLEncoder.encode(catId, "UTF-8")
            val catalogUrl = "$baseUrl/catalog/$catType/$encodedId.json"
            val pluginId = "${repoId}_cat_${catType}_${catId.lowercase().replace(Regex("[^a-z0-9]"), "_")}_$i"

            val rawCatalog = repoParser.fetchRawText(catalogUrl).getOrNull()?.trim()
            val catItems = if (rawCatalog != null && rawCatalog.startsWith("{")) {
                parseStremioCatalogResponse(
                    rawJson = rawCatalog,
                    addonBaseUrl = baseUrl,
                    mediaType = catType,
                    pluginId = pluginId,
                    pluginName = catDisplayName,
                    repoId = repoId
                )
            } else {
                emptyList()
            }

            allItems.addAll(catItems)
            plugins.add(
                ExtensionPluginEntity(
                    id = pluginId,
                    repoId = repoId,
                    name = catDisplayName,
                    version = "v$version",
                    author = addonName,
                    language = "JSON",
                    category = catType.replaceFirstChar { it.uppercase() },
                    description = "Declarative JSON catalog ($catType/$catId) from $addonName",
                    catalogUrl = catalogUrl,
                    supportedFormats = "JSON ADDON • HLS • MP4",
                    isInstalled = true,
                    isEnabled = true,
                    itemCount = catItems.size,
                    priority = i,
                    isBuiltIn = false
                )
            )
        }

        val notice = if (allItems.isNotEmpty()) {
            "Synced $addonName: ${plugins.size} catalog(s), ${allItems.size} titles ready."
        } else {
            "Added $addonName (${plugins.size} catalog(s)). Streams resolve on demand when opened."
        }

        val repo = CloudRepoEntity(
            id = repoId,
            name = addonName,
            url = manifestUrl,
            description = description,
            author = "HTTP JSON Addon",
            sourceType = "STREMIO_ADDON",
            isOfficial = false,
            isEnabled = true,
            pluginCount = plugins.size,
            lastSyncedAt = System.currentTimeMillis(),
            statusMessage = notice
        )
        ParsedRepoBundle(repo, plugins, allItems, notice)
    }

    private fun parseStremioCatalogResponse(
        rawJson: String,
        addonBaseUrl: String,
        mediaType: String,
        pluginId: String,
        pluginName: String,
        repoId: String
    ): List<CatalogMediaItem> {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
        val metas = root.optJSONArray("metas") ?: return emptyList()
        val result = mutableListOf<CatalogMediaItem>()
        val limit = minOf(metas.length(), 60)

        for (i in 0 until limit) {
            val obj = metas.optJSONObject(i) ?: continue
            val externalId = obj.optString("id").trim()
            val title = obj.optString("name").ifBlank { obj.optString("title") }.trim()
            if (externalId.isEmpty() || title.isEmpty()) continue

            val genres = mutableListOf<String>()
            obj.optJSONArray("genres")?.let { gArr ->
                for (g in 0 until gArr.length()) {
                    gArr.optString(g).takeIf(String::isNotBlank)?.let(genres::add)
                }
            }
            if (genres.isEmpty()) {
                genres.add(mediaType.replaceFirstChar { it.uppercase() })
            }

            val releaseInfo = obj.optString("releaseInfo")
            val year = Regex("""\d{4}""").find(releaseInfo)?.value?.toIntOrNull()
                ?: obj.optInt("year", 2024)
            val rating = obj.optString("imdbRating").toFloatOrNull()
                ?: obj.optDouble("rating", 8.0).toFloat()
            val runtimeMinutes = Regex("""\d+""").find(obj.optString("runtime"))?.value?.toIntOrNull()
                ?: 95

            result.add(
                CatalogMediaItem(
                    id = "${pluginId}_${externalId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}",
                    pluginId = pluginId,
                    pluginName = pluginName,
                    repoId = repoId,
                    title = title,
                    year = year,
                    durationMinutes = runtimeMinutes,
                    rating = rating,
                    genres = genres,
                    synopsis = obj.optString("description", "Select to resolve live JSON addon streams."),
                    posterUrl = obj.optString("poster"),
                    backdropUrl = obj.optString("background").ifBlank { obj.optString("poster") },
                    qualityBadge = "JSON ADDON",
                    language = "Multi",
                    sources = emptyList(),
                    subtitles = emptyList(),
                    isFeatured = i == 0,
                    mediaType = obj.optString("type", mediaType).ifBlank { mediaType },
                    addonBaseUrl = addonBaseUrl,
                    externalId = externalId
                )
            )
        }
        return result
    }

    suspend fun resolveStremioStreams(
        item: CatalogMediaItem,
        adShieldEnabled: Boolean
    ): Result<ResolvedAddonMedia> = withContext(Dispatchers.IO) {
        runCatching {
            require(item.addonBaseUrl.isNotBlank() && item.externalId.isNotBlank()) {
                "Item is not linked to a live JSON addon."
            }
            val base = item.addonBaseUrl.trimEnd('/')
            val encodedId = URLEncoder.encode(item.externalId, "UTF-8")

            // Optional meta enrichment
            var enrichedSynopsis: String? = null
            var enrichedBackdrop: String? = null
            val metaRaw = repoParser.fetchRawText("$base/meta/${item.mediaType}/$encodedId.json").getOrNull()
            if (metaRaw != null && metaRaw.trim().startsWith("{")) {
                val metaObj = runCatching { JSONObject(metaRaw).optJSONObject("meta") }.getOrNull()
                if (metaObj != null) {
                    enrichedSynopsis = metaObj.optString("description").takeIf { it.isNotBlank() }
                    enrichedBackdrop = metaObj.optString("background").takeIf { it.isNotBlank() }
                }
            }

            // Stream resolution
            val streams = mutableListOf<StreamSource>()
            val subtitles = mutableListOf<SubtitleTrack>()

            val streamRaw = repoParser.fetchRawText("$base/stream/${item.mediaType}/$encodedId.json")
                .getOrNull()
                ?.trim()

            if (streamRaw != null && streamRaw.startsWith("{")) {
                val root = JSONObject(streamRaw)
                val arr = root.optJSONArray("streams") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val sObj = arr.optJSONObject(i) ?: continue
                    val directUrl = sObj.optString("url").trim()
                    if (!repoParser.isSafeStreamUrl(directUrl, adShieldEnabled)) continue

                    val headers = mutableMapOf<String, String>()
                    val proxyHeaders = sObj.optJSONObject("behaviorHints")
                        ?.optJSONObject("proxyHeaders")
                        ?.optJSONObject("request")
                    if (proxyHeaders != null) {
                        val keys = proxyHeaders.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            headers[k] = proxyHeaders.optString(k)
                        }
                    }

                    val namePart = sObj.optString("name").trim()
                    val titlePart = sObj.optString("title").ifBlank { sObj.optString("description") }.trim()
                    val label = listOf(namePart, titlePart.lineSequence().firstOrNull().orEmpty())
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                        .ifBlank { "Addon Stream ${i + 1}" }

                    val format = repoParser.guessStreamFormat(directUrl)
                    val quality = when {
                        label.contains("2160", true) || label.contains("4K", true) -> "4K"
                        label.contains("1080", true) -> "1080p"
                        label.contains("720", true) -> "720p"
                        else -> format
                    }

                    streams.add(
                        StreamSource(
                            label = label,
                            url = directUrl,
                            quality = quality,
                            format = format,
                            audioLanguage = "Original",
                            headers = headers
                        )
                    )

                    // Optional per-stream external subtitles
                    val subsArr = sObj.optJSONArray("subtitles")
                    if (subsArr != null) {
                        for (k in 0 until subsArr.length()) {
                            val subObj = subsArr.optJSONObject(k) ?: continue
                            val subUrl = subObj.optString("url").trim()
                            if (repoParser.isSafeStreamUrl(subUrl, adShieldEnabled)) {
                                val lang = subObj.optString("lang", "en")
                                subtitles.add(
                                    SubtitleTrack(
                                        id = "addon_sub_${i}_$k",
                                        label = "${lang.uppercase()} (Addon)",
                                        language = lang,
                                        url = subUrl,
                                        mimeType = if (subUrl.endsWith(".srt", true)) {
                                            "application/x-subrip"
                                        } else {
                                            "text/vtt"
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Optional addon subtitles endpoint
            val subRaw = repoParser.fetchRawText("$base/subtitles/${item.mediaType}/$encodedId.json")
                .getOrNull()
                ?.trim()
            if (subRaw != null && subRaw.startsWith("{")) {
                val subArr = runCatching { JSONObject(subRaw).optJSONArray("subtitles") }.getOrNull()
                if (subArr != null) {
                    for (k in 0 until minOf(subArr.length(), 12)) {
                        val subObj = subArr.optJSONObject(k) ?: continue
                        val subUrl = subObj.optString("url").trim()
                        if (repoParser.isSafeStreamUrl(subUrl, adShieldEnabled)) {
                            val lang = subObj.optString("lang", "en")
                            subtitles.add(
                                SubtitleTrack(
                                    id = "sub_ep_$k",
                                    label = "${lang.uppercase()} Subtitle #${k + 1}",
                                    language = lang,
                                    url = subUrl,
                                    mimeType = if (subUrl.endsWith(".srt", true)) {
                                        "application/x-subrip"
                                    } else {
                                        "text/vtt"
                                    }
                                )
                            )
                        }
                    }
                }
            }

            val notice = if (streams.isEmpty()) {
                "No direct HTTP/HLS streams returned by this addon for '${item.title}'."
            } else {
                "Resolved ${streams.size} ad-free stream(s) live."
            }

            ResolvedAddonMedia(
                synopsis = enrichedSynopsis,
                backdropUrl = enrichedBackdrop,
                streams = streams,
                subtitles = subtitles.distinctBy { it.url },
                notice = notice
            )
        }
    }

    suspend fun fetchJellyfinLibrary(
        serverUrl: String,
        apiKey: String,
        userIdInput: String?,
        customName: String?,
        adShieldEnabled: Boolean
    ): Result<ParsedRepoBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = serverUrl.trim().trimEnd('/')
            require(repoParser.isSafeStreamUrl(baseUrl, adShieldEnabled = false)) {
                "Enter a valid Jellyfin server HTTP/HTTPS URL."
            }
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotEmpty()) { "Jellyfin API Key or Access Token is required." }

            val headers = mapOf(
                "X-Emby-Token" to cleanKey,
                "Accept" to "application/json"
            )

            // Resolve userId automatically if not supplied
            val resolvedUserId = if (!userIdInput.isNullOrBlank()) {
                userIdInput.trim()
            } else {
                val usersRaw = repoParser.fetchRawText("$baseUrl/Users", headers).getOrThrow()
                val usersArr = JSONArray(usersRaw)
                require(usersArr.length() > 0) { "No Jellyfin users found for this API key." }
                usersArr.getJSONObject(0).getString("Id")
            }

            val itemsUrl =
                "$baseUrl/Users/$resolvedUserId/Items?IncludeItemTypes=Movie,Episode&Recursive=true&Fields=Overview,Genres,RunTimeTicks,CommunityRating,ProductionYear&SortBy=DateCreated&SortOrder=Descending&Limit=80"
            val itemsRaw = repoParser.fetchRawText(itemsUrl, headers).getOrThrow()
            val itemsRoot = JSONObject(itemsRaw)
            val itemsArr = itemsRoot.optJSONArray("Items") ?: JSONArray()

            val repoId = "jf_" + UUID.nameUUIDFromBytes(baseUrl.toByteArray()).toString().take(12)
            val repoName = customName?.takeIf { it.isNotBlank() } ?: "My Jellyfin Server"
            val pluginId = "${repoId}_library"

            val mediaItems = mutableListOf<CatalogMediaItem>()
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                val jfId = obj.optString("Id").trim()
                val title = obj.optString("Name").trim()
                if (jfId.isEmpty() || title.isEmpty()) continue

                val runtimeTicks = obj.optLong("RunTimeTicks", 0L)
                val durationMinutes = if (runtimeTicks > 0L) {
                    (runtimeTicks / 600_000_000L).toInt().coerceAtLeast(1)
                } else {
                    95
                }
                val genres = mutableListOf<String>()
                obj.optJSONArray("Genres")?.let { gArr ->
                    for (g in 0 until gArr.length()) {
                        gArr.optString(g).takeIf(String::isNotBlank)?.let(genres::add)
                    }
                }
                if (genres.isEmpty()) genres.add("Personal Library")

                val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
                val directPlayUrl = "$baseUrl/Videos/$jfId/stream?static=true&api_key=$encodedKey"
                val hlsUrl = "$baseUrl/Videos/$jfId/master.m3u8?api_key=$encodedKey"
                val posterUrl = "$baseUrl/Items/$jfId/Images/Primary?fillWidth=420&quality=90&api_key=$encodedKey"
                val backdropUrl = "$baseUrl/Items/$jfId/Images/Backdrop?fillWidth=1280&quality=88&api_key=$encodedKey"

                mediaItems.add(
                    CatalogMediaItem(
                        id = "${pluginId}_$jfId",
                        pluginId = pluginId,
                        pluginName = repoName,
                        repoId = repoId,
                        title = title,
                        year = obj.optInt("ProductionYear", 2024),
                        durationMinutes = durationMinutes,
                        rating = obj.optDouble("CommunityRating", 8.0).toFloat(),
                        genres = genres,
                        synopsis = obj.optString("Overview", "Streamed directly from your personal Jellyfin server."),
                        posterUrl = posterUrl,
                        backdropUrl = backdropUrl,
                        qualityBadge = "JELLYFIN",
                        language = "Server",
                        sources = listOf(
                            StreamSource(
                                label = "Jellyfin Direct Play",
                                url = directPlayUrl,
                                quality = "Original",
                                format = "MP4",
                                headers = mapOf("X-Emby-Token" to cleanKey)
                            ),
                            StreamSource(
                                label = "Jellyfin Adaptive HLS",
                                url = hlsUrl,
                                quality = "Adaptive HLS",
                                format = "HLS",
                                headers = mapOf("X-Emby-Token" to cleanKey)
                            )
                        ),
                        subtitles = emptyList(),
                        isFeatured = i == 0,
                        mediaType = obj.optString("Type", "Movie").lowercase()
                    )
                )
            }

            val plugin = ExtensionPluginEntity(
                id = pluginId,
                repoId = repoId,
                name = "$repoName Library",
                version = "REST v1",
                author = "Jellyfin Server",
                language = "MULTI",
                category = "Movies • Shows",
                description = "Direct personal library synced from $baseUrl",
                catalogUrl = baseUrl,
                supportedFormats = "DIRECT PLAY • HLS",
                isInstalled = true,
                isEnabled = true,
                itemCount = mediaItems.size,
                priority = 0,
                isBuiltIn = false
            )
            val notice = "Connected $repoName (${mediaItems.size} items ready to play)."
            val repo = CloudRepoEntity(
                id = repoId,
                name = repoName,
                url = baseUrl,
                description = "Self-hosted Jellyfin media server library",
                author = "Personal Server",
                sourceType = "JELLYFIN",
                apiKey = cleanKey,
                isOfficial = false,
                isEnabled = true,
                pluginCount = 1,
                lastSyncedAt = System.currentTimeMillis(),
                statusMessage = notice
            )
            ParsedRepoBundle(repo, listOf(plugin), mediaItems, notice)
        }
    }
}
