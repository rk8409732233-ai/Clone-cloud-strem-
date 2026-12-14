package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CloudRepoEntity
import com.example.data.local.ExtensionPluginEntity
import com.example.ui.CloudCineUiState
import com.example.ui.components.MonoBadge
import com.example.ui.theme.CinemaAmber
import com.example.ui.theme.CinemaRose
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.VerifiedEmerald

private enum class SourceDialogType {
    NONE, JSON_OR_ADDON, M3U_URL, JELLYFIN
}

@Composable
fun ExtensionsScreen(
    uiState: CloudCineUiState,
    onAddRepository: (url: String, name: String) -> Unit,
    onConnectJellyfin: (serverUrl: String, apiKey: String, userId: String, name: String) -> Unit,
    onImportLocalFile: (fileName: String, rawText: String) -> Unit,
    onSyncRepository: (CloudRepoEntity) -> Unit,
    onToggleRepoEnabled: (String, Boolean) -> Unit,
    onDeleteRepository: (String) -> Unit,
    onTogglePluginEnabled: (String, Boolean) -> Unit,
    onTogglePluginInstalled: (String, Boolean) -> Unit,
    onBrowsePlugin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeDialog by remember { mutableStateOf(SourceDialogType.NONE) }
    var showSchemaDialog by remember { mutableStateOf(false) }

    // Zero-permission SAF picker for local .m3u / .m3u8 / .json catalog files
    val localCatalogPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val contentText = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!contentText.isNullOrBlank()) {
                val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "catalog.m3u"
                onImportLocalFile(fileName, contentText)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Atmospheric Source Hub Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_repo_hub_1797240841055),
                        contentDescription = "Cloud Sources & Addons Hub",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0x55080B12), Color(0xE6080B12))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MonoBadge(text = "${uiState.repos.size} SOURCES", accentColor = ElectricCyan)
                                MonoBadge(
                                    text = "${uiState.enabledPluginsCount} ACTIVE",
                                    accentColor = VerifiedEmerald
                                )
                            }
                            OutlinedButton(
                                onClick = { showSchemaDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier.testTag("repo_schema_guide_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Code,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Spec", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            text = "Declarative Sources & Addons",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Connect Stremio JSON Addons, M3U playlists, Jellyfin servers, or local catalog files — 100% ad-free & secure.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }
            }
        }

        // 4-Tile Quick Connect Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourceActionTile(
                        icon = Icons.Filled.Extension,
                        title = "JSON / Stremio Addon",
                        subtitle = "manifest.json or catalog",
                        accent = ElectricCyan,
                        onClick = { activeDialog = SourceDialogType.JSON_OR_ADDON },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_cloud_repo_button")
                    )
                    SourceActionTile(
                        icon = Icons.Filled.PlaylistPlay,
                        title = "M3U / M3U8 URL",
                        subtitle = "Playlist + categories",
                        accent = CinemaAmber,
                        onClick = { activeDialog = SourceDialogType.M3U_URL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_m3u_url_button")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourceActionTile(
                        icon = Icons.Filled.Dns,
                        title = "Jellyfin Server",
                        subtitle = "Personal media library",
                        accent = VerifiedEmerald,
                        onClick = { activeDialog = SourceDialogType.JELLYFIN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("connect_jellyfin_button")
                    )
                    SourceActionTile(
                        icon = Icons.Filled.FolderOpen,
                        title = "Local M3U / JSON",
                        subtitle = "Import from device",
                        accent = ElectricCyan,
                        onClick = { localCatalogPicker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_local_catalog_button")
                    )
                }
            }
        }

        if (uiState.isSyncingRepo) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Syncing catalog & verifying clean streams...",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }

        // Connected Sources Section
        item {
            Text(
                text = "Connected Sources & Servers",
                style = MaterialTheme.typography.titleLarge
            )
        }

        items(uiState.repos, key = { it.id }) { repo ->
            CloudRepoCard(
                repo = repo,
                onSync = { onSyncRepository(repo) },
                onToggleEnabled = { onToggleRepoEnabled(repo.id, it) },
                onDelete = { onDeleteRepository(repo.id) }
            )
        }

        // Plugins / Catalogs Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catalogs & Plugins",
                    style = MaterialTheme.typography.titleLarge
                )
                MonoBadge(text = "${uiState.plugins.size} TOTAL", accentColor = CinemaAmber)
            }
        }

        items(uiState.plugins, key = { it.id }) { plugin ->
            ExtensionPluginCard(
                plugin = plugin,
                onToggleEnabled = { onTogglePluginEnabled(plugin.id, it) },
                onToggleInstalled = { onTogglePluginInstalled(plugin.id, it) },
                onBrowse = { onBrowsePlugin(plugin.id) }
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    when (activeDialog) {
        SourceDialogType.JSON_OR_ADDON -> AddUrlSourceDialog(
            title = "Add JSON Addon / Catalog",
            description = "Paste any Stremio-compatible HTTPS /manifest.json URL or CloudCine JSON catalog URL. Catalogs & streams load declaratively without binary code.",
            urlLabel = "Manifest or JSON Catalog URL",
            urlPlaceholder = "https://example.com/manifest.json",
            onDismiss = { activeDialog = SourceDialogType.NONE },
            onConfirm = { url, name ->
                activeDialog = SourceDialogType.NONE
                onAddRepository(url, name)
            }
        )

        SourceDialogType.M3U_URL -> AddUrlSourceDialog(
            title = "Import M3U / M3U8 Playlist",
            description = "Paste an HTTPS M3U or M3U8 playlist link. Group categories, channel logos, and EXTVLCOPT Referer/User-Agent headers are preserved automatically.",
            urlLabel = "Playlist URL (.m3u / .m3u8)",
            urlPlaceholder = "https://example.com/movies.m3u8",
            onDismiss = { activeDialog = SourceDialogType.NONE },
            onConfirm = { url, name ->
                activeDialog = SourceDialogType.NONE
                onAddRepository(url, name)
            }
        )

        SourceDialogType.JELLYFIN -> ConnectJellyfinDialog(
            onDismiss = { activeDialog = SourceDialogType.NONE },
            onConfirm = { serverUrl, apiKey, userId, name ->
                activeDialog = SourceDialogType.NONE
                onConnectJellyfin(serverUrl, apiKey, userId, name)
            }
        )

        SourceDialogType.NONE -> Unit
    }

    if (showSchemaDialog) {
        JsonSchemaGuideDialog(onDismiss = { showSchemaDialog = false })
    }
}

@Composable
private fun SourceActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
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
private fun CloudRepoCard(
    repo: CloudRepoEntity,
    onSync: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val badgeText = when (repo.sourceType) {
        "STREMIO_ADDON" -> "JSON ADDON"
        "JELLYFIN" -> "JELLYFIN"
        "M3U_PLAYLIST" -> "M3U"
        else -> if (repo.isOfficial) "CORE" else "JSON"
    }
    val badgeAccent = when (repo.sourceType) {
        "JELLYFIN" -> VerifiedEmerald
        "M3U_PLAYLIST" -> CinemaAmber
        else -> ElectricCyan
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("repo_card_${repo.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = badgeAccent.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (repo.sourceType) {
                                    "JELLYFIN" -> Icons.Filled.Dns
                                    "M3U_PLAYLIST" -> Icons.Filled.PlaylistPlay
                                    else -> Icons.Filled.CloudQueue
                                },
                                contentDescription = null,
                                tint = badgeAccent
                            )
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = repo.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            MonoBadge(text = badgeText, accentColor = badgeAccent)
                        }
                        Text(
                            text = repo.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = repo.isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("repo_toggle_${repo.id}")
                )
            }

            Text(
                text = repo.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoBadge(text = repo.statusMessage, accentColor = ElectricCyan)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSync,
                        modifier = Modifier.testTag("repo_sync_${repo.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Sync source",
                            tint = ElectricCyan
                        )
                    }
                    if (!repo.isOfficial) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("repo_delete_${repo.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove source",
                                tint = CinemaRose
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtensionPluginCard(
    plugin: ExtensionPluginEntity,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleInstalled: (Boolean) -> Unit,
    onBrowse: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (plugin.isEnabled && plugin.isInstalled) {
                ElectricCyan.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plugin_card_${plugin.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CinemaAmber.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = CinemaAmber
                            )
                        }
                    }
                    Column {
                        Text(
                            text = plugin.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${plugin.version}  •  ${plugin.author}  •  ${plugin.language}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (plugin.isInstalled) {
                    Switch(
                        checked = plugin.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.testTag("plugin_toggle_${plugin.id}")
                    )
                } else {
                    Button(
                        onClick = { onToggleInstalled(true) },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("plugin_install_${plugin.id}")
                    ) {
                        Icon(
                            Icons.Filled.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Install")
                    }
                }
            }

            Text(
                text = plugin.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoBadge(text = plugin.supportedFormats, accentColor = ElectricCyan)
                    MonoBadge(text = "${plugin.itemCount} Titles", accentColor = VerifiedEmerald)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (plugin.isInstalled && plugin.isEnabled && plugin.itemCount > 0) {
                        TextButton(
                            onClick = onBrowse,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("plugin_browse_${plugin.id}")
                        ) {
                            Text("Browse", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                Icons.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (plugin.isInstalled) {
                        TextButton(
                            onClick = { onToggleInstalled(false) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("plugin_uninstall_${plugin.id}")
                        ) {
                            Text(
                                text = "Uninstall",
                                style = MaterialTheme.typography.labelSmall,
                                color = CinemaRose
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUrlSourceDialog(
    title: String,
    description: String,
    urlLabel: String,
    urlPlaceholder: String,
    onDismiss: () -> Unit,
    onConfirm: (url: String, name: String) -> Unit
) {
    var repoUrl by remember { mutableStateOf("") }
    var repoName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = repoUrl,
                    onValueChange = { repoUrl = it },
                    label = { Text(urlLabel) },
                    placeholder = { Text(urlPlaceholder) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("repo_url_input")
                )
                OutlinedTextField(
                    value = repoName,
                    onValueChange = { repoName = it },
                    label = { Text("Custom Name (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("repo_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(repoUrl, repoName) },
                enabled = repoUrl.trim().startsWith("http", ignoreCase = true),
                modifier = Modifier.testTag("confirm_add_repo_button")
            ) {
                Text("Import & Sync")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ConnectJellyfinDialog(
    onDismiss: () -> Unit,
    onConfirm: (serverUrl: String, apiKey: String, userId: String, name: String) -> Unit
) {
    var serverUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Connect Jellyfin Server", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Stream your personal Jellyfin movies & shows directly with hardware acceleration and custom subtitles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server URL (https://... or http://ip:8096)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jellyfin_url_input")
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Jellyfin API Key / Token") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jellyfin_apikey_input")
                )
                OutlinedTextField(
                    value = userId,
                    onValueChange = { userId = it },
                    label = { Text("User ID (optional — auto-detected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Server Display Name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(serverUrl, apiKey, userId, customName) },
                enabled = serverUrl.trim().startsWith("http", ignoreCase = true) && apiKey.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_jellyfin_button")
            ) {
                Text("Connect Library")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun JsonSchemaGuideDialog(onDismiss: () -> Unit) {
    val schemaSample = """
// 1. Stremio-Compatible HTTP JSON Addon:
https://your-addon.example/manifest.json
  -> /catalog/{type}/{id}.json
  -> /meta/{type}/{id}.json
  -> /stream/{type}/{id}.json

// 2. CloudCine JSON Catalog:
{
  "name": "My Cinema",
  "items": [{
    "title": "Movie",
    "streams": [{ "label": "1080p", "url": "https://.../index.m3u8" }],
    "subtitles": [{ "label": "English", "url": "https://.../en.srt" }]
  }]
}

// 3. M3U/M3U8 Playlist (+ EXTVLCOPT headers)
// 4. Self-Hosted Jellyfin Server (URL + API Key)
    """.trimIndent()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = { Text("Supported Declarative Formats", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "CloudCine supports Stremio-style HTTP JSON Addons, custom JSON catalogs, M3U/M3U8 playlists (URL or local files), and Jellyfin personal media servers — zero binary code execution.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = schemaSample,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Got It") }
        }
    )
}
