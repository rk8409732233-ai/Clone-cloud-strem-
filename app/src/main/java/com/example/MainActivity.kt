package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.CloudCineViewModel
import com.example.ui.components.DirectStreamDialog
import com.example.ui.player.CinemaPlayerScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.LibrarySettingsScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CloudCineTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface

private enum class CloudCineTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val routeId: String
) {
    DISCOVER("Discover", Icons.Filled.Movie, Icons.Outlined.Movie, "discover"),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search, "search"),
    EXTENSIONS("Extensions", Icons.Filled.Extension, Icons.Outlined.Extension, "extensions"),
    LIBRARY("Library", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "library")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            CloudCineTheme {
                CloudCineApp()
            }
        }
    }
}

@Composable
private fun CloudCineApp(
    viewModel: CloudCineViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by remember { mutableStateOf(CloudCineTab.DISCOVER) }
    var showDirectStreamDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusBanner) {
        val message = uiState.statusBanner
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.dismissBanner()
        }
    }

    // 1. Fullscreen Built-in VLC-Grade Media Player overlay
    val playback = uiState.activePlayback
    if (playback != null) {
        CinemaPlayerScreen(
            session = playback,
            playerPrefs = uiState.playerPrefs,
            fetchSubtitleText = { url, headers ->
                viewModel.repository.fetchSubtitleTextFromUrl(url, headers)
            },
            onUpdateDecoderMode = viewModel::updateDecoderMode,
            onUpdateSubtitleStyle = viewModel::updateSubtitleStyle,
            onSaveProgress = { sourceUrl, posMs, durMs ->
                viewModel.savePlaybackProgress(playback, sourceUrl, posMs, durMs)
            },
            onClose = viewModel::closePlayer
        )
        return
    }

    // 2. Movie Detail & Source Selector Screen
    val detailItem = uiState.activeDetailMedia
    if (detailItem != null) {
        MediaDetailScreen(
            item = detailItem,
            isBookmarked = detailItem.id in uiState.bookmarkedIds,
            isResolvingStreams = uiState.isResolvingStreams,
            decoderMode = uiState.playerPrefs.decoderMode,
            onBack = viewModel::closeMediaDetail,
            onToggleBookmark = { viewModel.toggleBookmark(detailItem) },
            onRefreshStreams = { viewModel.resolveDetailStreams(detailItem) },
            onPlaySource = { sourceIdx, extraSubs ->
                viewModel.startPlayback(
                    item = detailItem,
                    sourceIndex = sourceIdx,
                    extraSubtitles = extraSubs
                )
            }
        )
        return
    }

    // 3. Adaptive Main App Shell (NavigationBar on Compact, NavigationRail on Medium/Expanded)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        CloudCineTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF031926),
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.routeId}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        CloudCineTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color(0xFF031926),
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_rail_${tab.routeId}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        CloudCineTab.DISCOVER -> DiscoverScreen(
                            uiState = uiState,
                            onSelectCategory = viewModel::selectCategory,
                            onOpenMedia = viewModel::openMediaDetail,
                            onPlayMedia = { item -> viewModel.startPlayback(item) },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onResumeHistory = { entry ->
                                val match = uiState.activeCatalog.firstOrNull { it.id == entry.mediaId }
                                if (match != null) {
                                    viewModel.startPlayback(match, resumeFromSaved = true)
                                } else {
                                    viewModel.openMediaDetailById(entry.mediaId)
                                }
                            },
                            onOpenDirectStream = { showDirectStreamDialog = true },
                            onOpenExtensions = { currentTab = CloudCineTab.EXTENSIONS }
                        )

                        CloudCineTab.SEARCH -> SearchScreen(
                            uiState = uiState,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSelectPluginFilter = viewModel::selectPluginFilter,
                            onOpenMedia = viewModel::openMediaDetail
                        )

                        CloudCineTab.EXTENSIONS -> ExtensionsScreen(
                            uiState = uiState,
                            onAddRepository = viewModel::addCloudRepository,
                            onConnectJellyfin = viewModel::connectJellyfinServer,
                            onImportLocalFile = viewModel::importLocalCatalogFile,
                            onSyncRepository = viewModel::syncRepository,
                            onToggleRepoEnabled = viewModel::setRepoEnabled,
                            onDeleteRepository = viewModel::deleteRepository,
                            onTogglePluginEnabled = viewModel::setPluginEnabled,
                            onTogglePluginInstalled = viewModel::setPluginInstalled,
                            onBrowsePlugin = { pluginId ->
                                viewModel.selectPluginFilter(pluginId)
                                currentTab = CloudCineTab.SEARCH
                            }
                        )

                        CloudCineTab.LIBRARY -> LibrarySettingsScreen(
                            uiState = uiState,
                            onOpenMedia = viewModel::openMediaDetail,
                            onOpenMediaById = viewModel::openMediaDetailById,
                            onClearHistory = viewModel::clearWatchHistory,
                            onUpdateDecoderMode = viewModel::updateDecoderMode,
                            onUpdateAspectRatio = viewModel::updateAspectRatio,
                            onUpdateDoubleTapSeconds = viewModel::updateDoubleTapSeconds,
                            onUpdateAutoLandscape = viewModel::updateAutoLandscape,
                            onUpdateAdShield = viewModel::updateAdShield,
                            onUpdateShowTelemetry = viewModel::updateShowTelemetry,
                            onUpdateSubtitleStyle = viewModel::updateSubtitleStyle
                        )
                    }
                }
            }
        }
    }

    if (showDirectStreamDialog) {
        DirectStreamDialog(
            onDismiss = { showDirectStreamDialog = false },
            onPlay = { title, url, referer, userAgent, subUrl ->
                showDirectStreamDialog = false
                viewModel.startDirectStream(title, url, referer, userAgent, subUrl)
            }
        )
    }
}
