package com.example.ui.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.data.model.AspectRatioMode
import com.example.data.model.DecoderMode
import com.example.data.model.StreamSource
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

data class AudioTrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
object CinemaPlayerEngine {

    private val sharedOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun buildExoPlayer(
        context: Context,
        decoderMode: DecoderMode,
        headers: Map<String, String>
    ): ExoPlayer {
        val codecSelector = createMediaCodecSelector(decoderMode)

        val renderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setMediaCodecSelector(codecSelector)

        val okHttpFactory = OkHttpDataSource.Factory(sharedOkHttpClient).apply {
            val defaultHeaders = mutableMapOf(
                "User-Agent" to "CloudCine/1.0 (Android; Media3)"
            )
            defaultHeaders.putAll(headers)
            setDefaultRequestProperties(defaultHeaders)
        }

        val dataSourceFactory = DefaultDataSource.Factory(context, okHttpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 55_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun buildMediaItem(source: StreamSource): MediaItem {
        return MediaItem.Builder()
            .setUri(source.url)
            .build()
    }

    fun isHardwareDecoderName(name: String): Boolean {
        val lower = name.lowercase()
        val isSoftware = lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains("sw") ||
            lower.contains("ffmpeg")
        return !isSoftware
    }

    fun toResizeMode(mode: AspectRatioMode): Int = when (mode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
        AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
    }

    fun extractAudioTracks(player: ExoPlayer): List<AudioTrackOption> {
        val result = mutableListOf<AudioTrackOption>()
        val groups = player.currentTracks.groups
        for (groupIdx in 0 until groups.size) {
            val group = groups[groupIdx]
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (trackIdx in 0 until group.length) {
                    val format = group.getTrackFormat(trackIdx)
                    val lang = format.language?.uppercase() ?: "UND"
                    val labelPart = format.label?.takeIf { it.isNotBlank() } ?: lang
                    val channels = if (format.channelCount > 0) " • ${format.channelCount}ch" else ""
                    result.add(
                        AudioTrackOption(
                            groupIndex = groupIdx,
                            trackIndex = trackIdx,
                            label = "$labelPart$channels",
                            isSelected = group.isTrackSelected(trackIdx)
                        )
                    )
                }
            }
        }
        return result
    }

    fun selectAudioTrack(player: ExoPlayer, option: AudioTrackOption) {
        val groups = player.currentTracks.groups
        if (option.groupIndex !in 0 until groups.size) return
        val group = groups[option.groupIndex]
        val override = TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(override)
            .build()
    }

    private fun createMediaCodecSelector(mode: DecoderMode): MediaCodecSelector {
        return MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
            val allCodecs: List<MediaCodecInfo> = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            when (mode) {
                DecoderMode.AUTO_HW_PREFERRED -> allCodecs
                DecoderMode.HARDWARE_ONLY -> {
                    val hw = allCodecs.filter { it.hardwareAccelerated }
                    val rest = allCodecs.filterNot { it.hardwareAccelerated }
                    hw + rest
                }
                DecoderMode.SOFTWARE_FALLBACK -> {
                    val sw = allCodecs.filter { it.softwareOnly || !isHardwareDecoderName(it.name) }
                    val rest = allCodecs.filterNot { it.softwareOnly || !isHardwareDecoderName(it.name) }
                    sw + rest
                }
            }
        }
    }
}
