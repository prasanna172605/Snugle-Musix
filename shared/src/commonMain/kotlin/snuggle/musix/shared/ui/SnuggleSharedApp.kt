package snuggle.musix.shared.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import snuggle.musix.shared.model.*
import snuggle.musix.shared.ui.components.SnuggleCustomLyricsDialog
import snuggle.musix.shared.ui.components.SnuggleGlassSongDnaOverlay
import snuggle.musix.shared.ui.components.SnuggleGlassSongMenuOverlay
import snuggle.musix.shared.ui.components.SnugglePlaylistPickerDialog
import snuggle.musix.shared.ui.components.SnuggleSleepTimerDialog
import snuggle.musix.shared.ui.components.SnuggleSpeedPitchDialog
import snuggle.musix.shared.platform.SnuggleRemoteImage
import snuggle.musix.shared.platform.copyTextToSystemClipboard
import snuggle.musix.shared.platform.loadAppIconBitmap
import snuggle.musix.shared.platform.openExternalUrl
import snuggle.musix.shared.platform.shareSnuggleContent
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.state.SnuggleUiState
import snuggle.musix.shared.ui.screens.home.SharedHomeChipItem
import snuggle.musix.shared.ui.screens.home.SharedExpandableMoodChip
import snuggle.musix.shared.ui.screens.home.SharedHomeChipsRow
import snuggle.musix.shared.ui.screens.home.SharedSimpHomeSectionHeader
import snuggle.musix.shared.ui.screens.home.SharedSimpMoodCard
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.focus.onFocusChanged
import snuggle.musix.shared.ui.components.RightPanelMode
import snuggle.musix.shared.ui.components.SnuggleArtistPickerDialog
import snuggle.musix.shared.ui.components.SnuggleCompactFloatingMiniPlayer
import snuggle.musix.shared.ui.components.SnuggleRightNowPlayingPanel

object SnuggleDesktopTextFocus {
  var activeCount by mutableIntStateOf(0)
  val isFocused: Boolean get() = activeCount > 0
}

@Composable
fun Modifier.trackDesktopTextInput(): Modifier {
  var wasFocused by remember { mutableStateOf(false) }
  DisposableEffect(Unit) {
    onDispose {
      if (wasFocused) {
        SnuggleDesktopTextFocus.activeCount = (SnuggleDesktopTextFocus.activeCount - 1).coerceAtLeast(0)
        wasFocused = false
      }
    }
  }
  return this.onFocusChanged { fs ->
    val nowFocused = fs.isFocused
    if (nowFocused != wasFocused) {
      wasFocused = nowFocused
      SnuggleDesktopTextFocus.activeCount =
        (SnuggleDesktopTextFocus.activeCount + if (nowFocused) 1 else -1).coerceAtLeast(0)
    }
  }
}

private val ScrollBottomClearance = 116.dp

@Composable
fun SnuggleSharedApp(
  controller: SnuggleAppController,
  modifier: Modifier = Modifier,
) {
  val state by controller.uiState.collectAsState()
  var plusMenuExpanded by remember { mutableStateOf(false) }
  var moodExpanded by remember { mutableStateOf(false) }
  var rightPanelMode by remember { mutableStateOf(RightPanelMode.PLAYER) }
  val backdrop = rememberSnuggleBackdrop()

  LaunchedEffect(state.destination) {
    plusMenuExpanded = false
    moodExpanded = false
  }

  // Album Art Theme Recoloring is independent & ON by default; AMOLED stays pure black.
  val effectiveArtworkSeed = if (state.settings.albumArtThemeRecoloring) state.artworkSeedColor else null

  SnuggleSharedTheme(
    themeStyle = state.settings.themeStyle,
    darkMode = state.settings.darkMode,
    isNothingTheme = state.settings.isNothingTheme,
    isMonochromeTheme = state.settings.isMonochromeTheme,
    selectedThemeColorArgb = state.settings.selectedThemeColorArgb,
    pureBlack = state.settings.pureBlack,
    liquidGlassEnabled = state.settings.liquidGlassEnabled,
    artworkSeedColor = effectiveArtworkSeed,
  ) {
    val palette = LocalSnugglePalette.current
    BoxWithConstraints(
      modifier = modifier.fillMaxSize().background(palette.background),
    ) {
      val isWide = maxWidth >= 820.dp
      val targetPanelWidth = if (isWide && state.isFullPlayerOpen) {
        (maxWidth * 0.31f).coerceIn(360.dp, 460.dp)
      } else {
        0.dp
      }
      val animatedPanelWidth by animateDpAsState(
        targetValue = targetPanelWidth,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 360f),
        label = "rightPanelWidth",
      )

      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .then(if (isWide) Modifier.padding(horizontal = 6.dp, vertical = 6.dp) else Modifier),
          horizontalArrangement = Arrangement.spacedBy(if (isWide) 6.dp else 0.dp),
        ) {
          if (isWide) {
            SnuggleSideRail(
              state = state,
              onNavigate = controller::navigate,
              onDoubleClickHome = controller::refreshHomeFromSidebarDoubleClick,
              onOpenPlaylist = controller::openPlaylist,
              onOpenArtist = { artist -> controller.openArtist(artist.id, artist.name, artist.thumbnailUrl) },
              onCreatePlaylist = controller::createPlaylist,
              onSortChange = controller::setSidebarSortAlphabetical,
              onCollapsedChange = controller::setSidebarCollapsed,
            )
          }

          // CENTER WORKSPACE (reflows smoothly when right-side Now Playing panel opens/closes!)
          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .then(
                if (isWide) {
                  Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.background)
                } else {
                  Modifier
                },
              ),
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              // Capture ALL live scrolling content behind floating Liquid Glass mini-player & header pills
              Box(modifier = Modifier.fillMaxSize().snuggleBackdropSource(backdrop)) {
                Column(modifier = Modifier.fillMaxSize()) {
                  if (state.destination != SnuggleDestination.Home && state.destination !is SnuggleDestination.ArtistDetail) {
                    Spacer(Modifier.height(64.dp))
                  }
                  Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (val dest = state.destination) {
                      SnuggleDestination.Home -> SnuggleHomeScreen(
                        state = state,
                        isWide = isWide,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onOpenPlaylist = controller::openPlaylist,
                        onSelectMood = controller::selectHomeMood,
                        onRefresh = { controller.refreshHome(forceSpinner = true) },
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                      )

                      SnuggleDestination.Search -> SnuggleSearchScreen(
                        state = state,
                        onQueryChange = controller::updateSearchQuery,
                        onSubmit = { q -> controller.submitSearch(q) },
                        onSelectFilter = controller::setSearchFilter,
                        onRemoveHistory = controller::removeSearchHistoryItem,
                        onClearHistory = controller::clearSearchHistory,
                        onPlayTrack = controller::playTrack,
                        onOpenPlaylist = controller::openPlaylist,
                        onOpenArtist = { a -> controller.openArtist(a.id, a.name, a.thumbnailUrl) },
                        onOpenAlbum = { al -> controller.openAlbum(al.id, al.title, al.artist, al.thumbnailUrl) },
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                      )

                      SnuggleDestination.Library -> SnuggleLibraryScreen(
                        state = state,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                        onCreatePlaylist = controller::createPlaylist,
                        onDeletePlaylist = controller::deletePlaylist,
                        onOpenPlaylist = controller::openPlaylist,
                        onOpenArtist = { id, name, thumb -> controller.openArtist(id, name, thumb) },
                        onOpenFullHistory = { controller.navigate(SnuggleDestination.History) },
                        onOpenSettingsSub = { id, title -> controller.navigate(SnuggleDestination.SettingsSubpage(id, title)) },
                        onRefreshSpotify = controller::refreshSpotifyPlaylists,
                      )

                      SnuggleDestination.History -> SnuggleHistoryScreen(
                        state = state,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                        onClearHistory = controller::clearHistory,
                      )

                      SnuggleDestination.Stats -> SnuggleStatsScreen(
                        state = state,
                        onPlayTrack = controller::playTrack,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                      )

                      SnuggleDestination.ListenTogether -> SnuggleListenTogetherScreen(
                        state = state,
                        controller = controller,
                      )

                      is SnuggleDestination.PlaylistDetail -> SnugglePlaylistDetailScreen(
                        playlist = dest.playlist,
                        isLoading = state.isLoadingPlaylist,
                        state = state,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                      )

                      is SnuggleDestination.ArtistDetail -> SnuggleArtistDetailScreen(
                        artistId = dest.artistId,
                        fallbackName = dest.name,
                        fallbackThumb = dest.thumbnailUrl,
                        state = state,
                        backdrop = backdrop,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                        onOpenAlbum = { al -> controller.openAlbum(al.id, al.title, al.artist, al.thumbnailUrl) },
                        onOpenArtist = { a -> controller.openArtist(a.id, a.name, a.thumbnailUrl) },
                        onToggleFollow = controller::toggleFollowArtist,
                        onBlockArtist = controller::blockArtist,
                        onRetry = controller::retryActiveArtist,
                        onOpenPlaylist = controller::openPlaylist,
                      )

                      is SnuggleDestination.AlbumDetail -> SnuggleAlbumDetailScreen(
                        albumId = dest.albumId,
                        fallbackTitle = dest.title,
                        fallbackArtist = dest.artist,
                        fallbackThumb = dest.thumbnailUrl,
                        state = state,
                        onPlayTrack = controller::playTrack,
                        onPlayAll = controller::playAll,
                        onToggleLike = controller::toggleLike,
                        onOpenMore = controller::openSongDetail,
                      )

                      SnuggleDestination.Settings -> SnuggleSettingsScreen(
                        state = state,
                        controller = controller,
                      )

                      is SnuggleDestination.SettingsSubpage -> SnuggleSettingsSubpageScreen(
                        subpageId = dest.id,
                        state = state,
                        controller = controller,
                      )

                      SnuggleDestination.About -> SnuggleAboutScreen(iconVariant = state.settings.iconVariant)
                    }
                  }
                }
              }

              // Unified sticky translucent Liquid Glass header (content scrolls directly behind it!)
              SnuggleTopHeader(
                state = state,
                isWide = isWide,
                backdrop = backdrop,
                plusExpanded = plusMenuExpanded,
                moodExpanded = moodExpanded,
                onMoodExpandedChange = { moodExpanded = it },
                onSelectMood = controller::selectHomeMood,
                onSurpriseMe = controller::surpriseMe,
                onTogglePlus = { plusMenuExpanded = !plusMenuExpanded },
                onBack = { controller.navigateBack() },
                onRefresh = controller::refreshHomeFromHeader,
                onNavigate = {
                  plusMenuExpanded = false
                  controller.navigate(it)
                },
                onToggleCollectionLike = { tracks, allLiked ->
                  tracks.forEach { tr ->
                    if (allLiked) {
                      if (state.isLiked(tr.id)) controller.toggleLike(tr)
                    } else {
                      if (!state.isLiked(tr.id)) controller.toggleLike(tr)
                    }
                  }
                },
                onShare = controller::openShareSheet,
                modifier = Modifier.align(Alignment.TopCenter),
              )

              // In-window Liquid Glass popover for '+' button (sits inside root Box so it refracts live backdrop!)
              androidx.compose.animation.AnimatedVisibility(
                visible = plusMenuExpanded,
                enter = fadeIn() + slideInVertically { -it / 4 },
                exit = fadeOut() + slideOutVertically { -it / 4 },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 60.dp, end = 20.dp),
              ) {
                val g = state.settings.glass
                val glassOn = state.settings.liquidGlassEnabled && g.navBarEnabled
                val popShape = RoundedCornerShape(20.dp)
                Column(
                  modifier = Modifier
                    .width(204.dp)
                    .snuggleLiquidGlass(
                      backdrop = backdrop,
                      shape = popShape,
                      enabled = glassOn,
                      blurRadiusDp = g.blurRadiusDp.coerceIn(10f, 18f),
                      tintColor = if (palette.isDark) Color(0x3612141C) else Color(0xB8FFFFFF),
                      refractionHeightDp = 16f,
                      refractionAmountDp = g.refractionAmountDp.coerceIn(18f, 34f),
                      chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
                      interactive = true,
                      pressedScale = 1.02f,
                    )
                    .padding(vertical = 8.dp),
                ) {
                  listOf(
                    Triple("History", Icons.Rounded.History, SnuggleDestination.History),
                    Triple("Stats", Icons.Rounded.BarChart, SnuggleDestination.Stats),
                    Triple("Listen Together", Icons.Rounded.Group, SnuggleDestination.ListenTogether),
                  ).forEach { (label, icon, target) ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                          plusMenuExpanded = false
                          controller.navigate(target)
                        }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Icon(icon, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                      Text(label, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        plusMenuExpanded = false
                        controller.openShortcutsDialog()
                      }
                      .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                    Text("Shortcut Keys", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                  }
                }
              }

              // Liquid Glass Keyboard Shortcuts Information Card (auto-shown once on fresh install, or via '+' -> Shortcut Keys)
              if (state.showShortcutsDialog) {
                SnuggleKeyboardShortcutsCard(
                  backdrop = backdrop,
                  glassEnabled = state.settings.liquidGlassEnabled && state.settings.glass.navBarEnabled,
                  blurRadiusDp = state.settings.glass.blurRadiusDp,
                  onDismiss = controller::dismissShortcutsDialog,
                )
              }

              // Status toast banner positioned cleanly above the compact floating mini-player
              androidx.compose.animation.AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp, start = 20.dp, end = 20.dp),
              ) {
                Surface(
                  color = palette.surfaceElevated,
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, palette.glassBorder),
                  shadowElevation = 8.dp,
                ) {
                  Row(
                    modifier = Modifier
                      .clickable { controller.dismissBanner() }
                      .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text(state.statusBanner.orEmpty(), color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                  }
                }
              }

              // Compact floating rounded capsule mini-player (smoothly recentered in remaining workspace!)
              SnuggleCompactFloatingMiniPlayer(
                state = state,
                backdrop = backdrop,
                onOpenPanelMode = { targetMode ->
                  if (state.isFullPlayerOpen && rightPanelMode == targetMode) {
                    controller.setFullPlayerOpen(false)
                  } else {
                    rightPanelMode = targetMode
                    controller.setFullPlayerOpen(true)
                  }
                },
                onPlayPause = controller::togglePlayPause,
                onNext = controller::skipNext,
                onPrev = controller::skipPrevious,
                onSeek = controller::seekTo,
                onToggleShuffle = controller::toggleShuffle,
                onCycleRepeat = controller::cycleRepeatMode,
                onVolumeChange = controller::setVolume,
                onToggleLike = controller::toggleLike,
                onArtistClick = { ref -> controller.resolveAndOpenArtist(ref, ref.name) },
                onClose = controller::closeMiniPlayerAndStop,
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(horizontal = if (isWide) 18.dp else 10.dp, vertical = 14.dp),
              )
            }
          }

          // RIGHT-SIDE NOW PLAYING PANEL (reuses Android full-player layout inside reflowing region!)
          if (isWide && animatedPanelWidth > 1.dp) {
            SnuggleRightNowPlayingPanel(
              state = state,
              controller = controller,
              mode = rightPanelMode,
              onModeChange = { rightPanelMode = it },
              onClose = { controller.setFullPlayerOpen(false) },
              modifier = Modifier.width(animatedPanelWidth),
            )
          }
        }

        if (!isWide) {
          SnuggleCompactBottomNav(destination = state.destination, onNavigate = controller::navigate)
        }
      }

      // On narrow mobile width, keep modal full player sheet
      if (!isWide && state.isFullPlayerOpen) {
        SnuggleRightNowPlayingPanel(
          state = state,
          controller = controller,
          mode = rightPanelMode,
          onModeChange = { rightPanelMode = it },
          onClose = { controller.setFullPlayerOpen(false) },
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Multi-artist picker dialog (reuses Android `PlayerMenu` ListDialog behavior)
      if (state.pendingArtistPickerArtists.isNotEmpty()) {
        SnuggleArtistPickerDialog(
          artists = state.pendingArtistPickerArtists,
          onSelect = { ref -> controller.resolveAndOpenArtist(ref, ref.name) },
          onDismiss = controller::dismissArtistPicker,
        )
      }

      // Full shared Android Song Action Menu (tall rounded Liquid Glass card)
      val detailTrack = state.songDetailTrack
      if (detailTrack != null) {
        SnuggleGlassSongMenuOverlay(
          track = detailTrack,
          state = state,
          controller = controller,
          backdrop = backdrop,
          onDismiss = controller::closeSongDetail,
        )
      }

      // Ported Android Song DNA screen
      if (state.songDnaTrack != null) {
        SnuggleGlassSongDnaOverlay(
          state = state,
          controller = controller,
          backdrop = backdrop,
          onDismiss = controller::closeSongDna,
        )
      }

      val shareTarget = state.shareTarget
      if (shareTarget != null) {
        SnuggleGlassShareOverlay(
          payload = shareTarget,
          state = state,
          backdrop = backdrop,
          onNotify = controller::notifyShareFeedback,
          onDismiss = controller::dismissShareSheet,
        )
      }

      val pickerTrack = state.playlistPickerTrack
      if (pickerTrack != null) {
        SnugglePlaylistPickerDialog(
          track = pickerTrack,
          state = state,
          onSelectPlaylist = { plId ->
            controller.addTrackToPlaylist(plId, pickerTrack)
            controller.dismissPlaylistPicker()
          },
          onCreateAndAdd = { name ->
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) {
              controller.createPlaylist(trimmed)
              controller.uiState.value.userPlaylists.firstOrNull()?.let { pl ->
                controller.addTrackToPlaylist(pl.id, pickerTrack)
              }
            }
            controller.dismissPlaylistPicker()
          },
          onDismiss = controller::dismissPlaylistPicker,
        )
      }

      val customLyricsTrack = state.customLyricsEditorTrack
      if (customLyricsTrack != null) {
        SnuggleCustomLyricsDialog(
          track = customLyricsTrack,
          initialText = state.customLyrics[customLyricsTrack.id].orEmpty(),
          onSave = { text ->
            controller.saveCustomLyrics(customLyricsTrack.id, text)
            controller.dismissCustomLyricsEditor()
          },
          onDismiss = controller::dismissCustomLyricsEditor,
        )
      }

      if (state.showSleepTimerDialog) {
        SnuggleSleepTimerDialog(
          remainingSec = state.sleepTimerRemainingSec,
          onSelectMinutes = { mins ->
            controller.setSleepTimerMinutes(mins)
            controller.dismissSleepTimerDialog()
          },
          onDismiss = controller::dismissSleepTimerDialog,
        )
      }

      if (state.showSpeedPitchDialog) {
        SnuggleSpeedPitchDialog(
          speed = state.settings.playbackSpeed,
          pitch = state.settings.playbackPitch,
          onApply = { speed, pitch ->
            controller.setPlaybackSpeedAndPitch(speed, pitch)
            controller.dismissSpeedPitchDialog()
          },
          onDismiss = controller::dismissSpeedPitchDialog,
        )
      }
    }
  }
}

