package com.example.data.model

import com.squareup.moshi.JsonClass

enum class DecoderMode(val label: String, val shortTag: String, val description: String) {
    AUTO_HW_PREFERRED(
        label = "Auto (HW Preferred)",
        shortTag = "HW+",
        description = "Uses hardware MediaCodec acceleration with seamless software fallback"
    ),
    HARDWARE_ONLY(
        label = "Hardware Accelerated",
        shortTag = "HW",
        description = "Prioritizes dedicated GPU/VPU video decoders for smooth low-battery playback"
    ),
    SOFTWARE_FALLBACK(
        label = "Software Decoder",
        shortTag = "SW",
        description = "Forces CPU software decoding for non-standard codecs or tricky containers"
    )
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Stretch"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class SubtitleEdgeStyle(val label: String) {
    OUTLINE("Crisp Outline"),
    DROP_SHADOW("Cinema Shadow"),
    NONE("Clean Flat")
}

data class SubtitleStylePrefs(
    val fontSizeSp: Float = 20f,
    val textColorHex: Long = 0xFFFFFFFFL,
    val backgroundAlpha: Float = 0.55f,
    val edgeStyle: SubtitleEdgeStyle = SubtitleEdgeStyle.OUTLINE,
    val bottomPaddingDp: Float = 38f,
    val syncOffsetMs: Long = 0L,
    val boldText: Boolean = false
)

data class PlayerPrefs(
    val decoderMode: DecoderMode = DecoderMode.AUTO_HW_PREFERRED,
    val defaultAspectRatio: AspectRatioMode = AspectRatioMode.FIT,
    val doubleTapSeekSeconds: Int = 10,
    val autoLandscapeFullscreen: Boolean = true,
    val adShieldEnabled: Boolean = true,
    val showTelemetryHud: Boolean = false,
    val subtitleStyle: SubtitleStylePrefs = SubtitleStylePrefs()
)

@JsonClass(generateAdapter = true)
data class StreamSource(
    val label: String,
    val url: String,
    val quality: String = "1080p",
    val format: String = "HLS",
    val audioLanguage: String = "Original",
    val headers: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SubtitleTrack(
    val id: String,
    val label: String,
    val language: String = "en",
    val url: String = "",
    val mimeType: String = "text/vtt",
    val inlineSrt: String? = null,
    val isLocal: Boolean = false
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class CatalogMediaItem(
    val id: String,
    val pluginId: String,
    val pluginName: String,
    val repoId: String,
    val title: String,
    val year: Int,
    val durationMinutes: Int,
    val rating: Float,
    val genres: List<String>,
    val synopsis: String,
    val posterUrl: String,
    val backdropUrl: String,
    val qualityBadge: String,
    val language: String,
    val sources: List<StreamSource>,
    val subtitles: List<SubtitleTrack>,
    val isFeatured: Boolean = false,
    val mediaType: String = "movie",
    val addonBaseUrl: String = "",
    val externalId: String = ""
)

data class DecoderTelemetry(
    val videoDecoderName: String = "Initializing...",
    val isHardwareAccelerated: Boolean = true,
    val resolution: String = "--",
    val frameRate: String = "--",
    val audioCodec: String = "--",
    val streamFormat: String = "--",
    val bufferedPercent: Int = 0
)
