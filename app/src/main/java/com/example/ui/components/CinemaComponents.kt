package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.CatalogMediaItem
import com.example.data.model.SubtitleEdgeStyle
import com.example.data.model.SubtitleStylePrefs
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.VerifiedEmerald

@Composable
fun CinemaArtwork(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isHero: Boolean = false
) {
    val fallbackRes = if (isHero) {
        R.drawable.img_cinema_hero_1797240840014
    } else {
        R.drawable.img_poster_fallback_1797240839995
    }

    if (url.isBlank()) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    } else {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(url)
                .crossfade(true)
                .build(),
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun MonoBadge(
    text: String,
    accentColor: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MediaPosterCard(
    item: CatalogMediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("media_card_${item.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
            ) {
                CinemaArtwork(
                    url = item.posterUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    isHero = false
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    ObsidianBackground.copy(alpha = 0.9f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonoBadge(text = item.qualityBadge, accentColor = ElectricCyan)
                    if (item.subtitles.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.65f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Subtitles,
                                contentDescription = "Subtitles available",
                                tint = CinemaAmber,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(14.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CinemaAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = String.format("%.1f", item.rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                    Text(
                        text = "• ${item.year}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.pluginName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DirectStreamDialog(
    onDismiss: () -> Unit,
    onPlay: (title: String, streamUrl: String, referer: String, userAgent: String, subtitleUrl: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var referer by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var subtitleUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Link,
                    contentDescription = null,
                    tint = ElectricCyan
                )
                Text("Play Network Stream", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stream HLS (.m3u8), DASH (.mpd), MP4, or MKV ad-free with custom HTTP headers & external subtitles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = { streamUrl = it },
                    label = { Text("Stream URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_stream_url_input")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitleUrl,
                    onValueChange = { subtitleUrl = it },
                    label = { Text("Subtitle URL .srt / .vtt (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referer,
                    onValueChange = { referer = it },
                    label = { Text("HTTP Referer Header (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    label = { Text("Custom User-Agent (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPlay(title, streamUrl, referer, userAgent, subtitleUrl) },
                enabled = streamUrl.trim().startsWith("http", ignoreCase = true),
                modifier = Modifier.testTag("direct_stream_play_button")
            ) {
                Text("Play Now")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SubtitlePreviewBanner(
    style: SubtitleStylePrefs,
    sampleText: String = "CloudCine Cinema Subtitles • Smooth & Crystal Clear",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F1B2E), Color(0xFF1A1423), Color(0xFF0C1524))
                )
            )
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.BottomCenter
    ) {
        StyledSubtitleText(
            text = sampleText,
            style = style,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        )
    }
}

@Composable
fun StyledSubtitleText(
    text: String,
    style: SubtitleStylePrefs,
    modifier: Modifier = Modifier
) {
    val textColor = Color(style.textColorHex)
    val shadow = when (style.edgeStyle) {
        SubtitleEdgeStyle.OUTLINE -> Shadow(
            color = Color.Black,
            offset = Offset(0f, 0f),
            blurRadius = 6f
        )
        SubtitleEdgeStyle.DROP_SHADOW -> Shadow(
            color = Color.Black.copy(alpha = 0.92f),
            offset = Offset(3f, 3f),
            blurRadius = 5f
        )
        SubtitleEdgeStyle.NONE -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color.Black.copy(alpha = style.backgroundAlpha))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = style.fontSizeSp.sp,
            lineHeight = (style.fontSizeSp * 1.32f).sp,
            fontWeight = if (style.boldText) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(shadow = shadow)
        )
    }
}

@Composable
fun SubtitleStudioControls(
    style: SubtitleStylePrefs,
    onStyleChange: (SubtitleStylePrefs) -> Unit,
    showPreview: Boolean = true,
    showSyncOffset: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colorSwatches = remember {
        listOf(
            "White" to 0xFFFFFFFFL,
            "Cinema Gold" to 0xFFFDE047L,
            "Cyan" to 0xFF38BDF8L,
            "Mint" to 0xFF34D399L,
            "Warm Amber" to 0xFFFBBF24L
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showPreview) {
            SubtitlePreviewBanner(style = style)
        }

        // Font size slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Font Size", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${style.fontSizeSp.toInt()} sp",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            Slider(
                value = style.fontSizeSp,
                onValueChange = { onStyleChange(style.copy(fontSizeSp = it)) },
                valueRange = 14f..34f,
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )
        }

        // Text color swatches
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Caption Color", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(colorSwatches) { (name, hex) ->
                    val selected = style.textColorHex == hex
                    Surface(
                        shape = CircleShape,
                        color = Color(hex),
                        border = BorderStroke(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) ElectricCyan else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { onStyleChange(style.copy(textColorHex = hex)) }
                            .testTag("sub_color_$name")
                    ) {}
                }
            }
        }

        // Background opacity
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Background Opacity", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${(style.backgroundAlpha * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            Slider(
                value = style.backgroundAlpha,
                onValueChange = { onStyleChange(style.copy(backgroundAlpha = it)) },
                valueRange = 0f..0.95f,
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )
        }

        // Edge style chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Edge & Shadow", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SubtitleEdgeStyle.entries.forEach { edge ->
                    FilterChip(
                        selected = style.edgeStyle == edge,
                        onClick = { onStyleChange(style.copy(edgeStyle = edge)) },
                        label = { Text(edge.label, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                            selectedLabelColor = ElectricCyan
                        )
                    )
                }
            }
        }

        // Vertical position
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bottom Position Offset", style = MaterialTheme.typography.titleSmall)
                Text(
                    "${style.bottomPaddingDp.toInt()} dp",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
            Slider(
                value = style.bottomPaddingDp,
                onValueChange = { onStyleChange(style.copy(bottomPaddingDp = it)) },
                valueRange = 12f..104f,
                colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
            )
        }

        // Bold text toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Bold Captions", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Improves readability on bright cinema scenes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = style.boldText,
                onCheckedChange = { onStyleChange(style.copy(boldText = it)) }
            )
        }

        // Subtitle timing sync delay
        if (showSyncOffset) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurfaceHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Subtitle Sync Delay", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${if (style.syncOffsetMs >= 0) "+" else ""}${style.syncOffsetMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (style.syncOffsetMs == 0L) VerifiedEmerald else CinemaAmber
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                onStyleChange(style.copy(syncOffsetMs = (style.syncOffsetMs - 250L).coerceAtLeast(-10_000L)))
                            },
                            modifier = Modifier.testTag("sub_delay_minus")
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Delay earlier")
                        }
                        TextButton(
                            onClick = { onStyleChange(style.copy(syncOffsetMs = 0L)) },
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text("Reset", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(
                            onClick = {
                                onStyleChange(style.copy(syncOffsetMs = (style.syncOffsetMs + 250L).coerceAtMost(10_000L)))
                            },
                            modifier = Modifier.testTag("sub_delay_plus")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Delay later")
                        }
                    }
                }
            }
        }
    }
}