@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
private fun SnuggleSideRail(
  state: SnuggleUiState,
  onNavigate: (SnuggleDestination) -> Unit,
  onDoubleClickHome: () -> Unit,
  onOpenPlaylist: (SnugglePlaylistSummary) -> Unit,
  onOpenArtist: (SnuggleArtistSummary) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onSortChange: (Boolean) -> Unit,
  onCollapsedChange: (Boolean) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val g = state.settings.glass
  val glassOn = state.settings.liquidGlassEnabled && g.navBarEnabled
  val collapsed = state.settings.sidebarCollapsed
  val alphabetical = state.settings.sidebarSortAlphabetical

  var showNewDialog by remember { mutableStateOf(false) }
  var artistsFilterActive by remember { mutableStateOf(false) }
  var sortMenuExpanded by remember { mutableStateOf(false) }
  var searching by remember { mutableStateOf(false) }
  var searchQuery by remember { mutableStateOf("") }
  val searchFocusRequester = remember { FocusRequester() }
  LaunchedEffect(searching) {
    if (searching) {
      runCatching { searchFocusRequester.requestFocus() }
    }
  }
  LaunchedEffect(collapsed) {
    if (collapsed) {
      searching = false
      searchQuery = ""
    }
  }

  val sidebarBackdrop = rememberSnuggleBackdrop()
  val panelWidth by animateDpAsState(if (collapsed) 72.dp else 280.dp, label = "sidebarWidth")
  val panelBg = if (state.settings.pureBlack || state.settings.themeStyle == SnuggleThemeStyle.PURE_BLACK) Color(0xFF070709) else palette.surface
  val controlTint = if (palette.isDark) Color(0x2812141C) else Color(0x88FFFFFF)

  val activeQuery = if (collapsed) "" else searchQuery.trim()
  val pinnedCollections = remember(state.likedSongs.size, state.history.size, state.likedSongs.firstOrNull()?.thumbnailUrl) {
    listOf(
      Triple("liked", "Liked Songs", "Playlist · ${state.likedSongs.size} songs") to Pair(Icons.Rounded.Favorite, Color(0xFFFF4D6D)),
      Triple("downloads", "Downloads", "Playlist · 0 songs") to Pair(Icons.Rounded.Download, palette.accent),
      Triple("most_played", "Most Played", "Playlist · ${state.history.size} songs") to Pair(Icons.Rounded.TrendingUp, palette.accent),
    )
  }
  val filteredPinned = remember(pinnedCollections, activeQuery, artistsFilterActive) {
    if (artistsFilterActive) emptyList()
    else pinnedCollections.filter { (info, _) ->
      activeQuery.isEmpty() || info.second.contains(activeQuery, ignoreCase = true)
    }
  }
  val sortedArtists = remember(state.sidebarHistoryArtists, alphabetical, activeQuery) {
    val base = if (activeQuery.isEmpty()) {
      state.sidebarHistoryArtists
    } else {
      state.sidebarHistoryArtists.filter { it.name.contains(activeQuery, ignoreCase = true) }
    }
    if (alphabetical) base.sortedBy { it.name.lowercase() } else base
  }
  // Exact vertical hierarchy: Top controls reserve real height, lower library area scrolls independently!
  Column(
    modifier = Modifier
      .width(panelWidth)
      .fillMaxHeight()
      .clip(RoundedCornerShape(14.dp))
      .background(panelBg),
  ) {
    // 1..6: Home, Search, Snuggle Connect, Divider, Your Library header, Create/Artists/Sort controls
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      SidebarNavPill(
        label = "Home",
        icon = Icons.Rounded.Home,
        selected = state.destination == SnuggleDestination.Home,
        collapsed = collapsed,
        glassEnabled = glassOn,
        backdrop = sidebarBackdrop,
        glassSettings = g,
        onDoubleClick = onDoubleClickHome,
      ) { onNavigate(SnuggleDestination.Home) }

      SidebarNavPill(
        label = "Search",
        icon = Icons.Rounded.Search,
        selected = state.destination == SnuggleDestination.Search,
        collapsed = collapsed,
        glassEnabled = glassOn,
        backdrop = sidebarBackdrop,
        glassSettings = g,
      ) { onNavigate(SnuggleDestination.Search) }

      SidebarNavPill(
        label = "Snuggle Connect",
        icon = Icons.Rounded.Devices,
        selected = state.destination is SnuggleDestination.SettingsSubpage && state.destination.id == "connect",
        collapsed = collapsed,
        glassEnabled = glassOn,
        backdrop = sidebarBackdrop,
        glassSettings = g,
      ) { onNavigate(SnuggleDestination.SettingsSubpage("connect", "Snuggle Connect")) }

      HorizontalDivider(color = palette.divider, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))

      // YOUR LIBRARY title row: title on left, dedicated Search + Collapse/Expand on right
      if (collapsed) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Your Library") } },
            state = rememberTooltipState(),
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .then(
                  if (glassOn && state.destination == SnuggleDestination.Library) {
                    Modifier.snuggleLiquidGlass(sidebarBackdrop, CircleShape, true, g.blurRadiusDp, controlTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.06f)
                  } else {
                    Modifier.clip(CircleShape).background(if (state.destination == SnuggleDestination.Library) palette.surfaceHover else Color.Transparent)
                  },
                )
                .clickable { onNavigate(SnuggleDestination.Library) },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Rounded.LibraryMusic,
                contentDescription = "Your Library",
                tint = if (state.destination == SnuggleDestination.Library) palette.accent else palette.textSecondary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Expand Your Library") } },
            state = rememberTooltipState(),
          ) {
            IconButton(
              onClick = { onCollapsedChange(false) },
              modifier = Modifier
                .size(34.dp)
                .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
            ) {
              Icon(Icons.Rounded.ChevronRight, contentDescription = "Expand Your Library", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
            }
          }
        }
      } else {
      // Floating top nav + Your Library header + secondary controls row
      val librarySelected = state.destination == SnuggleDestination.Library
      Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .then(
              if (glassOn && librarySelected && !searching) {
                Modifier.snuggleLiquidGlass(
                  backdrop = sidebarBackdrop,
                  shape = RoundedCornerShape(21.dp),
                  enabled = true,
                  blurRadiusDp = g.blurRadiusDp,
                  tintColor = palette.accent.copy(alpha = 0.20f),
                  refractionHeightDp = 12f,
                  refractionAmountDp = g.refractionAmountDp * 0.7f,
                  chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
                  interactive = true,
                  pressedScale = 1.04f,
                )
              } else if (librarySelected && !searching) {
                Modifier.clip(RoundedCornerShape(21.dp)).background(palette.surfaceHover)
              } else {
                Modifier.clip(RoundedCornerShape(21.dp))
              },
            )
            .clip(RoundedCornerShape(21.dp))
            .clickable(enabled = !searching) { onNavigate(SnuggleDestination.Library) }
            .padding(start = 10.dp, end = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!searching) {
            Icon(
              Icons.Rounded.LibraryMusic,
              contentDescription = "Your Library",
              tint = if (state.destination == SnuggleDestination.Library) palette.accent else palette.textSecondary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              "Your Library",
              color = if (state.destination == SnuggleDestination.Library) palette.textPrimary else palette.textSecondary,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            TooltipBox(
              positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
              tooltip = { PlainTooltip { Text("Search in Your Library") } },
              state = rememberTooltipState(),
            ) {
              IconButton(
                onClick = { searching = true },
                modifier = Modifier
                  .size(32.dp)
                  .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
              ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search in Your Library", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
              }
            }
          } else {
            // Inline local sidebar library search field (does NOT navigate to global Search!)
            Row(
              modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = false)
                .padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(15.dp))
              Box(modifier = Modifier.weight(1f)) {
                if (searchQuery.isEmpty()) {
                  Text("Search library...", color = palette.textMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodySmall.copy(color = palette.textPrimary),
                  cursorBrush = SolidColor(palette.accent),
                  modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester),
                )
              }
              IconButton(
                onClick = {
                  searchQuery = ""
                  searching = false
                },
                modifier = Modifier.size(22.dp),
              ) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear library search", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
              }
            }
          }

          TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Collapse Your Library") } },
            state = rememberTooltipState(),
          ) {
            IconButton(
              onClick = { onCollapsedChange(true) },
              modifier = Modifier
                .size(32.dp)
                .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
            ) {
              Icon(Icons.Rounded.ChevronLeft, contentDescription = "Collapse Your Library", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
            }
          }
        }

        // SECONDARY CONTROLS ROW beneath Your Library: '+' (create playlist), 'Artists' filter, Sort icon
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text("Create playlist") } },
            state = rememberTooltipState(),
          ) {
            IconButton(
              onClick = { showNewDialog = true },
              modifier = Modifier
                .size(30.dp)
                .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Create playlist", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
            }
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .height(28.dp)
              .then(
                if (artistsFilterActive) {
                  Modifier.clip(CircleShape).background(palette.accent)
                } else {
                  Modifier.snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 12f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.05f)
                },
              )
              .clickable { artistsFilterActive = !artistsFilterActive }
              .padding(horizontal = 12.dp),
          ) {
            Text(
              "Artists",
              color = if (artistsFilterActive) palette.onAccent else palette.textPrimary,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (artistsFilterActive) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
            )
          }

          Spacer(Modifier.weight(1f))

          Box {
            TooltipBox(
              positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
              tooltip = { PlainTooltip { Text(if (alphabetical) "Sort: Alphabetical (A–Z)" else "Sort: Recent") } },
              state = rememberTooltipState(),
            ) {
              IconButton(
                onClick = { sortMenuExpanded = true },
                modifier = Modifier
                  .size(30.dp)
                  .snuggleLiquidGlass(sidebarBackdrop, CircleShape, glassOn, g.blurRadiusDp, controlTint, 8f, 14f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
              ) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort sidebar artists", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
              }
            }
            DropdownMenu(
              expanded = sortMenuExpanded,
              onDismissRequest = { sortMenuExpanded = false },
              containerColor = palette.surfaceElevated.copy(alpha = if (glassOn) 0.90f else 1f),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(0.75.dp, palette.glassBorder),
            ) {
              DropdownMenuItem(
                text = { Text("Recent", color = if (!alphabetical) palette.accent else palette.textPrimary, fontWeight = if (!alphabetical) FontWeight.Bold else FontWeight.Normal) },
                trailingIcon = if (!alphabetical) { { Icon(Icons.Rounded.Check, null, tint = palette.accent, modifier = Modifier.size(16.dp)) } } else null,
                onClick = {
                  sortMenuExpanded = false
                  onSortChange(false)
                },
              )
              DropdownMenuItem(
                text = { Text("Alphabetical (A–Z)", color = if (alphabetical) palette.accent else palette.textPrimary, fontWeight = if (alphabetical) FontWeight.Bold else FontWeight.Normal) },
                trailingIcon = if (alphabetical) { { Icon(Icons.Rounded.Check, null, tint = palette.accent, modifier = Modifier.size(16.dp)) } } else null,
                onClick = {
                  sortMenuExpanded = false
                  onSortChange(true)
                },
              )
            }
          }
        }
      }
    }

    // 7..8: Independently scrollable lower library area (Liked Songs, Downloads, Most Played, Artists)
    Box(modifier = Modifier.weight(1f).fillMaxWidth().snuggleBackdropSource(sidebarBackdrop)) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp, start = 8.dp, end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        items(filteredPinned, key = { "sb_pin_${it.first.first}" }) { (info, iconPair) ->
          val (id, title, subtitle) = info
          val (icon, iconTint) = iconPair
          val isSelected = (state.destination as? SnuggleDestination.PlaylistDetail)?.playlist?.id == id
          SidebarLibraryRow(
            title = title,
            subtitle = subtitle,
            thumbnailUrl = null,
            icon = icon,
            iconTint = iconTint,
            isRound = false,
            pinned = true,
            selected = isSelected,
            collapsed = collapsed,
          ) {
            val tracks = when (id) {
              "liked" -> state.likedSongs
              "most_played" -> state.history
              else -> emptyList()
            }
            onOpenPlaylist(SnugglePlaylistSummary(id, title, subtitle, tracks.firstOrNull()?.thumbnailUrl, isOnline = false, tracks = tracks))
          }
        }

        if (sortedArtists.isNotEmpty()) {
          items(sortedArtists, key = { "sb_art_${it.id}" }) { artist ->
            val isSelected = (state.destination as? SnuggleDestination.ArtistDetail)?.artistId == artist.id
            SidebarLibraryRow(
              title = artist.name,
              subtitle = "Artist",
              thumbnailUrl = artist.thumbnailUrl,
              icon = Icons.Rounded.Person,
              iconTint = palette.textSecondary,
              isRound = true,
              pinned = false,
              selected = isSelected,
              collapsed = collapsed,
            ) {
              onOpenArtist(artist)
            }
          }
        } else if (!collapsed) {
          item(key = "sb_empty_artists") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = if (activeQuery.isNotEmpty()) "No matching library items" else "No artists yet",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = if (activeQuery.isNotEmpty()) "Clear search to show all items." else "Play songs to see your listened artists here.",
                color = palette.textMuted,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }
    }
  }

  if (showNewDialog) {
    CreatePlaylistDialog(onDismiss = { showNewDialog = false }) {
      onCreatePlaylist(it)
      showNewDialog = false
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SidebarNavPill(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  collapsed: Boolean,
  glassEnabled: Boolean,
  backdrop: SnuggleBackdropState,
  glassSettings: SnuggleGlassSettings,
  onDoubleClick: (() -> Unit)? = null,
  onClick: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val pillShape = CircleShape
  val baseMod = Modifier.fillMaxWidth().height(42.dp)
  val styledMod = if (selected && glassEnabled) {
    baseMod.snuggleLiquidGlass(
      backdrop = backdrop,
      shape = pillShape,
      enabled = true,
      blurRadiusDp = glassSettings.blurRadiusDp,
      tintColor = palette.accent.copy(alpha = 0.22f),
      refractionHeightDp = 12f,
      refractionAmountDp = glassSettings.refractionAmountDp * 0.75f,
      chromaticAberration = glassSettings.chromaticAberration,
      interactive = true,
      pressedScale = 1.06f,
    )
  } else if (selected) {
    baseMod.clip(pillShape).background(palette.surfaceHover)
  } else {
    baseMod.clip(pillShape)
  }
  val clickMod = if (onDoubleClick != null) {
    Modifier.combinedClickable(onClick = onClick, onDoubleClick = onDoubleClick)
  } else {
    Modifier.clickable(onClick = onClick)
  }
  Row(
    modifier = styledMod.then(clickMod).padding(horizontal = if (collapsed) 0.dp else 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = label, tint = if (selected) palette.accent else palette.textSecondary, modifier = Modifier.size(20.dp))
    if (!collapsed) {
      Text(
        label,
        color = if (selected) palette.textPrimary else palette.textSecondary,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SidebarLibraryRow(
  title: String,
  subtitle: String,
  thumbnailUrl: String?,
  icon: ImageVector,
  iconTint: Color,
  isRound: Boolean,
  pinned: Boolean,
  selected: Boolean,
  collapsed: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val artShape = if (isRound) CircleShape else RoundedCornerShape(8.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) palette.surfaceHover else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = if (collapsed) 4.dp else 8.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(44.dp)
        .clip(artShape)
        .background(palette.surfaceElevated),
      contentAlignment = Alignment.Center,
    ) {
      if (!thumbnailUrl.isNullOrBlank()) {
        SnuggleRemoteImage(
          url = thumbnailUrl,
          contentDescription = title,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          fallbackIcon = icon,
        )
      } else {
        Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
      }
    }
    if (!collapsed) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          title,
          color = if (selected) palette.accent else palette.textPrimary,
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (pinned) {
            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.accent, modifier = Modifier.rotate(30f).size(12.dp))
          }
          Text(subtitle, color = palette.textMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@Composable
private fun SnuggleTopHeader(
  state: SnuggleUiState,
  isWide: Boolean,
  backdrop: SnuggleBackdropState,
  plusExpanded: Boolean,
  moodExpanded: Boolean,
  onMoodExpandedChange: (Boolean) -> Unit,
  onSelectMood: (String?) -> Unit,
  onSurpriseMe: () -> Unit,
  onTogglePlus: () -> Unit,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
  onNavigate: (SnuggleDestination) -> Unit,
  onToggleCollectionLike: (List<SnuggleTrack>, Boolean) -> Unit,
  onShare: (SnuggleSharePayload) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalSnugglePalette.current
  val g = state.settings.glass
  val glassOn = state.settings.liquidGlassEnabled && g.navBarEnabled
  val isHome = state.destination == SnuggleDestination.Home
  val isNestedRoute = state.destination is SnuggleDestination.PlaylistDetail ||
    state.destination is SnuggleDestination.ArtistDetail ||
    state.destination is SnuggleDestination.AlbumDetail ||
    state.destination is SnuggleDestination.SettingsSubpage ||
    state.destination == SnuggleDestination.About ||
    state.destination == SnuggleDestination.Stats ||
    state.destination == SnuggleDestination.ListenTogether

  val defaultMoods = remember {
    listOf("Energize", "Relax", "Workout", "Focus", "Party", "Romance", "Commute", "Sad", "Sleep")
  }
  val moodOptions = remember(state.homeFeed.chips) {
    if (state.homeFeed.chips.isNotEmpty()) state.homeFeed.chips.map { it.title } else defaultMoods
  }
  val pillTint = if (palette.isDark) Color(0x2A12141C) else Color(0x88FFFFFF)

  Row(
    modifier = modifier
      .fillMaxWidth()
      // Soft borderless gradient scrim — content scrolls visibly behind the header with zero hard box!
      .background(
        Brush.verticalGradient(
          0f to palette.background.copy(alpha = 0.50f),
          0.62f to palette.background.copy(alpha = 0.16f),
          1f to Color.Transparent,
        ),
      )
      .padding(horizontal = 20.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (isHome) {
      // UNIFIED HOME HEADER LEFT: Shuffle + All + Horizontal Expandable Mood capsule
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        IconButton(
          onClick = onSurpriseMe,
          modifier = Modifier
            .size(36.dp)
            .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
        ) {
          Icon(Icons.Rounded.Shuffle, contentDescription = "Surprise me", tint = palette.textPrimary, modifier = Modifier.size(17.dp))
        }

        val isAll = state.activeHomeMood == null
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .height(36.dp)
            .then(
              if (isAll) {
                Modifier.clip(CircleShape).background(palette.accent)
              } else {
                Modifier.snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.06f)
              },
            )
            .clickable {
              onMoodExpandedChange(false)
              onSelectMood(null)
            }
            .padding(horizontal = 16.dp),
        ) {
          Text(
            "All",
            color = if (isAll) palette.onAccent else palette.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isAll) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
          )
        }

        SharedExpandableMoodChip(
          text = "Mood",
          options = moodOptions,
          selectedOption = state.activeHomeMood,
          expanded = moodExpanded,
          onExpandedChange = onMoodExpandedChange,
          onSelect = { selected -> onSelectMood(selected) },
          backdrop = backdrop,
          glassEnabled = glassOn,
          blurRadiusDp = g.blurRadiusDp.coerceIn(8f, 16f),
          refractionAmountDp = g.refractionAmountDp.coerceIn(18f, 30f),
          chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
          modifier = Modifier.weight(1f, fill = false),
        )

        if (state.isRefreshingHome) {
          CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        }
      }
    } else {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (isNestedRoute) {
          IconButton(
            onClick = onBack,
            modifier = Modifier
              .size(36.dp)
              .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
          ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
          }
        }
        val title = when (val d = state.destination) {
          SnuggleDestination.Home -> ""
          SnuggleDestination.Search -> "Search"
          SnuggleDestination.Library -> "Library"
          SnuggleDestination.History -> "History"
          SnuggleDestination.Stats -> "Stats"
          SnuggleDestination.ListenTogether -> "Listen Together"
          is SnuggleDestination.PlaylistDetail -> d.playlist.title
          is SnuggleDestination.ArtistDetail -> "" // Centered hero already shows artist name
          is SnuggleDestination.AlbumDetail -> d.title
          SnuggleDestination.Settings -> "Settings"
          is SnuggleDestination.SettingsSubpage -> d.title
          SnuggleDestination.About -> "About"
        }
        if (title.isNotEmpty()) {
          Text(title, color = palette.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }

    // RIGHT: Context-specific header actions
    val dest = state.destination
    val isTopLevel = dest == SnuggleDestination.Home || dest == SnuggleDestination.Search || dest == SnuggleDestination.Library
    var collectionMoreExpanded by remember { mutableStateOf(false) }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (isHome) {
        val refreshSpin = rememberInfiniteTransition()
        val refreshAngle by refreshSpin.animateFloat(
          initialValue = 0f,
          targetValue = 360f,
          animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
          ),
        )
        IconButton(
          onClick = onRefresh,
          enabled = !state.isRefreshingHome,
          modifier = Modifier
            .size(38.dp)
            .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
        ) {
          Icon(
            Icons.Rounded.Refresh,
            contentDescription = "Refresh",
            tint = if (state.isRefreshingHome) palette.accent else palette.textPrimary,
            modifier = Modifier
              .size(18.dp)
              .graphicsLayer { rotationZ = if (state.isRefreshingHome) refreshAngle else 0f },
          )
        }
      }

      when {
        isTopLevel -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .height(40.dp)
              .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 12f, 20f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.06f)
              .padding(horizontal = 4.dp),
          ) {
            IconButton(onClick = onTogglePlus, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Rounded.Add, contentDescription = "Quick Actions", tint = if (plusExpanded) palette.accent else palette.textPrimary, modifier = Modifier.size(19.dp))
            }
            Box(modifier = Modifier.padding(horizontal = 2.dp).width(1.dp).height(16.dp).background(palette.divider))
            IconButton(onClick = { onNavigate(SnuggleDestination.Settings) }, modifier = Modifier.size(36.dp)) {
              Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = if (state.destination == SnuggleDestination.Settings) palette.accent else palette.textPrimary, modifier = Modifier.size(19.dp))
            }
          }
        }
        dest is SnuggleDestination.ArtistDetail -> {
          val detail = state.activeArtistDetail?.takeIf { it.id == dest.artistId }
          val artistName = detail?.name ?: dest.name
          val artistSub = listOfNotNull(
            detail?.subscriberCount?.takeIf { it.isNotBlank() },
            detail?.monthlyListenerCount?.takeIf { it.isNotBlank() },
          ).joinToString(" · ").ifBlank { null }
          val artistUrl = dest.artistId.takeIf { it.isNotBlank() }?.let { "https://music.youtube.com/channel/$it" }
          IconButton(
            onClick = {
              onShare(
                SnuggleSharePayload(
                  kind = "Artist",
                  title = artistName,
                  subtitle = artistSub,
                  url = artistUrl,
                  imageUrl = detail?.thumbnailUrl ?: dest.thumbnailUrl,
                ),
              )
            },
            modifier = Modifier
              .size(38.dp)
              .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = "Share artist", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
          }
        }
        dest is SnuggleDestination.PlaylistDetail || dest is SnuggleDestination.AlbumDetail -> {
          val collectionTracks = when (dest) {
            is SnuggleDestination.PlaylistDetail -> when (dest.playlist.id) {
              "liked" -> state.likedSongs
              "history", "most_played" -> state.history
              else -> state.userPlaylists.firstOrNull { it.id == dest.playlist.id }?.tracks ?: dest.playlist.tracks
            }
            is SnuggleDestination.AlbumDetail -> state.activeAlbumDetail?.takeIf { it.id == dest.albumId }?.tracks.orEmpty()
            else -> emptyList()
          }
          val allLiked = collectionTracks.isNotEmpty() && collectionTracks.all { state.isLiked(it.id) }
          Box {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .height(40.dp)
                .snuggleLiquidGlass(backdrop, CircleShape, glassOn, g.blurRadiusDp, pillTint, 12f, 20f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.06f)
                .padding(horizontal = 4.dp),
            ) {
              IconButton(
                onClick = { onToggleCollectionLike(collectionTracks, allLiked) },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  if (allLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                  contentDescription = if (allLiked) "Remove from Liked" else "Like collection",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
              Box(modifier = Modifier.padding(horizontal = 2.dp).width(1.dp).height(16.dp).background(palette.divider))
              IconButton(onClick = { collectionMoreExpanded = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
            }
            DropdownMenu(expanded = collectionMoreExpanded, onDismissRequest = { collectionMoreExpanded = false }) {
              DropdownMenuItem(
                text = { Text("Share") },
                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                onClick = {
                  collectionMoreExpanded = false
                  val payload = when (dest) {
                    is SnuggleDestination.AlbumDetail -> {
                      val albumDetail = state.activeAlbumDetail?.takeIf { it.id == dest.albumId }
                      SnuggleSharePayload(
                        kind = "Album",
                        title = albumDetail?.title ?: dest.title,
                        subtitle = (albumDetail?.artist ?: dest.artist).ifBlank { null },
                        url = "https://music.youtube.com/browse/${dest.albumId}",
                        imageUrl = albumDetail?.thumbnailUrl ?: dest.thumbnailUrl,
                      )
                    }
                    is SnuggleDestination.PlaylistDetail -> {
                      val pl = dest.playlist
                      val isRemotePlaylist = pl.id !in setOf("liked", "downloads", "most_played", "history") &&
                        !pl.id.startsWith("local_") &&
                        !pl.id.startsWith("LP")
                      val plUrl = if (isRemotePlaylist) "https://music.youtube.com/playlist?list=${pl.id}" else null
                      val fallback = if (plUrl != null) {
                        listOfNotNull(pl.title, pl.subtitle.ifBlank { null }, plUrl).joinToString("\n")
                      } else {
                        val previewTracks = collectionTracks.take(10).joinToString("\n") { "• ${it.title} — ${it.artist}" }
                        listOfNotNull(pl.title, previewTracks.ifBlank { null }).joinToString("\n")
                      }
                      SnuggleSharePayload(
                        kind = "Playlist",
                        title = pl.title,
                        subtitle = pl.subtitle.ifBlank { "${collectionTracks.size} songs" },
                        url = plUrl,
                        imageUrl = pl.thumbnailUrl ?: collectionTracks.firstOrNull()?.thumbnailUrl,
                        fallbackText = fallback,
                      )
                    }
                    else -> null
                  }
                  if (payload != null) onShare(payload)
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SnuggleHomeScreen(
  state: SnuggleUiState,
  isWide: Boolean,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onOpenPlaylist: (SnugglePlaylistSummary) -> Unit,
  onSelectMood: (String?) -> Unit,
  onRefresh: () -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val glowColor = (if (state.settings.albumArtThemeRecoloring) state.artworkSeedColor ?: palette.accent else palette.accent).copy(alpha = 0.22f)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .drawBehind {
        if (!state.settings.isNothingTheme && state.settings.themeStyle != SnuggleThemeStyle.NOTHING) {
          drawRect(
            brush = Brush.verticalGradient(
              0f to glowColor,
              0.28f to glowColor.copy(alpha = 0.08f),
              0.55f to Color.Transparent,
            ),
            size = size.copy(height = (size.height * 0.50f).coerceAtLeast(360f)),
          )
        }
      },
  ) {
    if (state.isLoadingHome && state.homeFeed.sections.isEmpty() && state.homeFeed.heroCarousel.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CircularProgressIndicator(color = palette.accent)
          Text("Loading recommendations...", color = palette.textSecondary, style = MaterialTheme.typography.bodyLarge)
        }
      }
      return@Box
    }

    val pullRefreshState = rememberPullToRefreshState()
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(top = 62.dp, bottom = ScrollBottomClearance),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      if (state.homeError != null && state.homeFeed.sections.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            color = palette.surfaceElevated,
            shape = RoundedCornerShape(16.dp),
          ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
              Text(state.homeError, color = palette.textSecondary, modifier = Modifier.weight(1f))
              TextButton(onClick = onRefresh) { Text("Retry", color = palette.accent) }
            }
          }
        }
      }

      // REAL Android HorizontalCenteredHeroCarousel with exact forward-and-reverse (1 -> N -> 1 -> N...) animation!
      if (state.settings.showHomeHeroCarousel && state.homeFeed.heroCarousel.isNotEmpty()) {
        item(key = "hero_carousel") {
          val songs = state.homeFeed.heroCarousel
          val songsKey = remember(songs) { songs.map { it.id } }
          val carouselState = rememberCarouselState { songs.size }
          var direction by remember(songsKey) { mutableIntStateOf(1) }
          var targetIndex by remember(songsKey) { mutableIntStateOf(0) }

          LaunchedEffect(songsKey) {
            if (songs.size <= 1) return@LaunchedEffect
            val last = songs.lastIndex
            while (true) {
              delay(4600L)
              if (!carouselState.isScrollInProgress) {
                // Sync to user's manual scroll position only if they dragged away
                val cur = carouselState.currentItem.coerceIn(0, last)
                if (kotlin.math.abs(cur - targetIndex) > 1) {
                  targetIndex = cur
                }

                val canFwd = carouselState.canScrollForward && targetIndex < last && cur < last
                val canBack = carouselState.canScrollBackward && targetIndex > 0 && cur > 0

                // Reverse direction BEFORE scheduling the next target when an endpoint is reached
                if (direction >= 1 && !canFwd) {
                  direction = -1
                } else if (direction <= -1 && !canBack) {
                  direction = 1
                }

                val nextTarget = (targetIndex + direction).coerceIn(0, last)
                if (nextTarget != targetIndex) {
                  val beforeCur = carouselState.currentItem
                  targetIndex = nextTarget
                  carouselState.animateScrollToItem(
                    item = nextTarget,
                    animationSpec = tween(durationMillis = 720, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                  )
                  // If the scroll could not move further at a physical endpoint, reverse immediately for the next tick
                  val afterCur = carouselState.currentItem
                  if (afterCur == beforeCur && ((direction > 0 && !carouselState.canScrollForward) || (direction < 0 && !carouselState.canScrollBackward))) {
                    targetIndex = afterCur.coerceIn(0, last)
                    direction = -direction
                  }
                }
              }
            }
          }

          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val heroMaxWidth = if (isWide) (maxWidth * 0.46f).coerceIn(360.dp, 540.dp) else (maxWidth - 32.dp)
            HorizontalCenteredHeroCarousel(
              state = carouselState,
              maxItemWidth = heroMaxWidth,
              itemSpacing = 10.dp,
              contentPadding = PaddingValues(horizontal = 20.dp),
              modifier = Modifier.fillMaxWidth().height(if (isWide) 310.dp else 360.dp),
            ) { index ->
              val track = songs.getOrNull(index) ?: return@HorizontalCenteredHeroCarousel
              val isActive = state.playback.currentTrack?.id == track.id
              val isLiked = state.isLiked(track.id)
              val heroShape = RoundedCornerShape(28.dp)
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .maskClip(heroShape)
                  .maskBorder(
                    BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) palette.accent else palette.glassBorder),
                    heroShape,
                  )
                  .clickable { onPlayTrack(track, songs) },
              ) {
                SnuggleRemoteImage(track.thumbnailUrl, track.title, Modifier.fillMaxSize(), ContentScale.Crop, Icons.Rounded.MusicNote)
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x33000000), Color(0xE0000000)))))
                Row(
                  modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(track.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Color(0xFFD6D6E0), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onToggleLike(track) }, modifier = Modifier.size(34.dp)) {
                      Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (isLiked) palette.accent else Color.White, modifier = Modifier.size(19.dp))
                    }
                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(palette.accent), contentAlignment = Alignment.Center) {
                      Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = palette.onAccent, modifier = Modifier.size(23.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Exact Android Home sections rendered via shared `SharedSimpHomeSectionHeader`
      items(state.homeFeed.sections, key = { it.id }) { section ->
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SharedSimpHomeSectionHeader(
            title = section.title,
            label = section.eyebrow.takeIf { it.isNotBlank() },
            onPlayAllClick = if (section.tracks.isNotEmpty()) { { onPlayAll(section.tracks, false) } } else null,
          )

          if (section.tracks.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(section.tracks, key = { "${section.id}_${it.id}" }) { track ->
                ArtworkCard(track.title, track.artist, track.thumbnailUrl, state.playback.currentTrack?.id == track.id && state.playback.isPlaying) {
                  onPlayTrack(track, section.tracks)
                }
              }
            }
          }

          if (section.playlists.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(section.playlists, key = { "${section.id}_pl_${it.id}" }) { pl ->
                ArtworkCard(pl.title, pl.subtitle.ifBlank { "Playlist" }, pl.thumbnailUrl, false) { onOpenPlaylist(pl) }
              }
            }
          }
        }
      }

      // Exact Android Moods & genres row using shared `SharedSimpMoodCard`
      item(key = "mood_and_genres") {
        val moodPalette = listOf(
          "Feel good" to 0xFFF59E0B,
          "Energize" to 0xFFEF4444,
          "Relax" to 0xFF14B8A6,
          "Romance" to 0xFFEC4899,
          "Workout" to 0xFF8B5CF6,
          "Focus" to 0xFF3B82F6,
          "Party" to 0xFFF97316,
          "Sleep" to 0xFF6366F1,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SharedSimpHomeSectionHeader(title = "Moods & genres")
          LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(moodPalette, key = { it.first }) { (title, colorLong) ->
              SharedSimpMoodCard(
                title = title,
                stripeColor = colorLong,
                onClick = { onSelectMood(title) },
              )
            }
          }
        }
      }
    }
    // Android-style page-level PullToRefreshDefaults.Indicator centered below sticky header
    AnimatedVisibility(
      visible = state.isRefreshingHome,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(180)),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp),
    ) {
      PullToRefreshDefaults.Indicator(
        state = pullRefreshState,
        isRefreshing = state.isRefreshingHome,
      )
    }
  }
}

