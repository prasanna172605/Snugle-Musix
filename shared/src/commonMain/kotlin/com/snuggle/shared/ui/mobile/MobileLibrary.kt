@file:Suppress("FunctionName")

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.shared.ui.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.snuggle.shared.constants.ThumbnailCornerRadius
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.collectionPlayCounts
import com.snuggle.shared.db.entities.CachedAudioEntity
import com.snuggle.shared.db.entities.KIND_CACHE
import com.snuggle.shared.db.entities.KIND_DOWNLOAD
import com.snuggle.shared.db.entities.toSongItem
import com.snuggle.shared.db.mostPlayedHistorySongs
import com.snuggle.shared.db.refreshHistoryPlaylist
import com.snuggle.shared.db.refreshUploadedSongs
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.back
import com.snuggle.shared.generated.resources.cancel
import com.snuggle.shared.generated.resources.delete
import com.snuggle.shared.generated.resources.error
import com.snuggle.shared.generated.resources.hide_from_library_local
import com.snuggle.shared.generated.resources.library_empty
import com.snuggle.shared.generated.resources.more_options
import com.snuggle.shared.generated.resources.new_playlist
import com.snuggle.shared.generated.resources.play
import com.snuggle.shared.generated.resources.remove
import com.snuggle.shared.generated.resources.remove_selected_count
import com.snuggle.shared.generated.resources.retry
import com.snuggle.shared.generated.resources.stored_remove_selected_message
import com.snuggle.shared.generated.resources.stored_remove_selected_title
import com.snuggle.shared.model.AlbumItem
import com.snuggle.shared.model.BuiltinPlaylist
import com.snuggle.shared.model.CollectionMeta
import com.snuggle.shared.model.CollectionSort
import com.snuggle.shared.model.PlaylistItem
import com.snuggle.shared.model.PlaylistSongSort
import com.snuggle.shared.model.SongItem
import com.snuggle.shared.model.SortDirection
import com.snuggle.shared.model.TopPlaylistPeriod
import com.snuggle.shared.model.YTItem
import com.snuggle.shared.model.defaultDirection
import com.snuggle.shared.model.filterForPlaylistSearch
import com.snuggle.shared.model.indexOfPlaylistOccurrence
import com.snuggle.shared.model.isReordering
import com.snuggle.shared.model.playlistOccurrenceKey
import com.snuggle.shared.model.presentCollection
import com.snuggle.shared.model.sortedForLikedPlaylist
import com.snuggle.shared.model.sortedForPlaylist
import com.snuggle.shared.model.sortedForTopPlaylist
import com.snuggle.shared.playlist.addSongToStoredPlaylist
import com.snuggle.shared.playlist.moveSongInLocalPlaylist
import com.snuggle.shared.playlist.removeSongFromLocalPlaylist
import com.snuggle.shared.settings.ArtistNameAliases
import com.snuggle.shared.settings.BlockedContent
import com.snuggle.shared.settings.HiddenLibraryItems
import com.snuggle.shared.settings.LibraryFilterType
import com.snuggle.shared.settings.SavedPlaylistCollectionSorting
import com.snuggle.shared.settings.SavedPlaylistSongSorting
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.state.GlobalYouTubeRepository
import com.snuggle.shared.state.SongLikeState
import com.snuggle.shared.state.SongMetadataState
import com.snuggle.shared.storage.isAvailableDownload
import com.snuggle.shared.ui.components.AddSongSheetContent
import com.snuggle.shared.ui.components.AlertDialog
import com.snuggle.shared.ui.components.CollectionFilterBar
import com.snuggle.shared.ui.components.DownloadPlaylistFilterBar
import com.snuggle.shared.ui.components.LibraryItemContainer
import com.snuggle.shared.ui.components.LoadingScreen
import com.snuggle.shared.ui.components.ModalBottomSheet
import com.snuggle.shared.ui.components.PlaylistOrderControls
import com.snuggle.shared.ui.components.PopupContent
import com.snuggle.shared.ui.components.PopupVisibility
import com.snuggle.shared.ui.components.RefreshIndicator
import com.snuggle.shared.ui.components.ScrollingAddButton
import com.snuggle.shared.ui.components.SongListItem
import com.snuggle.shared.ui.components.SongSelectionControls
import com.snuggle.shared.ui.components.SongSwipeActions
import com.snuggle.shared.ui.components.TopPlaylistOrderControls
import com.snuggle.shared.ui.components.libraryCover
import com.snuggle.shared.ui.components.rememberDownloadPlaylistFilter
import com.snuggle.shared.ui.components.rememberScrollingFabState
import com.snuggle.shared.ui.components.topPlaylistOrderControlsText
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.menu.SpeedDialPinMenuItem
import com.snuggle.shared.ui.menu.groupedMenuItemShapes
import com.snuggle.shared.ui.navigation.NavigationBackHandler
import com.snuggle.shared.ui.navigation.navigationPopupSource
import com.snuggle.shared.ui.playback.PlaybackController
import com.snuggle.shared.ui.playback.listState
import com.snuggle.shared.ui.screens.LibraryContent
import com.snuggle.shared.ui.screens.LibraryFilter
import com.snuggle.shared.ui.screens.PlaylistContent
import com.snuggle.shared.ui.screens.collectionFilterBarText
import com.snuggle.shared.ui.screens.libraryAutoPlaylists
import com.snuggle.shared.ui.screens.libraryContentText
import com.snuggle.shared.ui.screens.playlistContentText
import com.snuggle.shared.ui.screens.playlistOrderControlsText
import com.snuggle.shared.ui.screens.rememberLibrarySearchScrollState
import com.snuggle.shared.ui.selection.rememberSelectionState
import com.snuggle.shared.ui.theme.MdSpacing
import com.snuggle.shared.viewmodels.LibraryViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import com.snuggle.shared.model.toSongItem as episodeToSongItem

