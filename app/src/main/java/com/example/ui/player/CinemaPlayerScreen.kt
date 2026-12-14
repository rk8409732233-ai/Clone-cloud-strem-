package com.example.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.ui.PlayerView
import com.example.data.model.AspectRatioMode
import com.example.data.model.DecoderMode
import com.example.data.model.DecoderTelemetry
import com.example.data.model.PlayerPrefs
import com.example.data.model.SubtitleCue
import com.example.data.model.SubtitleStylePrefs
import com.example.data.model.SubtitleTrack
import com.example.data.subtitle.SubtitleParser
import com.example.ui.PlaybackSession
import com.example.ui.components.MonoBadge
import com.example.ui.components.StyledSubtitleText
import com.example.ui.components.SubtitleStudioControls
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.VerifiedEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.abs

private enum class PlayerSheetType {
    NONE, SOURCES, SUBTITLES, AUDIO_SPEED
}

private enum class GestureHudType {
    NONE, BRIGHTNESS, VOLUME, SEEK
}

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CinemaPlayerScreen(
    session: PlaybackSession,
    playerPrefs: PlayerPrefs,
    fetchSubtitleText: suspend (url: String, headers: Map<String, String>) -> Result<String>,
    onUpdateDecoderMode: (DecoderMode) -> Unit,
    onUpdateSubtitleStyle: (SubtitleStylePrefs) -> Unit,
    onSaveProgress: (sourceUrl: String, positionMs: Long, durationMs: Long) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val coroutineScope = rememberCoroutineScope()

    var currentSourceIndex by remember(session.mediaId) { mutableIntStateOf(session.initialSourceIndex) }
    val currentSource = session.sources.getOrElse(currentSourceIndex) { session.sources.first() }

    var activeDecoderMode by remember { mutableStateOf(playerPrefs.decoderMode) }
    var aspectRatioMode by remember { mutableStateOf(playerPrefs.defaultAspectRatio) }
    var isLandscape by remember { mutableStateOf(playerPrefs.autoLandscapeFullscreen) }
    var showTelemetry by remember { mutableStateOf(playerPrefs.showTelemetryHud) }
    var isLocked by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var activeSheet by remember { mutableStateOf(PlayerSheetType.NONE) }
    var showSubUrlDialog by remember { mutableStateOf(false) }

    // Playback state
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(session.initialPositionMs) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var telemetry by remember {
        mutableStateOf(
            DecoderTelemetry(
                isHardwareAccelerated = activeDecoderMode != DecoderMode.SOFTWARE_FALLBACK,
                streamFormat = currentSource.format
            )
        )
    }

    // Tracks & Subtitles state
    val subtitleTracks = remember(session.mediaId) {
        mutableStateListOf<SubtitleTrack>().apply { addAll(session.subtitles) }
    }
    var selectedSubtitleId by remember(session.mediaId) {
        mutableStateOf(session.subtitles.firstOrNull()?.id)
    }
    var parsedSubCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var embeddedSubtitleText by remember { mutableStateOf<String?>(null) }
    var audioTracks by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }

    // Gesture feedback HUD
    var gestureHudType by remember { mutableStateOf(GestureHudType.NONE) }
    var gestureHudValue by remember { mutableFloatStateOf(0.5f) }
    var seekPreviewDeltaMs by remember { mutableLongStateOf(0L) }
    var quickToast by remember { mutableStateOf<String?>(null) }

    // Keep track of resume position when switching source or decoder live
    var pendingSeekPositionMs by remember { mutableLongStateOf(session.initialPositionMs) }

    // Build ExoPlayer instance keyed by source + decoder mode so HW/SW switching is live & instant
    val exoPlayer = remember(currentSource.url, activeDecoderMode) {
        CinemaPlayerEngine.buildExoPlayer(
            context = context,
            decoderMode = activeDecoderMode,
            headers = currentSource.headers
        )
    }

    // Zero-permission SAF local subtitle picker inside player
    val localSubtitleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!contentText.isNullOrBlank()) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Subtitle"
                val track = SubtitleTrack(
                    id = "local_${UUID.randomUUID().toString().take(8)}",
                    label = "$fileName (Local)",
                    language = "local",
                    url = uri.toString(),
                    inlineSrt = contentText,
                    isLocal = true
                )
                subtitleTracks.add(track)
                selectedSubtitleId = track.id
                quickToast = "Loaded subtitle: $fileName"
            }
        }
    }

    // Immersive fullscreen + orientation + keep screen on lifecycle
    DisposableEffect(activity, isLandscape) {
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Restore default orientation when leaving the player completely
    DisposableEffect(Unit) {
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val exitPlayer: () -> Unit = {
        onSaveProgress(currentSource.url, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(0L))
        onClose()
    }

    BackHandler(onBack = {
        if (activeSheet != PlayerSheetType.NONE) {
            activeSheet = PlayerSheetType.NONE
        } else if (isLocked) {
            quickToast = "Controls locked — tap Unlock icon"
        } else {
            exitPlayer()
        }
    })

    // Configure & release ExoPlayer + attach Player & Analytics listeners
    DisposableEffect(exoPlayer) {
        playbackError = null
        isBuffering = true

        val playerListener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                    audioTracks = CinemaPlayerEngine.extractAudioTracks(exoPlayer)
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onTracksChanged(tracks: Tracks) {
                audioTracks = CinemaPlayerEngine.extractAudioTracks(exoPlayer)
            }

            override fun onCues(cueGroup: CueGroup) {
                val joined = cueGroup.cues
                    .mapNotNull { it.text?.toString()?.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("\n")
                embeddedSubtitleText = joined.ifBlank { null }
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = error.localizedMessage ?: "Unable to decode stream (${error.errorCodeName})"
                isBuffering = false
            }
        }

        val analyticsListener = object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long
            ) {
                telemetry = telemetry.copy(
                    videoDecoderName = decoderName,
                    isHardwareAccelerated = CinemaPlayerEngine.isHardwareDecoderName(decoderName)
                )
            }

            override fun onVideoInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?
            ) {
                val res = if (format.width > 0 && format.height > 0) {
                    "${format.width}×${format.height}"
                } else {
                    "--"
                }
                val fps = if (format.frameRate > 0f) {
                    "${format.frameRate.toInt()} fps"
                } else {
                    "--"
                }
                telemetry = telemetry.copy(
                    resolution = res,
                    frameRate = fps,
                    streamFormat = currentSource.format
                )
            }

            override fun onAudioInputFormatChanged(
                eventTime: AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: DecoderReuseEvaluation?
            ) {
                telemetry = telemetry.copy(
                    audioCodec = format.codecs ?: format.sampleMimeType?.substringAfter('/')?.uppercase() ?: "AAC"
                )
            }
        }

        exoPlayer.addListener(playerListener)
        exoPlayer.addAnalyticsListener(analyticsListener)
        exoPlayer.setMediaItem(CinemaPlayerEngine.buildMediaItem(currentSource))
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        if (pendingSeekPositionMs > 0L) {
            exoPlayer.seekTo(pendingSeekPositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true

        onDispose {
            pendingSeekPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            onSaveProgress(currentSource.url, pendingSeekPositionMs, exoPlayer.duration.coerceAtLeast(0L))
            exoPlayer.removeListener(playerListener)
            exoPlayer.removeAnalyticsListener(analyticsListener)
            exoPlayer.release()
        }
    }

    // Load & parse selected subtitle track (inline SRT, local SAF file, or remote URL)
    LaunchedEffect(selectedSubtitleId, subtitleTracks.size) {
        val selected = subtitleTracks.firstOrNull { it.id == selectedSubtitleId }
        if (selected == null) {
            parsedSubCues = emptyList()
        } else if (!selected.inlineSrt.isNullOrBlank()) {
            parsedSubCues = SubtitleParser.parse(selected.inlineSrt)
        } else if (selected.url.startsWith("http", true)) {
            val fetched = fetchSubtitleText(selected.url, currentSource.headers)
            parsedSubCues = fetched.getOrNull()?.let { SubtitleParser.parse(it) }.orEmpty()
        } else {
            parsedSubCues = emptyList()
        }
    }

    // Live position & subtitle tick + periodic progress persistence
    LaunchedEffect(exoPlayer) {
        var saveCounter = 0
        while (true) {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            currentPositionMs = pos
            durationMs = dur
            telemetry = telemetry.copy(bufferedPercent = exoPlayer.bufferedPercentage)
            saveCounter++
            if (saveCounter >= 25 && pos > 2000L) { // every ~5 seconds
                saveCounter = 0
                onSaveProgress(currentSource.url, pos, dur)
            }
            delay(200L)
        }
    }

    // Auto-hide controls after 4s while playing
    LaunchedEffect(controlsVisible, isPlaying, activeSheet, isLocked) {
        if (controlsVisible && isPlaying && activeSheet == PlayerSheetType.NONE && !isLocked) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Auto-dismiss quick toast
    LaunchedEffect(quickToast) {
        if (quickToast != null) {
            delay(1800L)
            quickToast = null
        }
    }

    val activeSubtitleText = remember(
        parsedSubCues,
        embeddedSubtitleText,
        currentPositionMs,
        playerPrefs.subtitleStyle.syncOffsetMs,
        selectedSubtitleId
    ) {
        when {
            selectedSubtitleId != null && parsedSubCues.isNotEmpty() -> {
                SubtitleParser.activeCuesAt(
                    cues = parsedSubCues,
                    positionMs = currentPositionMs,
                    syncOffsetMs = playerPrefs.subtitleStyle.syncOffsetMs
                )
            }
            selectedSubtitleId == "embedded" -> embeddedSubtitleText
            else -> null
        }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("cinema_player_root")
    ) {
        // 1. Media3 Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    subtitleView?.visibility = android.view.View.GONE
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
                view.resizeMode = CinemaPlayerEngine.toResizeMode(aspectRatioMode)
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. VLC-Style Touch & Gesture Layer (Tap, Double-Tap Seek, Brightness/Volume Vertical Drag, Horizontal Seek)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked, playerPrefs.doubleTapSeekSeconds, exoPlayer) {
                    detectTapGestures(
                        onTap = {
                            controlsVisible = !controlsVisible
                        },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            val seekStepMs = playerPrefs.doubleTapSeekSeconds * 1000L
                            val isRightHalf = offset.x > size.width / 2f
                            val delta = if (isRightHalf) seekStepMs else -seekStepMs
                            val target = (exoPlayer.currentPosition + delta)
                                .coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
                            exoPlayer.seekTo(target)
                            quickToast = if (isRightHalf) "+${playerPrefs.doubleTapSeekSeconds}s" else "-${playerPrefs.doubleTapSeekSeconds}s"
                        }
                    )
                }
                .pointerInput(isLocked, activity) {
                    detectVerticalDragGestures(
                        onDragEnd = { gestureHudType = GestureHudType.NONE },
                        onDragCancel = { gestureHudType = GestureHudType.NONE },
                        onVerticalDrag = { change, dragAmount ->
                            if (isLocked) return@detectVerticalDragGestures
                            val isLeftSide = change.position.x < size.width / 2f
                            val deltaFraction = -dragAmount / (size.height.coerceAtLeast(1) * 0.75f)
                            if (isLeftSide) {
                                // Brightness control
                                val win = activity?.window
                                val current = win?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                                val updated = (current + deltaFraction).coerceIn(0.05f, 1.0f)
                                if (win != null) {
                                    val lp = win.attributes
                                    lp.screenBrightness = updated
                                    win.attributes = lp
                                }
                                gestureHudType = GestureHudType.BRIGHTNESS
                                gestureHudValue = updated
                            } else {
                                // Volume control
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val currentFrac = curVol.toFloat() / maxVol.toFloat()
                                val updatedFrac = (currentFrac + deltaFraction).coerceIn(0f, 1f)
                                val newVol = (updatedFrac * maxVol).toInt().coerceIn(0, maxVol)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                gestureHudType = GestureHudType.VOLUME
                                gestureHudValue = updatedFrac
                            }
                        }
                    )
                }
                .pointerInput(isLocked, exoPlayer) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (!isLocked) {
                                seekPreviewDeltaMs = 0L
                                gestureHudType = GestureHudType.SEEK
                            }
                        },
                        onDragEnd = {
                            if (!isLocked && abs(seekPreviewDeltaMs) > 500L) {
                                val target = (exoPlayer.currentPosition + seekPreviewDeltaMs)
                                    .coerceIn(0L, exoPlayer.duration.coerceAtLeast(0L))
                                exoPlayer.seekTo(target)
                            }
                            seekPreviewDeltaMs = 0L
                            gestureHudType = GestureHudType.NONE
                        },
                        onDragCancel = {
                            seekPreviewDeltaMs = 0L
                            gestureHudType = GestureHudType.NONE
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (isLocked) return@detectHorizontalDragGestures
                            seekPreviewDeltaMs += (dragAmount * 140f).toLong()
                        }
                    )
                }
        )

        // 3. Custom Cinema Subtitle Overlay (with live style + millisecond sync delay!)
        if (!activeSubtitleText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        bottom = playerPrefs.subtitleStyle.bottomPaddingDp.dp
                    )
            ) {
                StyledSubtitleText(
                    text = activeSubtitleText,
                    style = playerPrefs.subtitleStyle
                )
            }
        }

        // 4. Live Hardware / Software Codec Telemetry HUD
        if (showTelemetry) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 56.dp, end = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MonoBadge(
                            text = if (telemetry.isHardwareAccelerated) "HW ACCEL" else "SW CODEC",
                            accentColor = if (telemetry.isHardwareAccelerated) VerifiedEmerald else CinemaAmber
                        )
                        Text(
                            text = "${telemetry.streamFormat} • ${telemetry.resolution} • ${telemetry.frameRate}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "Decoder: ${telemetry.videoDecoderName}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Audio: ${telemetry.audioCodec} • Buffer: ${telemetry.bufferedPercent}% • ${playbackSpeed}x",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // 5. Gesture Feedback Overlays (Brightness / Volume / Horizontal Scrub)
        if (gestureHudType == GestureHudType.BRIGHTNESS || gestureHudType == GestureHudType.VOLUME) {
            val isBrightness = gestureHudType == GestureHudType.BRIGHTNESS
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.76f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBrightness) Icons.Filled.Brightness6 else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (isBrightness) CinemaAmber else ElectricCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(gestureHudValue.coerceIn(0f, 1f))
                                .background(if (isBrightness) CinemaAmber else ElectricCyan)
                        )
                    }
                    Text(
                        text = "${(gestureHudValue * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        } else if (gestureHudType == GestureHudType.SEEK && abs(seekPreviewDeltaMs) > 400L) {
            val previewPos = (currentPositionMs + seekPreviewDeltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
            val sign = if (seekPreviewDeltaMs >= 0) "+" else "-"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$sign${formatDuration(abs(seekPreviewDeltaMs))}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = ElectricCyan
                    )
                    Text(
                        text = formatDuration(previewPos),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Quick action toast pill
        AnimatedVisibility(
            visible = quickToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = quickToast.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Buffering or Error Indicator
        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
            )
        }

        if (playbackError != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, CinemaRose.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Stream Playback Notice", style = MaterialTheme.typography.titleLarge, color = CinemaRose)
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            playbackError = null
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }) {
                            Text("Retry")
                        }
                        if (activeDecoderMode != DecoderMode.SOFTWARE_FALLBACK) {
                            OutlinedButton(onClick = {
                                playbackError = null
                                activeDecoderMode = DecoderMode.SOFTWARE_FALLBACK
                                onUpdateDecoderMode(DecoderMode.SOFTWARE_FALLBACK)
                            }) {
                                Text("Try SW Decoder")
                            }
                        }
                        if (session.sources.size > 1) {
                            OutlinedButton(onClick = {
                                playbackError = null
                                currentSourceIndex = (currentSourceIndex + 1) % session.sources.size
                            }) {
                                Text("Next Mirror")
                            }
                        }
                    }
                }
            }
        }

        // 6. VLC-Style Cinema Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(18.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clickable {
                                isLocked = false
                                quickToast = "Controls unlocked"
                            }
                            .testTag("player_unlock_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.LockOpen, contentDescription = "Unlock", tint = ElectricCyan)
                            Text("Unlock", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.78f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .align(Alignment.TopCenter),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = exitPlayer,
                            modifier = Modifier.testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Exit player",
                                tint = Color.White
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${currentSource.label} • ${session.pluginName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.76f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Quick HW/SW Decoder Cycle Chip
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElectricCyan.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val modes = DecoderMode.entries
                                    val next = modes[(modes.indexOf(activeDecoderMode) + 1) % modes.size]
                                    activeDecoderMode = next
                                    onUpdateDecoderMode(next)
                                    quickToast = "Decoder: ${next.label}"
                                }
                                .testTag("player_decoder_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = "Cycle hardware decoder",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = activeDecoderMode.shortTag,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                        }

                        IconButton(
                            onClick = { showTelemetry = !showTelemetry },
                            modifier = Modifier.testTag("player_telemetry_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Toggle codec info",
                                tint = if (showTelemetry) ElectricCyan else Color.White
                            )
                        }

                        IconButton(
                            onClick = {
                                isLocked = true
                                quickToast = "Screen locked"
                            },
                            modifier = Modifier.testTag("player_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Lock controls",
                                tint = Color.White
                            )
                        }
                    }

                    // Center Transport Controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            IconButton(
                                onClick = {
                                    val step = playerPrefs.doubleTapSeekSeconds * 1000L
                                    exoPlayer.seekTo((exoPlayer.currentPosition - step).coerceAtLeast(0L))
                                },
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("player_rewind_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay10,
                                    contentDescription = "Rewind",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan,
                            modifier = Modifier.size(66.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("player_play_pause_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF031926),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.45f)
                        ) {
                            IconButton(
                                onClick = {
                                    val step = playerPrefs.doubleTapSeekSeconds * 1000L
                                    val target = (exoPlayer.currentPosition + step)
                                        .coerceAtMost(exoPlayer.duration.coerceAtLeast(0L))
                                    exoPlayer.seekTo(target)
                                },
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("player_forward_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forward10,
                                    contentDescription = "Forward",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }

                    // Bottom Scrubber & VLC Tool Dock
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = formatDuration(currentPositionMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            Slider(
                                value = if (durationMs > 0L) {
                                    (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                },
                                onValueChange = { fraction ->
                                    if (durationMs > 0L) {
                                        exoPlayer.seekTo((fraction * durationMs).toLong())
                                    }
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = ElectricCyan,
                                    activeTrackColor = ElectricCyan,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_seek_slider")
                            )
                            Text(
                                text = formatDuration(durationMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerDockButton(
                                icon = Icons.Filled.HighQuality,
                                label = "Sources (${session.sources.size})",
                                onClick = { activeSheet = PlayerSheetType.SOURCES },
                                testTag = "player_sources_button"
                            )
                            PlayerDockButton(
                                icon = Icons.Filled.Subtitles,
                                label = "Subtitles",
                                accent = selectedSubtitleId != null,
                                onClick = { activeSheet = PlayerSheetType.SUBTITLES },
                                testTag = "player_subtitles_button"
                            )
                            PlayerDockButton(
                                icon = Icons.Filled.GraphicEq,
                                label = "${playbackSpeed}x • Audio",
                                onClick = { activeSheet = PlayerSheetType.AUDIO_SPEED },
                                testTag = "player_audio_speed_button"
                            )
                            PlayerDockButton(
                                icon = Icons.Filled.AspectRatio,
                                label = aspectRatioMode.label,
                                onClick = {
                                    val modes = AspectRatioMode.entries
                                    val next = modes[(modes.indexOf(aspectRatioMode) + 1) % modes.size]
                                    aspectRatioMode = next
                                    quickToast = "Aspect Ratio: ${next.label}"
                                },
                                testTag = "player_aspect_button"
                            )
                            PlayerDockButton(
                                icon = Icons.Filled.ScreenRotation,
                                label = if (isLandscape) "Portrait" else "Landscape",
                                onClick = { isLandscape = !isLandscape },
                                testTag = "player_rotate_button"
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheets inside Player
    if (activeSheet != PlayerSheetType.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheetType.NONE },
            sheetState = sheetState,
            containerColor = ObsidianSurface
        ) {
            when (activeSheet) {
                PlayerSheetType.SOURCES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Extension Stream Sources", style = MaterialTheme.typography.titleLarge)
                        session.sources.forEachIndexed { idx, source ->
                            val selected = idx == currentSourceIndex
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ObsidianSurfaceHigh else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ElectricCyan else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        currentSourceIndex = idx
                                        activeSheet = PlayerSheetType.NONE
                                        quickToast = "Switched to ${source.label}"
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(source.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${source.format} • ${source.quality} • ${source.audioLanguage}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = ElectricCyan)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }

                PlayerSheetType.SUBTITLES -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Custom Subtitles & Studio", style = MaterialTheme.typography.titleLarge)

                        // Track selection
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { localSubtitleLauncher.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Local .SRT/.VTT")
                            }
                            OutlinedButton(
                                onClick = { showSubUrlDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Subtitle URL")
                            }
                        }

                        SubtitleOptionRow(
                            label = "Off (No Subtitles)",
                            selected = selectedSubtitleId == null,
                            onClick = { selectedSubtitleId = null }
                        )

                        SubtitleOptionRow(
                            label = "Stream Embedded Captions (HLS / CC)",
                            selected = selectedSubtitleId == "embedded",
                            onClick = { selectedSubtitleId = "embedded" }
                        )

                        subtitleTracks.forEach { track ->
                            SubtitleOptionRow(
                                label = track.label,
                                selected = selectedSubtitleId == track.id,
                                onClick = { selectedSubtitleId = track.id }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Live Style & Timing Sync", style = MaterialTheme.typography.titleMedium)
                        SubtitleStudioControls(
                            style = playerPrefs.subtitleStyle,
                            onStyleChange = onUpdateSubtitleStyle,
                            showPreview = true,
                            showSyncOffset = true
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                PlayerSheetType.AUDIO_SPEED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Playback Speed", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                FilterChip(
                                    selected = playbackSpeed == speed,
                                    onClick = {
                                        playbackSpeed = speed
                                        exoPlayer.playbackParameters = PlaybackParameters(speed)
                                    },
                                    label = { Text("${speed}x") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                                        selectedLabelColor = ElectricCyan
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Audio Tracks", style = MaterialTheme.typography.titleLarge)
                        if (audioTracks.isEmpty()) {
                            Text(
                                text = "Default stream audio active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            audioTracks.forEach { track ->
                                SubtitleOptionRow(
                                    label = track.label,
                                    selected = track.isSelected,
                                    onClick = {
                                        CinemaPlayerEngine.selectAudioTrack(exoPlayer, track)
                                        audioTracks = CinemaPlayerEngine.extractAudioTracks(exoPlayer)
                                        quickToast = "Audio: ${track.label}"
                                    }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Hardware Acceleration Mode", style = MaterialTheme.typography.titleLarge)
                        DecoderMode.entries.forEach { mode ->
                            SubtitleOptionRow(
                                label = "${mode.label} (${mode.shortTag})",
                                selected = activeDecoderMode == mode,
                                onClick = {
                                    activeDecoderMode = mode
                                    onUpdateDecoderMode(mode)
                                    activeSheet = PlayerSheetType.NONE
                                    quickToast = "Decoder: ${mode.label}"
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                PlayerSheetType.NONE -> Unit
            }
        }
    }

    if (showSubUrlDialog) {
        var subUrl by remember { mutableStateOf("") }
        var subLabel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSubUrlDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Load External Subtitle URL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subUrl,
                        onValueChange = { subUrl = it },
                        label = { Text("Subtitle URL (.srt or .vtt)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subLabel,
                        onValueChange = { subLabel = it },
                        label = { Text("Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = subUrl.trim()
                        if (url.startsWith("http", true)) {
                            val track = SubtitleTrack(
                                id = "remote_${UUID.randomUUID().toString().take(8)}",
                                label = subLabel.trim().ifBlank { "External Subtitle" },
                                language = "ext",
                                url = url
                            )
                            subtitleTracks.add(track)
                            selectedSubtitleId = track.id
                            coroutineScope.launch {
                                quickToast = "Loading subtitle..."
                            }
                        }
                        showSubUrlDialog = false
                    },
                    enabled = subUrl.trim().startsWith("http", true)
                ) {
                    Text("Load")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubUrlDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PlayerDockButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (accent) ElectricCyan else Color.White,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) ElectricCyan else Color.White.copy(alpha = 0.86f),
            maxLines = 1
        )
    }
}

@Composable
private fun SubtitleOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ObsidianSurfaceHigh else Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (selected) ElectricCyan.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}
