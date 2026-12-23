package snuggle.musix.aberrant.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import snuggle.musix.aberrant.viewmodels.LibraryCollectionInfo
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing
import snuggle.musix.aberrant.ui.theme.NothingTextStyles
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.LocalPlayerConnection
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.AlbumViewTypeKey
import snuggle.musix.aberrant.constants.CONTENT_TYPE_HEADER
import snuggle.musix.aberrant.constants.CONTENT_TYPE_PLAYLIST
import snuggle.musix.aberrant.constants.GridItemSize
import snuggle.musix.aberrant.constants.GridItemsSizeKey
import snuggle.musix.aberrant.constants.GridThumbnailHeight
import snuggle.musix.aberrant.constants.LibraryViewType
import snuggle.musix.aberrant.constants.MixSortDescendingKey
import snuggle.musix.aberrant.constants.MixSortType
import snuggle.musix.aberrant.constants.MixSortTypeKey
import snuggle.musix.aberrant.constants.ShowBottomPlaylistKey
import snuggle.musix.aberrant.constants.ShowCachedPlaylistKey
import snuggle.musix.aberrant.constants.ShowDownloadedPlaylistKey
import snuggle.musix.aberrant.constants.ShowExportedPlaylistKey
import snuggle.musix.aberrant.constants.ShowLikedPlaylistKey
import snuggle.musix.aberrant.constants.ShowTopPlaylistKey
import snuggle.musix.aberrant.constants.YtmSyncKey
import snuggle.musix.aberrant.db.entities.Album
import snuggle.musix.aberrant.db.entities.Artist
import snuggle.musix.aberrant.db.entities.Playlist
import snuggle.musix.aberrant.db.entities.PlaylistEntity
import snuggle.musix.aberrant.extensions.reversed
import snuggle.musix.aberrant.extensions.toMediaItem
import snuggle.musix.aberrant.extensions.togglePlayPause
import snuggle.musix.aberrant.playback.queues.ListQueue
import snuggle.musix.aberrant.ui.component.AlbumGridItem
import snuggle.musix.aberrant.ui.component.SongListItem
import snuggle.musix.aberrant.ui.menu.SongMenu
import snuggle.musix.aberrant.ui.component.AlbumListItem
import snuggle.musix.aberrant.ui.component.ArtistGridItem
import snuggle.musix.aberrant.ui.component.ArtistListItem
import snuggle.musix.aberrant.ui.component.AutoPlaylistButton
import snuggle.musix.aberrant.ui.component.LibraryPlaylistGridItem
import snuggle.musix.aberrant.ui.component.LibraryPlaylistListItem
import snuggle.musix.aberrant.ui.component.LocalMenuState
import snuggle.musix.aberrant.ui.component.SortHeader
import snuggle.musix.aberrant.ui.menu.AlbumMenu
import snuggle.musix.aberrant.ui.menu.ArtistMenu
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.utils.rememberPreference
import snuggle.musix.aberrant.viewmodels.LibraryMixViewModel
import java.text.Collator
import java.time.LocalDateTime
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(
  ExperimentalMaterial3Api::class,
  ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun LibraryMixScreen(
  navController: NavController,
  filterContent: @Composable () -> Unit,
  onOpenFollowedArtists: () -> Unit = {},
  viewModel: LibraryMixViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val haptic = LocalHapticFeedback.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  var viewType by rememberEnumPreference(AlbumViewTypeKey, LibraryViewType.GRID)
  val (sortType, onSortTypeChange) = rememberEnumPreference(MixSortTypeKey, MixSortType.CREATE_DATE)
  val (sortDescending, onSortDescendingChange) = rememberPreference(MixSortDescendingKey, true)
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

  val (ytmSync) = rememberPreference(YtmSyncKey, true)

  val topSize by viewModel.topValue.collectAsState(initial = 50)
  val likedPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(id = UUID.randomUUID().toString(), name = stringResource(R.string.liked)),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val downloadPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(id = UUID.randomUUID().toString(), name = stringResource(R.string.offline)),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val topPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.my_top) + " $topSize",
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val cachePlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.cached_playlist),
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val uploadedPlaylist =
    Playlist(
      playlist =
        PlaylistEntity(
          id = UUID.randomUUID().toString(),
          name = stringResource(R.string.uploaded_playlist),
        ),
      songCount = 0,
      songThumbnails = emptyList(),
    )

  val (showLiked) = rememberPreference(ShowLikedPlaylistKey, true)
  val (showDownloaded) = rememberPreference(ShowDownloadedPlaylistKey, true)
  val (showExported) = rememberPreference(ShowExportedPlaylistKey, true)
  val (showTop) = rememberPreference(ShowTopPlaylistKey, true)
  val (showBottom) = rememberPreference(ShowBottomPlaylistKey, true)
  val (showCached) = rememberPreference(ShowCachedPlaylistKey, true)

  val albums = viewModel.albums.collectAsState()
  val artist = viewModel.artists.collectAsState()
  val playlist = viewModel.playlists.collectAsState()
  val recentSongs by viewModel.recentSongs.collectAsState()
  val favouritesInfo by viewModel.favouritesInfo.collectAsState()
  val mostPlayedInfo by viewModel.mostPlayedInfo.collectAsState()
  val downloadsInfo by viewModel.downloadsInfo.collectAsState()
  val cachedInfo by viewModel.cachedInfo.collectAsState()
  val followedArtistsInfo =
    LibraryCollectionInfo(
      count = artist.value.size,
      thumbnails = artist.value.mapNotNull { it.artist.thumbnailUrl }.distinct().take(2),
    )

  val collator = Collator.getInstance(Locale.getDefault())
  collator.strength = Collator.PRIMARY

  fun <T> List<T>.sortItems(): List<T> {
    return when (sortType) {
      MixSortType.CREATE_DATE ->
        this.sortedBy { item ->
          when (item) {
            is Album -> item.album.bookmarkedAt
            is Artist -> item.artist.bookmarkedAt
            is Playlist -> item.playlist.createdAt
            else -> LocalDateTime.now()
          }
        }
      MixSortType.NAME ->
        this.sortedWith(
          compareBy(collator) { item ->
            when (item) {
              is Album -> item.album.title
              is Artist -> item.artist.name
              is Playlist -> item.playlist.name
              else -> ""
            }
          },
        )
      MixSortType.LAST_UPDATED ->
        this.sortedBy { item ->
          when (item) {
            is Album -> item.album.lastUpdateTime
            is Artist -> item.artist.lastUpdateTime
            is Playlist -> item.playlist.lastUpdateTime
            else -> LocalDateTime.now()
          }
        }
    }.reversed(sortDescending)
  }

  val sortedPlaylists = playlist.value.sortItems()
  val pinnedPlaylists = sortedPlaylists.filter { it.playlist.isPinned }
  val otherPlaylists = sortedPlaylists.filterNot { it.playlist.isPinned }
  val allPlaylists = (pinnedPlaylists + otherPlaylists).distinctBy { it.id }
  val sortedArtists = artist.value.sortItems()
  val sortedAlbums = albums.value.sortItems()

  val coroutineScope = rememberCoroutineScope()

  val lazyListState = rememberLazyListState()
  val lazyGridState = rememberLazyGridState()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      when (viewType) {
        LibraryViewType.LIST -> lazyListState.animateScrollToItem(0)
        LibraryViewType.GRID -> lazyGridState.animateScrollToItem(0)
      }
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  LaunchedEffect(Unit) {
    if (ytmSync) {
      withContext(Dispatchers.IO) { viewModel.syncAllLibrary() }
    }
  }

  val isRefreshing by viewModel.isRefreshing.collectAsState()
  val pullRefreshState = rememberPullToRefreshState()

  val headerContent =
    @Composable {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
      ) {
        SortHeader(
          sortType = sortType,
          sortDescending = sortDescending,
          onSortTypeChange = onSortTypeChange,
          onSortDescendingChange = onSortDescendingChange,
          sortTypeText = { type ->
            when (type) {
              MixSortType.CREATE_DATE -> R.string.sort_by_create_date
              MixSortType.LAST_UPDATED -> R.string.sort_by_last_updated
              MixSortType.NAME -> R.string.sort_by_name
            }
          },
        )
      }
    }

  PullToRefreshBox(
    state = pullRefreshState,
    isRefreshing = isRefreshing,
    onRefresh = viewModel::refresh,
    modifier = Modifier.fillMaxSize(),
    indicator = {
      PullToRefreshDefaults.LoadingIndicator(
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        modifier = Modifier.align(Alignment.TopCenter),
      )
    },
  ) {
    when (viewType) {
      LibraryViewType.LIST ->
        LazyColumn(
          state = lazyListState,
          contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
          modifier = Modifier.fillMaxSize(),
        ) {
          item(
            key = "filter",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            filterContent()
          }

          item(
            key = "auto_playlists_grid",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            LibraryCollectionTiles(
              favouritesInfo = favouritesInfo,
              followedArtistsInfo = followedArtistsInfo,
              mostPlayedInfo = mostPlayedInfo,
              downloadsInfo = downloadsInfo,
              cachedInfo = cachedInfo,
              topSize = topSize.toString().toIntOrNull() ?: 50,
              onOpenFavourites = { navController.navigate("auto_playlist/liked") },
              onOpenFollowedArtists = onOpenFollowedArtists,
              onOpenMostPlayed = { navController.navigate("top_playlist/$topSize") },
              onOpenDownloads = { navController.navigate("auto_playlist/downloaded") },
              onOpenCached = { navController.navigate("cache_playlist/cached") },
            )
          }

          item(
            key = "header",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            headerContent()
          }

          if (allPlaylists.isEmpty()) {
            item(
              key = "playlists_empty",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = stringResource(R.string.library_playlist_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = allPlaylists,
              key = { "playlist_${it.id}" },
              contentType = { CONTENT_TYPE_PLAYLIST },
            ) { playlist ->
              LibraryPlaylistListItem(
                navController = navController,
                menuState = menuState,
                coroutineScope = coroutineScope,
                playlist = playlist,
                modifier = Modifier.animateItem(),
              )
            }
          }

          item(
            key = "recent_songs_header",
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Recent Songs",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              TextButton(onClick = { navController.navigate("history") }) {
                Text(
                  text = "More",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (recentSongs.isEmpty()) {
            item(
              key = "recent_songs_empty",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = "Songs you play will show up here",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = recentSongs,
              key = { "recent_${it.id}" },
              contentType = { "recent_song" },
            ) { song ->
              SongListItem(
                song = song,
                isActive = song.id == mediaMetadata?.id,
                isPlaying = isPlaying,
                showInLibraryIcon = true,
                trailingContent = {
                  IconButton(
                    onClick = {
                      menuState.show {
                        SongMenu(
                          originalSong = song,
                          navController = navController,
                          onDismiss = menuState::dismiss,
                        )
                      }
                    },
                  ) {
                    Icon(
                      painter = painterResource(R.drawable.more_vert),
                      contentDescription = null,
                    )
                  }
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = {
                        if (song.id == mediaMetadata?.id) {
                          playerConnection.player.togglePlayPause()
                        } else {
                          playerConnection.playQueue(
                            ListQueue(
                              title = "Recent Songs",
                              items = recentSongs.map { it.toMediaItem() },
                              startIndex = recentSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0),
                            ),
                          )
                        }
                      },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          SongMenu(
                            originalSong = song,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }

          if (sortedAlbums.isNotEmpty()) {
            item(
              key = "albums_header",
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_albums),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedAlbums.distinctBy { it.id },
              key = { "album_${it.id}" },
              contentType = { "album" },
            ) { item ->
              AlbumListItem(
                album = item,
                isActive = item.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                trailingContent = {
                  IconButton(
                    onClick = {
                      menuState.show {
                        AlbumMenu(
                          originalAlbum = item,
                          navController = navController,
                          onDismiss = menuState::dismiss,
                        )
                      }
                    },
                  ) {
                    Icon(
                      painter = painterResource(R.drawable.more_vert),
                      contentDescription = null,
                    )
                  }
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("album/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          AlbumMenu(
                            originalAlbum = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }
        }
      LibraryViewType.GRID ->
        LazyVerticalGrid(
          state = lazyGridState,
          columns =
            GridCells.Adaptive(
              minSize =
                GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
            ),
          contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
          modifier = Modifier.fillMaxSize(),
        ) {
          item(
            key = "filter",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            filterContent()
          }

          item(
            key = "auto_playlists_grid",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            LibraryCollectionTiles(
              favouritesInfo = favouritesInfo,
              followedArtistsInfo = followedArtistsInfo,
              mostPlayedInfo = mostPlayedInfo,
              downloadsInfo = downloadsInfo,
              cachedInfo = cachedInfo,
              topSize = topSize.toString().toIntOrNull() ?: 50,
              onOpenFavourites = { navController.navigate("auto_playlist/liked") },
              onOpenFollowedArtists = onOpenFollowedArtists,
              onOpenMostPlayed = { navController.navigate("top_playlist/$topSize") },
              onOpenDownloads = { navController.navigate("auto_playlist/downloaded") },
              onOpenCached = { navController.navigate("cache_playlist/cached") },
            )
          }

          item(
            key = "header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            headerContent()
          }

          if (allPlaylists.isEmpty()) {
            item(
              key = "playlists_empty",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = stringResource(R.string.library_playlist_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = allPlaylists,
              key = { "playlist_${it.id}" },
              contentType = { CONTENT_TYPE_PLAYLIST },
            ) { playlist ->
              LibraryPlaylistGridItem(
                navController = navController,
                menuState = menuState,
                coroutineScope = coroutineScope,
                playlist = playlist,
                modifier = Modifier.animateItem(),
              )
            }
          }

          item(
            key = "recent_songs_header",
            span = { GridItemSpan(maxLineSpan) },
            contentType = CONTENT_TYPE_HEADER,
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Recent Songs",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              TextButton(onClick = { navController.navigate("history") }) {
                Text(
                  text = "More",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (recentSongs.isEmpty()) {
            item(
              key = "recent_songs_empty",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              Text(
                text = "Songs you play will show up here",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              )
            }
          } else {
            items(
              items = recentSongs,
              key = { "recent_${it.id}" },
              span = { GridItemSpan(maxLineSpan) },
              contentType = { "recent_song" },
            ) { song ->
              SongListItem(
                song = song,
                isActive = song.id == mediaMetadata?.id,
                isPlaying = isPlaying,
                showInLibraryIcon = true,
                trailingContent = {
                  IconButton(
                    onClick = {
                      menuState.show {
                        SongMenu(
                          originalSong = song,
                          navController = navController,
                          onDismiss = menuState::dismiss,
                        )
                      }
                    },
                  ) {
                    Icon(
                      painter = painterResource(R.drawable.more_vert),
                      contentDescription = null,
                    )
                  }
                },
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = {
                        if (song.id == mediaMetadata?.id) {
                          playerConnection.player.togglePlayPause()
                        } else {
                          playerConnection.playQueue(
                            ListQueue(
                              title = "Recent Songs",
                              items = recentSongs.map { it.toMediaItem() },
                              startIndex = recentSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0),
                            ),
                          )
                        }
                      },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          SongMenu(
                            originalSong = song,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }

          if (sortedAlbums.isNotEmpty()) {
            item(
              key = "albums_header",
              span = { GridItemSpan(maxLineSpan) },
              contentType = CONTENT_TYPE_HEADER,
            ) {
              androidx.compose.material3.Text(
                text = stringResource(R.string.filter_albums),
                style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
              )
            }

            items(
              items = sortedAlbums.distinctBy { it.id },
              key = { "album_${it.id}" },
              contentType = { "album" },
            ) { item ->
              AlbumGridItem(
                album = item,
                isActive = item.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = coroutineScope,
                fillMaxWidth = true,
                modifier =
                  Modifier.fillMaxWidth()
                    .combinedClickable(
                      onClick = { navController.navigate("album/${item.id}") },
                      onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                          AlbumMenu(
                            originalAlbum = item,
                            navController = navController,
                            onDismiss = menuState::dismiss,
                          )
                        }
                      },
                    )
                    .animateItem(),
              )
            }
          }
        }
    }
  }
}

@Composable
private fun LibraryCollectionTiles(
  favouritesInfo: LibraryCollectionInfo?,
  followedArtistsInfo: LibraryCollectionInfo,
  mostPlayedInfo: LibraryCollectionInfo?,
  downloadsInfo: LibraryCollectionInfo?,
  cachedInfo: LibraryCollectionInfo?,
  topSize: Int,
  onOpenFavourites: () -> Unit,
  onOpenFollowedArtists: () -> Unit,
  onOpenMostPlayed: () -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenCached: () -> Unit,
) {
  val isNothing = MaterialTheme.isNothingTheme
  val tokens = MaterialTheme.nothing
  val containerColor =
    if (isNothing) tokens.surface1 else MaterialTheme.colorScheme.surfaceContainerHigh
  val cardShape = RoundedCornerShape(20.dp)

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    SimpWideLibraryCard(
      title = stringResource(R.string.liked),
      subtitle =
        when {
          favouritesInfo == null -> null
          favouritesInfo.count == 0 -> "Songs you like will show up here"
          else -> pluralStringResource(R.plurals.n_song, favouritesInfo.count, favouritesInfo.count)
        },
      thumbnails = favouritesInfo?.thumbnails,
      containerColor = containerColor,
      shape = cardShape,
      onClick = onOpenFavourites,
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpGridLibraryCard(
        title = "Followed Artists",
        countText =
          pluralStringResource(
            R.plurals.n_artist,
            followedArtistsInfo.count,
            followedArtistsInfo.count,
          ),
        thumbnails = followedArtistsInfo.thumbnails,
        round = true,
        containerColor = containerColor,
        shape = cardShape,
        modifier = Modifier.weight(1f),
        onClick = onOpenFollowedArtists,
      )
      SimpGridLibraryCard(
        title = "Most Played Songs",
        countText =
          mostPlayedInfo?.let {
            pluralStringResource(R.plurals.n_song, it.count, it.count)
          } ?: "${topSize} tracks",
        thumbnails = mostPlayedInfo?.thumbnails,
        round = false,
        containerColor = containerColor,
        shape = cardShape,
        modifier = Modifier.weight(1f),
        onClick = onOpenMostPlayed,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SimpGridLibraryCard(
        title = "Downloads",
        countText =
          downloadsInfo?.let { pluralStringResource(R.plurals.n_song, it.count, it.count) },
        thumbnails = downloadsInfo?.thumbnails,
        round = false,
        containerColor = containerColor,
        shape = cardShape,
        modifier = Modifier.weight(1f),
        onClick = onOpenDownloads,
      )
      SimpGridLibraryCard(
        title = "Cached Songs",
        countText =
          cachedInfo?.let { pluralStringResource(R.plurals.n_song, it.count, it.count) },
        thumbnails = cachedInfo?.thumbnails,
        round = false,
        containerColor = containerColor,
        shape = cardShape,
        modifier = Modifier.weight(1f),
        onClick = onOpenCached,
      )
    }
  }
}

@Composable
private fun SimpWideLibraryCard(
  title: String,
  subtitle: String?,
  thumbnails: List<String>?,
  containerColor: Color,
  shape: Shape,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().height(132.dp),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = containerColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp).height(132.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f).padding(end = 14.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
          )
        }
      }
      LibrarySleeveFan(
        thumbnails = thumbnails,
        slots = 3,
        sleeve = 74.dp,
        spread = 40.dp,
        tilt = 11f,
        round = false,
        ring = containerColor,
        modifier = Modifier.size(width = 150.dp, height = 110.dp),
      )
    }
  }
}

@Composable
private fun SimpGridLibraryCard(
  title: String,
  countText: String?,
  thumbnails: List<String>?,
  round: Boolean,
  containerColor: Color,
  shape: Shape,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = modifier.height(118.dp),
    shape = shape,
    colors = CardDefaults.cardColors(containerColor = containerColor),
  ) {
    Box(Modifier.fillMaxWidth().height(118.dp)) {
      LibrarySleeveFan(
        thumbnails = thumbnails,
        slots = 2,
        sleeve = 40.dp,
        spread = 20.dp,
        tilt = 9f,
        round = round,
        ring = containerColor,
        modifier =
          Modifier.align(Alignment.TopEnd)
            .padding(top = 12.dp, end = 10.dp)
            .size(width = 62.dp, height = 46.dp),
      )
      Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (countText != null) {
          Text(
            text = countText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun LibrarySleeveFan(
  thumbnails: List<String>?,
  slots: Int,
  sleeve: Dp,
  spread: Dp,
  tilt: Float,
  round: Boolean,
  ring: Color,
  modifier: Modifier = Modifier,
) {
  Box(modifier, contentAlignment = Alignment.Center) {
    if (thumbnails == null) return@Box
    val sleeveShape = if (round) CircleShape else RoundedCornerShape(10.dp)
    val covers = thumbnails.take(slots)
    val count = if (covers.isEmpty()) slots else covers.size
    for (i in 0 until count) {
      val step = i - (count - 1) / 2f
      val placed =
        Modifier.size(sleeve).graphicsLayer {
          translationX = (spread * step).toPx()
          rotationZ = tilt * step
        }
      if (covers.isEmpty()) {
        LibraryEmptySleeve(sleeveShape, placed)
      } else {
        AsyncImage(
          model =
            ImageRequest.Builder(LocalPlatformContext.current)
              .data(covers[count - 1 - i])
              .crossfade(true)
              .build(),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = placed.clip(sleeveShape).border(2.dp, ring, sleeveShape),
        )
      }
    }
  }
}

@Composable
private fun LibraryEmptySleeve(
  shape: Shape,
  modifier: Modifier,
) {
  val outlineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
  val fillColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
  Box(
    modifier.drawBehind {
      val sleeveOutline = shape.createOutline(size, layoutDirection, this)
      drawOutline(sleeveOutline, fillColor)
      drawOutline(
        outline = sleeveOutline,
        color = outlineColor,
        style =
          Stroke(
            width = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.5.dp.toPx())),
          ),
      )
    },
  )
}