@Composable
private fun ArtworkCard(title: String, subtitle: String, imageUrl: String?, isPlaying: Boolean, onClick: () -> Unit) {
  val palette = LocalSnugglePalette.current
  Column(
    modifier = Modifier.width(156.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(4.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(modifier = Modifier.size(148.dp).clip(RoundedCornerShape(14.dp)).background(palette.surfaceElevated)) {
      SnuggleRemoteImage(imageUrl, title, Modifier.fillMaxSize(), ContentScale.Crop, Icons.Rounded.MusicNote)
      if (isPlaying) {
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(30.dp).clip(CircleShape).background(palette.accent), contentAlignment = Alignment.Center) {
          Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(16.dp))
        }
      }
    }
    Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

private data class SharedDiscoverCategory(
  val title: String,
  val query: String,
  val startColor: Color,
  val endColor: Color,
)

@Composable
private fun SnuggleSearchScreen(
  state: SnuggleUiState,
  onQueryChange: (String) -> Unit,
  onSubmit: (String?) -> Unit,
  onSelectFilter: (SnuggleSearchFilter) -> Unit,
  onRemoveHistory: (String) -> Unit,
  onClearHistory: () -> Unit,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onOpenPlaylist: (SnugglePlaylistSummary) -> Unit,
  onOpenArtist: (SnuggleArtistSummary) -> Unit,
  onOpenAlbum: (SnuggleAlbumSummary) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val focusRequester = remember { FocusRequester() }
  var localMode by remember { mutableStateOf(false) }

  LaunchedEffect(state.searchFocusNonce) {
    runCatching { focusRequester.requestFocus() }
  }

  val discoverCategories = remember(state.activeRegion) {
    listOf(
      SharedDiscoverCategory("${state.activeRegion.languageDisplayName} Hits", "${state.activeRegion.languageDisplayName} top hits", Color(0xFFE11D48), Color(0xFF7C3AED)),
      SharedDiscoverCategory("Energize", "${state.activeRegion.languageDisplayName} energize songs", Color(0xFFEA580C), Color(0xFFF59E0B)),
      SharedDiscoverCategory("Chill & Relax", "${state.activeRegion.languageDisplayName} chill relax", Color(0xFF0284C7), Color(0xFF14B8A6)),
      SharedDiscoverCategory("Workout", "${state.activeRegion.languageDisplayName} workout gym", Color(0xFFDC2626), Color(0xFF9333EA)),
      SharedDiscoverCategory("Romance", "${state.activeRegion.languageDisplayName} romantic love", Color(0xFFDB2777), Color(0xFFF43F5E)),
      SharedDiscoverCategory("Focus", "${state.activeRegion.languageDisplayName} instrumental focus", Color(0xFF4F46E5), Color(0xFF0EA5E9)),
      SharedDiscoverCategory("Party", "${state.activeRegion.languageDisplayName} party dance", Color(0xFF7C3AED), Color(0xFFEC4899)),
      SharedDiscoverCategory("Sleep", "${state.activeRegion.languageDisplayName} sleep lofi", Color(0xFF1E3A8A), Color(0xFF334155)),
    )
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Exact Android Stadium-Pill SearchBar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 6.dp)
        .height(54.dp)
        .clip(CircleShape)
        .background(if (state.settings.liquidGlassEnabled) palette.glassSurface else palette.surfaceElevated)
        .border(1.dp, palette.glassBorder, CircleShape)
        .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary)
      Box(modifier = Modifier.weight(1f)) {
        if (state.searchQuery.isEmpty()) {
          Text(
            if (localMode) "Search library..." else "Artists, Songs, Lyrics & More",
            color = palette.textMuted,
            style = MaterialTheme.typography.bodyLarge,
          )
        }
        BasicTextField(
          value = state.searchQuery,
          onValueChange = onQueryChange,
          singleLine = true,
          textStyle = TextStyle(color = palette.textPrimary, fontSize = 15.sp),
          cursorBrush = SolidColor(palette.accent),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { onSubmit(null) }),
          modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).trackDesktopTextInput(),
        )
      }
      if (state.searchQuery.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
      }
      IconButton(onClick = { localMode = !localMode }, modifier = Modifier.size(34.dp)) {
        Icon(
          if (localMode) Icons.Rounded.LibraryMusic else Icons.Rounded.Public,
          contentDescription = "Search Source",
          tint = palette.accent,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Android OnlineSearchResult filter chips row
    if (!localMode && (state.searchResults.query.isNotBlank() || state.isSearching)) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SnuggleSearchFilter.entries.forEach { f ->
          val selected = state.searchFilter == f
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .height(34.dp)
              .clip(CircleShape)
              .background(if (selected) palette.accent else palette.surfaceElevated)
              .border(0.75.dp, if (selected) palette.accent else palette.glassBorder, CircleShape)
              .clickable { onSelectFilter(f) }
              .padding(horizontal = 14.dp),
          ) {
            Text(
              f.label,
              color = if (selected) palette.onAccent else palette.textPrimary,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
          }
        }
      }
    }

    // Live suggestions strip while typing
    if (!localMode && state.searchResults.suggestions.isNotEmpty() && state.searchQuery.isNotBlank()) {
      LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.searchResults.suggestions.take(10)) { suggestion ->
          Surface(color = palette.surfaceElevated, shape = CircleShape, border = BorderStroke(0.75.dp, palette.glassBorder), modifier = Modifier.clickable { onSubmit(suggestion) }) {
            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(14.dp))
              Text(suggestion, color = palette.textPrimary, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }

    if (localMode) {
      val q = state.searchQuery.trim().lowercase()
      val localMatches = remember(state.likedSongs, state.history, state.userPlaylists, q) {
        val pool = (state.likedSongs + state.history + state.userPlaylists.flatMap { it.tracks }).distinctBy { it.id }
        if (q.isEmpty()) pool else pool.filter { it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
      }
      LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("Library Results (${localMatches.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge) }
        if (localMatches.isEmpty()) {
          item { Text("No matching tracks in your library.", color = palette.textSecondary, modifier = Modifier.padding(top = 12.dp)) }
        } else {
          items(localMatches, key = { "loc_${it.id}" }) { track ->
            TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, localMatches) }, { onToggleLike(track) }, { onOpenMore(track) })
          }
        }
      }
      return@Column
    }

    if (state.isSearching) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = palette.accent) }
      return@Column
    }

    if (state.searchError != null) Text(state.searchError, color = palette.error, modifier = Modifier.padding(20.dp))

    val hasResults = state.searchResults.tracks.isNotEmpty() || state.searchResults.albums.isNotEmpty() || state.searchResults.artists.isNotEmpty() || state.searchResults.playlists.isNotEmpty()

    if (!hasResults && state.searchQuery.isBlank()) {
      // Idle Discover Grid + Recent Searches matching Android SearchScreen.kt
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 210.dp),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = ScrollBottomClearance),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f),
      ) {
        if (state.searchHistory.isNotEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Recent searches", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onClearHistory) { Text("Clear", color = palette.textSecondary) }
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.searchHistory, key = { "sh_$it" }) { item ->
                  Surface(shape = CircleShape, color = palette.surfaceElevated, border = BorderStroke(0.75.dp, palette.glassBorder)) {
                    Row(
                      modifier = Modifier.clickable { onSubmit(item) }.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(Icons.Rounded.History, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(14.dp))
                      Text(item, color = palette.textPrimary, style = MaterialTheme.typography.bodySmall)
                      IconButton(onClick = { onRemoveHistory(item) }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = palette.textMuted, modifier = Modifier.size(12.dp))
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Charts Entry Card (matches Android SearchScreen ChartsEntryCard)
        item(span = { GridItemSpan(maxLineSpan) }) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(104.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Brush.horizontalGradient(listOf(Color(0xFFE11D48), Color(0xFF7C3AED))))
              .clickable { onSubmit("${state.activeRegion.languageDisplayName} top charts") }
              .padding(18.dp),
          ) {
            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = Color.White.copy(alpha = 0.25f), modifier = Modifier.align(Alignment.CenterEnd).size(72.dp).rotate(-10f))
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
              Text("Charts", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
              Text("Top trending in ${state.activeRegion.displayName}", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            }
          }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
          Text("Moods & genres", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        }

        gridItems(discoverCategories, key = { it.title }) { cat ->
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(102.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Brush.horizontalGradient(listOf(cat.startColor, cat.endColor)))
              .clickable { onSubmit(cat.query) }
              .padding(14.dp),
          ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.26f), modifier = Modifier.align(Alignment.CenterEnd).size(66.dp).rotate(18f))
            Text(cat.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart))
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (state.searchResults.tracks.isNotEmpty()) {
          item { Text("Songs", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
          items(state.searchResults.tracks, key = { "sr_${it.id}" }) { track ->
            TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, state.searchResults.tracks) }, { onToggleLike(track) }, { onOpenMore(track) })
          }
        }

        if (state.searchResults.artists.isNotEmpty()) {
          item { Text("Artists", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              items(state.searchResults.artists, key = { "sra_${it.id}" }) { artist ->
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.width(126.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenArtist(artist) }.padding(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  SnuggleRemoteImage(artist.thumbnailUrl, artist.name, Modifier.size(104.dp).clip(CircleShape), ContentScale.Crop, Icons.Rounded.Person)
                  Text(artist.name, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }

        if (state.searchResults.albums.isNotEmpty()) {
          item { Text("Albums", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              items(state.searchResults.albums, key = { "sralb_${it.id}" }) { album ->
                ArtworkCard(album.title, listOfNotNull(album.artist, album.year).joinToString(" · "), album.thumbnailUrl, false) {
                  onOpenAlbum(album)
                }
              }
            }
          }
        }

        if (state.searchResults.playlists.isNotEmpty()) {
          item { Text("Playlists", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              items(state.searchResults.playlists, key = { "srpl_${it.id}" }) { pl ->
                ArtworkCard(pl.title, pl.subtitle.ifBlank { "Playlist" }, pl.thumbnailUrl, false) { onOpenPlaylist(pl) }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SnuggleLibraryScreen(
  state: SnuggleUiState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onDeletePlaylist: (String) -> Unit,
  onOpenPlaylist: (SnugglePlaylistSummary) -> Unit,
  onOpenArtist: (String, String, String?) -> Unit,
  onOpenFullHistory: () -> Unit,
  onOpenSettingsSub: (String, String) -> Unit,
  onRefreshSpotify: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var showCreate by remember { mutableStateOf(false) }
  var filter by remember { mutableStateOf(SnuggleLibraryFilter.LIBRARY) }
  var sourceTab by remember { mutableStateOf(SnuggleLibrarySourceTab.IN_APP) }
  var sortType by remember { mutableStateOf(SnuggleMixSortType.CREATE_DATE) }
  var sortDesc by remember { mutableStateOf(true) }

  val recentTen = remember(state.history) { state.history.distinctBy { it.id }.take(10) }
  val sortedPlaylists = remember(state.userPlaylists, sortType, sortDesc) {
    val base = when (sortType) {
      SnuggleMixSortType.CREATE_DATE -> state.userPlaylists.sortedBy { it.createdAtMillis }
      SnuggleMixSortType.LAST_UPDATED -> state.userPlaylists.sortedBy { it.createdAtMillis }
      SnuggleMixSortType.NAME -> state.userPlaylists.sortedBy { it.name.lowercase() }
    }
    if (sortDesc) base.reversed() else base
  }
  val artistGroups = remember(state.likedSongs, state.history) {
    (state.likedSongs + state.history).distinctBy { it.id }.groupBy { it.artist }.entries.sortedByDescending { it.value.size }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // Exact Android filter chips row: Playlists / Songs / Albums / Artists / Local
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(
        SnuggleLibraryFilter.PLAYLISTS,
        SnuggleLibraryFilter.SONGS,
        SnuggleLibraryFilter.ALBUMS,
        SnuggleLibraryFilter.ARTISTS,
        SnuggleLibraryFilter.LOCAL,
      ).forEach { chip ->
        val selected = sourceTab == SnuggleLibrarySourceTab.IN_APP && filter == chip
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) palette.accent else palette.surfaceElevated)
            .border(0.75.dp, if (selected) palette.accent else palette.glassBorder, CircleShape)
            .clickable {
              if (sourceTab == SnuggleLibrarySourceTab.SPOTIFY) {
                sourceTab = SnuggleLibrarySourceTab.IN_APP
                filter = chip
              } else {
                filter = if (filter == chip) SnuggleLibraryFilter.LIBRARY else chip
              }
            }
            .padding(horizontal = 15.dp),
        ) {
          Text(
            chip.label,
            color = if (selected) palette.onAccent else palette.textPrimary,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
          )
        }
      }
    }

    // Exact Android In App Library / Spotify segmented switch
    if (filter == SnuggleLibraryFilter.LIBRARY) {
      Surface(
        shape = CircleShape,
        color = palette.surfaceElevated,
        border = BorderStroke(0.75.dp, palette.glassBorder),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).height(44.dp),
      ) {
        Row(modifier = Modifier.fillMaxSize().padding(3.dp)) {
          SnuggleLibrarySourceTab.entries.forEach { tab ->
            val selected = sourceTab == tab
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(if (selected) palette.accentSoft else Color.Transparent)
                .clickable { sourceTab = tab },
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                  if (tab == SnuggleLibrarySourceTab.IN_APP) Icons.Rounded.LibraryMusic else Icons.Rounded.GraphicEq,
                  contentDescription = null,
                  tint = if (selected) palette.accent else palette.textSecondary,
                  modifier = Modifier.size(17.dp),
                )
                Text(
                  tab.label,
                  color = if (selected) palette.textPrimary else palette.textSecondary,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
              }
            }
          }
        }
      }
    }

    if (filter == SnuggleLibraryFilter.LIBRARY && sourceTab == SnuggleLibrarySourceTab.SPOTIFY) {
      val sp = state.spotify
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = ScrollBottomClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!sp.isLoggedIn) {
          item {
            SettingsCard("Spotify Library") {
              Text(
                "Sign in with Spotify (browser OAuth 2.0 PKCE) to load your Spotify playlists and connect devices.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
              )
              Spacer(Modifier.height(10.dp))
              Button(
                onClick = { onOpenSettingsSub("spotify_login", "Spotify Login") },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              ) {
                Text("Open Spotify Login")
              }
            }
          }
        } else {
          item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("Spotify Playlists (${sp.playlists.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              OutlinedButton(onClick = onRefreshSpotify) { Text("Refresh", color = palette.textPrimary) }
            }
          }
          items(sp.playlists, key = { "sp_${it.id}" }) { pl ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenPlaylist(pl) }
                .padding(horizontal = 8.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              SnuggleRemoteImage(pl.thumbnailUrl, pl.title, Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)), ContentScale.Crop, Icons.AutoMirrored.Rounded.PlaylistPlay)
              Column(modifier = Modifier.weight(1f)) {
                Text(pl.title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(pl.subtitle.ifBlank { "Spotify Playlist" }, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
              }
            }
          }
        }
      }
      return@Column
    }

    when (filter) {
      SnuggleLibraryFilter.ARTISTS -> {
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = ScrollBottomClearance), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          item { Text("Followed Artists (${artistGroups.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
          items(artistGroups, key = { "art_${it.key}" }) { (artistName, tracks) ->
            Row(
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onPlayAll(tracks, false) }.padding(10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              SnuggleRemoteImage(tracks.firstOrNull()?.thumbnailUrl, artistName, Modifier.size(48.dp).clip(CircleShape), ContentScale.Crop, Icons.Rounded.Person)
              Column(modifier = Modifier.weight(1f)) {
                Text(artistName, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${tracks.size} song(s)", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
              }
            }
          }
        }
      }

      SnuggleLibraryFilter.SONGS -> {
        val allSongs = remember(state.likedSongs, state.history) { (state.likedSongs + state.history).distinctBy { it.id } }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = ScrollBottomClearance), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          item { Text("Songs (${allSongs.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
          items(allSongs, key = { "lib_s_${it.id}" }) { track ->
            TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, allSongs) }, { onToggleLike(track) }, { onOpenMore(track) })
          }
        }
      }

      SnuggleLibraryFilter.PLAYLISTS -> {
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = ScrollBottomClearance), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Playlists (${sortedPlaylists.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
              TextButton(onClick = { showCreate = true }) { Text("+ New playlist", color = palette.accent) }
            }
          }
          items(sortedPlaylists, key = { "plf_${it.id}" }) { pl ->
            Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(SnugglePlaylistSummary(pl.id, pl.name, "${pl.tracks.size} songs", pl.tracks.firstOrNull()?.thumbnailUrl, false, pl.tracks)) }) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SnuggleRemoteImage(pl.tracks.firstOrNull()?.thumbnailUrl, pl.name, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), ContentScale.Crop, Icons.AutoMirrored.Rounded.QueueMusic)
                Column(modifier = Modifier.weight(1f)) {
                  Text(pl.name, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                  Text("${pl.tracks.size} songs", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = { onDeletePlaylist(pl.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = palette.textMuted) }
              }
            }
          }
        }
      }

      SnuggleLibraryFilter.ALBUMS, SnuggleLibraryFilter.LOCAL -> {
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = ScrollBottomClearance)) {
          item {
            SettingsCard(filter.label) {
              Text(
                if (filter == SnuggleLibraryFilter.LOCAL) "Local folder scanning runs natively on Android. Desktop local file import is planned next."
                else "Saved albums sync automatically when bookmarked.",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }
      }

      SnuggleLibraryFilter.LIBRARY -> {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
          val wideLibrary = maxWidth >= 820.dp
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = ScrollBottomClearance),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            // All 5 Android Collection Cards reflowed cleanly for Desktop width with angled sleeve-fan thumbnails
            item(key = "library_collection_tiles") {
              val likedThumbs = state.likedSongs.mapNotNull { it.thumbnailUrl }.distinct().take(3)
              val artistThumbs = artistGroups.mapNotNull { it.value.firstOrNull()?.thumbnailUrl }.distinct().take(2)
              val mostThumbs = state.history.mapNotNull { it.thumbnailUrl }.distinct().take(2)
              val cachedThumbs = state.homeFeed.heroCarousel.mapNotNull { it.thumbnailUrl }.distinct().take(2)

              if (wideLibrary) {
                // Wide desktop layout: Liked wide card + 4 balanced cards across in one clean bento row
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SimpDesktopWideLibraryCard(
                    title = "Liked",
                    subtitle = if (state.likedSongs.isEmpty()) "Songs you like will show up here" else "${state.likedSongs.size} songs",
                    thumbnails = likedThumbs,
                    onClick = { onOpenPlaylist(SnugglePlaylistSummary("liked", "Liked Songs", "${state.likedSongs.size} songs", isOnline = false, tracks = state.likedSongs)) },
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SimpDesktopGridLibraryCard("Followed Artists", "${artistGroups.size} artists", artistThumbs, round = true, Modifier.weight(1f)) { filter = SnuggleLibraryFilter.ARTISTS }
                    SimpDesktopGridLibraryCard("Most Played Songs", "${state.history.size} songs", mostThumbs, round = false, Modifier.weight(1f)) { onOpenFullHistory() }
                    SimpDesktopGridLibraryCard("Downloads", "0 songs", emptyList(), round = false, Modifier.weight(1f)) { filter = SnuggleLibraryFilter.LOCAL }
                    SimpDesktopGridLibraryCard("Cached Songs", "${state.homeFeed.heroCarousel.size} songs", cachedThumbs, round = false, Modifier.weight(1f)) {}
                  }
                }
              } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  SimpDesktopWideLibraryCard(
                    title = "Liked",
                    subtitle = if (state.likedSongs.isEmpty()) "Songs you like will show up here" else "${state.likedSongs.size} songs",
                    thumbnails = likedThumbs,
                    onClick = { onOpenPlaylist(SnugglePlaylistSummary("liked", "Liked Songs", "${state.likedSongs.size} songs", isOnline = false, tracks = state.likedSongs)) },
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SimpDesktopGridLibraryCard("Followed Artists", "${artistGroups.size} artists", artistThumbs, round = true, Modifier.weight(1f)) { filter = SnuggleLibraryFilter.ARTISTS }
                    SimpDesktopGridLibraryCard("Most Played Songs", "${state.history.size} songs", mostThumbs, round = false, Modifier.weight(1f)) { onOpenFullHistory() }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SimpDesktopGridLibraryCard("Downloads", "0 songs", emptyList(), round = false, Modifier.weight(1f)) { filter = SnuggleLibraryFilter.LOCAL }
                    SimpDesktopGridLibraryCard("Cached Songs", "${state.homeFeed.heroCarousel.size} songs", cachedThumbs, round = false, Modifier.weight(1f)) {}
                  }
                }
              }
            }

            // SortHeader + Playlists
            item {
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("Playlists", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                  TextButton(onClick = {
                    val entries = SnuggleMixSortType.entries
                    sortType = entries[(entries.indexOf(sortType) + 1) % entries.size]
                  }) {
                    Text(sortType.label, color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                  }
                  IconButton(onClick = { sortDesc = !sortDesc }, modifier = Modifier.size(28.dp)) {
                    Icon(if (sortDesc) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward, contentDescription = "Sort order", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                  }
                }
                TextButton(onClick = { showCreate = true }) {
                  Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("New playlist", color = palette.accent)
                }
              }
            }

            if (sortedPlaylists.isEmpty()) {
              item { Text("Your playlists will show up here", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium) }
            } else {
              items(sortedPlaylists, key = { it.id }) { pl ->
                Surface(
                  color = palette.surfaceElevated,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth().clickable {
                    onOpenPlaylist(SnugglePlaylistSummary(pl.id, pl.name, "${pl.tracks.size} songs", pl.tracks.firstOrNull()?.thumbnailUrl, false, pl.tracks))
                  },
                ) {
                  Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SnuggleRemoteImage(pl.tracks.firstOrNull()?.thumbnailUrl, pl.name, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), ContentScale.Crop, Icons.AutoMirrored.Rounded.QueueMusic)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(pl.name, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                      Text("${pl.tracks.size} songs", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeletePlaylist(pl.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = palette.textMuted) }
                  }
                }
              }
            }

            // Recent Songs (replaces lower duplicate Artists section; max 10 newest first + "More" -> full History)
            item {
              Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Recent Songs", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenFullHistory) {
                  Text("More", color = palette.accent, style = MaterialTheme.typography.labelLarge)
                }
              }
            }

            if (recentTen.isEmpty()) {
              item { Text("Songs you play will show up here", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium) }
            } else {
              items(recentTen, key = { "recent_${it.id}" }) { track ->
                TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, recentTen) }, { onToggleLike(track) }, { onOpenMore(track) })
              }
            }
          }
        }
      }
    }
  }

  if (showCreate) {
    CreatePlaylistDialog(onDismiss = { showCreate = false }) {
      onCreatePlaylist(it)
      showCreate = false
    }
  }
}

