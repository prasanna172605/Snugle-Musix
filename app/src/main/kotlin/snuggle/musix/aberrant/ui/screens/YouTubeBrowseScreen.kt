package snuggle.musix.aberrant.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.LocalPlayerConnection
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.constants.GridItemSize
import snuggle.musix.aberrant.constants.GridItemsSizeKey
import snuggle.musix.aberrant.constants.GridThumbnailHeight
import snuggle.musix.aberrant.models.toMediaMetadata
import snuggle.musix.aberrant.playback.queues.YouTubeQueue
import snuggle.musix.aberrant.ui.component.IconButton
import snuggle.musix.aberrant.ui.component.LocalMenuState
import snuggle.musix.aberrant.ui.component.NavigationTitle
import snuggle.musix.aberrant.ui.component.YouTubeGridItem
import snuggle.musix.aberrant.ui.component.shimmer.GridItemPlaceHolder
import snuggle.musix.aberrant.ui.component.shimmer.ShimmerHost
import snuggle.musix.aberrant.ui.menu.YouTubeAlbumMenu
import snuggle.musix.aberrant.ui.menu.YouTubeArtistMenu
import snuggle.musix.aberrant.ui.menu.YouTubePlaylistMenu
import snuggle.musix.aberrant.ui.menu.YouTubeSongMenu
import snuggle.musix.aberrant.ui.utils.backToMain
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.viewmodels.YouTubeBrowseViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun YouTubeBrowseScreen(
  navController: NavController,
  viewModel: YouTubeBrowseViewModel = hiltViewModel(),
) {
  val menuState = LocalMenuState.current
  val haptic = LocalHapticFeedback.current
  val playerConnection = LocalPlayerConnection.current ?: return
  val isPlaying by playerConnection.isEffectivelyPlaying.collectAsState()
  val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

  val browseResult by viewModel.result.collectAsState()

  val coroutineScope = rememberCoroutineScope()
  val gridItemSize by rememberEnumPreference(GridItemsSizeKey, GridItemSize.BIG)

  // Sections (e.g. "Gym", "Cardio" on a mood page) with each item shown once, in its first one.
  val sections =
    remember(browseResult) {
      val seen = HashSet<String>()
      browseResult
        ?.items
        .orEmpty()
        .map { section -> section.title to section.items.filter { seen.add(it.id) } }
        .filter { (_, items) -> items.isNotEmpty() }
    }

  LazyVerticalGrid(
    columns =
      GridCells.Adaptive(
        minSize = GridThumbnailHeight + if (gridItemSize == GridItemSize.BIG) 24.dp else (-24).dp,
      ),
    contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
  ) {
    if (browseResult == null) {
      items(8) { ShimmerHost { GridItemPlaceHolder(fillMaxWidth = true) } }
    }

    sections.forEachIndexed { index, (title, sectionItems) ->
    if (title != null && sections.size > 1) {
      item(key = "section_$index", span = { GridItemSpan(maxLineSpan) }) {
        NavigationTitle(title = title)
      }
    }
    items(items = sectionItems, key = { it.id }) { item ->
      YouTubeGridItem(
        item = item,
        isActive =
          when (item) {
            is SongItem -> mediaMetadata?.id == item.id
            is AlbumItem -> mediaMetadata?.album?.id == item.id
            else -> false
          },
        isPlaying = isPlaying,
        fillMaxWidth = true,
        coroutineScope = coroutineScope,
        modifier =
          Modifier.combinedClickable(
              onClick = {
                when (item) {
                  is SongItem -> {
                    if (item.id == mediaMetadata?.id) {
                      playerConnection.togglePlayPause()
                    } else {
                      playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata()))
                    }
                  }
                  is AlbumItem -> navController.navigate("album/${item.id}")
                  is ArtistItem -> navController.navigate("artist/${item.id}")
                  is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                }
              },
              onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                menuState.show {
                  when (item) {
                    is SongItem ->
                      YouTubeSongMenu(
                        song = item,
                        navController = navController,
                        onDismiss = menuState::dismiss,
                      )
                    is AlbumItem ->
                      YouTubeAlbumMenu(
                        albumItem = item,
                        navController = navController,
                        onDismiss = menuState::dismiss,
                      )
                    is ArtistItem ->
                      YouTubeArtistMenu(
                        artist = item,
                        onDismiss = menuState::dismiss,
                      )
                    is PlaylistItem ->
                      YouTubePlaylistMenu(
                        playlist = item,
                        coroutineScope = coroutineScope,
                        onDismiss = menuState::dismiss,
                      )
                  }
                }
              },
            )
            .animateItem(),
      )
    }
    }
  }

  TopAppBar(
    title = { Text(browseResult?.title.orEmpty()) },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
  )
}
