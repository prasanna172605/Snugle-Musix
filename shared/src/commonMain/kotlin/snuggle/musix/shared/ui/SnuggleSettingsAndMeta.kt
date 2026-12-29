package snuggle.musix.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import snuggle.musix.shared.model.*
import snuggle.musix.shared.platform.currentTimeMillis
import snuggle.musix.shared.platform.loadAppIconBitmap
import snuggle.musix.shared.platform.openExternalUrl
import snuggle.musix.shared.platform.platformName
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.state.SnuggleUiState
import snuggle.musix.shared.ui.components.SharedAppFont
import snuggle.musix.shared.ui.components.SharedAppearanceSection
import snuggle.musix.shared.ui.components.SharedDarkMode
import snuggle.musix.shared.ui.components.SharedGridItemSize
import snuggle.musix.shared.ui.components.SharedLyricsAnimationStyle
import snuggle.musix.shared.ui.components.SharedLyricsPosition
import snuggle.musix.shared.ui.components.SharedMaterial3SettingsGroup
import snuggle.musix.shared.ui.components.SharedNavigationTab
import snuggle.musix.shared.ui.components.SharedPlayerBgStyle
import snuggle.musix.shared.ui.components.SharedPlayerButtonsStyle
import snuggle.musix.shared.ui.components.SharedSettingsItem
import snuggle.musix.shared.ui.components.SharedSliderStyle
import snuggle.musix.shared.ui.screens.settings.SharedAppIconSettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedAppearanceSettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedAppearanceState
import snuggle.musix.shared.ui.screens.settings.SharedGlassEffectSettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedSettingsLandingCallbacks
import snuggle.musix.shared.ui.screens.settings.SharedSettingsLandingScreen
import snuggle.musix.shared.ui.screens.settings.SharedThemeScreen
import snuggle.musix.shared.ui.screens.settings.SharedAboutScreen
import snuggle.musix.shared.ui.screens.settings.SharedAccountSettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedAxionEqScreen
import snuggle.musix.shared.ui.screens.settings.SharedBackupRestoreScreen
import snuggle.musix.shared.ui.screens.settings.SharedContentSettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedPrivacySettingsScreen
import snuggle.musix.shared.ui.screens.settings.SharedSpotifyLoginScreen
import snuggle.musix.shared.ui.screens.settings.SharedStorageSettingsScreen
import kotlin.math.roundToInt

private val FloatingPlayerBottomPadding = 116.dp

@Composable
fun SnuggleSettingsScreen(
  state: SnuggleUiState,
  controller: SnuggleAppController,
) {
  val openSub: (String, String) -> Unit = { id, title ->
    controller.navigate(SnuggleDestination.SettingsSubpage(id, title))
  }

  SharedSettingsLandingScreen(
    callbacks = SharedSettingsLandingCallbacks(
      onOpenPlayer = { openSub("player", "Player and audio") },
      onOpenEqualizer = { openSub("equalizer", "Equalizer") },
      onOpenAudioLab = { openSub("audio_lab", "Audio Lab & Signal Path") },
      onOpenExtensions = { openSub("extensions", "Extensions & Audio Sources") },
      onOpenAccount = { openSub("account", "Account") },
      onOpenSnuggleConnect = { openSub("connect", "Snuggle Connect") },
      onOpenListenTogether = { controller.navigate(SnuggleDestination.ListenTogether) },
      onOpenListeningSummary = { controller.navigate(SnuggleDestination.Stats) },
      onOpenWrapped = { openSub("wrapped", "Snuggle Wrapped") },
      onOpenAppearance = { openSub("appearance", "Appearance") },
      onOpenAiHub = { openSub("ai", "AI Hub") },
      onOpenContent = { openSub("content", "Content") },
      onOpenStorage = { openSub("storage", "Storage") },
      onOpenBackupRestore = { openSub("backup", "Backup and restore") },
      onOpenPrivacy = { openSub("privacy", "Privacy") },
      onOpenUpdate = { openSub("updates", "System update") },
      onOpenSupportedLinks = null,
      onOpenAbout = { controller.navigate(SnuggleDestination.About) },
      onOpenSearchResult = { entry -> openSub(entry.routeId, entry.title) },
    ),
    showDisplayHeader = false,
    bottomPadding = FloatingPlayerBottomPadding,
  )
}