@Composable
private fun SimpDesktopWideLibraryCard(
  title: String,
  subtitle: String,
  thumbnails: List<String>,
  onClick: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  Surface(
    color = palette.surfaceElevated,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(0.75.dp, palette.glassBorder),
    modifier = Modifier.fillMaxWidth().height(126.dp).clickable(onClick = onClick),
  ) {
    Row(modifier = Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
        Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
      }
      DesktopSleeveFan(
        thumbnails = thumbnails,
        slots = 3,
        sleeve = 72.dp,
        spread = 36.dp,
        tilt = 11f,
        round = false,
        ring = palette.surfaceElevated,
        modifier = Modifier.size(width = 148.dp, height = 104.dp),
      )
    }
  }
}

@Composable
private fun SimpDesktopGridLibraryCard(
  title: String,
  countText: String,
  thumbnails: List<String>,
  round: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  Surface(
    color = palette.surfaceElevated,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(0.75.dp, palette.glassBorder),
    modifier = modifier.height(118.dp).clickable(onClick = onClick),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      DesktopSleeveFan(
        thumbnails = thumbnails,
        slots = 2,
        sleeve = 42.dp,
        spread = 20.dp,
        tilt = 9f,
        round = round,
        ring = palette.surfaceElevated,
        modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 12.dp).size(width = 66.dp, height = 48.dp),
      )
      Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
        Text(title, color = palette.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(countText, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
      }
    }
  }
}