@OptIn(
    ExperimentalComposeUiApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
internal fun MobileLibrary(
    viewModel: LibraryViewModel,
    database: MusicDatabase,
    playbackController: PlaybackController,
    guestPlaybackLocked: Boolean,
    onItemClick: (YTItem) -> Unit,
    onAutoPlaylistClick: (String, String) -> Unit,
    onSwipeFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    onItemLongClick: ((YTItem) -> Unit)? = null,
    onCreatePlaylist: (() -> Unit)? = null,
    onPlayAlbum: ((AlbumItem) -> Unit)? = null,
    bottomContentPadding: Dp = 0.dp,
) {
    val playbackState by remember(playbackController) {
        playbackController.listState
    }.collectAsState(playbackController.state.value.listState())
    val uiState by viewModel.uiState.collectAsState()
    val contentMatchedSongs by viewModel.contentMatchedSongs.collectAsState()
    val contentSearchHasMore by viewModel.contentSearchHasMore.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var isSearchOpen by remember { mutableStateOf(false) }
    LaunchedEffect(searchQuery) { viewModel.setSearchQuery(searchQuery) }
    NavigationBackHandler(enabled = isSearchOpen) {
        isSearchOpen = false
        searchQuery = ""
    }
    val hiddenVersion by HiddenLibraryItems.version.collectAsState()
    var selectedFilter by remember {
        mutableStateOf(
            when (Settings.shared.libraryFilter) {
                LibraryFilterType.DEFAULT -> {
                    when (Settings.shared.defaultOpenTab) {
                        "ARTISTS" -> LibraryFilter.ARTISTS
                        "ALBUMS" -> LibraryFilter.ALBUMS
                        "PLAYLISTS" -> LibraryFilter.PLAYLISTS
                        "PODCASTS" -> if (Settings.shared.hidePodcasts) null else LibraryFilter.PODCASTS
                        else -> null
                    }
                }

                LibraryFilterType.ALL -> {
                    null
                }

                LibraryFilterType.TRACKS -> {
                    LibraryFilter.TRACKS
                }

                LibraryFilterType.PLAYLISTS -> {
                    LibraryFilter.PLAYLISTS
                }

                LibraryFilterType.ARTISTS -> {
                    LibraryFilter.ARTISTS
                }

                LibraryFilterType.ALBUMS -> {
                    LibraryFilter.ALBUMS
                }

                LibraryFilterType.PODCASTS -> {
                    LibraryFilter.PODCASTS
                }
            },
        )
    }

    NavigationBackHandler(enabled = selectedFilter != null && !isSearchOpen) {
        selectedFilter = null
        Settings.shared.libraryFilter = LibraryFilterType.ALL
    }

    val gridFilter = selectedFilter?.let { LibraryFilterType.valueOf(it.name) } ?: LibraryFilterType.ALL
    val isGridView = Settings.shared.libraryGridView(gridFilter)
    var manualOrder by remember { mutableStateOf(Settings.shared.libraryManualOrder) }
    val autoPlaylists = libraryAutoPlaylists()

    val hiddenItemKeys = remember(hiddenVersion, Settings.shared.hiddenLibraryPlaylistsJson) { HiddenLibraryItems.keys() }
    var userRefreshing by remember { mutableStateOf(false) }
    val isLoadingNow by rememberUpdatedState(uiState.isLoading)
    LaunchedEffect(userRefreshing) {
        if (!userRefreshing) return@LaunchedEffect
        withTimeoutOrNull(1_500L) { snapshotFlow { isLoadingNow }.first { it } }
        snapshotFlow { isLoadingNow }.first { !it }
        userRefreshing = false
    }
    val pullToRefreshState = rememberPullToRefreshState()
    val libraryGridState = rememberLibrarySearchScrollState(searchQuery, rememberLazyGridState())
    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = userRefreshing,
            onRefresh = {
                userRefreshing = true
                if (!isLoadingNow) viewModel.refresh()
            },
            state = pullToRefreshState,
            indicator = {
                RefreshIndicator(
                    state = pullToRefreshState,
                    isRefreshing = userRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            LibraryContent(
                presentation = viewModel.presentation,
                text = libraryContentText(),
                items = uiState.items,
                albumItems = uiState.albums,
                searchQuery = searchQuery,
                isSearchOpen = isSearchOpen,
                onSearchQueryChange = { searchQuery = it },
                onSearchToggle = {
                    isSearchOpen = !isSearchOpen
                    if (!isSearchOpen) searchQuery = ""
                },
                contentMatchedSongs = contentMatchedSongs,
                contentSearchHasMore = contentSearchHasMore,
                onLoadMoreContentMatches = viewModel::loadMoreContentMatches,
                onSearchDescendingChange = viewModel::setSearchDescending,
                autoPlaylists = autoPlaylists,
                hiddenItemKeys = hiddenItemKeys,
                isLoading = uiState.isLoading,
                isGridView = isGridView,
                selectedFilter = selectedFilter,
                manualOrder = manualOrder,
                topPadding = MdSpacing.xs + MdSpacing.xxs,
                bottomPadding = bottomContentPadding,
                onFilterChange = { filter ->
                    selectedFilter = filter
                    Settings.shared.libraryFilter =
                        when (filter) {
                            null -> LibraryFilterType.ALL
                            LibraryFilter.TRACKS -> LibraryFilterType.TRACKS
                            LibraryFilter.PLAYLISTS -> LibraryFilterType.PLAYLISTS
                            LibraryFilter.ARTISTS -> LibraryFilterType.ARTISTS
                            LibraryFilter.ALBUMS -> LibraryFilterType.ALBUMS
                            LibraryFilter.PODCASTS -> LibraryFilterType.PODCASTS
                        }
                },
                onGridViewChange = {
                    Settings.shared.setLibraryGridView(gridFilter, it)
                },
                onManualOrderChange = {
                    manualOrder = it
                    Settings.shared.libraryManualOrder = it
                },
                onItemClick = onItemClick,
                onPlaySongs = { songs, index -> playbackController.playQueue(songs, index) },
                currentSongId = playbackState.currentSongId,
                isPlaying = playbackState.isPlaying,
                onAutoPlaylistClick = { type ->
                    autoPlaylists.firstOrNull { it.type == type }?.let { onAutoPlaylistClick(type, it.title) }
                },
                itemContainer = { hiddenItem, ytItem, isGridView, onClick, content ->
                    var autoMenuExpanded by remember { mutableStateOf(false) }
                    val onMenuClick: (() -> Unit)? =
                        if (ytItem == null) {
                            { autoMenuExpanded = true }
                        } else {
                            onItemLongClick?.let { callback -> { callback(ytItem) } }
                        }
                    val libraryItemContent: @Composable () -> Unit = {
                        Box {
                            LibraryItemContainer(
                                isGridView = isGridView,
                                onMenuClick = onMenuClick.takeIf { ytItem != null },
                                modifier = Modifier.combinedClickable(onClick = onClick, onLongClick = onMenuClick),
                                content = content,
                            )
                            DropdownMenuPopup(expanded = autoMenuExpanded, onDismissRequest = { autoMenuExpanded = false }) {
                                val builtin = BuiltinPlaylist.fromId("auto:${hiddenItem.id}")
                                val menuItemCount = if (builtin == null) 1 else 2
                                DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
                                    builtin?.let { builtin ->
                                        val playlist = builtin.playlist(stringResource(builtin.title))
                                        SpeedDialPinMenuItem(playlist, database, count = menuItemCount) { autoMenuExpanded = false }
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(Res.string.hide_from_library_local)) },
                                        shape = groupedMenuItemShapes(menuItemCount - 1, menuItemCount).shape,
                                        onClick = {
                                            HiddenLibraryItems.hide(hiddenItem)
                                            autoMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (ytItem is SongItem && !isGridView) {
                        SongSwipeActions(
                            ytItem,
                            onSwipeFeedback,
                            enabled = !guestPlaybackLocked && !ytItem.isUnavailable,
                            shape = RoundedCornerShape(ThumbnailCornerRadius),
                            content = libraryItemContent,
                        )
                    } else {
                        libraryItemContent()
                    }
                },
                scrollState = libraryGridState,
                onPlayAlbum = onPlayAlbum,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (onCreatePlaylist != null) {
            ScrollingAddButton(
                label = stringResource(Res.string.new_playlist),
                onClick = onCreatePlaylist,
                state = rememberScrollingFabState(libraryGridState),
                modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = bottomContentPadding).padding(16.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobileSongCollectionScreen(
    type: String,
    title: String,
    localPlaylistId: String?,
    database: MusicDatabase,
    playbackController: PlaybackController,
    onBack: () -> Unit,
    onMoreOptions: (PlaylistItem) -> Unit,
    onSongMenu: (SongItem, (() -> Unit)?, String?) -> Unit,
    onDownload: (List<SongItem>) -> Unit,
    onRemoveDownloads: (List<String>) -> Unit,
    onAddToPlaylist: (List<SongItem>) -> Unit,
    onSwipeFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 0.dp,
) {
    val scope = rememberCoroutineScope()
    var showAddSong by remember(localPlaylistId) { mutableStateOf(false) }
    val downloadFilter = if (localPlaylistId == null && type == "downloaded") rememberDownloadPlaylistFilter(database) else null
    val downloadFilterState = downloadFilter?.state?.collectAsState()?.value
    val storedPlaylist by remember(database, localPlaylistId) {
        localPlaylistId?.let { database.dao().playlist(it) } ?: flowOf(null)
    }.collectAsState(null)
    val isStoredCollection = localPlaylistId == null && type in setOf("downloaded", "cached")
    val isCachedCollection = localPlaylistId == null && type == "cached"
    val isLikedCollection = localPlaylistId == null && type == "liked"
    val isTopCollection = localPlaylistId == null && type == "top100"
    var topPeriod by remember(type) { mutableStateOf(TopPlaylistPeriod.ALL_TIME) }
    var topDirection by remember(type) { mutableStateOf(SortDirection.DESCENDING) }
    val playlistSortingKey = localPlaylistId?.let { "local:$it" } ?: "special:$type"
    var collectionEntries by remember(type) { mutableStateOf<List<CachedAudioEntity>>(emptyList()) }
    var collectionQuery by remember(type) { mutableStateOf("") }
    val defaultCollectionSort =
        when {
            type == "downloaded" -> Settings.shared.downloadedCollectionSort
            type == "cached" -> Settings.shared.cachedCollectionSort
            else -> CollectionSort.NEWEST
        }
    val defaultCollectionDirection =
        when {
            type == "downloaded" -> Settings.shared.downloadedCollectionSortDirection
            type == "cached" -> Settings.shared.cachedCollectionSortDirection
            else -> SortDirection.DESCENDING
        }
    val collectionSorting =
        Settings.shared.playlistCollectionSorting(
            playlistSortingKey,
            defaultCollectionSort,
            defaultCollectionDirection,
        )
    val collectionSort =
        collectionSorting.sort.let { saved ->
            if (isCachedCollection || saved != CollectionSort.MANUAL) saved else CollectionSort.NEWEST
        }
    val collectionDirection = collectionSorting.direction
    val cachedCustomOrder =
        remember(isCachedCollection, Settings.shared.cachedSongsCustomOrder) {
            if (isCachedCollection) Settings.shared.cachedSongsOrder() else emptyList()
        }
    val countIds =
        remember(isStoredCollection, collectionSort, collectionEntries) {
            if (isStoredCollection && collectionSort == CollectionSort.MOST_PLAYED) collectionEntries.map { it.songId } else emptyList()
        }
    val playCounts by remember(database, countIds) {
        if (countIds.isEmpty()) flowOf(emptyMap()) else database.collectionPlayCounts(countIds)
    }.collectAsState(emptyMap())
    val metadata =
        remember(collectionEntries, playCounts) {
            collectionEntries.associate {
                it.songId to
                    CollectionMeta(it.cachedAt, it.fileSize, it.lastAccessedAt, playCounts[it.songId] ?: 0)
            }
        }
    val playlistReorder =
        remember(localPlaylistId, database, scope) {
            MobilePlaylistReorder(
                scope = scope,
                persist = { mappingId, successorMappingId ->
                    moveSongInLocalPlaylist(database, checkNotNull(localPlaylistId), mappingId, successorMappingId)
                },
                reload = {
                    database
                        .dao()
                        .playlistSongs(checkNotNull(localPlaylistId))
                        .first()
                        .map { it.toSongItem() to it.map }
                },
            )
        }
    var loadedSongs by remember(type, localPlaylistId) { mutableStateOf<List<SongItem>>(emptyList()) }
    var isLoading by remember(type, localPlaylistId) { mutableStateOf(true) }
    var loadError by remember(type, localPlaylistId) { mutableStateOf(false) }
    var retryGeneration by remember(type, localPlaylistId) { mutableIntStateOf(0) }
    val defaultPlaylistSort = if (localPlaylistId != null) Settings.shared.playlistSongSort else Settings.shared.likedSongSort
    val defaultPlaylistDirection =
        if (localPlaylistId != null) Settings.shared.playlistSongSortDirection else Settings.shared.likedSongSortDirection
    val playlistSorting =
        Settings.shared.playlistSongSorting(
            playlistSortingKey,
            defaultPlaylistSort,
            defaultPlaylistDirection,
        )
    val playlistSort = playlistSorting.sort
    val playlistSortDirection = playlistSorting.direction
    val playlistReorderMode = playlistSort.isReordering(Settings.shared.playlistEditLock, localPlaylistId != null || type == "liked")
    val selection = rememberSelectionState(localPlaylistId ?: type)
    LaunchedEffect(downloadFilterState) { selection.exit() }
    var selectionQuery by remember(localPlaylistId ?: type) { mutableStateOf("") }
    var confirmRemoveSelected by remember(type) { mutableStateOf(false) }
    val playbackState by remember(playbackController) {
        playbackController.listState
    }.collectAsState(playbackController.state.value.listState())
    val blockedVersion by BlockedContent.version.collectAsState()
    val blocked = remember(blockedVersion) { BlockedContent.snapshot() }

    LaunchedEffect(type, localPlaylistId, database, retryGeneration, topPeriod.takeIf { isTopCollection }) {
        isLoading = true
        loadError = false
        if (type == "uploaded" && localPlaylistId == null) {
            launch {
                try {
                    withContext(Dispatchers.IO) {
                        database.refreshUploadedSongs(GlobalYouTubeRepository.instance, force = retryGeneration > 0)
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    loadError = true
                } finally {
                    isLoading = false
                }
            }
            database.dao().uploadedSongsByNameAsc().collect { stored ->
                loadedSongs = stored.map { it.toSongItem() }
                if (stored.isNotEmpty()) isLoading = false
            }
            return@LaunchedEffect
        }
        loadedSongs =
            try {
                val loaded =
                    if (localPlaylistId != null) {
                        database.refreshHistoryPlaylist(localPlaylistId)
                        database
                            .dao()
                            .playlistSongs(localPlaylistId)
                            .collect { entries ->
                                playlistReorder.update(entries.map { it.toSongItem() to it.map })
                                isLoading = false
                            }
                        return@LaunchedEffect
                    } else {
                        when (type) {
                            "liked" -> {
                                SongLikeState.likedSongsFlow.collect {
                                    loadedSongs = it
                                    isLoading = false
                                }
                                return@LaunchedEffect
                            }

                            "downloaded" -> {
                                database.dao().cachedAudioByKind(KIND_DOWNLOAD).collect { entries ->
                                    val storedSongs = database.dao().getSongsByIds(entries.map { it.songId }).associateBy { it.id }
                                    collectionEntries = entries
                                    loadedSongs =
                                        entries.filter(::isAvailableDownload).map { entry ->
                                            entry.toSongItem(storedSongs[entry.songId])
                                        }
                                    isLoading = false
                                }
                                return@LaunchedEffect
                            }

                            "top100" -> {
                                database
                                    .mostPlayedHistorySongs(
                                        sinceMs = topPeriod.fromTimestamp(Clock.System.now().toEpochMilliseconds()),
                                    ).collect { songs ->
                                        loadedSongs = songs
                                        isLoading = false
                                    }
                                return@LaunchedEffect
                            }

                            "cached" -> {
                                database.dao().cachedAudioByKind(KIND_CACHE).collect { entries ->
                                    val storedSongs = database.dao().getSongsByIds(entries.map { it.songId }).associateBy { it.id }
                                    collectionEntries = entries
                                    loadedSongs =
                                        entries.map { entry ->
                                            entry.toSongItem(storedSongs[entry.songId])
                                        }
                                    isLoading = false
                                }
                                return@LaunchedEffect
                            }

                            "podcasts" -> {
                                val remoteEpisodes =
                                    runCatching {
                                        GlobalYouTubeRepository.instance.getNewPodcastEpisodes()
                                    }.getOrDefault(emptyList())
                                if (remoteEpisodes.isNotEmpty()) {
                                    remoteEpisodes
                                } else {
                                    database
                                        .dao()
                                        .savedPodcastEpisodesByCreateDateAsc()
                                        .first()
                                        .map { it.toSongItem() }
                                }
                            }

                            "SE" -> {
                                val remoteEpisodes =
                                    runCatching {
                                        GlobalYouTubeRepository.instance.getSavedEpisodes(limit = null)
                                    }.getOrDefault(emptyList())
                                if (remoteEpisodes.isNotEmpty()) {
                                    remoteEpisodes.map { it.episodeToSongItem() }
                                } else {
                                    database
                                        .dao()
                                        .savedPodcastEpisodesByCreateDateAsc()
                                        .first()
                                        .map { it.toSongItem() }
                                }
                            }

                            else -> {
                                emptyList()
                            }
                        }
                    }
                loaded
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                loadError = true
                emptyList()
            }
        isLoading = false
    }

    val songMetadataRevision by SongMetadataState.revision.collectAsState()
    val likedSongRecency by SongLikeState.likedSongRecency.collectAsState()
    val listeningTimes = SongMetadataState.listeningTimes(playlistSort == PlaylistSongSort.LISTENING_TIME)
    val playlistEntries = remember(playlistReorder.entries, blocked) { playlistReorder.entries.filterNot { blocked.isBlocked(it.first) } }
    val baseSongs =
        remember(localPlaylistId, playlistEntries, loadedSongs, blocked) {
            if (localPlaylistId != null) playlistEntries.map { it.first } else loadedSongs.filterNot(blocked::isBlocked)
        }
    val artistAliases = if (isStoredCollection && collectionSort == CollectionSort.ARTIST) ArtistNameAliases.aliases else emptyMap()
    val songs =
        remember(
            baseSongs,
            likedSongRecency,
            songMetadataRevision,
            listeningTimes,
            isLikedCollection,
            isTopCollection,
            topDirection,
            playlistSort,
            playlistSortDirection,
            playlistReorderMode,
            isStoredCollection,
            isCachedCollection,
            metadata,
            downloadFilterState,
            collectionQuery,
            collectionSort,
            collectionDirection,
            cachedCustomOrder,
            artistAliases,
        ) {
            if (isStoredCollection) {
                (
                    downloadFilterState?.apply(
                        baseSongs,
                    ) ?: baseSongs
                ).presentCollection(
                    collectionQuery,
                    collectionSort,
                    collectionDirection,
                    customOrder = if (isCachedCollection) cachedCustomOrder else emptyList(),
                    artistAliases = artistAliases,
                ) {
                    metadata[it.id]
                }
            } else if (isTopCollection) {
                baseSongs.sortedForTopPlaylist(topDirection)
            } else if (localPlaylistId != null && !playlistReorderMode) {
                baseSongs.sortedForPlaylist(playlistSort, playlistSortDirection, listeningTimes = listeningTimes)
            } else if (isLikedCollection && !playlistReorderMode) {
                baseSongs.sortedForLikedPlaylist(playlistSort, playlistSortDirection, likedSongRecency, listeningTimes)
            } else {
                baseSongs
            }
        }
    val errorText = stringResource(Res.string.error)
    val retryText = stringResource(Res.string.retry)
    val builtin = BuiltinPlaylist.fromId(localPlaylistId ?: "auto:$type")
    val resolvedTitle = builtin?.let { stringResource(it.title) } ?: title

    when {
        isLoading -> {
            LoadingScreen(modifier.fillMaxSize())
        }

        loadError && loadedSongs.isEmpty() -> {
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(errorText)
                Button(onClick = { retryGeneration++ }, modifier = Modifier.padding(top = 12.dp), shapes = ButtonDefaults.shapes()) {
                    Text(retryText)
                }
            }
        }

        else -> {
            val customCover =
                if (localPlaylistId ==
                    null
                ) {
                    Settings.shared.collectionCovers[type]
                } else {
                    storedPlaylist?.playlist?.customThumbnailUrl
                }
            PopupVisibility(visible = showAddSong && localPlaylistId != null) {
                ModalBottomSheet(onDismissRequest = { showAddSong = false }) {
                    AddSongSheetContent(
                        database = database,
                        isLocalPlaylist = true,
                        existingSongIds = baseSongs.mapTo(mutableSetOf()) { it.id },
                        onDismiss = { showAddSong = false },
                        onAddSong = { song, allowDuplicate ->
                            scope.launch {
                                addSongToStoredPlaylist(
                                    database,
                                    GlobalYouTubeRepository.instance,
                                    checkNotNull(localPlaylistId),
                                    song,
                                    allowDuplicate,
                                ).onFailure { onSwipeFeedback(errorText) }
                            }
                        },
                    )
                }
            }
            val playlist =
                remember(type, localPlaylistId, resolvedTitle, baseSongs, storedPlaylist, customCover) {
                    PlaylistItem(
                        id = localPlaylistId ?: type,
                        title = if (builtin != null) resolvedTitle else storedPlaylist?.title ?: resolvedTitle,
                        thumbnail = customCover ?: storedPlaylist?.thumbnailUrl ?: baseSongs.firstOrNull()?.thumbnail,
                        customThumbnail = customCover,
                        author = null,
                        songCount = "${baseSongs.size}",
                        isEditable = storedPlaylist?.playlist?.isEditable == true,
                        isLocal = localPlaylistId != null,
                    )
                }
            val fallbackIcon =
                when (type) {
                    "liked" -> SnuggleIcons.Filled.Favorite
                    "downloaded" -> SnuggleIcons.Outlined.Download
                    "top100" -> SnuggleIcons.AutoMirrored.Outlined.TrendingUp
                    "cached" -> SnuggleIcons.Outlined.Cached
                    "uploaded" -> SnuggleIcons.Outlined.Backup
                    "podcasts" -> SnuggleIcons.Filled.Podcasts
                    "SE" -> SnuggleIcons.AutoMirrored.Outlined.QueueMusic
                    else -> SnuggleIcons.AutoMirrored.Rounded.QueueMusic
                }

            val metadataRevision by SongMetadataState.revision.collectAsState()
            val displayedSongs = remember(songs, selectionQuery, metadataRevision) { songs.filterForPlaylistSearch(selectionQuery) }

            fun key(song: SongItem) =
                if (isLikedCollection) {
                    song.id
                } else {
                    song.playlistOccurrenceKey(
                        songs
                            .indexOfFirst {
                                it === song
                            }.coerceAtLeast(0),
                    )
                }
            val displayedRows =
                remember(songs, displayedSongs, isLikedCollection) {
                    val visible = displayedSongs.toSet()
                    songs.mapIndexedNotNull { index, song ->
                        if (song in visible) song to (if (isLikedCollection) song.id else song.playlistOccurrenceKey(index)) else null
                    }
                }
            val selectedSongs =
                remember(displayedRows, selection.active, selection.selectedIds) {
                    if (selection.active) displayedRows.filter { selection.isSelected(it.second) }.map { it.first } else emptyList()
                }
            val displayedKeys = remember(displayedRows) { displayedRows.mapTo(mutableSetOf()) { it.second } }

            fun openSongMenu(song: SongItem) {
                val mapping = playlistEntries.firstOrNull { it.first === song }?.second
                onSongMenu(
                    song,
                    mapping?.let { selected ->
                        {
                            scope.launch { removeSongFromLocalPlaylist(database, selected).onFailure { loadError = true } }
                        }
                    },
                    null,
                )
            }
            PlaylistContent(
                isTrackSelected = { selection.isSelected(key(it)) },
                trackContainer = { song, _, content ->
                    SongSwipeActions(song, onSwipeFeedback, enabled = !playlistReorderMode, content = content)
                },
                playlist = playlist,
                songs = displayedSongs,
                artworkSongs = baseSongs,
                onAddSong = if (localPlaylistId != null) ({ showAddSong = true }) else null,
                searchQuery = selectionQuery,
                onSearchQueryChange = { selectionQuery = it },
                text = playlistContentText(useTrackCount = localPlaylistId == null && type in setOf("podcasts", "SE")),
                onPlayAll = {
                    if (songs.isNotEmpty()) playbackController.play(songs.first(), songs)
                },
                onShuffle = {
                    playbackController.shuffleQueue(songs)
                },
                onMoreOptions =
                    when {
                        localPlaylistId != null -> {
                            { onMoreOptions(playlist.copy(isLocal = true)) }
                        }

                        else -> {
                            { onMoreOptions(playlist.copy(id = "auto:$type")) }
                        }
                    },
                onTrackClick = { song, index ->
                    if (selection.active) {
                        selection.toggle(displayedRows[index].second)
                    } else {
                        val target = songs.indexOfPlaylistOccurrence(song)
                        if (target >= 0) playbackController.playQueue(songs, target)
                    }
                },
                onTrackLongClick = { song ->
                    selection.selectRange(key(song), displayedRows.map { it.second })
                },
                selectionActive = selection.active,
                selectionControls = {
                    SongSelectionControls(
                        selectedCount = selectedSongs.size,
                        selectedSongs = selectedSongs,
                        onPlay = { selectedSongs.firstOrNull()?.let { playbackController.play(it, selectedSongs) } },
                        onShuffle = { playbackController.shuffleQueue(selectedSongs) },
                        allSelected = selection.allSelected(displayedKeys),
                        onDone = selection::exit,
                        onSelectAll = { selection.toggleAll(displayedKeys) },
                        onPlayNext = { playbackController.playNext(selectedSongs) },
                        onAddToQueue = { playbackController.addToQueue(selectedSongs) },
                        onDownload = { onDownload(selectedSongs) },
                        onAddToPlaylist = { onAddToPlaylist(selectedSongs) },
                        onRemove =
                            when {
                                isLikedCollection -> {
                                    { SongLikeState.removeLikes(selectedSongs.map { it.id }) }
                                }

                                localPlaylistId != null -> {
                                    {
                                        val keys = selectedSongs.mapTo(mutableSetOf(), ::key)
                                        val mappings = playlistEntries.filter { key(it.first) in keys }.map { it.second }
                                        selection.exit()
                                        scope.launch {
                                            for (mapping in mappings) {
                                                if (removeSongFromLocalPlaylist(database, mapping).isFailure) {
                                                    loadError = true
                                                    break
                                                }
                                            }
                                        }
                                    }
                                }

                                type == "downloaded" -> {
                                    { confirmRemoveSelected = true }
                                }

                                else -> {
                                    null
                                }
                            },
                        removeLabel =
                            if (type == "downloaded") {
                                stringResource(Res.string.remove_selected_count, selectedSongs.size)
                            } else {
                                null
                            },
                    )
                },
                trackTrailingContent = { song, index ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (selection.active) {
                            val occurrenceKey = displayedRows[index].second
                            Checkbox(checked = selection.isSelected(occurrenceKey), onCheckedChange = { selection.toggle(occurrenceKey) })
                        } else {
                            IconButton(
                                modifier = Modifier.navigationPopupSource(),
                                onClick = { openSongMenu(song) },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(SnuggleIcons.Default.MoreVert, stringResource(Res.string.more_options))
                            }
                        }
                    }
                },
                onTrackMenuClick = { song, _ -> openSongMenu(song) },
                reorderMode = playlistReorderMode,
                onReorder = { fromIndex, toIndex ->
                    val from = displayedSongs.getOrNull(fromIndex)
                    val to = displayedSongs.getOrNull(toIndex)
                    if (from != null && to != null) {
                        if (localPlaylistId != null) {
                            val fromMappingId = playlistEntries.firstOrNull { it.first === from }?.second?.id
                            val toMappingId = playlistEntries.firstOrNull { it.first === to }?.second?.id
                            if (fromMappingId != null && toMappingId != null) {
                                playlistReorder.move(
                                    fromMappingId,
                                    toMappingId,
                                    selectedSongs.mapNotNullTo(mutableSetOf()) { it.playlistLocalMappingId },
                                )
                            }
                        } else if (isLikedCollection) {
                            SongLikeState.moveLike(from.id, to.id, selectedSongs.mapTo(mutableSetOf()) { it.id })
                        }
                    }
                },
                onReorderFinished = { playlistReorder.commit { onSwipeFeedback(errorText) } },
                aboveOrderControls =
                    if (isStoredCollection && downloadFilter != null) {
                        { DownloadPlaylistFilterBar(downloadFilter, database) }
                    } else {
                        null
                    },
                orderControls =
                    if (isStoredCollection) {
                        {
                            Column {
                                CollectionFilterBar(
                                    showSearch = false,
                                    text =
                                        collectionFilterBarText(
                                            includeManual =
                                                isCachedCollection &&
                                                    (collectionSort == CollectionSort.MANUAL || cachedCustomOrder.isNotEmpty()),
                                        ),
                                    query = collectionQuery,
                                    onQueryChange = { collectionQuery = it },
                                    sort = collectionSort,
                                    onSortChange = {
                                        Settings.shared.setPlaylistCollectionSorting(
                                            playlistSortingKey,
                                            SavedPlaylistCollectionSorting(it, it.defaultDirection),
                                        )
                                    },
                                    sortDirection = collectionDirection,
                                    onSortDirectionChange = {
                                        Settings.shared.setPlaylistCollectionSorting(
                                            playlistSortingKey,
                                            SavedPlaylistCollectionSorting(collectionSort, it),
                                        )
                                    },
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    } else if (isTopCollection) {
                        {
                            TopPlaylistOrderControls(
                                text = topPlaylistOrderControlsText(),
                                period = topPeriod,
                                sortDirection = topDirection,
                                onPeriodChange = { topPeriod = it },
                                onSortDirectionChange = { topDirection = it },
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else if (isLikedCollection || localPlaylistId != null) {
                        {
                            PlaylistOrderControls(
                                text = playlistOrderControlsText(),
                                sort = playlistSort,
                                sortDirection = playlistSortDirection,
                                reorderMode = playlistReorderMode,
                                canReorder = true,
                                onSortChange = {
                                    Settings.shared.setPlaylistSongSorting(
                                        playlistSortingKey,
                                        SavedPlaylistSongSorting(it, playlistSortDirection),
                                    )
                                },
                                onSortDirectionChange = {
                                    Settings.shared.setPlaylistSongSorting(
                                        playlistSortingKey,
                                        SavedPlaylistSongSorting(playlistSort, it),
                                    )
                                },
                                onReorderModeChange = {
                                    Settings.shared.playlistEditLock = !it
                                },
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        null
                    },
                onBackClick = onBack,
                fallbackIcon = fallbackIcon,
                cover = if (localPlaylistId == null && customCover == null) libraryCover(type) else null,
                currentSongId = playbackState.currentSongId,
                currentQueueItemId = playbackState.originalQueueItemId,
                currentSongOccurrenceKey = playbackState.currentSongOccurrenceKey,
                isPlaying = playbackState.isPlaying,
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                modifier = modifier.fillMaxSize(),
            )
            PopupVisibility(visible = confirmRemoveSelected) {
                AlertDialog(
                    onDismissRequest = { confirmRemoveSelected = false },
                    title = {
                        Text(
                            pluralStringResource(Res.plurals.stored_remove_selected_title, selectedSongs.size, selectedSongs.size),
                        )
                    },
                    text = { Text(stringResource(Res.string.stored_remove_selected_message)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                confirmRemoveSelected = false
                                onRemoveDownloads(selectedSongs.map(SongItem::id))
                                selection.exit()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.remove), color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { confirmRemoveSelected = false },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }
        }
    }
}
