package com.example.data.repo

import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.data.model.CatalogMediaItem
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit

data class ParsedRepoBundle(
    val repo: CloudRepoEntity,
    val plugins: List<ExtensionPluginEntity>,
    val items: List<CatalogMediaItem>,
    val notice: String
)

class CloudRepoParser(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    private val blockedAdHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "ads.pubmatic.com",
        "adnxs.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "exoclick.com",
        "taboola.com",
        "outbrain.com"
    )

    fun isSafeStreamUrl(url: String, adShieldEnabled: Boolean): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        if (!adShieldEnabled) return true
        val host = uri.host?.lowercase() ?: return false
        return blockedAdHosts.none { blocked -> host == blocked || host.endsWith(".$blocked") }
    }

    suspend fun fetchRawText(url: String, headers: Map<String, String> = emptyMap()): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = URI(url.trim())
                val scheme = uri.scheme?.lowercase()
                require(scheme == "https" || scheme == "http") {
                    "Only HTTP/HTTPS repository URLs are supported."
                }
                val builder = Request.Builder()
                    .url(url.trim())
                    .header("User-Agent", "CloudCine/1.0 (Android; AdFree)")
                headers.forEach { (k, v) -> builder.header(k, v) }

                httpClient.newCall(builder.build()).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}: Unable to fetch URL")
                    }
                    val body = response.body?.string() ?: ""
                    require(body.length <= 4_000_000) { "Manifest exceeds maximum safe size (4 MB)." }
                    body
                }
            }
        }

    suspend fun fetchAndParseRepository(
        repoUrl: String,
        customName: String?,
        adShieldEnabled: Boolean
    ): Result<ParsedRepoBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmedUrl = repoUrl.trim()
            val body = fetchRawText(trimmedUrl).getOrThrow().trim()
            val repoId = "repo_" + UUID.nameUUIDFromBytes(trimmedUrl.toByteArray()).toString().take(12)

            when {
                body.startsWith("#EXTM3U", ignoreCase = true) -> {
                    parseM3uPlaylist(
                        repoId = repoId,
                        repoUrl = trimmedUrl,
                        customName = customName,
                        rawM3u = body,
                        adShieldEnabled = adShieldEnabled
                    )
                }

                body.startsWith("{") -> {
                    val root = JSONObject(body)
                    when {
                        root.has("catalogs") && root.has("resources") -> {
                            DeclarativeAddonClient(this@CloudRepoParser).parseStremioAddonManifest(
                                repoId = repoId,
                                manifestUrl = trimmedUrl,
                                customName = customName,
                                root = root,
                                adShieldEnabled = adShieldEnabled
                            )
                        }

                        root.has("pluginLists") -> parseCloudStreamRepoJson(
                            repoId = repoId,
                            repoUrl = trimmedUrl,
                            customName = customName,
                            root = root,
                            adShieldEnabled = adShieldEnabled
                        )

                        root.has("items") || root.has("movies") || root.has("plugins") -> {
                            parseCloudCineCatalogJson(
                                repoId = repoId,
                                repoUrl = trimmedUrl,
                                customName = customName,
                                root = root,
                                adShieldEnabled = adShieldEnabled
                            )
                        }

                        else -> throw IllegalArgumentException(
                            "Unsupported JSON schema. Expected Stremio manifest.json, CloudCine catalog JSON, or M3U playlist."
                        )
                    }
                }

                body.startsWith("[") -> {
                    val array = JSONArray(body)
                    parseJsonArrayFeed(
                        repoId = repoId,
                        repoUrl = trimmedUrl,
                        customName = customName,
                        array = array,
                        adShieldEnabled = adShieldEnabled
                    )
                }

                else -> throw IllegalArgumentException(
                    "URL did not return a valid JSON addon/catalog manifest or M3U playlist."
                )
            }
        }
    }

    suspend fun parseLocalFileContent(
        fileName: String,
        rawText: String,
        adShieldEnabled: Boolean
    ): Result<ParsedRepoBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val body = rawText.removePrefix("\uFEFF").trim()
            val cleanName = fileName.substringBeforeLast('.').ifBlank { "Local Library" }
            val repoId = "local_" + UUID.nameUUIDFromBytes((fileName + body.length).toByteArray()).toString().take(12)
            val pseudoUrl = "local://$fileName"

            when {
                body.startsWith("#EXTM3U", ignoreCase = true) ||
                    fileName.endsWith(".m3u", true) ||
                    fileName.endsWith(".m3u8", true) -> {
                    parseM3uPlaylist(
                        repoId = repoId,
                        repoUrl = pseudoUrl,
                        customName = cleanName,
                        rawM3u = body,
                        adShieldEnabled = adShieldEnabled
                    )
                }

                body.startsWith("{") -> {
                    val root = JSONObject(body)
                    parseCloudCineCatalogJson(
                        repoId = repoId,
                        repoUrl = pseudoUrl,
                        customName = cleanName,
                        root = root,
                        adShieldEnabled = adShieldEnabled
                    )
                }

                body.startsWith("[") -> {
                    parseJsonArrayFeed(
                        repoId = repoId,
                        repoUrl = pseudoUrl,
                        customName = cleanName,
                        array = JSONArray(body),
                        adShieldEnabled = adShieldEnabled
                    )
                }

                else -> throw IllegalArgumentException(
                    "Unsupported file format. Select a valid .m3u, .m3u8, or .json catalog file."
                )
            }
        }
    }

    private suspend fun parseCloudStreamRepoJson(
        repoId: String,
        repoUrl: String,
        customName: String?,
        root: JSONObject,
        adShieldEnabled: Boolean
    ): ParsedRepoBundle {
        val repoName = customName?.takeIf { it.isNotBlank() }
            ?: root.optString("name").takeIf { it.isNotBlank() }
            ?: "Cloud Repository"
        val description = root.optString("description", "CloudStream-compatible JSON repository")
        val pluginLists = root.optJSONArray("pluginLists") ?: JSONArray()

        val plugins = mutableListOf<ExtensionPluginEntity>()
        val catalogItems = mutableListOf<CatalogMediaItem>()
        var binaryOnlySkipped = 0

        for (i in 0 until pluginLists.length()) {
            val listUrl = pluginLists.optString(i).trim()
            if (listUrl.isEmpty()) continue
            val listText = fetchRawText(listUrl).getOrNull()?.trim() ?: continue
            if (!listText.startsWith("[")) continue
            val pluginArr = runCatching { JSONArray(listText) }.getOrNull() ?: continue

            for (j in 0 until pluginArr.length()) {
                val obj = pluginArr.optJSONObject(j) ?: continue
                val pluginName = obj.optString("name", "Plugin ${j + 1}")
                val internalName = obj.optString("internalName", pluginName)
                val pluginId = "${repoId}_${internalName.lowercase().replace(Regex("[^a-z0-9]"), "_")}_$j"
                val authorList = obj.optJSONArray("authors")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                        .joinToString(", ")
                }.orEmpty().ifBlank { obj.optString("author", "Community") }

                val tvTypes = obj.optJSONArray("tvTypes")?.let { arr ->
                    (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                        .joinToString(" • ")
                }.orEmpty().ifBlank { "Movies" }

                val catalogUrl = obj.optString("catalogUrl")
                    .ifBlank { obj.optString("feedUrl") }
                    .ifBlank { obj.optString("jsonUrl") }

                val rawUrl = obj.optString("url")
                val isBinaryPlugin = rawUrl.endsWith(".cs3", true) ||
                    rawUrl.endsWith(".dex", true) ||
                    rawUrl.endsWith(".jar", true)

                var importedItems = emptyList<CatalogMediaItem>()
                if (catalogUrl.isNotBlank() && isSafeStreamUrl(catalogUrl, adShieldEnabled)) {
                    importedItems = fetchCatalogItemsFromUrl(
                        catalogUrl = catalogUrl,
                        pluginId = pluginId,
                        pluginName = pluginName,
                        repoId = repoId,
                        adShieldEnabled = adShieldEnabled
                    )
                    catalogItems.addAll(importedItems)
                } else if (isBinaryPlugin) {
                    binaryOnlySkipped++
                }

                plugins.add(
                    ExtensionPluginEntity(
                        id = pluginId,
                        repoId = repoId,
                        name = pluginName,
                        version = "v${obj.optString("version", "1.0")}",
                        author = authorList,
                        language = obj.optString("language", "Multi").uppercase(),
                        category = tvTypes,
                        description = obj.optString(
                            "description",
                            if (isBinaryPlugin && catalogUrl.isBlank()) {
                                "CloudStream metadata imported. Attach a JSON catalog feed to stream directly."
                            } else {
                                "JSON media provider extension"
                            }
                        ),
                        catalogUrl = catalogUrl.ifBlank { listUrl },
                        supportedFormats = "HLS • DASH • MP4",
                        isInstalled = true,
                        isEnabled = importedItems.isNotEmpty() || !isBinaryPlugin,
                        itemCount = importedItems.size,
                        priority = j,
                        isBuiltIn = false
                    )
                )
            }
        }

        val notice = when {
            catalogItems.isNotEmpty() ->
                "Synced ${plugins.size} plugins & ${catalogItems.size} ad-free streams."
            binaryOnlySkipped > 0 ->
                "Indexed ${plugins.size} plugins. Note: binary .cs3/.dex execution is blocked for Play security; add JSON catalog feeds or M3U playlists for direct streaming."
            else -> "Synced ${plugins.size} plugins from repository."
        }

        val repo = CloudRepoEntity(
            id = repoId,
            name = repoName,
            url = repoUrl,
            description = description,
            author = "Remote Cloud Repo",
            isOfficial = false,
            isEnabled = true,
            pluginCount = plugins.size,
            lastSyncedAt = System.currentTimeMillis(),
            statusMessage = notice
        )
        return ParsedRepoBundle(repo, plugins, catalogItems, notice)
    }

    private suspend fun parseCloudCineCatalogJson(
        repoId: String,
        repoUrl: String,
        customName: String?,
        root: JSONObject,
        adShieldEnabled: Boolean
    ): ParsedRepoBundle {
        val repoName = customName?.takeIf { it.isNotBlank() }
            ?: root.optString("name").takeIf { it.isNotBlank() }
            ?: "JSON Media Repo"
        val author = root.optString("author", "Community")
        val description = root.optString("description", "Ad-free JSON streaming catalog")

        val plugins = mutableListOf<ExtensionPluginEntity>()
        val items = mutableListOf<CatalogMediaItem>()

        val directArray = root.optJSONArray("items") ?: root.optJSONArray("movies")
        if (directArray != null) {
            val defaultPluginId = "${repoId}_main"
            val parsed = parseItemsArray(
                array = directArray,
                pluginId = defaultPluginId,
                pluginName = repoName,
                repoId = repoId,
                adShieldEnabled = adShieldEnabled
            )
            items.addAll(parsed)
            plugins.add(
                ExtensionPluginEntity(
                    id = defaultPluginId,
                    repoId = repoId,
                    name = "$repoName Provider",
                    version = "v${root.optString("version", "1.0")}",
                    author = author,
                    language = root.optString("language", "MULTI").uppercase(),
                    category = root.optString("category", "Movies & Streams"),
                    description = description,
                    catalogUrl = repoUrl,
                    supportedFormats = "HLS • DASH • MP4 • SRT/VTT",
                    isInstalled = true,
                    isEnabled = true,
                    itemCount = parsed.size,
                    priority = 0,
                    isBuiltIn = false
                )
            )
        }

        val pluginsArray = root.optJSONArray("plugins")
        if (pluginsArray != null) {
            for (i in 0 until pluginsArray.length()) {
                val pObj = pluginsArray.optJSONObject(i) ?: continue
                val pName = pObj.optString("name", "Plugin ${i + 1}")
                val pId = "${repoId}_p_$i"
                val feedUrl = pObj.optString("catalogUrl").ifBlank { pObj.optString("url") }
                val inlineItems = pObj.optJSONArray("items")

                val pItems = when {
                    inlineItems != null -> parseItemsArray(
                        inlineItems, pId, pName, repoId, adShieldEnabled
                    )
                    feedUrl.isNotBlank() && isSafeStreamUrl(feedUrl, adShieldEnabled) ->
                        fetchCatalogItemsFromUrl(feedUrl, pId, pName, repoId, adShieldEnabled)
                    else -> emptyList()
                }
                items.addAll(pItems)
                plugins.add(
                    ExtensionPluginEntity(
                        id = pId,
                        repoId = repoId,
                        name = pName,
                        version = "v${pObj.optString("version", "1.0")}",
                        author = pObj.optString("author", author),
                        language = pObj.optString("language", "MULTI").uppercase(),
                        category = pObj.optString("category", "Movies"),
                        description = pObj.optString("description", "JSON streaming plugin"),
                        catalogUrl = feedUrl.ifBlank { repoUrl },
                        supportedFormats = "HLS • DASH • MP4",
                        isInstalled = true,
                        isEnabled = true,
                        itemCount = pItems.size,
                        priority = i,
                        isBuiltIn = false
                    )
                )
            }
        }

        val notice = "Imported ${plugins.size} plugin(s) with ${items.size} streams."
        val repo = CloudRepoEntity(
            id = repoId,
            name = repoName,
            url = repoUrl,
            description = description,
            author = author,
            isOfficial = false,
            isEnabled = true,
            pluginCount = plugins.size,
            lastSyncedAt = System.currentTimeMillis(),
            statusMessage = notice
        )
        return ParsedRepoBundle(repo, plugins, items, notice)
    }

    private fun parseJsonArrayFeed(
        repoId: String,
        repoUrl: String,
        customName: String?,
        array: JSONArray,
        adShieldEnabled: Boolean
    ): ParsedRepoBundle {
        val repoName = customName?.takeIf { it.isNotBlank() } ?: "Custom JSON Feed"
        val pluginId = "${repoId}_feed"
        val items = parseItemsArray(array, pluginId, repoName, repoId, adShieldEnabled)
        val plugin = ExtensionPluginEntity(
            id = pluginId,
            repoId = repoId,
            name = repoName,
            version = "v1.0",
            author = "Custom Feed",
            language = "MULTI",
            category = "Movies",
            description = "Declarative JSON stream catalog",
            catalogUrl = repoUrl,
            supportedFormats = "HLS • MP4 • SRT/VTT",
            isInstalled = true,
            isEnabled = true,
            itemCount = items.size,
            priority = 0,
            isBuiltIn = false
        )
        val notice = "Imported ${items.size} streams from JSON feed."
        val repo = CloudRepoEntity(
            id = repoId,
            name = repoName,
            url = repoUrl,
            description = "Custom JSON media feed",
            author = "Custom",
            isOfficial = false,
            isEnabled = true,
            pluginCount = 1,
            lastSyncedAt = System.currentTimeMillis(),
            statusMessage = notice
        )
        return ParsedRepoBundle(repo, listOf(plugin), items, notice)
    }

    private fun parseM3uPlaylist(
        repoId: String,
        repoUrl: String,
        customName: String?,
        rawM3u: String,
        adShieldEnabled: Boolean
    ): ParsedRepoBundle {
        val repoName = customName?.takeIf { it.isNotBlank() } ?: "M3U Cloud Playlist"
        val pluginId = "${repoId}_m3u"
        val lines = rawM3u.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val items = mutableListOf<CatalogMediaItem>()

        var pendingTitle = "Stream"
        var pendingGroup = "Playlist"
        var pendingLogo = ""
        val pendingHeaders = mutableMapOf<String, String>()
        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pendingTitle = line.substringAfterLast(",", "Untitled Stream").trim()
                    pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
                    pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1).orEmpty()
                        .ifBlank { "Streams" }
                }

                line.startsWith("#EXTVLCOPT:http-referrer=", ignoreCase = true) -> {
                    pendingHeaders["Referer"] = line.substringAfter("=").trim()
                }

                line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true) -> {
                    pendingHeaders["User-Agent"] = line.substringAfter("=").trim()
                }

                !line.startsWith("#") -> {
                    if (isSafeStreamUrl(line, adShieldEnabled)) {
                        val format = guessStreamFormat(line)
                        val idx = items.size
                        items.add(
                            CatalogMediaItem(
                                id = "${pluginId}_item_$idx",
                                pluginId = pluginId,
                                pluginName = repoName,
                                repoId = repoId,
                                title = pendingTitle,
                                year = 2025,
                                durationMinutes = 90,
                                rating = 8.0f,
                                genres = listOf(pendingGroup),
                                synopsis = "Ad-free M3U stream imported from $repoName ($pendingGroup).",
                                posterUrl = pendingLogo,
                                backdropUrl = pendingLogo,
                                qualityBadge = format,
                                language = pendingGroup,
                                sources = listOf(
                                    StreamSource(
                                        label = "Primary $format",
                                        url = line,
                                        quality = "HD",
                                        format = format,
                                        headers = pendingHeaders.toMap()
                                    )
                                ),
                                subtitles = emptyList(),
                                mediaType = "channel"
                            )
                        )
                    }
                    pendingHeaders.clear()
                }
            }
        }

        val plugin = ExtensionPluginEntity(
            id = pluginId,
            repoId = repoId,
            name = repoName,
            version = "M3U",
            author = "M3U Playlist",
            language = "MULTI",
            category = "Playlist • Categories",
            description = "Parsed M3U/M3U8 playlist with EXTVLCOPT headers & Ad-Shield filtering",
            catalogUrl = repoUrl,
            supportedFormats = "HLS • MP4 • MPEG-TS",
            isInstalled = true,
            isEnabled = true,
            itemCount = items.size,
            priority = 0,
            isBuiltIn = false
        )
        val notice = "Imported ${items.size} clean streams from M3U playlist."
        val repo = CloudRepoEntity(
            id = repoId,
            name = repoName,
            url = repoUrl,
            description = "M3U/M3U8 Streaming Playlist Library",
            author = "Playlist",
            sourceType = "M3U_PLAYLIST",
            isOfficial = false,
            isEnabled = true,
            pluginCount = 1,
            lastSyncedAt = System.currentTimeMillis(),
            statusMessage = notice
        )
        return ParsedRepoBundle(repo, listOf(plugin), items, notice)
    }

    private suspend fun fetchCatalogItemsFromUrl(
        catalogUrl: String,
        pluginId: String,
        pluginName: String,
        repoId: String,
        adShieldEnabled: Boolean
    ): List<CatalogMediaItem> {
        val raw = fetchRawText(catalogUrl).getOrNull()?.trim() ?: return emptyList()
        return when {
            raw.startsWith("[") -> runCatching {
                parseItemsArray(JSONArray(raw), pluginId, pluginName, repoId, adShieldEnabled)
            }.getOrDefault(emptyList())

            raw.startsWith("{") -> runCatching {
                val root = JSONObject(raw)
                val arr = root.optJSONArray("items") ?: root.optJSONArray("movies") ?: JSONArray()
                parseItemsArray(arr, pluginId, pluginName, repoId, adShieldEnabled)
            }.getOrDefault(emptyList())

            else -> emptyList()
        }
    }

    private fun parseItemsArray(
        array: JSONArray,
        pluginId: String,
        pluginName: String,
        repoId: String,
        adShieldEnabled: Boolean
    ): List<CatalogMediaItem> {
        val result = mutableListOf<CatalogMediaItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val title = obj.optString("title").ifBlank { obj.optString("name") }.trim()
            if (title.isEmpty()) continue

            val sources = mutableListOf<StreamSource>()
            val streamsArr = obj.optJSONArray("streams") ?: obj.optJSONArray("sources")
            if (streamsArr != null) {
                for (s in 0 until streamsArr.length()) {
                    val sObj = streamsArr.optJSONObject(s) ?: continue
                    val streamUrl = sObj.optString("url").trim()
                    if (!isSafeStreamUrl(streamUrl, adShieldEnabled)) continue
                    val headers = mutableMapOf<String, String>()
                    sObj.optJSONObject("headers")?.let { hObj ->
                        val keys = hObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            headers[k] = hObj.optString(k)
                        }
                    }
                    sources.add(
                        StreamSource(
                            label = sObj.optString("label", "Server ${s + 1}"),
                            url = streamUrl,
                            quality = sObj.optString("quality", "1080p"),
                            format = sObj.optString("format", guessStreamFormat(streamUrl)),
                            audioLanguage = sObj.optString("audio", "Original"),
                            headers = headers
                        )
                    )
                }
            }
            val singleUrl = obj.optString("streamUrl").ifBlank { obj.optString("url") }.trim()
            if (sources.isEmpty() && isSafeStreamUrl(singleUrl, adShieldEnabled)) {
                sources.add(
                    StreamSource(
                        label = "Direct Stream",
                        url = singleUrl,
                        quality = obj.optString("quality", "1080p"),
                        format = guessStreamFormat(singleUrl)
                    )
                )
            }
            if (sources.isEmpty()) continue

            val subtitles = mutableListOf<SubtitleTrack>()
            val subsArr = obj.optJSONArray("subtitles")
            if (subsArr != null) {
                for (k in 0 until subsArr.length()) {
                    val subObj = subsArr.optJSONObject(k) ?: continue
                    val subUrl = subObj.optString("url").trim()
                    if (!isSafeStreamUrl(subUrl, adShieldEnabled)) continue
                    subtitles.add(
                        SubtitleTrack(
                            id = "${pluginId}_${i}_sub_$k",
                            label = subObj.optString("label", "Subtitle ${k + 1}"),
                            language = subObj.optString("language", "en"),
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

            val genres = mutableListOf<String>()
            obj.optJSONArray("genres")?.let { gArr ->
                for (g in 0 until gArr.length()) {
                    gArr.optString(g).takeIf(String::isNotBlank)?.let(genres::add)
                }
            }
            if (genres.isEmpty()) genres.add("Cinema")

            result.add(
                CatalogMediaItem(
                    id = obj.optString("id").ifBlank { "${pluginId}_m_$i" },
                    pluginId = pluginId,
                    pluginName = pluginName,
                    repoId = repoId,
                    title = title,
                    year = obj.optInt("year", 2024),
                    durationMinutes = obj.optInt("durationMinutes", 95),
                    rating = obj.optDouble("rating", 8.2).toFloat(),
                    genres = genres,
                    synopsis = obj.optString(
                        "synopsis",
                        obj.optString("description", "Ad-free stream delivered via $pluginName.")
                    ),
                    posterUrl = obj.optString("posterUrl").ifBlank { obj.optString("poster") },
                    backdropUrl = obj.optString("backdropUrl").ifBlank { obj.optString("backdrop") },
                    qualityBadge = sources.firstOrNull()?.quality ?: "HD",
                    language = obj.optString("language", "English"),
                    sources = sources,
                    subtitles = subtitles,
                    isFeatured = obj.optBoolean("featured", i == 0)
                )
            )
        }
        return result
    }

    fun guessStreamFormat(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains(".m3u8") || lower.contains("hls") -> "HLS"
            lower.contains(".mpd") || lower.contains("dash") -> "DASH"
            lower.contains(".mkv") -> "MKV"
            lower.contains(".webm") -> "WEBM"
            else -> "MP4"
        }
    }
}