@Composable
private fun DesktopSleeveFan(
  thumbnails: List<String>,
  slots: Int,
  sleeve: Dp,
  spread: Dp,
  tilt: Float,
  round: Boolean,
  ring: Color,
  modifier: Modifier = Modifier,
) {
  val palette = LocalSnugglePalette.current
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    val shape: Shape = if (round) CircleShape else RoundedCornerShape(10.dp)
    val covers = thumbnails.take(slots)
    val count = if (covers.isEmpty()) slots else covers.size
    for (i in 0 until count) {
      val step = i - (count - 1) / 2f
      val placed = Modifier.size(sleeve).graphicsLayer {
        translationX = (spread * step).toPx()
        rotationZ = tilt * step
      }
      if (covers.isEmpty()) {
        val outlineColor = palette.textMuted.copy(alpha = 0.45f)
        val fillColor = palette.textPrimary.copy(alpha = 0.03f)
        Box(
          placed.drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(outline, fillColor)
            drawOutline(
              outline = outline,
              color = outlineColor,
              style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.5.dp.toPx()))),
            )
          },
        )
      } else {
        SnuggleRemoteImage(
          covers[count - 1 - i],
          null,
          placed.clip(shape).border(2.dp, ring, shape),
          ContentScale.Crop,
          if (round) Icons.Rounded.Person else Icons.Rounded.MusicNote,
        )
      }
    }
  }
}