@Composable
fun SnuggleSettingsSubpageScreen(
  subpageId: String,
  state: SnuggleUiState,
  controller: SnuggleAppController,
) {
  val palette = LocalSnugglePalette.current
  val settings = state.settings
  val openSub: (String, String) -> Unit = { id, title ->
    controller.navigate(SnuggleDestination.SettingsSubpage(id, title))
  }

  when (subpageId) {
    "appearance",
    "appearance/section/player",
    "appearance/section/lyrics",
    "appearance/section/library",
    "appearance/section/gestures",
    -> {
      val section = when (subpageId) {
        "appearance/section/player" -> SharedAppearanceSection.PLAYER
        "appearance/section/lyrics" -> SharedAppearanceSection.LYRICS
        "appearance/section/library" -> SharedAppearanceSection.LIBRARY
        "appearance/section/gestures" -> SharedAppearanceSection.GESTURES
        else -> SharedAppearanceSection.HUB
      }
      val appearanceState = SharedAppearanceState(
        appFont = SharedAppFont.fromValue(settings.appFont),
        albumArtThemeRecoloring = settings.albumArtThemeRecoloring,
        enableHighRefreshRate = settings.enableHighRefreshRate,
        miniPlayerBackground = runCatching { SharedPlayerBgStyle.valueOf(settings.miniPlayerBgStyle) }.getOrDefault(SharedPlayerBgStyle.DEFAULT),
        appleMusicInspired = settings.playerStyle == "APPLE_INSPIRED",
        hideVolumeSlider = settings.hideVolumeSlider,
        playerBackground = runCatching { SharedPlayerBgStyle.valueOf(settings.playerBgStyle) }.getOrDefault(SharedPlayerBgStyle.APPLE_MUSIC),
        playerButtonsStyle = runCatching { SharedPlayerButtonsStyle.valueOf(settings.playerButtonsStyle) }.getOrDefault(SharedPlayerButtonsStyle.DEFAULT),
        sliderStyle = runCatching { SharedSliderStyle.valueOf(settings.sliderStyle) }.getOrDefault(SharedSliderStyle.DEFAULT),
        squigglySlider = settings.squigglySlider,
        wavyPlayPause = settings.wavyPlayPause,
        thumbnailCornerRadiusDp = settings.thumbnailCornerRadiusDp,
        cropAlbumArt = settings.cropAlbumArt,
        hidePlayerThumbnail = settings.hidePlayerThumbnail,
        rotatingThumbnail = settings.rotatingThumbnail,
        showSeekButtons = settings.showSeekButtons,
        lyricsPosition = runCatching { SharedLyricsPosition.valueOf(settings.lyricsPosition) }.getOrDefault(SharedLyricsPosition.LEFT),
        lyricsAnimationStyle = runCatching { SharedLyricsAnimationStyle.valueOf(settings.lyricsAnimationStyle) }.getOrDefault(SharedLyricsAnimationStyle.GLOW),
        lyricsGlowEffect = settings.lyricsGlowEffect,
        appleMusicLyricsBlur = settings.appleMusicLyricsBlur,
        lyricsTextSizeSp = settings.lyricsFontSizeSp.toFloat(),
        lyricsClick = settings.lyricsClick,
        lyricsScroll = settings.lyricsScroll,
        swipeLyrics = settings.swipeLyrics,
        enableLyricsThumbnailPlayPause = settings.enableLyricsThumbnailPlayPause,
        defaultOpenTab = runCatching { SharedNavigationTab.valueOf(settings.defaultOpenTab) }.getOrDefault(SharedNavigationTab.HOME),
        defaultLibraryChip = settings.defaultLibraryChip,
        listenTogetherInTopBar = settings.listenTogetherInTopBar,
        gridItemSize = runCatching { SharedGridItemSize.valueOf(settings.gridItemSize) }.getOrDefault(SharedGridItemSize.BIG),
        densityScale = settings.densityScale,
        showLikedPlaylist = settings.showLikedPlaylist,
        showDownloadedPlaylist = settings.showDownloadedPlaylist,
        showExportedPlaylist = settings.showExportedPlaylist,
        showTopPlaylist = settings.showTopPlaylist,
        showBottomPlaylist = settings.showBottomPlaylist,
        showCachedPlaylist = settings.showCachedPlaylist,
        swipeThumbnail = settings.swipeThumbnail,
        swipeSensitivity = settings.swipeSensitivity,
        swipeToSong = settings.swipeToSong,
        swipeToRemoveSong = settings.swipeToRemoveSong,
        currentTrackTitle = state.playback.currentTrack?.title ?: "Snuggle Musix",
        currentTrackArtist = state.playback.currentTrack?.artist ?: "Live preview",
      )
      SharedAppearanceSettingsScreen(
        section = section,
        state = appearanceState,
        onNavigateAppIcon = { openSub("appearance/app_icon", "App Icon") },
        onNavigateFont = { openSub("appearance/font", "App Font") },
        onNavigateTheme = { openSub("appearance/theme", "Theme & Colors") },
        onNavigateLiquidGlass = { openSub("appearance/liquidglass", "Liquid Glass (Beta)") },
        onNavigateSection = { sec -> openSub(sec.route, sec.title) },
        onNavigateHaptics = { openSub("appearance/haptics", "Haptics") },
        onUpdate = { transform ->
          val next = transform(appearanceState)
          controller.updateSettings { s ->
            s.copy(
              appFont = next.appFont.value,
              albumArtThemeRecoloring = next.albumArtThemeRecoloring,
              enableHighRefreshRate = next.enableHighRefreshRate,
              miniPlayerBgStyle = next.miniPlayerBackground.name,
              playerStyle = if (next.appleMusicInspired) "APPLE_INSPIRED" else "CLASSIC",
              hideVolumeSlider = next.hideVolumeSlider,
              playerBgStyle = next.playerBackground.name,
              playerButtonsStyle = next.playerButtonsStyle.name,
              sliderStyle = next.sliderStyle.name,
              squigglySlider = next.squigglySlider,
              wavyPlayPause = next.wavyPlayPause,
              thumbnailCornerRadiusDp = next.thumbnailCornerRadiusDp,
              cropAlbumArt = next.cropAlbumArt,
              hidePlayerThumbnail = next.hidePlayerThumbnail,
              rotatingThumbnail = next.rotatingThumbnail,
              showSeekButtons = next.showSeekButtons,
              lyricsPosition = next.lyricsPosition.name,
              lyricsAnimationStyle = next.lyricsAnimationStyle.name,
              lyricsGlowEffect = next.lyricsGlowEffect,
              appleMusicLyricsBlur = next.appleMusicLyricsBlur,
              lyricsFontSizeSp = next.lyricsTextSizeSp.roundToInt().coerceIn(14, 34),
              lyricsClick = next.lyricsClick,
              lyricsScroll = next.lyricsScroll,
              swipeLyrics = next.swipeLyrics,
              enableLyricsThumbnailPlayPause = next.enableLyricsThumbnailPlayPause,
              defaultOpenTab = next.defaultOpenTab.name,
              defaultLibraryChip = next.defaultLibraryChip,
              listenTogetherInTopBar = next.listenTogetherInTopBar,
              gridItemSize = next.gridItemSize.name,
              densityScale = next.densityScale,
              showLikedPlaylist = next.showLikedPlaylist,
              showDownloadedPlaylist = next.showDownloadedPlaylist,
              showExportedPlaylist = next.showExportedPlaylist,
              showTopPlaylist = next.showTopPlaylist,
              showBottomPlaylist = next.showBottomPlaylist,
              showCachedPlaylist = next.showCachedPlaylist,
              swipeThumbnail = next.swipeThumbnail,
              swipeSensitivity = next.swipeSensitivity,
              swipeToSong = next.swipeToSong,
              swipeToRemoveSong = next.swipeToRemoveSong,
            )
          }
        },
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "appearance/theme" -> {
      val dm = runCatching { SharedDarkMode.valueOf(settings.darkMode) }.getOrDefault(SharedDarkMode.ON)
      SharedThemeScreen(
        darkMode = dm,
        pureBlack = settings.pureBlack,
        isMonochrome = settings.isMonochromeTheme,
        isNothingTheme = settings.isNothingTheme,
        selectedThemeColorArgb = settings.selectedThemeColorArgb,
        onDarkModeChange = { mode -> controller.setDarkMode(mode.name) },
        onPureBlackChange = controller::setPureBlack,
        onMonochromeChange = controller::setMonochromeTheme,
        onNothingThemeChange = controller::setNothingTheme,
        onSelectedThemeColorChange = controller::setSelectedThemeColorArgb,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "appearance/app_icon" -> {
      SharedAppIconSettingsScreen(
        selectedVariant = settings.iconVariant,
        onSelectVariant = controller::setIconVariant,
        onStartCustomIcon = null,
        iconBitmapLoader = ::loadAppIconBitmap,
        circularPreview = true,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "appearance/liquidglass", "glass_effect" -> {
      val g = settings.glass
      SharedGlassEffectSettingsScreen(
        globalEnabled = settings.liquidGlassEnabled,
        shrinkOnScroll = settings.liquidGlassShrink,
        vibrancy = g.vibrancy,
        blurRadiusDp = g.blurRadiusDp,
        lensHeight = g.lensHeight,
        lensAmountDp = g.refractionAmountDp,
        chromaticAberration = g.chromaticAberration > 0.001f,
        depthEffect = g.depthEffect,
        surfaceOpacity = g.tintOpacity,
        playerEnabled = g.playerEnabled,
        miniPlayerEnabled = g.miniPlayerEnabled,
        navBarEnabled = g.navBarEnabled,
        onGlobalEnabledChange = controller::setLiquidGlassEnabled,
        onShrinkOnScrollChange = controller::setLiquidGlassShrink,
        onVibrancyChange = { controller.setGlassSettings(g.copy(vibrancy = it)) },
        onBlurRadiusChange = { controller.setGlassSettings(g.copy(blurRadiusDp = it)) },
        onLensHeightChange = { controller.setGlassSettings(g.copy(lensHeight = it)) },
        onLensAmountChange = { controller.setGlassSettings(g.copy(refractionAmountDp = it)) },
        onChromaticAberrationChange = { controller.setGlassSettings(g.copy(chromaticAberration = if (it) 0.10f else 0f)) },
        onDepthEffectChange = { controller.setGlassSettings(g.copy(depthEffect = it)) },
        onSurfaceOpacityChange = { controller.setGlassSettings(g.copy(tintOpacity = it)) },
        onPlayerEnabledChange = { controller.setGlassSettings(g.copy(playerEnabled = it)) },
        onMiniPlayerEnabledChange = { controller.setGlassSettings(g.copy(miniPlayerEnabled = it)) },
        onNavBarEnabledChange = { controller.setGlassSettings(g.copy(navBarEnabled = it)) },
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "appearance/font" -> {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = FloatingPlayerBottomPadding),
      ) {
        item {
          SharedMaterial3SettingsGroup(
            title = "App Font",
            items = SharedAppFont.entries.filter { it != SharedAppFont.CUSTOM }.map { font ->
              val selected = settings.appFont == font.value
              SharedSettingsItem(
                title = { Text(font.label) },
                trailingContent = {
                  RadioButton(selected = selected, onClick = { controller.updateSettings { it.copy(appFont = font.value) } })
                },
                onClick = { controller.updateSettings { it.copy(appFont = font.value) } },
              )
            },
          )
        }
      }
      return
    }

    "appearance/haptics" -> {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = FloatingPlayerBottomPadding),
      ) {
        item {
          SharedMaterial3SettingsGroup(
            title = "Haptics",
            items = listOf(
              SharedSettingsItem(
                title = { Text("Tactile feedback hardware") },
                description = { Text("Windows Desktop devices do not expose a mobile vibration motor API. These controls are active on supported Android phones.") },
              ),
            ),
          )
        }
      }
      return    }

    "equalizer" -> {
      SharedAxionEqScreen(
        eq = settings.equalizer,
        onUpdateEq = controller::setEqualizer,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "content" -> {
      SharedContentSettingsScreen(
        activeRegion = state.activeRegion,
        hideExplicit = settings.hideExplicit,
        hideVideoSongs = settings.hideVideoSongs,
        blockedCount = state.blockedArtists.size,
        dislikedCount = state.dislikedSongs.size,
        onSelectRegion = controller::setRegion,
        onHideExplicitChange = controller::setHideExplicit,
        onHideVideoChange = controller::setHideVideoSongs,
        onOpenBlockedArtists = { openSub("blocked_artists", "Blocked Artists") },
        onOpenDislikedSongs = { openSub("disliked_songs", "Disliked Songs") },
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "storage" -> {
      SharedStorageSettingsScreen(
        totalBytes = state.storageSizeBytes,
        onOpenFolder = controller::openDataFolder,
        onClearCache = controller::clearArtworkCache,
        onClearHistory = controller::clearHistory,
        formatSize = ::formatBytes,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "privacy" -> {
      SharedPrivacySettingsScreen(
        pauseHistory = settings.pauseHistory,
        onPauseHistoryChange = controller::setPauseHistory,
        onClearHistory = controller::clearHistory,
        onClearSearchHistory = controller::clearSearchHistory,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "account" -> {
      SharedAccountSettingsScreen(
        displayName = settings.displayName,
        onSaveDisplayName = controller::setDisplayName,
        onOpenSpotifyLogin = { openSub("spotify_login", "Spotify Login") },
        onOpenSnuggleConnect = { openSub("connect", "Snuggle Connect") },
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "spotify_login" -> {
      SharedSpotifyLoginScreen(
        spotifyState = state.spotify,
        onSignInPkce = controller::signInSpotifyWithPkce,
        onSignOut = controller::signOutSpotify,
        onRefreshDevices = controller::refreshSpotifyDevices,
        onTransferDevice = controller::transferSpotifyPlayback,
        onRemoteControl = controller::controlSpotifyConnect,
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }

    "backup" -> {
      SharedBackupRestoreScreen(
        onExportJson = controller::exportBackup,
        onImportJson = controller::importBackup,
        onOpenSpotifyLogin = { openSub("spotify_login", "Spotify Login") },
        bottomPadding = FloatingPlayerBottomPadding,
      )
      return
    }
  }

  var showAddExtensionDialog by remember { mutableStateOf(false) }
  var connectCodeInput by remember { mutableStateOf("") }
  var accountNameDraft by remember(settings.displayName) { mutableStateOf(settings.displayName) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = FloatingPlayerBottomPadding),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    when (subpageId) {
      "unused_legacy_appearance" -> {
        item {
          SettingsCard("Live Material 3 Preview") {
            val previewPalette = computeSnugglePalette(
              themeStyle = settings.themeStyle,
              pureBlack = settings.pureBlack,
              liquidGlassEnabled = settings.liquidGlassEnabled,
              artworkSeedColor = state.artworkSeedColor,
            )
            Surface(
              color = previewPalette.background,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, previewPalette.glassBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  val iconBmp = remember(settings.iconVariant) { loadAppIconBitmap(settings.iconVariant) }
                  if (iconBmp != null) {
                    Image(
                      bitmap = iconBmp,
                      contentDescription = settings.iconVariant.displayName,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(48.dp).clip(CircleShape),
                    )
                  } else {
                    Box(
                      modifier = Modifier.size(48.dp).clip(CircleShape).background(previewPalette.accent),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = previewPalette.onAccent)
                    }
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(settings.themeStyle.displayName, color = previewPalette.textPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                      if (settings.themeStyle == SnuggleThemeStyle.DYNAMIC_ARTWORK && state.artworkSeedColor != null) {
                        "Tinted from active artwork · ${if (settings.liquidGlassEnabled) "Glass ON" else "Glass OFF"}"
                      } else {
                        "${if (settings.pureBlack || settings.themeStyle == SnuggleThemeStyle.PURE_BLACK) "OLED Black" else "Dark Surface"} · ${if (settings.liquidGlassEnabled) "Glass ON" else "Glass OFF"}"
                      },
                      color = previewPalette.textSecondary,
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                  Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(previewPalette.accent),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = previewPalette.onAccent)
                  }
                }
                // Live tonal M3 color role swatches
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  RoleChip("Primary", previewPalette.accent, previewPalette.onAccent)
                  RoleChip("Container", previewPalette.accentSoft, previewPalette.textPrimary)
                  RoleChip("Surface", previewPalette.surfaceElevated, previewPalette.textSecondary)
                }
              }
            }
          }
        }

        item {
          SettingsCard("Theme Style") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              SnuggleThemeStyle.entries.forEach { style ->
                val selected = settings.themeStyle == style
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accentSoft else palette.surface)
                    .border(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) palette.accent else palette.divider,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { controller.setThemeStyle(style) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(style.displayName, color = palette.textPrimary, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
                    Text(style.description, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                  }
                  if (selected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                  }
                }
              }
            }
          }
        }

        item {
          SettingsCard("Choose Icon (Desktop Circular)") {
            Text(
              "Changes the Desktop window icon, taskbar preview, and About badge immediately.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              SnuggleIconVariant.entries.forEach { variant ->
                val selected = settings.iconVariant == variant
                val bmp = remember(variant) { loadAppIconBitmap(variant) }
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .width(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accentSoft else Color.Transparent)
                    .border(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) palette.accent else palette.divider,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { controller.setIconVariant(variant) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    if (bmp != null) {
                      Image(
                        bitmap = bmp,
                        contentDescription = variant.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(CircleShape),
                      )
                    } else {
                      Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(palette.accent))
                    }
                    if (selected) {
                      Box(
                        modifier = Modifier
                          .align(Alignment.BottomEnd)
                          .size(18.dp)
                          .clip(CircleShape)
                          .background(palette.accent)
                          .border(1.5.dp, palette.background, CircleShape),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.onAccent, modifier = Modifier.size(12.dp))
                      }
                    }
                  }
                  Spacer(Modifier.height(6.dp))
                  Text(
                    variant.displayName.replace(" (Light Liquid Glass)", ""),
                    color = if (selected) palette.textPrimary else palette.textSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }

        item {
          SettingsCard("Surface & Layout") {
            ToggleSettingRow("Pure black (OLED)", "Force true #000000 canvas behind any theme style", settings.pureBlack, controller::setPureBlack)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow("Liquid Glass surfaces", "Floating translucent pill mini-player & specular rim highlights", settings.liquidGlassEnabled, controller::setLiquidGlassEnabled)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow(
              "Shrink bar on scroll",
              "Only active when Liquid Glass is enabled",
              settings.liquidGlassShrink && settings.liquidGlassEnabled,
              controller::setLiquidGlassShrink,
              enabled = settings.liquidGlassEnabled,
            )
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow("Show Home hero carousel", "Display Featured for you song cards at the top of Home", settings.showHomeHeroCarousel, controller::setShowHomeHeroCarousel)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            Text("Player layout style", color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("APPLE_INSPIRED" to "Apple Music Inspired", "CLASSIC" to "Classic Split").forEach { (id, label) ->
                FilterChip(
                  selected = settings.playerStyle == id,
                  onClick = { controller.setPlayerStyle(id) },
                  label = { Text(label) },
                )
              }
            }
          }
        }

        item {
          SettingsCard("Lyrics Typography") {
            Text("Active lyric line size: ${settings.lyricsFontSizeSp} sp", color = palette.textPrimary)
            Slider(
              value = settings.lyricsFontSizeSp.toFloat(),
              onValueChange = { controller.setLyricsFontSize(it.toInt()) },
              valueRange = 16f..32f,
            )
          }
        }
      }

      "equalizer" -> {
        val eq = settings.equalizer
        item {
          SettingsCard("LibVLC 10-Band Graphic Equalizer") {
            ToggleSettingRow(
              "Enable Equalizer",
              "Applies real-time DSP filtering directly in the bundled LibVLC audio engine",
              eq.enabled,
              { enabled -> controller.setEqualizer(eq.copy(enabled = enabled)) },
            )
            Spacer(Modifier.height(10.dp))
            Text("Preamp Gain: ${((eq.preampDb * 10).roundToInt() / 10f)} dB", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
            Slider(
              value = eq.preampDb,
              onValueChange = { v -> controller.setEqualizer(eq.copy(preampDb = v, presetName = "Custom")) },
              valueRange = -12f..12f,
              enabled = eq.enabled,
            )
          }
        }

        item {
          SettingsCard("Presets") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SnuggleEqualizerState.PRESETS.forEach { (name, pair) ->
                FilterChip(
                  selected = eq.presetName == name,
                  onClick = {
                    controller.setEqualizer(
                      eq.copy(
                        enabled = true,
                        presetName = name,
                        preampDb = pair.first,
                        bandsDb = pair.second,
                      ),
                    )
                  },
                  label = { Text(name) },
                )
              }
            }
          }
        }

        item {
          SettingsCard("Frequency Bands (dB)") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              SnuggleEqualizerState.FREQ_LABELS.forEachIndexed { idx, freq ->
                val value = eq.bandsDb.getOrElse(idx) { 0f }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    "${freq}Hz",
                    color = palette.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(50.dp),
                  )
                  Slider(
                    value = value,
                    onValueChange = { newVal ->
                      val updated = eq.bandsDb.toMutableList()
                      while (updated.size < 10) updated.add(0f)
                      updated[idx] = newVal
                      controller.setEqualizer(eq.copy(presetName = "Custom", bandsDb = updated))
                    },
                    valueRange = -12f..12f,
                    enabled = eq.enabled,
                    modifier = Modifier.weight(1f),
                  )
                  Text(
                    "${if (value > 0f) "+" else ""}${((value * 10).roundToInt() / 10f)}",
                    color = palette.textPrimary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(38.dp),
                  )
                }
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                  onClick = {
                    val flat = SnuggleEqualizerState.PRESETS["Flat"]!!
                    controller.setEqualizer(eq.copy(presetName = "Flat", preampDb = flat.first, bandsDb = flat.second))
                  },
                ) {
                  Text("Reset to Flat", color = palette.accent)
                }
              }
            }
          }
        }
      }

      "glass_effect" -> {
        val g = settings.glass
        item {
          SettingsCard("Real Skia SKSL Liquid Glass") {
            ToggleSettingRow(
              "Enable Liquid Glass",
              "Uses live GraphicsLayer backdrop capture, Skia GPU blur & Kyant0 SKSL refraction shader",
              settings.liquidGlassEnabled,
              controller::setLiquidGlassEnabled,
            )
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            Text("Blur radius: ${g.blurRadiusDp.roundToInt()} dp", color = palette.textPrimary)
            Slider(value = g.blurRadiusDp, onValueChange = { controller.setGlassSettings(g.copy(blurRadiusDp = it)) }, valueRange = 4f..42f, enabled = settings.liquidGlassEnabled)
            Text("Tint opacity: ${(g.tintOpacity * 100).roundToInt()}%", color = palette.textPrimary)
            Slider(value = g.tintOpacity, onValueChange = { controller.setGlassSettings(g.copy(tintOpacity = it)) }, valueRange = 0.08f..0.85f, enabled = settings.liquidGlassEnabled)
            Text("Lens refraction depth: ${g.refractionAmountDp.roundToInt()} dp", color = palette.textPrimary)
            Slider(value = g.refractionAmountDp, onValueChange = { controller.setGlassSettings(g.copy(refractionAmountDp = it)) }, valueRange = 0f..48f, enabled = settings.liquidGlassEnabled)
            Text("Chromatic dispersion: ${((g.chromaticAberration * 100).roundToInt())}%", color = palette.textPrimary)
            Slider(value = g.chromaticAberration, onValueChange = { controller.setGlassSettings(g.copy(chromaticAberration = it)) }, valueRange = 0f..0.32f, enabled = settings.liquidGlassEnabled)
          }
        }
      }

      "blocked_artists" -> {
        if (state.blockedArtists.isEmpty()) {
          item {
            SettingsCard("Blocked Artists") {
              Text("No blocked artists yet. Open any song's menu or Artist page to block.", color = palette.textSecondary)
            }
          }
        } else {
          items(state.blockedArtists.size, key = { "blk_${state.blockedArtists[it].id}_${state.blockedArtists[it].name}" }) { idx ->
            val artist = state.blockedArtists[idx]
            Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(artist.name, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
                  Text("ID: ${artist.id}", color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = { controller.unblockArtist(artist) }) { Text("Unblock", color = palette.accent) }
              }
            }
          }
        }
      }

      "disliked_songs" -> {
        if (state.dislikedSongs.isEmpty()) {
          item {
            SettingsCard("Disliked Songs") {
              Text("No disliked songs yet. Tap Dislike in the player or song menu to skip songs automatically.", color = palette.textSecondary)
            }
          }
        } else {
          items(state.dislikedSongs.size, key = { "dsl_${state.dislikedSongs[it].id}" }) { idx ->
            val track = state.dislikedSongs[idx]
            Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
              Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                snuggle.musix.shared.platform.SnuggleRemoteImage(track.thumbnailUrl, track.title, Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
                Column(modifier = Modifier.weight(1f)) {
                  Text(track.title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(track.artist, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = { controller.toggleDislike(track) }) { Text("Remove", color = palette.accent) }
              }
            }
          }
        }
      }

      "audio_lab" -> {
        val pb = state.playback
        val dsp = settings.audioDsp
        item {
          SettingsCard("Live Signal Path") {
            SignalRow("Output Engine", "LibVLC PCM -> :dsp-core Biquad -> SourceDataLine")
            SignalRow("Source Resolver", pb.streamSourceLabel ?: "Idle")
            SignalRow("Codec / MIME", pb.streamMimeType ?: "—")
            SignalRow("Stream Bitrate", pb.streamBitrateKbps?.let { "$it kbps" } ?: "—")
            SignalRow("Graphic EQ DSP", if (settings.equalizer.enabled) "Active (${settings.equalizer.presetName})" else "Bypassed")
            SignalRow("Spatial 8D Orbit", if (dsp.spatial8dEnabled) "ON (${((dsp.spatial8dSpeedHz * 100).roundToInt() / 100f)} Hz)" else "OFF")
            SignalRow("Studio Reverb", if (dsp.reverbEnabled) "ON (${(dsp.reverbMix * 100).roundToInt()}% mix)" else "OFF")
            SignalRow("Bass Boost", if (dsp.bassBoostDb > 0.1f) "+${((dsp.bassBoostDb * 10).roundToInt() / 10f)} dB" else "0 dB")
          }
        }
        item {
          SettingsCard("Spatial 8D Audio Orbit (Headphones)") {
            ToggleSettingRow(
              "Enable Real 8D Rotating Audio",
              "Real-time equal-power 360° stereo orbit with Haas micro-delay ITD",
              dsp.spatial8dEnabled,
              { controller.setAudioDsp(dsp.copy(spatial8dEnabled = it)) },
            )
            Spacer(Modifier.height(6.dp))
            Text("Orbit speed: ${((dsp.spatial8dSpeedHz * 100).roundToInt() / 100f)} Hz", color = palette.textPrimary)
            Slider(
              value = dsp.spatial8dSpeedHz,
              onValueChange = { controller.setAudioDsp(dsp.copy(spatial8dSpeedHz = it)) },
              valueRange = 0.05f..0.45f,
              enabled = dsp.spatial8dEnabled,
            )
          }
        }
        item {
          SettingsCard("Progenitor Stereo Studio Reverb & Bass Boost") {
            ToggleSettingRow(
              "Enable Studio Reverb",
              "4-comb + 2-allpass decorrelated stereo room acoustics",
              dsp.reverbEnabled,
              { controller.setAudioDsp(dsp.copy(reverbEnabled = it)) },
            )
            Text("Reverb mix: ${(dsp.reverbMix * 100).roundToInt()}%", color = palette.textPrimary)
            Slider(value = dsp.reverbMix, onValueChange = { controller.setAudioDsp(dsp.copy(reverbMix = it)) }, valueRange = 0f..0.75f, enabled = dsp.reverbEnabled)
            Text("Room size: ${(dsp.reverbRoomSize * 100).roundToInt()}%", color = palette.textPrimary)
            Slider(value = dsp.reverbRoomSize, onValueChange = { controller.setAudioDsp(dsp.copy(reverbRoomSize = it)) }, valueRange = 0.1f..1f, enabled = dsp.reverbEnabled)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            Text("Bass Boost (95 Hz low-shelf): +${((dsp.bassBoostDb * 10).roundToInt() / 10f)} dB", color = palette.textPrimary)
            Slider(value = dsp.bassBoostDb, onValueChange = { controller.setAudioDsp(dsp.copy(bassBoostDb = it)) }, valueRange = 0f..12f)
          }
        }
        item {
          SettingsCard("Playback Dynamics") {
            Text("Crossfade duration: ${settings.crossfadeSec}s", color = palette.textPrimary)
            Slider(
              value = settings.crossfadeSec.toFloat(),
              onValueChange = { controller.setCrossfadeSec(it.roundToInt()) },
              valueRange = 0f..12f,
              steps = 11,
            )
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow("Gapless playback", "Minimize silence between consecutive queue tracks", settings.gaplessPlayback, controller::setGaplessPlayback)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow("Loudness normalization", "Soft-knee limiter & level target", settings.audioNormalization, controller::setAudioNormalization)
          }
        }
      }

      "extensions" -> {
        item {
          SettingsCard("Authorized Audio Addon Servers") {
            Text(
              "Add custom authorized audio server endpoints to test reachability and track availability. Snuggle does not copy browser cookies or bypass access controls.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = { showAddExtensionDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Add Audio Source")
            }
          }
        }

        if (settings.audioExtensions.isEmpty()) {
          item {
            SettingsCard("No Custom Servers Added") {
              Text("Built-in InnerTube (VISIONOS / Opus 251 / AAC 140) and NewPipe fallback remain active automatically.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
          }
        } else {
          items(settings.audioExtensions.size, key = { settings.audioExtensions[it].id }) { idx ->
            val ext = settings.audioExtensions[idx]
            SettingsCard(ext.name) {
              Text("${ext.baseUrl} · ${ext.formatHint}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
              Spacer(Modifier.height(4.dp))
              Text("Status: ${ext.lastStatus}", color = if (ext.lastStatus.startsWith("Reachable")) Color(0xFF4ADE80) else palette.textPrimary, style = MaterialTheme.typography.bodySmall)
              Spacer(Modifier.height(10.dp))
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Switch(checked = ext.enabled, onCheckedChange = { controller.toggleAudioExtension(ext.id, it) })
                OutlinedButton(onClick = { controller.testAudioExtension(ext.id) }) {
                  Text("Test", color = palette.textPrimary)
                }
                TextButton(onClick = { controller.removeAudioExtension(ext.id) }) {
                  Text("Remove", color = palette.error)
                }
              }
            }
          }
        }

        if (showAddExtensionDialog) {
          item {
            AddExtensionDialog(
              onDismiss = { showAddExtensionDialog = false },
              onAdd = { name, url, fmt ->
                controller.addAudioExtension(name, url, fmt)
                showAddExtensionDialog = false
              },
            )
          }
        }
      }

      "connect" -> {
        val c = state.connect
        item {
          SettingsCard("Snuggle Connect (Local LAN)") {
            SignalRow("Adapter Status", if (c.adapterRunning) "Running (TCP:${c.lanPort} · mDNS:5353)" else "Stopped")
            SignalRow("Device Name", c.deviceName.ifBlank { settings.displayName })
            SignalRow("LAN Address", if (c.localIps.isNotEmpty()) "${c.localIps.first()}:${c.lanPort}" else "Searching...")
            SignalRow("Status", c.statusMessage)
            Spacer(Modifier.height(10.dp))
            Text(
              "Direct local-network pairing using expiring 6-digit codes and revocable 256-bit Bearer tokens with AES-256-GCM encryption.",
              color = palette.textMuted,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        if (c.paired) {
          item {
            SettingsCard("Paired Device: ${c.pairedPeerName}") {
              Text("${c.pairedPeerHost}:${c.pairedPeerPort}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
              Spacer(Modifier.height(12.dp))
              Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = controller::handoffToPairedPeer,
                  colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                ) {
                  Icon(Icons.Rounded.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Handoff Playback")
                }
                OutlinedButton(onClick = controller::syncPlaylistsWithPeer) {
                  Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Sync Playlists", color = palette.textPrimary)
                }
                if (c.activeOutputIsRemote) {
                  OutlinedButton(onClick = controller::switchOutputToLocal) {
                    Text("Play Here", color = palette.textPrimary)
                  }
                }
                TextButton(onClick = controller::unpairConnect) {
                  Text("Unpair & Revoke", color = palette.error)
                }
              }
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Remote Controls:", color = palette.textSecondary, style = MaterialTheme.typography.labelMedium)
                OutlinedButton(onClick = { controller.sendConnectRemoteControl("previous") }) { Text("Prev", color = palette.textPrimary) }
                OutlinedButton(onClick = { controller.sendConnectRemoteControl("toggle") }) { Text("Play/Pause", color = palette.textPrimary) }
                OutlinedButton(onClick = { controller.sendConnectRemoteControl("next") }) { Text("Next", color = palette.textPrimary) }
              }
            }
          }
        } else {
          item {
            SettingsCard("Pair Using 6-Digit Code") {
              val remainingSec = ((c.pairingExpiresAtMs - currentTimeMillis()) / 1000L).coerceAtLeast(0L)
              if (c.pairingCode.isNotBlank() && remainingSec > 0L) {
                Surface(
                  color = palette.accentSoft,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(c.pairingCode, color = palette.accent, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 6.sp)
                    Text("Expires in ${remainingSec}s", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                  }
                }
                Spacer(Modifier.height(10.dp))
              }
              Button(
                onClick = controller::generatePairingCode,
                enabled = c.adapterRunning,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              ) {
                Icon(Icons.Rounded.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (c.pairingCode.isBlank()) "Generate 6-Digit Code" else "Regenerate Code")
              }
            }
          }

          item {
            var manualIpInput by remember { mutableStateOf("") }
            var manualPortInput by remember { mutableStateOf("45870") }
            SettingsCard("Discovered Devices on Same LAN (${c.peers.size})") {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                  if (c.peers.isEmpty()) "Listening on UDP 45679 across local Wi-Fi..." else "${c.peers.size} device(s) available",
                  color = palette.textSecondary,
                  style = MaterialTheme.typography.bodySmall,
                )
                OutlinedButton(onClick = controller::refreshConnectDiscovery) {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Refresh", color = palette.textPrimary)
                }
              }
              if (c.peers.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                  value = connectCodeInput,
                  onValueChange = { if (it.length <= 6) connectCodeInput = it.filter(Char::isDigit) },
                  label = { Text("Enter peer 6-digit code") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                c.peers.forEach { peer ->
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column {
                      Text(peer.name, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                      Text("${peer.platform} · ${peer.host}:${peer.port}", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                      onClick = { controller.pairWithPeer(peer, connectCodeInput) },
                      enabled = connectCodeInput.length == 6,
                      colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    ) {
                      Text("Pair")
                    }
                  }
                }
              }
              HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 12.dp))
              Text("Manual IP Fallback (Same Wi-Fi)", color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Spacer(Modifier.height(6.dp))
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = manualIpInput,
                  onValueChange = { manualIpInput = it.trim() },
                  label = { Text("Device IP (e.g. 192.168.1.42)") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = manualPortInput,
                  onValueChange = { manualPortInput = it.filter(Char::isDigit).take(5) },
                  label = { Text("Port") },
                  singleLine = true,
                  modifier = Modifier.width(96.dp),
                )
                Button(
                  onClick = {
                    val p = manualPortInput.toIntOrNull() ?: 45870
                    controller.connectPeerByIp(manualIpInput, p)
                  },
                  enabled = manualIpInput.isNotBlank(),
                ) {
                  Text("Find")
                }
              }
            }
          }
        }
      }

      "player" -> {
        item {
          SettingsCard("Streaming & Quality") {
            Text("Preferred streaming quality", color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("AUTO", "HIGH", "LOW").forEach { q ->
                FilterChip(selected = settings.audioQuality == q, onClick = { controller.setAudioQuality(q) }, label = { Text(q) })
              }
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))
            ToggleSettingRow("Autoplay related tracks", "Queue similar songs automatically when current queue ends", settings.autoplayRelated, controller::setAutoplayRelated)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))
            ToggleSettingRow("Gapless playback", "Minimize silence between tracks", settings.gaplessPlayback, controller::setGaplessPlayback)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))
            ToggleSettingRow("Audio normalization", "Balance perceived loudness", settings.audioNormalization, controller::setAudioNormalization)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))
            Text("Crossfade: ${settings.crossfadeSec}s", color = palette.textPrimary)
            Slider(value = settings.crossfadeSec.toFloat(), onValueChange = { controller.setCrossfadeSec(it.roundToInt()) }, valueRange = 0f..12f, steps = 11)
          }
        }
        item {
          SettingsCard("Windows Audio Engine") {
            Text("Engine: Bundled LibVLC audio backend (no separate VLC install required)", color = palette.textPrimary, style = MaterialTheme.typography.bodyMedium)
            if (state.engineUnavailableReason != null) {
              Spacer(Modifier.height(6.dp))
              Text(state.engineUnavailableReason, color = palette.error, style = MaterialTheme.typography.bodySmall)
            }
          }
        }
      }

      "content" -> {
        item {
          SettingsCard("Regional Music Taste") {
            Text("Personalizes Home recommendations & regional playlists.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            RegionProfile.entries.forEach { region ->
              val selected = region.regionCode == settings.regionCode
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) palette.accentSoft else Color.Transparent)
                  .clickable { controller.setRegion(region) }
                  .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(region.displayName, color = if (selected) palette.textPrimary else palette.textSecondary, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
        item {
          SettingsCard("Filters") {
            ToggleSettingRow("Hide explicit content", "Filter explicit songs from Home and Search", settings.hideExplicit, controller::setHideExplicit)
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
            ToggleSettingRow("Hide video songs", "Prefer audio-only tracks where available", settings.hideVideoSongs, controller::setHideVideoSongs)
          }
        }
      }

      "storage" -> {
        item {
          SettingsCard("Local Storage & Cache") {
            SignalRow("Platform", platformName())
            SignalRow("Data Directory Size", formatBytes(state.storageSizeBytes))
            SignalRow("Library Summary", "${state.likedSongs.size} liked · ${state.userPlaylists.size} playlists · ${state.history.size} history")
            Spacer(Modifier.height(6.dp))
            Text(controller.storageLocation(), color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = controller::openDataFolder,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Data Folder")
              }
              OutlinedButton(onClick = controller::clearArtworkCache) {
                Text("Clear Artwork Cache", color = palette.textPrimary)
              }
              OutlinedButton(onClick = controller::clearHistory) {
                Text("Clear History", color = palette.textPrimary)
              }
            }
          }
        }
      }

      "privacy" -> {
        item {
          SettingsCard("Privacy Controls") {
            ToggleSettingRow(
              "Pause listening history",
              "New tracks you play will not be appended to Recent Songs or History",
              settings.pauseHistory,
              controller::setPauseHistory,
            )
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 10.dp))
            Text("All listening history, liked songs, playlists, EQ, and appearance preferences on Desktop stay locally on your device.", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = controller::clearHistory) {
              Text("Clear playback history", color = palette.textPrimary)
            }
          }
        }
      }

      "backup" -> {
        item {
          SettingsCard("Backup & Restore (JSON)") {
            Text(
              "Export your liked songs, playlists, history, and settings to a portable JSON file in Downloads, or import and merge a previous backup.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Button(
                onClick = controller::exportBackup,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
              ) {
                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export JSON Backup")
              }
              OutlinedButton(onClick = controller::importBackup) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import & Merge", color = palette.textPrimary)
              }
            }
            Spacer(Modifier.height(10.dp))
            Text("Active state file: ${controller.storageLocation()}", color = palette.textMuted, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      "account" -> {
        item {
          SettingsCard("Profile & Device Identity") {
            OutlinedTextField(
              value = accountNameDraft,
              onValueChange = { accountNameDraft = it },
              label = { Text("Display Name (shown in Snuggle Connect)") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = { controller.setDisplayName(accountNameDraft) },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Text("Save Display Name")
            }
          }
        }
        item {
          SettingsCard("Account & External Sign-In") {
            Text("Region profile: ${state.activeRegion.displayName}", color = palette.textPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
              "Desktop uses anonymous InnerTube + regional personalization for playback and recommendations. Browser cookie or session token copying is intentionally disabled for security. Official Android account sign-in (YouTube Music / Spotify OAuth) runs on Android.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }

      "updates" -> {
        item {
          SettingsCard("App Updates") {
            val releaseUriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            Text("Snuggle Musix v1.0.6", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Official Snuggle Musix releases", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            Button(onClick = { releaseUriHandler.openUri("https://github.com/prasanna172605/Snugle-Musix/releases/latest") }) {
              Text("Check for updates")
            }
          }
        }
      }

      "wrapped" -> {
        item {
          SettingsCard("Snuggle Wrapped") {
            Text("Not yet ported to Windows Desktop", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
              "Your Windows listening history (${state.history.size} played track(s)) and stats are available right now in Listening Summary. The full animated Wrapped story deck and PNG export currently depend on Android-only canvas/share APIs.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = { controller.navigate(SnuggleDestination.Stats) },
              colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
            ) {
              Text("Open Listening Summary")
            }
          }
        }
      }

      "ai" -> {
        item {
          SettingsCard("AI Hub") {
            Text("Not yet ported to Windows Desktop", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
              "AI lyrics translation provider settings (OpenRouter / Gemini / DeepL key storage & encrypted keystore) currently run only in the Android build.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }

      else -> {
        item {
          SettingsCard("Incomplete on Desktop") {
            Text(
              "The \"$subpageId\" subpage has not yet been wired to a shared Desktop backend.",
              color = palette.textSecondary,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RoleChip(label: String, bg: Color, fg: Color) {
  Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
    Text(label, color = fg, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
  }
}

@Composable
private fun SignalRow(label: String, value: String) {
  val palette = LocalSnugglePalette.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    Text(value, color = palette.textPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun AddExtensionDialog(
  onDismiss: () -> Unit,
  onAdd: (String, String, String) -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var name by remember { mutableStateOf("") }
  var url by remember { mutableStateOf("https://") }
  var fmt by remember { mutableStateOf("AAC / FLAC") }
  SettingsCard("Add Authorized Audio Source") {
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Source name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Base URL (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(value = fmt, onValueChange = { fmt = it }, label = { Text("Format hint") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(
        onClick = { onAdd(name, url, fmt) },
        enabled = name.isNotBlank() && (url.startsWith("http://") || url.startsWith("https://")),
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
      ) {
        Text("Add")
      }
      TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
    }
  }
}

@Composable
private fun ToggleSettingRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  enabled: Boolean = true,
) {
  val palette = LocalSnugglePalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(title, color = if (enabled) palette.textPrimary else palette.textMuted, style = MaterialTheme.typography.bodyLarge)
      Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
  }
}

@Composable
fun SettingsCard(title: String, content: @Composable ColumnScope.() -> Unit) {
  val palette = LocalSnugglePalette.current
  Surface(
    color = palette.surfaceElevated,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, palette.glassBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}

@Composable
fun SnuggleAboutScreen(iconVariant: SnuggleIconVariant = SnuggleIconVariant.DEFAULT) {
  SharedAboutScreen(
    iconVariant = iconVariant,
    circularIcon = true,
    bottomPadding = FloatingPlayerBottomPadding,
  )
}

@Composable
private fun AboutLinkRow(title: String, subtitle: String, url: String) {
  val palette = LocalSnugglePalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable { openExternalUrl(url) }
      .padding(vertical = 6.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column {
      Text(title, color = palette.textPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
      Text(subtitle, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
    }
    Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
  }
}

private fun formatBytes(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return "${((kb * 10).roundToInt() / 10.0)} KB"
  val mb = kb / 1024.0
  return "${((mb * 10).roundToInt() / 10.0)} MB"
}
