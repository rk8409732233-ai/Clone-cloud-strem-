package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WatchHistoryEntity
import com.example.data.model.AspectRatioMode
import com.example.data.model.CatalogMediaItem
import com.example.data.model.DecoderMode
import com.example.data.model.SubtitleStylePrefs
import com.example.ui.CloudCineUiState
import com.example.ui.components.CinemaArtwork
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.MonoBadge
import com.example.ui.components.SubtitleStudioControls
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.VerifiedEmerald

private enum class LibrarySubTab(val label: String) {
    SAVED("Watchlist & History"),
    COLLECTIONS("By Source"),
    STUDIO("Player & Subtitles")
}

@Composable
fun LibrarySettingsScreen(
    uiState: CloudCineUiState,
    onOpenMedia: (CatalogMediaItem) -> Unit,
    onOpenMediaById: (String) -> Unit,
    onClearHistory: () -> Unit,
    onUpdateDecoderMode: (DecoderMode) -> Unit,
    onUpdateAspectRatio: (AspectRatioMode) -> Unit,
    onUpdateDoubleTapSeconds: (Int) -> Unit,
    onUpdateAutoLandscape: (Boolean) -> Unit,
    onUpdateAdShield: (Boolean) -> Unit,
    onUpdateShowTelemetry: (Boolean) -> Unit,
    onUpdateSubtitleStyle: (SubtitleStylePrefs) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.playerPrefs
    var activeTab by remember { mutableStateOf(LibrarySubTab.SAVED) }
    val collectionsBySource = remember(uiState.activeCatalog) {
        uiState.activeCatalog.groupBy { it.pluginName }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Library & Player Studio",
                    style = MaterialTheme.typography.headlineMedium
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LibrarySubTab.entries) { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan,
                                selectedLabelColor = Color(0xFF031926),
                                containerColor = ObsidianSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag("library_tab_${tab.name}")
                        )
                    }
                }
            }
        }

        when (activeTab) {
            LibrarySubTab.SAVED -> {
                // Watchlist Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = CinemaAmber,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text("Watchlist", style = MaterialTheme.typography.titleLarge)
                            }
                            MonoBadge(text = "${uiState.bookmarks.size} SAVED", accentColor = CinemaAmber)
                        }

                        if (uiState.bookmarks.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Bookmark any movie from Discover, Search, Jellyfin, M3U playlists, or JSON Addons to keep it pinned here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(uiState.bookmarks, key = { it.mediaId }) { item ->
                                    CompactSavedCard(
                                        entry = item,
                                        onClick = { onOpenMediaById(item.mediaId) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Watch History Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Playback", style = MaterialTheme.typography.titleLarge)
                            if (uiState.watchHistory.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier.testTag("clear_history_button")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteSweep,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        }

                        if (uiState.watchHistory.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Your playback resume history appears here automatically as you watch.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(uiState.watchHistory, key = { "hist_${it.mediaId}" }) { item ->
                                    CompactSavedCard(
                                        entry = item,
                                        onClick = { onOpenMediaById(item.mediaId) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubTab.COLLECTIONS -> {
                if (collectionsBySource.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Connect a Jellyfin server, import an M3U playlist, or add a JSON Addon in the Extensions tab to browse organized source libraries here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    collectionsBySource.forEach { (sourceName, items) ->
                        item(key = "col_$sourceName") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.CollectionsBookmark,
                                            contentDescription = null,
                                            tint = ElectricCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = sourceName,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    MonoBadge(text = "${items.size} ITEMS", accentColor = VerifiedEmerald)
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(items, key = { "lib_${it.id}" }) { media ->
                                        MediaPosterCard(
                                            item = media,
                                            onClick = { onOpenMedia(media) },
                                            modifier = Modifier.width(146.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibrarySubTab.STUDIO -> {
                // Hardware Acceleration & Decoder Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = ElectricCyan
                                )
                                Column {
                                    Text(
                                        text = "Hardware Acceleration Engine",
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "VLC-style MediaCodec GPU/VPU & Software decoding",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            DecoderMode.entries.forEach { mode ->
                                val selected = prefs.decoderMode == mode
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) ObsidianSurfaceHigh else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ElectricCyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onUpdateDecoderMode(mode) }
                                        .testTag("decoder_mode_${mode.name}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = { onUpdateDecoderMode(mode) },
                                            colors = RadioButtonDefaults.colors(selectedColor = ElectricCyan)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                                MonoBadge(text = mode.shortTag, accentColor = ElectricCyan)
                                            }
                                            Text(
                                                text = mode.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Player Behavior & Ad Shield Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = CinemaAmber
                                )
                                Text("Player & Stream Controls", style = MaterialTheme.typography.titleLarge)
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Default Aspect Ratio", style = MaterialTheme.typography.titleSmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(AspectRatioMode.entries) { mode ->
                                        FilterChip(
                                            selected = prefs.defaultAspectRatio == mode,
                                            onClick = { onUpdateAspectRatio(mode) },
                                            label = { Text(mode.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                                selectedLabelColor = ElectricCyan
                                            )
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Double-Tap Seek Step", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(5, 10, 15, 30).forEach { sec ->
                                        FilterChip(
                                            selected = prefs.doubleTapSeekSeconds == sec,
                                            onClick = { onUpdateDoubleTapSeconds(sec) },
                                            label = { Text("${sec}s") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                                selectedLabelColor = ElectricCyan
                                            )
                                        )
                                    }
                                }
                            }

                            ToggleSettingRow(
                                title = "Zero-Ad Domain Shield",
                                subtitle = "Automatically strip known ad-tracker URLs when syncing sources",
                                checked = prefs.adShieldEnabled,
                                onCheckedChange = onUpdateAdShield,
                                accentBadge = "AD-FREE",
                                testTag = "toggle_ad_shield"
                            )

                            ToggleSettingRow(
                                title = "Auto-Landscape Cinema Mode",
                                subtitle = "Enter immersive widescreen automatically when playback starts",
                                checked = prefs.autoLandscapeFullscreen,
                                onCheckedChange = onUpdateAutoLandscape,
                                testTag = "toggle_auto_landscape"
                            )

                            ToggleSettingRow(
                                title = "Show Live Codec Telemetry HUD",
                                subtitle = "Display active HW/SW MediaCodec name, FPS, and resolution on player",
                                checked = prefs.showTelemetryHud,
                                onCheckedChange = onUpdateShowTelemetry,
                                testTag = "toggle_telemetry_hud"
                            )
                        }
                    }
                }

                // Global Custom Subtitle Studio Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Subtitles,
                                    contentDescription = null,
                                    tint = VerifiedEmerald
                                )
                                Column {
                                    Text("Custom Subtitle Studio", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "Customize font size, color, backdrop, outline & sync delay",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            SubtitleStudioControls(
                                style = prefs.subtitleStyle,
                                onStyleChange = onUpdateSubtitleStyle,
                                showPreview = true,
                                showSyncOffset = true
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun CompactSavedCard(
    entry: WatchHistoryEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(128.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            CinemaArtwork(
                url = entry.posterUrl,
                contentDescription = entry.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                isHero = false
            )
            Column(modifier = Modifier.padding(8.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.pluginName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentBadge: String? = null,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (accentBadge != null) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = VerifiedEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (accentBadge != null) {
                    MonoBadge(text = accentBadge, accentColor = VerifiedEmerald)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