@Composable
private fun SnuggleHistoryScreen(
  state: SnuggleUiState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
  onClearHistory: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("${state.history.size} played tracks (full history)", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (state.history.isNotEmpty()) {
            TextButton(onClick = { onPlayAll(state.history, false) }) { Text("Play all", color = palette.accent) }
            TextButton(onClick = onClearHistory) { Text("Clear", color = palette.textSecondary) }
          }
        }
      }
    }
    if (state.history.isEmpty()) {
      item { Text("Songs you play will show up here", color = palette.textSecondary, modifier = Modifier.padding(top = 16.dp)) }
    } else {
      itemsIndexed(state.history, key = { idx, t -> "fullhist_${idx}_${t.id}" }) { _, track ->
        TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, state.history) }, { onToggleLike(track) }, { onOpenMore(track) })
      }
    }
  }
}

@Composable
private fun SnuggleStatsScreen(
  state: SnuggleUiState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val topArtists = remember(state.history) {
    state.history.groupingBy { it.artist }.eachCount().entries.sortedByDescending { it.value }.take(5)
  }
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        LibrarySummaryTile("Total Played", "${state.history.size} tracks", Icons.Rounded.History, palette.accent, {}, Modifier.weight(1f))
        LibrarySummaryTile("Liked Songs", "${state.likedSongs.size} tracks", Icons.Rounded.Favorite, Color(0xFFE91E63), {}, Modifier.weight(1f))
      }
    }
    if (topArtists.isNotEmpty()) {
      item {
        SettingsCard("Top Artists") {
          topArtists.forEach { (artist, count) ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(artist, color = palette.textPrimary)
              Text("$count plays", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }
    }
    if (state.history.isNotEmpty()) {
      item { Text("Recent Tracks", color = palette.textPrimary, style = MaterialTheme.typography.titleLarge) }
      items(state.history.take(15), key = { "stat_${it.id}" }) { track ->
        TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, state.history) }, { onToggleLike(track) }, { onOpenMore(track) })
      }
    }
  }
}

@Composable
private fun SnuggleListenTogetherScreen(
  state: SnuggleUiState,
  controller: SnuggleAppController,
) {
  val palette = LocalSnugglePalette.current
  val lt = state.listenTogether
  var usernameInput by remember(state.settings.displayName) { mutableStateOf(state.settings.displayName.ifBlank { "Snuggle Desktop" }) }
  var roomCodeInput by remember { mutableStateOf("") }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 20.dp, bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      SettingsCard("Listen Together (Shared Rooms)") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Icon(Icons.Rounded.Group, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              if (lt.roomCode.isNotBlank()) "Room ${lt.roomCode} (${if (lt.isHost) "Host" else "Guest"})" else "Real-time Shared Listening Rooms",
              color = palette.textPrimary,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              lt.errorMessage ?: lt.statusMessage,
              color = if (lt.errorMessage != null) palette.error else palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
          Surface(color = palette.accentSoft, shape = RoundedCornerShape(99.dp)) {
            Text(
              lt.connectionState,
              color = palette.accent,
              style = MaterialTheme.typography.labelSmall,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Text(
          "Connects via Snuggle's WebSocket sync server across any network. Independent from local-Wi-Fi Snuggle Connect.",
          color = palette.textMuted,
          style = MaterialTheme.typography.bodySmall,
        )
      }
    }

    if (lt.roomCode.isBlank()) {
      item {
        SettingsCard("Server & Identity") {
          Text("Room Server", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
          Spacer(Modifier.height(6.dp))
          Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            lt.availableServers.forEach { srv ->
              val selected = srv.url == lt.serverUrl
              FilterChip(
                selected = selected,
                onClick = { controller.setListenTogetherServer(srv.url) },
                label = { Text("${srv.name} (${srv.location})") },
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          OutlinedTextField(
            value = usernameInput,
            onValueChange = { usernameInput = it },
            label = { Text("Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().trackDesktopTextInput(),
          )
        }
      }

      item {
        SettingsCard("Create or Join a Room") {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
              onClick = { controller.createListenTogetherRoom(usernameInput) },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Create Room")
            }
            OutlinedTextField(
              value = roomCodeInput,
              onValueChange = { roomCodeInput = it.uppercase().take(12) },
              label = { Text("Room Code") },
              singleLine = true,
              modifier = Modifier.weight(1f).trackDesktopTextInput(),
            )
            Button(
              onClick = { controller.joinListenTogetherRoom(roomCodeInput, usernameInput) },
              enabled = roomCodeInput.isNotBlank(),
            ) {
              Text("Join")
            }
          }
        }
      }
    } else {
      item {
        SettingsCard("Active Room: ${lt.roomCode}") {
          val cur = lt.currentTrack
          if (cur != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              SnuggleRemoteImage(cur.thumbnailUrl, cur.title, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
              Column(modifier = Modifier.weight(1f)) {
                Text(cur.title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(cur.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
            Spacer(Modifier.height(10.dp))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = controller::requestListenTogetherSync) {
              Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Sync Now", color = palette.textPrimary)
            }
            Button(
              onClick = controller::leaveListenTogetherRoom,
              colors = ButtonDefaults.buttonColors(containerColor = palette.error, contentColor = Color.White),
            ) {
              Text("Leave Room")
            }
          }
        }
      }

      if (lt.isHost && lt.pendingJoinRequests.isNotEmpty()) {
        item {
          SettingsCard("Join Requests (${lt.pendingJoinRequests.size})") {
            lt.pendingJoinRequests.forEach { req ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(req.username, color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(onClick = { controller.approveListenTogetherJoin(req.userId) }) { Text("Approve") }
                  OutlinedButton(onClick = { controller.rejectListenTogetherJoin(req.userId) }) { Text("Decline") }
                }
              }
            }
          }
        }
      }

      item {
        SettingsCard("Participants (${lt.users.size})") {
          if (lt.users.isEmpty()) {
            Text("Waiting for participants...", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
          } else {
            lt.users.forEach { u ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  "${u.username}${if (u.isHost) " (Host)" else ""}",
                  color = palette.textPrimary,
                  style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                  if (u.isConnected) "Online" else "Reconnecting",
                  color = if (u.isConnected) palette.accent else palette.textMuted,
                  style = MaterialTheme.typography.labelSmall,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LibrarySummaryTile(title: String, subtitle: String, icon: ImageVector, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val palette = LocalSnugglePalette.current
  Surface(
    color = palette.surfaceElevated,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, palette.glassBorder),
    modifier = modifier.clickable(onClick = onClick),
  ) {
    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = accent)
      }
      Column {
        Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@Composable
private fun SnugglePlaylistDetailScreen(
  playlist: SnugglePlaylistSummary,
  isLoading: Boolean,
  state: SnuggleUiState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val liveTracks = when (playlist.id) {
    "liked" -> state.likedSongs
    "history", "most_played" -> state.history
    "downloads" -> emptyList()
    else -> state.userPlaylists.firstOrNull { it.id == playlist.id }?.tracks ?: playlist.tracks
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        val coverSize = if (maxWidth >= 560.dp) 168.dp else 118.dp
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
          SnuggleRemoteImage(playlist.thumbnailUrl ?: liveTracks.firstOrNull()?.thumbnailUrl, playlist.title, Modifier.size(coverSize).clip(RoundedCornerShape(18.dp)), ContentScale.Crop, Icons.AutoMirrored.Rounded.PlaylistPlay)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Text(playlist.title, color = palette.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(playlist.subtitle.ifBlank { "${liveTracks.size} tracks" }, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
              Button(onClick = { onPlayAll(liveTracks, false) }, enabled = liveTracks.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play all")
              }
              OutlinedButton(onClick = { onPlayAll(liveTracks, true) }, enabled = liveTracks.isNotEmpty()) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Shuffle", color = palette.textPrimary)
              }
            }
          }
        }
      }
    }

    if (isLoading) {
      item { Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = palette.accent) } }
    } else if (liveTracks.isEmpty()) {
      item { Text("No tracks in this playlist yet.", color = palette.textSecondary, modifier = Modifier.padding(top = 12.dp)) }
    } else {
      items(liveTracks, key = { "pl_${playlist.id}_${it.id}" }) { track ->
        TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, liveTracks) }, { onToggleLike(track) }, { onOpenMore(track) })
      }
    }
  }
}

@Composable
private fun TrackListRow(
  track: SnuggleTrack,
  isActive: Boolean,
  isPlaying: Boolean,
  isLiked: Boolean,
  onClick: () -> Unit,
  onToggleLike: () -> Unit,
  onMore: (() -> Unit)? = null,
) {
  val palette = LocalSnugglePalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(if (isActive) palette.surfaceHover else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    SnuggleRemoteImage(track.thumbnailUrl, track.title, Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
    Column(modifier = Modifier.weight(1f)) {
      Text(track.title, color = if (isActive) palette.accent else palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      Text(track.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (isPlaying) Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
    IconButton(onClick = onToggleLike, modifier = Modifier.size(34.dp)) {
      Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (isLiked) palette.accent else palette.textMuted, modifier = Modifier.size(18.dp))
    }
    if (track.durationSec != null && track.durationSec > 0) {
      Text(formatMillis(track.durationSec * 1000L), color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
    }
    if (onMore != null) {
      IconButton(onClick = onMore, modifier = Modifier.size(30.dp)) {
        Icon(Icons.Rounded.MoreVert, contentDescription = "Song options", tint = palette.textMuted, modifier = Modifier.size(18.dp))
      }
    }
  }
}

@Composable
private fun SnuggleArtistDetailScreen(
  artistId: String,
  fallbackName: String,
  fallbackThumb: String?,
  state: SnuggleUiState,
  backdrop: SnuggleBackdropState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
  onOpenAlbum: (SnuggleAlbumSummary) -> Unit,
  onOpenArtist: (SnuggleArtistSummary) -> Unit,
  onToggleFollow: (SnuggleArtistSummary) -> Unit,
  onBlockArtist: (String, String) -> Unit,
  onRetry: () -> Unit,
  onOpenPlaylist: (SnugglePlaylistSummary) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val detail = state.activeArtistDetail?.takeIf { it.id == artistId }
  val name = detail?.name ?: fallbackName
  val thumb = detail?.thumbnailUrl ?: fallbackThumb
  val followed = state.isArtistFollowed(artistId)
  val blocked = state.isArtistBlocked(name)
  val g = state.settings.glass
  val glassOn = state.settings.liquidGlassEnabled && g.navBarEnabled
  val neutralButtonTint = if (palette.isDark) Color(0x4A181B24) else Color(0x7AE8ECF6)
  var showAllPopular by remember(artistId) { mutableStateOf(false) }
  var bioExpanded by remember(artistId) { mutableStateOf(false) }
  val artistLiked = remember(state.likedSongs, name) {
    state.likedSongs.filter { track ->
      track.artist.contains(name, ignoreCase = true)
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // Edge-to-edge SimpMusic-style responsive artist banner + centered metadata + 4 Liquid Glass icon buttons
    item(key = "artist_hero") {
      Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val bannerHeight = (maxWidth * 0.46f).coerceIn(320.dp, 460.dp)
          Box(modifier = Modifier.fillMaxWidth().height(bannerHeight)) {
            SnuggleRemoteImage(
              url = thumb,
              contentDescription = name,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop,
              fallbackIcon = Icons.Rounded.Person,
              alignment = androidx.compose.ui.BiasAlignment(0f, -0.45f),
            )
            // Soft bottom gradient into page background (no side black bars)
            Box(
              modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                  0f to palette.background.copy(alpha = 0.20f),
                  0.38f to Color.Transparent,
                  0.74f to palette.background.copy(alpha = 0.78f),
                  1f to palette.background,
                ),
              ),
            )
            Column(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                name,
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
              )
              val statsLine = listOfNotNull(
                detail?.subscriberCount?.takeIf { it.isNotBlank() },
                detail?.monthlyListenerCount?.takeIf { it.isNotBlank() },
              ).joinToString(" · ")
              if (statsLine.isNotEmpty()) {
                Text(
                  statsLine,
                  color = Color(0xCCFFFFFF),
                  style = MaterialTheme.typography.bodyMedium,
                  textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
              }
            }
          }
        }

        // Centered row of 4 circular, icon-only buttons:
        // 1. Shuffle (small Liquid Glass)
        // 2. Play (large solid white with black icon)
        // 3. Follow/Unfollow (large solid white with black icon)
        // 4. Block/Unblock (small Liquid Glass)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val hasSongs = !detail?.topSongs.isNullOrEmpty()

          // 1. Shuffle — small Liquid Glass button
          Box(
            modifier = Modifier
              .size(48.dp)
              .snuggleLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                enabled = glassOn,
                blurRadiusDp = g.blurRadiusDp,
                tintColor = neutralButtonTint,
                refractionHeightDp = 12f,
                refractionAmountDp = 18f,
                chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
                interactive = true,
                pressedScale = 1.08f,
              )
              .clickable(enabled = hasSongs) {
                detail?.topSongs?.let { onPlayAll(it, true) }
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.Shuffle,
              contentDescription = "Shuffle",
              tint = if (hasSongs) Color.White else Color.White.copy(alpha = 0.4f),
              modifier = Modifier.size(22.dp),
            )
          }

          // 2. Play — large solid white button with black play icon
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(if (hasSongs) Color.White else Color.White.copy(alpha = 0.55f))
              .clickable(enabled = hasSongs) {
                detail?.topSongs?.let { onPlayAll(it, false) }
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.PlayArrow,
              contentDescription = "Play",
              tint = Color.Black,
              modifier = Modifier.size(30.dp),
            )
          }

          // 3. Follow / Unfollow — large solid white button with black icon
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(Color.White)
              .clickable {
                onToggleFollow(SnuggleArtistSummary(artistId, name, "Artist", thumb))
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              if (followed) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
              contentDescription = if (followed) "Unfollow" else "Follow",
              tint = Color.Black,
              modifier = Modifier.size(28.dp),
            )
          }

          // 4. Block / Unblock Artist — small Liquid Glass button
          Box(
            modifier = Modifier
              .size(48.dp)
              .snuggleLiquidGlass(
                backdrop = backdrop,
                shape = CircleShape,
                enabled = glassOn,
                blurRadiusDp = g.blurRadiusDp,
                tintColor = if (blocked) palette.error.copy(alpha = 0.45f) else neutralButtonTint,
                refractionHeightDp = 12f,
                refractionAmountDp = 18f,
                chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
                interactive = true,
                pressedScale = 1.08f,
              )
              .clickable {
                onBlockArtist(artistId, name)
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.Block,
              contentDescription = if (blocked) "Unblock artist" else "Block artist",
              tint = if (blocked) palette.error else Color.White,
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }

    if (state.isLoadingArtist) {
      item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = palette.accent) } }
    } else if (detail == null) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
          color = palette.surfaceElevated,
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.error)
            Text(state.artistError ?: "No artist information available.", color = palette.textSecondary, modifier = Modifier.weight(1f))
            TextButton(onClick = onRetry) { Text("Retry", color = palette.accent) }
          }
        }
      }
    } else {
      // 1. Artist-specific Liked Songs (if available)
      if (artistLiked.isNotEmpty()) {
        item { SharedSimpHomeSectionHeader(title = "Liked songs") }
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onPlayAll(artistLiked, false) }
              .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Box(modifier = Modifier.size(48.dp)) {
              SnuggleRemoteImage(
                url = thumb,
                contentDescription = name,
                modifier = Modifier.size(44.dp).clip(CircleShape),
                contentScale = ContentScale.Crop,
                fallbackIcon = Icons.Rounded.Person,
              )
              Box(
                modifier = Modifier
                  .size(20.dp)
                  .align(Alignment.BottomEnd)
                  .clip(CircleShape)
                  .background(Color(0xFFE53935)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
              }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                "${artistLiked.size} ${if (artistLiked.size == 1) "song" else "songs"}",
                color = palette.textPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                "By $name",
                color = palette.textSecondary,
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }

      // 2. Popular songs with More
      if (detail.topSongs.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              "Popular",
              color = palette.textPrimary,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
            )
            if (detail.topSongs.size > 5) {
              TextButton(onClick = { showAllPopular = !showAllPopular }) {
                Text(if (showAllPopular) "Show less" else "More", color = palette.textSecondary)
              }
            }
          }
        }
        val visiblePopular = if (showAllPopular) detail.topSongs else detail.topSongs.take(5)
        items(visiblePopular, key = { "art_s_${it.id}" }) { track ->
          Box(Modifier.padding(horizontal = 16.dp)) {
            TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, detail.topSongs) }, { onToggleLike(track) }, { onOpenMore(track) })
          }
        }
      }

      // 3. Albums
      if (detail.albums.isNotEmpty()) {
        item { SharedSimpHomeSectionHeader(title = "Albums") }
        item {
          LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(detail.albums, key = { "art_alb_${it.id}" }) { album ->
              ArtworkCard(album.title, album.year.orEmpty(), album.thumbnailUrl, false) { onOpenAlbum(album) }
            }
          }
        }
      }

      // 4. Singles
      if (detail.singles.isNotEmpty()) {
        item { SharedSimpHomeSectionHeader(title = "Singles") }
        item {
          LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(detail.singles, key = { "art_sng_${it.id}" }) { album ->
              ArtworkCard(album.title, album.year.orEmpty(), album.thumbnailUrl, false) { onOpenAlbum(album) }
            }
          }
        }
      }

      // 5. Playlists
      if (detail.playlists.isNotEmpty()) {
        item { SharedSimpHomeSectionHeader(title = "Playlists") }
        item {
          LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(detail.playlists, key = { "art_pl_${it.id}" }) { pl ->
              ArtworkCard(pl.title, pl.subtitle.ifBlank { "Playlist" }, pl.thumbnailUrl, false) { onOpenPlaylist(pl) }
            }
          }
        }
      }

      // 6. Fans also like
      if (detail.relatedArtists.isNotEmpty()) {
        item { SharedSimpHomeSectionHeader(title = "Fans also like") }
        item {
          LazyRow(contentPadding = PaddingValues(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(detail.relatedArtists, key = { "rel_art_${it.id}" }) { rel ->
              Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(120.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenArtist(rel) }.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SnuggleRemoteImage(rel.thumbnailUrl, rel.name, Modifier.size(96.dp).clip(CircleShape), ContentScale.Crop, Icons.Rounded.Person)
                Text(rel.name, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }

      // 7. Biography moved BELOW the music sections
      if (!detail.description.isNullOrBlank()) {
        item { SharedSimpHomeSectionHeader(title = "About") }
        item {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              detail.description,
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
              maxLines = if (bioExpanded) Int.MAX_VALUE else 4,
              overflow = TextOverflow.Ellipsis,
            )
            if (detail.description.length > 220) {
              Text(
                if (bioExpanded) "Show less" else "Read more",
                color = palette.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clickable { bioExpanded = !bioExpanded },
              )
            }
          }
        }
      }

      if (detail.topSongs.isEmpty() && detail.albums.isEmpty() && detail.singles.isEmpty() && detail.playlists.isEmpty()) {
        item {
          Text(
            "No releases returned by provider for this artist.",
            color = palette.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SnuggleAlbumDetailScreen(
  albumId: String,
  fallbackTitle: String,
  fallbackArtist: String,
  fallbackThumb: String?,
  state: SnuggleUiState,
  onPlayTrack: (SnuggleTrack, List<SnuggleTrack>) -> Unit,
  onPlayAll: (List<SnuggleTrack>, Boolean) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onOpenMore: (SnuggleTrack) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val detail = state.activeAlbumDetail?.takeIf { it.id == albumId }
  val title = detail?.title ?: fallbackTitle
  val artist = detail?.artist?.ifBlank { fallbackArtist } ?: fallbackArtist
  val thumb = detail?.thumbnailUrl ?: fallbackThumb
  val tracks = detail?.tracks.orEmpty()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = ScrollBottomClearance),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        val coverSize = if (maxWidth >= 560.dp) 168.dp else 124.dp
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
          SnuggleRemoteImage(thumb, title, Modifier.size(coverSize).clip(RoundedCornerShape(18.dp)), ContentScale.Crop, Icons.Rounded.Album)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(artist.ifBlank { null }, detail?.year, "${tracks.size} tracks".takeIf { tracks.isNotEmpty() }).joinToString(" · "), color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
              Button(onClick = { onPlayAll(tracks, false) }, enabled = tracks.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play album")
              }
              OutlinedButton(onClick = { onPlayAll(tracks, true) }, enabled = tracks.isNotEmpty()) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Shuffle", color = palette.textPrimary)
              }
            }
          }
        }
      }
    }
    if (state.isLoadingAlbum) {
      item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = palette.accent) } }
    } else {
      itemsIndexed(tracks, key = { idx, t -> "alb_${albumId}_${idx}_${t.id}" }) { _, track ->
        TrackListRow(track, state.playback.currentTrack?.id == track.id, state.playback.currentTrack?.id == track.id && state.playback.isPlaying, state.isLiked(track.id), { onPlayTrack(track, tracks) }, { onToggleLike(track) }, { onOpenMore(track) })
      }
    }
  }
}



