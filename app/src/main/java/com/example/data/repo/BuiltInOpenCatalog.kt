package com.example.data.repo

import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.data.model.CatalogMediaItem
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack

/**
 * Verified Creative Commons & Open-Source Cinema streams hosted on reliable global HTTPS CDNs
 * (Blender Open Movies, Unified Streaming, Akamai/Bitmovin, Mux, Google Cloud Storage).
 * Includes real HLS adaptive playlists, MP4 fallbacks, and built-in SRT subtitles so the user can
 * test hardware acceleration, subtitle styling, sync delay, and extension management immediately.
 */
object BuiltInOpenCatalog {

    const val REPO_OPEN_CINEMA_ID = "official_open_cinema"
    const val REPO_SHOWCASE_HLS_ID = "official_hls_showcase"

    const val PLUGIN_BLENDER_ID = "plugin_blender_cinema"
    const val PLUGIN_SCIFI_VAULT_ID = "plugin_scifi_vault"
    const val PLUGIN_HLS_ULTRA_ID = "plugin_hls_ultra"

    fun seedRepos(): List<CloudRepoEntity> = listOf(
        CloudRepoEntity(
            id = REPO_OPEN_CINEMA_ID,
            name = "Open Cinema Hub",
            url = "https://open-cinema.cloudcine.org/repo.json",
            description = "Ad-free Blender Foundation open movies & Creative Commons cinema in 1080p HLS & MP4.",
            author = "CloudCine Core",
            isOfficial = true,
            isEnabled = true,
            pluginCount = 2,
            statusMessage = "Verified • Ad-Free • 2 Plugins"
        ),
        CloudRepoEntity(
            id = REPO_SHOWCASE_HLS_ID,
            name = "Adaptive HLS & HDR Lab",
            url = "https://hls-lab.cloudcine.org/repo.json",
            description = "Multi-bitrate adaptive HLS/fMP4 showcase streams for testing HW MediaCodec decoding & audio tracks.",
            author = "Open Streaming Lab",
            isOfficial = true,
            isEnabled = true,
            pluginCount = 1,
            statusMessage = "Verified • Adaptive HLS"
        )
    )

    fun seedPlugins(): List<ExtensionPluginEntity> = listOf(
        ExtensionPluginEntity(
            id = PLUGIN_BLENDER_ID,
            repoId = REPO_OPEN_CINEMA_ID,
            name = "Blender Open Cinema",
            version = "v2.4.0",
            author = "Blender Foundation",
            language = "MULTI",
            category = "Movies • Animation • Sci-Fi",
            description = "Full-length open cinema shorts with adaptive HLS, 1080p MP4 mirrors & custom SRT subtitles.",
            catalogUrl = "https://open-cinema.cloudcine.org/blender.json",
            supportedFormats = "HLS • MP4 • SRT",
            isInstalled = true,
            isEnabled = true,
            itemCount = 4,
            priority = 0,
            isBuiltIn = true
        ),
        ExtensionPluginEntity(
            id = PLUGIN_SCIFI_VAULT_ID,
            repoId = REPO_OPEN_CINEMA_ID,
            name = "Action & Adventure Vault",
            version = "v1.8.2",
            author = "Open Media Collective",
            language = "EN / HI",
            category = "Action • Documentary",
            description = "High-motion adventure & documentary streams tuned for smooth 60fps hardware decoding.",
            catalogUrl = "https://open-cinema.cloudcine.org/adventure.json",
            supportedFormats = "HLS • MP4",
            isInstalled = true,
            isEnabled = true,
            itemCount = 2,
            priority = 1,
            isBuiltIn = true
        ),
        ExtensionPluginEntity(
            id = PLUGIN_HLS_ULTRA_ID,
            repoId = REPO_SHOWCASE_HLS_ID,
            name = "Ultra Adaptive fMP4",
            version = "v1.3.0",
            author = "Streaming Standards",
            language = "MULTI",
            category = "4K / Adaptive Test",
            description = "Multi-track HLS & fMP4 reference streams with embedded closed captions & multi-audio tracks.",
            catalogUrl = "https://hls-lab.cloudcine.org/ultra.json",
            supportedFormats = "HLS fMP4 • Multi-Audio",
            isInstalled = true,
            isEnabled = false,
            itemCount = 1,
            priority = 2,
            isBuiltIn = true
        )
    )

