package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogMediaItem
import com.example.data.model.DecoderMode
import com.example.data.model.StreamSource
import com.example.data.model.SubtitleTrack
import com.example.ui.components.CinemaArtwork
import com.example.ui.components.MonoBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.VerifiedEmerald
import java.util.UUID

@Composable
fun MediaDetailScreen(
    item: CatalogMediaItem,
    isBookmarked: Boolean,
    isResolvingStreams: Boolean,
    decoderMode: DecoderMode,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onRefreshStreams: () -> Unit,
    onPlaySource: (sourceIndex: Int, extraSubtitles: List<SubtitleTrack>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extraSubtitles = remember(item.id) { mutableStateListOf<SubtitleTrack>() }
    var showSubUrlDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Storage Access Framework document picker for .srt/.vtt subtitles
    val localSubtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!contentText.isNullOrBlank()) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Local Subtitle"
                extraSubtitles.add(
                    SubtitleTrack(
                        id = "local_${UUID.randomUUID().toString().take(8)}",
                        label = "$fileName (Local)",
                        language = "local",
                        url = uri.toString(),
                        mimeType = if (fileName.endsWith(".vtt", true)) "text/vtt" else "application/x-subrip",
                        inlineSrt = contentText,
                        isLocal = true
                    )
                )
            }
        }
    }

    val allSubtitles = item.subtitles + extraSubtitles

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // Backdrop Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
            ) {
                CinemaArtwork(
                    url = item.backdropUrl.ifBlank { item.posterUrl },
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    isHero = true
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x88080B12),
                                    Color(0x55080B12),
                                    ObsidianBackground
                                )
                            )
                        )
                )

                // Top Bar Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.52f)
                    ) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("detail_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (isBookmarked) CinemaAmber else Color.White
                            )
                        }
                    }
                }

                // Bottom Poster + Title Cluster
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .width(96.dp)
                            .height(136.dp)
                    ) {
                        CinemaArtwork(
                            url = item.posterUrl,
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize(),
                            isHero = false
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MonoBadge(text = item.qualityBadge, accentColor = ElectricCyan)
                            MonoBadge(text = decoderMode.shortTag, accentColor = VerifiedEmerald)
                        }
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = CinemaAmber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${String.format("%.1f", item.rating)}  •  ${item.year}  •  ${item.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = CinemaAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.pluginName,
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaAmber
                            )
                        }
                    }
                }
            }
        }

        // Primary Play CTA & Synopsis
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Button(
                    onClick = { onPlaySource(0, extraSubtitles.toList()) },
                    enabled = item.sources.isNotEmpty() && !isResolvingStreams,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF031926)
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_play_now_button")
                ) {
                    if (isResolvingStreams) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Resolving Live Addon Streams...", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (item.sources.isNotEmpty()) {
                                "Play with Built-In Cinema Player"
                            } else {
                                "No Direct Stream Yet — Tap Refresh Below"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Text(
                    text = item.genres.joinToString("  •  "),
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan
                )

                Text(
                    text = item.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Available Extension Sources
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stream Sources (${item.sources.size})",
                    style = MaterialTheme.typography.titleLarge
                )
                if (item.addonBaseUrl.isNotBlank()) {
                    TextButton(
                        onClick = onRefreshStreams,
                        enabled = !isResolvingStreams,
                        modifier = Modifier.testTag("detail_refresh_streams_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh live streams",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Resolve Live", color = ElectricCyan)
                    }
                }
            }
        }

        if (isResolvingStreams) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Querying JSON addon /stream/ endpoint...",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        } else if (item.sources.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "No direct HTTP/HLS stream links returned yet. Tap 'Resolve Live' to re-query the JSON addon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        itemsIndexed(item.sources) { index, source ->
            StreamSourceCard(
                source = source,
                isPrimary = index == 0,
                onClick = { onPlaySource(index, extraSubtitles.toList()) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }

        // Subtitle Tracks & Custom Loader
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Subtitles (${allSubtitles.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    MonoBadge(text = "SRT • VTT", accentColor = CinemaAmber)
                }

                if (allSubtitles.isEmpty()) {
                    Text(
                        text = "No extension subtitles bundled. Attach a local .srt/.vtt file or paste a subtitle URL below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    allSubtitles.forEach { track ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Subtitles,
                                    contentDescription = null,
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = track.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                MonoBadge(text = track.language.uppercase(), accentColor = ElectricCyan)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { localSubtitlePicker.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_load_local_sub_button")
                    ) {
                        Icon(
                            Icons.Outlined.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load .SRT/.VTT")
                    }

                    OutlinedButton(
                        onClick = { showSubUrlDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_load_url_sub_button")
                    ) {
                        Icon(
                            Icons.Outlined.Link,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Subtitle URL")
                    }
                }
            }
        }
    }

    if (showSubUrlDialog) {
        var subUrl by remember { mutableStateOf("") }
        var subLabel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSubUrlDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Attach External Subtitle URL") },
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
                        label = { Text("Track Label (e.g. Hindi / English)") },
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
                            extraSubtitles.add(
                                SubtitleTrack(
                                    id = "url_${UUID.randomUUID().toString().take(8)}",
                                    label = subLabel.trim().ifBlank { "External Track" },
                                    language = "ext",
                                    url = url,
                                    mimeType = if (url.endsWith(".srt", true)) "application/x-subrip" else "text/vtt"
                                )
                            )
                        }
                        showSubUrlDialog = false
                    },
                    enabled = subUrl.trim().startsWith("http", true)
                ) {
                    Text("Attach")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubUrlDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StreamSourceCard(
    source: StreamSource,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("stream_source_${source.label}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isPrimary) ObsidianSurfaceHigh else ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (isPrimary) ElectricCyan.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElectricCyan.copy(alpha = 0.16f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.HighQuality,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoBadge(text = source.format, accentColor = ElectricCyan)
                    MonoBadge(text = source.quality, accentColor = VerifiedEmerald)
                    if (source.headers.isNotEmpty()) {
                        MonoBadge(text = "HEADERS", accentColor = CinemaAmber)
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = ElectricCyan,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play source",
                        tint = Color(0xFF031926),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