@Composable
private fun OutputPickerButton(
  state: SnuggleUiState,
  onOutputLocal: () -> Unit,
  onOutputRemote: () -> Unit,
  onOpenConnect: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var expanded by remember { mutableStateOf(false) }
  Box {
    IconButton(onClick = { expanded = true }, modifier = Modifier.size(34.dp)) {
      Icon(
        imageVector = if (state.connect.activeOutputIsRemote) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
        contentDescription = "Output Device",
        tint = if (state.connect.activeOutputIsRemote || state.connect.paired) palette.accent else palette.textSecondary,
        modifier = Modifier.size(18.dp),
      )
    }
    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      containerColor = palette.surfaceElevated,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(0.75.dp, palette.glassBorder),
    ) {
      DropdownMenuItem(
        text = { Text("This Desktop", color = palette.textPrimary) },
        leadingIcon = { Icon(Icons.Rounded.Computer, contentDescription = null, tint = if (!state.connect.activeOutputIsRemote) palette.accent else palette.textSecondary) },
        trailingIcon = { if (!state.connect.activeOutputIsRemote) Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp)) },
        onClick = {
          expanded = false
          onOutputLocal()
        },
      )
      if (state.connect.paired) {
        DropdownMenuItem(
          text = { Text(state.connect.pairedPeerName.ifBlank { "Paired Phone" }, color = palette.textPrimary) },
          leadingIcon = { Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = if (state.connect.activeOutputIsRemote) palette.accent else palette.textSecondary) },
          trailingIcon = { if (state.connect.activeOutputIsRemote) Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp)) },
          onClick = {
            expanded = false
            onOutputRemote()
          },
        )
      }
      DropdownMenuItem(
        text = { Text("Manage Snuggle Connect...", color = palette.accent) },
        leadingIcon = { Icon(Icons.Rounded.Devices, contentDescription = null, tint = palette.accent) },
        onClick = {
          expanded = false
          onOpenConnect()
        },
      )
    }
  }
}