    fun seedMediaItems(): List<CatalogMediaItem> = listOf(
        CatalogMediaItem(
            id = "movie_tears_of_steel",
            pluginId = PLUGIN_BLENDER_ID,
            pluginName = "Blender Open Cinema",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Tears of Steel",
            year = 2012,
            durationMinutes = 12,
            rating = 8.4f,
            genres = listOf("Sci-Fi", "Action", "Cyberpunk"),
            synopsis = "In a dystopian future Amsterdam, a small band of warriors and scientists gather at the Oude Kerk to stage a desperate gamble — recreating a pivotal memory to stop a relentless robotic uprising.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
            qualityBadge = "1080p HLS",
            language = "English • Multi Sub",
            isFeatured = true,
            sources = listOf(
                StreamSource(
                    label = "Unified CDN • Adaptive HLS",
                    url = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
                    quality = "1080p Adaptive",
                    format = "HLS",
                    audioLanguage = "English 5.1"
                ),
                StreamSource(
                    label = "Google Cloud • Direct MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    quality = "720p HD",
                    format = "MP4",
                    audioLanguage = "English Stereo"
                )
            ),
            subtitles = listOf(
                SubtitleTrack(
                    id = "sub_tos_en",
                    label = "English (CC • Built-in SRT)",
                    language = "en",
                    mimeType = "application/x-subrip",
                    inlineSrt = TEARS_OF_STEEL_EN_SRT
                ),
                SubtitleTrack(
                    id = "sub_tos_hi",
                    label = "Hinglish / Hindi Style (Built-in SRT)",
                    language = "hi",
                    mimeType = "application/x-subrip",
                    inlineSrt = TEARS_OF_STEEL_HI_SRT
                )
            )
        ),
        CatalogMediaItem(
            id = "movie_sintel",
            pluginId = PLUGIN_BLENDER_ID,
            pluginName = "Blender Open Cinema",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Sintel",
            year = 2010,
            durationMinutes = 15,
            rating = 8.9f,
            genres = listOf("Fantasy", "Adventure", "Animation"),
            synopsis = "A lone wanderer named Sintel searches across frozen peaks and ancient cities for Scales, a baby dragon she once rescued and raised — uncovering a heartbreaking truth at the journey's end.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
            qualityBadge = "1080p HLS",
            language = "English • Multi Audio",
            isFeatured = true,
            sources = listOf(
                StreamSource(
                    label = "Akamai Edge • Adaptive HLS",
                    url = "https://bitdash-a.akamaihd.net/content/sintel/hls/playlist.m3u8",
                    quality = "1080p Adaptive",
                    format = "HLS",
                    audioLanguage = "Multi-Track"
                ),
                StreamSource(
                    label = "Google Cloud • Direct MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    quality = "720p HD",
                    format = "MP4",
                    audioLanguage = "English"
                )
            ),
            subtitles = listOf(
                SubtitleTrack(
                    id = "sub_sintel_en",
                    label = "English (Built-in SRT)",
                    language = "en",
                    mimeType = "application/x-subrip",
                    inlineSrt = SINTEL_EN_SRT
                ),
                SubtitleTrack(
                    id = "sub_sintel_hi",
                    label = "Hinglish (Built-in SRT)",
                    language = "hi",
                    mimeType = "application/x-subrip",
                    inlineSrt = SINTEL_HI_SRT
                )
            )
        ),
        CatalogMediaItem(
            id = "movie_big_buck_bunny",
            pluginId = PLUGIN_BLENDER_ID,
            pluginName = "Blender Open Cinema",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Big Buck Bunny",
            year = 2008,
            durationMinutes = 10,
            rating = 8.3f,
            genres = listOf("Animation", "Comedy", "Family"),
            synopsis = "A gentle giant rabbit's peaceful forest morning turns into an ingenious comic showdown when three mischievous rodents push his patience too far.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
            qualityBadge = "1080p HLS",
            language = "Universal",
            isFeatured = true,
            sources = listOf(
                StreamSource(
                    label = "Mux Global • 1080p HLS",
                    url = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
                    quality = "1080p Adaptive",
                    format = "HLS",
                    audioLanguage = "Stereo"
                ),
                StreamSource(
                    label = "Google Cloud • Direct MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    quality = "720p HD",
                    format = "MP4",
                    audioLanguage = "Stereo"
                )
            ),
            subtitles = listOf(
                SubtitleTrack(
                    id = "sub_bbb_en",
                    label = "English Commentary (Built-in SRT)",
                    language = "en",
                    mimeType = "application/x-subrip",
                    inlineSrt = BBB_EN_SRT
                )
            )
        ),
        CatalogMediaItem(
            id = "movie_elephants_dream",
            pluginId = PLUGIN_BLENDER_ID,
            pluginName = "Blender Open Cinema",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Elephants Dream",
            year = 2006,
            durationMinutes = 11,
            rating = 7.9f,
            genres = listOf("Sci-Fi", "Mystery", "Animation"),
            synopsis = "Inside an endless surreal mechanical world, Proog attempts to guide young Emo through the twisting corridors of the Machine — only to discover they perceive reality very differently.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
            qualityBadge = "HD MP4",
            language = "English",
            isFeatured = false,
            sources = listOf(
                StreamSource(
                    label = "Google Cloud • Direct MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    quality = "720p HD",
                    format = "MP4",
                    audioLanguage = "English"
                )
            ),
            subtitles = listOf(
                SubtitleTrack(
                    id = "sub_ed_en",
                    label = "English (Built-in SRT)",
                    language = "en",
                    mimeType = "application/x-subrip",
                    inlineSrt = ELEPHANTS_DREAM_EN_SRT
                )
            )
        ),
        CatalogMediaItem(
            id = "movie_urban_parkour",
            pluginId = PLUGIN_SCIFI_VAULT_ID,
            pluginName = "Action & Adventure Vault",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Skyline Freerunners",
            year = 2021,
            durationMinutes = 4,
            rating = 8.1f,
            genres = listOf("Action", "Documentary"),
            synopsis = "High-frame-rate rooftop freerunning cinematography designed to showcase smooth hardware-accelerated motion clarity and zero-buffer adaptive HLS streaming.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
            qualityBadge = "1080p HLS",
            language = "Original",
            isFeatured = false,
            sources = listOf(
                StreamSource(
                    label = "Akamai Edge • Adaptive HLS",
                    url = "https://bitdash-a.akamaihd.net/content/MI201109210084_1/m3u8s/f08e80da-bf1d-4e3d-8899-f0f6155f6efa.m3u8",
                    quality = "1080p Adaptive",
                    format = "HLS",
                    audioLanguage = "Stereo"
                )
            ),
            subtitles = emptyList()
        ),
        CatalogMediaItem(
            id = "movie_mountain_drive",
            pluginId = PLUGIN_SCIFI_VAULT_ID,
            pluginName = "Action & Adventure Vault",
            repoId = REPO_OPEN_CINEMA_ID,
            title = "Alpine Horizon: Wild Trails",
            year = 2022,
            durationMinutes = 9,
            rating = 7.8f,
            genres = listOf("Documentary", "Adventure"),
            synopsis = "Sweeping mountain pass visuals and off-road exploration captured in crisp wide-format HD with balanced natural soundscapes.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/SubaruOutbackOnStreetAndDirt.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/SubaruOutbackOnStreetAndDirt.jpg",
            qualityBadge = "HD MP4",
            language = "English",
            isFeatured = false,
            sources = listOf(
                StreamSource(
                    label = "Google Cloud • Direct MP4",
                    url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
                    quality = "720p HD",
                    format = "MP4",
                    audioLanguage = "English"
                )
            ),
            subtitles = emptyList()
        ),
        CatalogMediaItem(
            id = "movie_bipbop_fmp4",
            pluginId = PLUGIN_HLS_ULTRA_ID,
            pluginName = "Ultra Adaptive fMP4",
            repoId = REPO_SHOWCASE_HLS_ID,
            title = "fMP4 Adaptive Cinema Reference",
            year = 2024,
            durationMinutes = 30,
            rating = 8.5f,
            genres = listOf("Tech Showcase", "Multi-Track"),
            synopsis = "Reference fragmented-MP4 HLS stream featuring multi-angle video renditions, embedded CEA/WebVTT captions, and switchable audio tracks for hardware decoder validation.",
            posterUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
            backdropUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
            qualityBadge = "fMP4 HLS",
            language = "Multi-Track",
            isFeatured = false,
            sources = listOf(
                StreamSource(
                    label = "Apple CDN • fMP4 Master HLS",
                    url = "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8",
                    quality = "1080p fMP4",
                    format = "HLS",
                    audioLanguage = "Multi-Audio"
                )
            ),
            subtitles = emptyList()
        )
    )