@Composable
private fun SnuggleFloatingMiniPlayer(
  state: SnuggleUiState,
  isWide: Boolean,
  backdrop: SnuggleBackdropState,
  onOpenFullPlayer: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrev: () -> Unit,
  onSeek: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onJumpBestPart: () -> Unit,
  onOpenMore: () -> Unit,
  onOutputLocal: () -> Unit,
  onOutputRemote: () -> Unit,
  onOpenConnect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalSnugglePalette.current
  val pb = state.playback
  val track = pb.currentTrack
  val g = state.settings.glass
  val pillShape = RoundedCornerShape(28.dp)
  val useGlass = state.settings.liquidGlassEnabled && state.settings.glass.miniPlayerEnabled

  val tintAlpha = state.settings.glass.tintOpacity.coerceIn(0.58f, 0.84f)
  Box(
    modifier = modifier.snuggleLiquidGlass(
      backdrop = backdrop,
      shape = pillShape,
      enabled = useGlass,
      blurRadiusDp = g.blurRadiusDp.coerceAtLeast(28f),
      tintColor = Color(0xFF0E0F16).copy(alpha = if (useGlass) tintAlpha else 0.94f),
      refractionHeightDp = 18f,
      refractionAmountDp = g.refractionAmountDp,
      chromaticAberration = g.chromaticAberration,
    ),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).padding(start = 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Left: Artwork + Title/Artist + Like
        Row(
          modifier = Modifier.weight(1.1f).clip(RoundedCornerShape(14.dp)).clickable(enabled = track != null, onClick = onOpenFullPlayer),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          SnuggleRemoteImage(track?.thumbnailUrl, track?.title, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
          Column(modifier = Modifier.weight(1f)) {
            Text(track?.title ?: "Nothing playing", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val tags = buildList {
              pb.streamBitrateKbps?.let { add("${it}kbps") }
              if (state.settings.audioDsp.spatial8dEnabled) add("8D")
              if (state.settings.audioDsp.reverbEnabled) add("Reverb")
              if (state.settings.equalizer.enabled) add("EQ")
            }.joinToString(" · ")
            Text(
              pb.errorMessage ?: if (pb.isBuffering) "Buffering..." else track?.artist?.let { a ->
                if (tags.isNotEmpty()) "$a · $tags" else a
              } ?: "Pick any song to start listening",
              color = if (pb.errorMessage != null) palette.error else Color(0xFFD6D6E2),
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (track != null) {
            IconButton(onClick = { onToggleLike(track) }, modifier = Modifier.size(30.dp)) {
              val liked = state.isLiked(track.id)
              Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) palette.accent else Color.White, modifier = Modifier.size(18.dp))
            }
          }
        }

        // Center: Transport controls
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
          if (isWide) {
            IconButton(onClick = onToggleShuffle, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (pb.shuffleEnabled) palette.accent else Color.White.copy(alpha = 0.78f), modifier = Modifier.size(17.dp))
            }
          }
          IconButton(onClick = onPrev, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(22.dp)) }
          Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(palette.accent).clickable(onClick = onPlayPause), contentAlignment = Alignment.Center) {
            if (pb.isBuffering) {
              CircularProgressIndicator(color = palette.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
              Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (pb.isPlaying) "Pause" else "Play", tint = palette.onAccent, modifier = Modifier.size(24.dp))
            }
          }
          IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(22.dp)) }
          if (isWide) {
            IconButton(onClick = onCycleRepeat, modifier = Modifier.size(32.dp)) {
              Icon(if (pb.repeatMode == SnuggleRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (pb.repeatMode != SnuggleRepeatMode.OFF) palette.accent else Color.White.copy(alpha = 0.78f), modifier = Modifier.size(17.dp))
            }
          }
        }

        // Right: Timer, Best Part, Output Picker, Slim Volume, More, Expand (no overlap!)
        if (isWide) {
          Row(modifier = Modifier.weight(1.0f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            Text(
              "${formatMillis(pb.positionMs)} / ${formatMillis(pb.durationMs)}",
              color = Color(0xFFE0E0EC),
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
            )
            Spacer(Modifier.width(6.dp))
            if (track != null) {
              IconButton(onClick = onJumpBestPart, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Whatshot, contentDescription = "Best Part", tint = palette.accent, modifier = Modifier.size(17.dp))
              }
            }
            OutputPickerButton(state, onOutputLocal, onOutputRemote, onOpenConnect)
            IconButton(onClick = { onVolumeChange(if (pb.volume > 0.01f) 0f else 0.85f) }, modifier = Modifier.size(30.dp)) {
              Icon(if (pb.volume <= 0.01f) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(18.dp))
            }
            Box(
              modifier = Modifier
                .width(74.dp)
                .height(20.dp)
                .padding(horizontal = 2.dp),
              contentAlignment = Alignment.Center,
            ) {
              Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
              Box(modifier = Modifier.fillMaxWidth(pb.volume.coerceIn(0f, 1f)).height(4.dp).align(Alignment.CenterStart).clip(CircleShape).background(palette.accent))
              Slider(
                value = pb.volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(
                  thumbColor = Color.White,
                  activeTrackColor = Color.Transparent,
                  inactiveTrackColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
              )
            }
            if (track != null) {
              IconButton(onClick = onOpenMore, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Song options", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(17.dp))
              }
            }
            IconButton(onClick = onOpenFullPlayer, modifier = Modifier.size(30.dp)) {
              Icon(Icons.Rounded.OpenInFull, contentDescription = "Open player", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(16.dp))
            }
          }
        } else {
          OutputPickerButton(state, onOutputLocal, onOutputRemote, onOpenConnect)
        }
      }

      // Slim floating bottom edge progress bar (Apple Music style, interactive click & drag to seek)
      val duration = pb.durationMs.coerceAtLeast(1L)
      val progress = (pb.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 18.dp, end = 18.dp, bottom = 5.dp)
          .height(10.dp),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(3.5.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(progress)
              .fillMaxHeight()
              .clip(CircleShape)
              .background(palette.accent),
          )
        }
        if (track != null && pb.durationMs > 0L) {
          Slider(
            value = progress,
            onValueChange = { onSeek((it * duration).toLong()) },
            colors = SliderDefaults.colors(
              thumbColor = Color.Transparent,
              activeTrackColor = Color.Transparent,
              inactiveTrackColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().height(10.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SnuggleFullPlayerOverlay(
  state: SnuggleUiState,
  controller: SnuggleAppController,
  onClose: () -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrev: () -> Unit,
  onSeek: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onToggleDislike: (SnuggleTrack) -> Unit,
  onJumpBestPart: () -> Unit,
  onSetVideoMode: (Boolean) -> Unit,
  onOpenMore: () -> Unit,
  onPlayQueueTrack: (SnuggleTrack) -> Unit,
  onOutputLocal: () -> Unit,
  onOutputRemote: () -> Unit,
  onOpenConnect: () -> Unit,
  onOpenAudioLab: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val pb = state.playback
  val track = pb.currentTrack ?: return
  var showQueue by remember { mutableStateOf(false) }
  val tintSeed = state.artworkSeedColor ?: palette.accent
  val playerBackdrop = rememberSnuggleBackdrop()

  Box(modifier = Modifier.fillMaxSize()) {
    // Rich ambient artwork backdrop layer captured for real glass panels inside Full Player
    Box(
      modifier = Modifier
        .fillMaxSize()
        .snuggleBackdropSource(playerBackdrop)
        .background(Brush.verticalGradient(listOf(tintSeed.copy(alpha = 0.42f), Color(0xFF0A0A0E), palette.background))),
    )

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
      // Top Apple-Music-inspired header: Close | Song/Video Switch | Output / Lyrics / Queue / More
      Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(30.dp)) }

        // Exact Android Song / Video pill switch
        Row(
          modifier = Modifier
            .height(38.dp)
            .snuggleLiquidGlass(playerBackdrop, CircleShape, state.settings.liquidGlassEnabled, 18f, Color(0x5512141C), 10f, 16f, 0.08f)
            .padding(3.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          listOf(false to "Song", true to "Video").forEach { (isVid, label) ->
            val sel = state.videoModeEnabled == isVid
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.fillMaxHeight().clip(CircleShape).background(if (sel) palette.accent else Color.Transparent).clickable { onSetVideoMode(isVid) }.padding(horizontal = 16.dp),
            ) {
              Text(label, color = if (sel) palette.onAccent else Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium)
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutputPickerButton(state, onOutputLocal, onOutputRemote, onOpenConnect)
          FilterChip(selected = !showQueue, onClick = { showQueue = false }, label = { Text("Lyrics") })
          FilterChip(selected = showQueue, onClick = { showQueue = true }, label = { Text("Queue (${pb.queue.size})") })
          IconButton(onClick = onOpenMore) { Icon(Icons.Rounded.MoreVert, contentDescription = "Song options", tint = Color.White) }
        }
      }

      Spacer(Modifier.height(14.dp))
      Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        // Left: Artwork / Video view + Best Part + DSP badge + Controls
        val vFrame by controller.videoFrame.collectAsState()
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
          Box(contentAlignment = Alignment.Center) {
            if (state.videoModeEnabled && vFrame != null) {
              val frame = vFrame!!
              val ratio = (frame.width.toFloat() / frame.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.4f)
              Image(
                bitmap = frame,
                contentDescription = track.title,
                modifier = Modifier
                  .sizeIn(maxWidth = 520.dp, maxHeight = 320.dp)
                  .aspectRatio(ratio)
                  .shadow(26.dp, RoundedCornerShape(24.dp))
                  .clip(RoundedCornerShape(24.dp))
                  .background(Color.Black),
                contentScale = ContentScale.Fit,
              )
            } else {
              SnuggleRemoteImage(
                track.thumbnailUrl,
                track.title,
                Modifier
                  .sizeIn(maxWidth = if (state.videoModeEnabled) 460.dp else 340.dp, maxHeight = if (state.videoModeEnabled) 270.dp else 340.dp)
                  .aspectRatio(if (state.videoModeEnabled) 16f / 9f else 1f)
                  .shadow(26.dp, RoundedCornerShape(24.dp))
                  .clip(RoundedCornerShape(24.dp)),
                ContentScale.Crop,
                Icons.Rounded.MusicNote,
              )
              if (state.videoModeEnabled) {
                Surface(color = Color(0xAA000000), shape = CircleShape, modifier = Modifier.align(Alignment.Center)) {
                  Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Text("Loading video...", color = Color.White, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(18.dp))
          Row(modifier = Modifier.fillMaxWidth(0.92f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
              Text(track.title, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(track.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { onToggleDislike(track) }) {
                Icon(Icons.Rounded.ThumbDown, contentDescription = "Dislike", tint = if (state.isDisliked(track.id)) palette.error else Color.White.copy(alpha = 0.72f), modifier = Modifier.size(20.dp))
              }
              IconButton(onClick = { onToggleLike(track) }) {
                val liked = state.isLiked(track.id)
                Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (liked) palette.accent else Color.White)
              }
            }
          }

          // Best Part + Live DSP pill row
          Row(
            modifier = Modifier.fillMaxWidth(0.92f).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = palette.accentSoft,
              shape = CircleShape,
              border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.5f)),
              modifier = Modifier.clickable(onClick = onJumpBestPart),
            ) {
              Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Whatshot, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
                Text(
                  if (state.bestPartStartMs != null) "Best Part · ${formatMillis(state.bestPartStartMs)}" else "Best Part",
                  color = Color.White,
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
            Surface(
              color = Color(0x33FFFFFF),
              shape = CircleShape,
              modifier = Modifier.clickable(onClick = onOpenAudioLab),
            ) {
              Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                val dspLabel = buildList {
                  pb.streamBitrateKbps?.let { add("${it}kbps") }
                  if (state.settings.audioDsp.spatial8dEnabled) add("8D")
                  if (state.settings.audioDsp.reverbEnabled) add("Reverb")
                  if (state.settings.equalizer.enabled) add("EQ")
                }.joinToString(" · ").ifBlank { "Audio Lab" }
                Text(dspLabel, color = Color.White, style = MaterialTheme.typography.labelMedium)
              }
            }
          }

          Spacer(Modifier.height(6.dp))
          val duration = pb.durationMs.coerceAtLeast(1L)
          Slider(value = (pb.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f), onValueChange = { onSeek((it * duration).toLong()) }, modifier = Modifier.fillMaxWidth(0.92f))
          Row(modifier = Modifier.fillMaxWidth(0.92f), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMillis(pb.positionMs), color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            Text("-${formatMillis((duration - pb.positionMs).coerceAtLeast(0L))}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
          }
          Spacer(Modifier.height(10.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            IconButton(onClick = onToggleShuffle) { Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (pb.shuffleEnabled) palette.accent else palette.textSecondary) }
            IconButton(onClick = onPrev) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp)) }
            Box(modifier = Modifier.size(66.dp).clip(CircleShape).background(palette.accent).clickable(onClick = onPlayPause), contentAlignment = Alignment.Center) {
              Icon(if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause", tint = palette.onAccent, modifier = Modifier.size(36.dp))
            }
            IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp)) }
            IconButton(onClick = onCycleRepeat) { Icon(if (pb.repeatMode == SnuggleRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (pb.repeatMode != SnuggleRepeatMode.OFF) palette.accent else palette.textSecondary) }
          }
          Spacer(Modifier.height(8.dp))
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(0.55f)) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            Slider(value = pb.volume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f))
          }
        }

        // Right: Real Liquid Glass Lyrics & Interactive Queue card
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .snuggleLiquidGlass(playerBackdrop, RoundedCornerShape(24.dp), state.settings.liquidGlassEnabled, state.settings.glass.blurRadiusDp, Color(0x480B0C12), 14f, 18f, state.settings.glass.chromaticAberration),
        ) {
          if (showQueue) {
            Column(modifier = Modifier.fillMaxSize()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Up Next (${pb.queue.size})", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  TextButton(onClick = controller::shuffleQueue) { Text("Shuffle", color = palette.accent) }
                  TextButton(onClick = { controller.saveQueueAsPlaylist("Queue · ${track.title}") }) { Text("Save", color = Color.White) }
                  TextButton(onClick = controller::clearQueue) { Text("Clear", color = palette.textSecondary) }
                }
              }
              HorizontalDivider(color = palette.divider)
              LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(pb.queue, key = { idx, t -> "q_${idx}_${t.id}" }) { idx, qTrack ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(if (idx == pb.currentIndex) palette.accentSoft else Color.Transparent)
                      .clickable { onPlayQueueTrack(qTrack) }
                      .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    SnuggleRemoteImage(qTrack.thumbnailUrl, qTrack.title, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(qTrack.title, color = if (idx == pb.currentIndex) palette.accent else Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      Text(qTrack.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { controller.moveQueueItem(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(28.dp)) {
                      Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { controller.moveQueueItem(idx, idx + 1) }, enabled = idx < pb.queue.lastIndex, modifier = Modifier.size(28.dp)) {
                      Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { controller.removeFromQueue(idx) }, modifier = Modifier.size(28.dp)) {
                      Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    }
                  }
                }
              }
            }
          } else {
            val activeLineIdx = remember(state.lyrics, pb.positionMs) { state.lyrics.indexOfLast { it.timeMs <= pb.positionMs + 250L }.coerceAtLeast(-1) }
            val listState = rememberLazyListState()
            LaunchedEffect(activeLineIdx) { if (activeLineIdx >= 0) listState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0)) }
            if (state.isLoadingLyrics) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = palette.accent) }
            } else if (state.lyrics.isEmpty()) {
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No synced lyrics available for this track", color = palette.textSecondary) }
            } else {
              LazyColumn(state = listState, contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                itemsIndexed(state.lyrics) { idx, line ->
                  val isCurrent = idx == activeLineIdx
                  Text(
                    line.text,
                    color = if (isCurrent) Color.White else palette.textSecondary.copy(alpha = 0.55f),
                    fontSize = if (isCurrent) state.settings.lyricsFontSizeSp.sp else (state.settings.lyricsFontSizeSp - 5).coerceAtLeast(13).sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { if (line.timeMs >= 0L) onSeek(line.timeMs) }.padding(vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SnuggleCompactBottomNav(destination: SnuggleDestination, onNavigate: (SnuggleDestination) -> Unit) {
  val palette = LocalSnugglePalette.current
  NavigationBar(containerColor = palette.surface) {
    NavigationBarItem(selected = destination == SnuggleDestination.Home, onClick = { onNavigate(SnuggleDestination.Home) }, icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") }, label = { Text("Home") })
    NavigationBarItem(selected = destination == SnuggleDestination.Search, onClick = { onNavigate(SnuggleDestination.Search) }, icon = { Icon(Icons.Rounded.Search, contentDescription = "Search") }, label = { Text("Search") })
    NavigationBarItem(selected = destination == SnuggleDestination.Library, onClick = { onNavigate(SnuggleDestination.Library) }, icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = "Library") }, label = { Text("Library") })
  }
}

@Composable
private fun CreatePlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
  val palette = LocalSnugglePalette.current
  var name by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = palette.surfaceElevated,
    title = { Text("New Playlist", color = palette.textPrimary) },
    text = { OutlinedTextField(value = name, onValueChange = { name = it }, placeholder = { Text("Playlist name") }, singleLine = true, modifier = Modifier.trackDesktopTextInput()) },
    confirmButton = { Button(onClick = { onCreate(name) }, enabled = name.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)) { Text("Create") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) } },
  )
}

@Composable
private fun SnuggleKeyboardShortcutsCard(
  backdrop: SnuggleBackdropState,
  glassEnabled: Boolean,
  blurRadiusDp: Float,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val cardShape = RoundedCornerShape(24.dp)
  val shortcuts = remember {
    listOf(
      "Spacebar" to "Play / Pause",
      "Left Arrow" to "Seek backward 10 seconds",
      "Right Arrow" to "Seek forward 10 seconds",
      "Up Arrow" to "Increase volume",
      "Down Arrow" to "Decrease volume",
      "Ctrl + F" to "Open Search & focus search field",
      "Ctrl + S" to "Open Settings",
      "Backspace" to "Navigate back",
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.48f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth(0.9f)
        .snuggleLiquidGlass(
          backdrop = backdrop,
          shape = cardShape,
          enabled = glassEnabled,
          blurRadiusDp = blurRadiusDp.coerceIn(14f, 24f),
          tintColor = if (palette.isDark) Color(0x9E12141C) else Color(0xD8FFFFFF),
          refractionHeightDp = 16f,
          refractionAmountDp = 24f,
          chromaticAberration = 0.04f,
          interactive = false,
        )
        .border(1.dp, palette.glassBorder, cardShape)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
          Text(
            "Keyboard Shortcuts",
            color = palette.textPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.forEach { (keyLabel, actionLabel) ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (palette.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
              .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              actionLabel,
              color = palette.textPrimary,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Surface(
              color = palette.accent.copy(alpha = 0.16f),
              shape = RoundedCornerShape(8.dp),
              border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
            ) {
              Text(
                keyLabel,
                color = palette.accent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Button(
          onClick = onDismiss,
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text("Got it")
        }
      }
    }
  }
}

@Composable
private fun SnuggleGlassShareOverlay(
  payload: SnuggleSharePayload,
  state: SnuggleUiState,
  backdrop: SnuggleBackdropState,
  onNotify: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val g = state.settings.glass
  val glassOn = state.settings.liquidGlassEnabled && g.navBarEnabled
  val cardShape = RoundedCornerShape(26.dp)
  val cardTint = if (glassOn) Color(0xFF10131C).copy(alpha = 0.42f) else palette.surfaceElevated
  val copyTarget = payload.url?.takeIf { it.isNotBlank() } ?: payload.fallbackText

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.50f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(min = 340.dp, max = 460.dp)
        .padding(horizontal = 24.dp)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .snuggleLiquidGlass(
          backdrop = backdrop,
          shape = cardShape,
          enabled = glassOn,
          blurRadiusDp = g.blurRadiusDp.coerceIn(14f, 22f),
          tintColor = cardTint,
          refractionHeightDp = 16f,
          refractionAmountDp = g.refractionAmountDp.coerceIn(18f, 34f),
          chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
        )
        .padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          "Share ${payload.kind}",
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
          Icon(Icons.Rounded.Close, contentDescription = "Close share sheet", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        SnuggleRemoteImage(
          url = payload.imageUrl,
          contentDescription = payload.title,
          modifier = Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)),
          contentScale = ContentScale.Crop,
          fallbackIcon = Icons.Rounded.MusicNote,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            payload.title,
            color = palette.textPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          payload.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
            Text(
              sub,
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      payload.url?.takeIf { it.isNotBlank() }?.let { url ->
        Surface(
          color = palette.surface.copy(alpha = 0.65f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, palette.divider),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            url,
            color = palette.textSecondary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            copyTextToSystemClipboard(copyTarget)
            onNotify(if (payload.url != null) "Copied ${payload.kind.lowercase()} link to clipboard" else "Copied ${payload.kind.lowercase()} details to clipboard")
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (payload.url != null) "Copy Link" else "Copy Info")
        }

        if (payload.url != null) {
          OutlinedButton(
            onClick = {
              openExternalUrl(payload.url)
              onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.divider),
          ) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open")
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            copyTextToSystemClipboard(payload.fallbackText)
            onNotify("Copied ${payload.title} details to clipboard")
            onDismiss()
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, palette.divider),
          modifier = Modifier.weight(1f),
        ) {
          Text("Copy Full Info")
        }

        OutlinedButton(
          onClick = {
            val openedSystem = shareSnuggleContent(payload)
            if (!openedSystem) {
              onNotify("Copied to clipboard (Windows share fallback)")
            }
            onDismiss()
          },
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, palette.divider),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("System Share")
        }
      }
    }
  }
}