    private val TEARS_OF_STEEL_EN_SRT = """
        1
        00:00:02,000 --> 00:00:07,500
        [CloudCine Zero-Ad Engine • Hardware Acceleration Active]

        2
        00:00:08,500 --> 00:00:14,000
        Amsterdam, 40 years after the robotic singularity...

        3
        00:00:15,200 --> 00:00:21,500
        "You're a jerk, Thom." — "Celia, wait! Look at the bridge!"

        4
        00:00:23,000 --> 00:00:30,000
        One broken memory started the war. One chance remains to rewrite it.

        5
        00:00:32,000 --> 00:00:40,000
        Tip: Tap the CC button anytime to adjust subtitle size, color, outline, or sync delay!
    """.trimIndent()

    private val TEARS_OF_STEEL_HI_SRT = """
        1
        00:00:02,000 --> 00:00:07,500
        [CloudCine Ad-Free Cinema • Hardware Decoder Chalu Hai]

        2
        00:00:08,500 --> 00:00:14,000
        Amsterdam, 40 saal baad — jab machines ne shehar par kabza kar liya...

        3
        00:00:15,200 --> 00:00:21,500
        "Thom, ruko! Kya tumhe yaad hai us din bridge par kya hua tha?"

        4
        00:00:23,000 --> 00:00:30,000
        Ek tooti hui yaad ne jung shuru ki — ab usse badalne ka aakhri mauka hai.

        5
        00:00:32,000 --> 00:00:40,000
        Tip: Subtitle ka size, color aur timing delay aap CC icon se live badal sakte hain!
    """.trimIndent()

    private val SINTEL_EN_SRT = """
        1
        00:00:03,000 --> 00:00:09,000
        [Wind howling across the frozen mountain ridge]

        2
        00:00:11,000 --> 00:00:18,000
        Through blizzards and silence, Sintel climbs toward the Shaman's hut.

        3
        00:00:20,000 --> 00:00:27,000
        "You have traveled far, child. What is it that you seek?"

        4
        00:00:29,000 --> 00:00:37,000
        "A dragon... small, wounded wing. I called him Scales."
    """.trimIndent()

    private val SINTEL_HI_SRT = """
        1
        00:00:03,000 --> 00:00:09,000
        [Barfeele pahadon par tez hawa chal rahi hai]

        2
        00:00:11,000 --> 00:00:18,000
        Toofan aur sannate ke beech, Sintel apne safar par aage badhti hai.

        3
        00:00:20,000 --> 00:00:27,000
        "Tum bahut door se aayi ho... akhir tum kiski talaash mein ho?"

        4
        00:00:29,000 --> 00:00:37,000
        "Ek chhota dragon... jiska pankh ghayal tha. Maine usse Scales naam diya."
    """.trimIndent()

    private val BBB_EN_SRT = """
        1
        00:00:02,500 --> 00:00:08,000
        [Morning birds singing in the sunlit meadow]

        2
        00:00:10,000 --> 00:00:16,500
        A peaceful morning begins for Big Buck Bunny...

        3
        00:00:18,000 --> 00:00:25,000
        Enjoy smooth, zero-ad 1080p streaming with swipe volume & brightness controls.
    """.trimIndent()

    private val ELEPHANTS_DREAM_EN_SRT = """
        1
        00:00:03,000 --> 00:00:09,500
        [Metallic echoes reverberate through the colossal Machine]

        2
        00:00:12,000 --> 00:00:19,000
        "Emo! Close your eyes... listen to the rhythm of the gears."

        3
        00:00:21,000 --> 00:00:28,000
        "I don't see anything here, Proog. Nothing is real."
    """.trimIndent()
}
