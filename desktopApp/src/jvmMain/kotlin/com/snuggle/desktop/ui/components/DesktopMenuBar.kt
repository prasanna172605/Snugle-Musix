/*
 * Snuggle Musix
 * Developed by Abberant
 *
 * Based on Metrolist Project (C) 2026 — Licensed under GPL-3.0 | See git history for contributors
 */

package com.snuggle.desktop.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import com.snuggle.desktop.input.triggerSearchShortcut
import com.snuggle.desktop.state.app.AppState
import com.snuggle.desktop.state.app.DesktopNavigation
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.state.auth.AuthState
import com.snuggle.desktop.state.content.ArtistState
import com.snuggle.desktop.state.content.BrowseState
import com.snuggle.desktop.state.content.LibraryState
import com.snuggle.desktop.state.content.PlaylistAlbumState
import com.snuggle.desktop.state.content.PodcastState
import com.snuggle.desktop.state.playback.ListenTogetherState
import com.snuggle.desktop.state.playback.LyricsState
import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.desktop.storage.DownloadManager
import com.snuggle.desktop.storage.DownloadState
import com.snuggle.desktop.utils.MacMenuBarTemplateHelper
import com.snuggle.desktop.utils.ThemeUtils
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.close
import com.snuggle.shared.generated.resources.home
import com.snuggle.shared.generated.resources.menu_about_metrolist
import com.snuggle.shared.generated.resources.menu_account
import com.snuggle.shared.generated.resources.menu_add_to_playlist
import com.snuggle.shared.generated.resources.menu_add_to_queue
import com.snuggle.shared.generated.resources.menu_application_logs
import com.snuggle.shared.generated.resources.menu_back
import com.snuggle.shared.generated.resources.menu_controls
import com.snuggle.shared.generated.resources.menu_copy
import com.snuggle.shared.generated.resources.menu_copy_link
import com.snuggle.shared.generated.resources.menu_create_station
import com.snuggle.shared.generated.resources.menu_cut
import com.snuggle.shared.generated.resources.menu_decrease_volume
import com.snuggle.shared.generated.resources.menu_download
import com.snuggle.shared.generated.resources.menu_edit
import com.snuggle.shared.generated.resources.menu_enter_full_screen
import com.snuggle.shared.generated.resources.menu_exit_full_screen
import com.snuggle.shared.generated.resources.menu_file
import com.snuggle.shared.generated.resources.menu_forward
import com.snuggle.shared.generated.resources.menu_fullscreen_player
import com.snuggle.shared.generated.resources.menu_go_to_current_song
import com.snuggle.shared.generated.resources.menu_help
import com.snuggle.shared.generated.resources.menu_hide_lyrics
import com.snuggle.shared.generated.resources.menu_hide_playing_next
import com.snuggle.shared.generated.resources.menu_history
import com.snuggle.shared.generated.resources.menu_increase_volume
import com.snuggle.shared.generated.resources.menu_keyboard_shortcuts
import com.snuggle.shared.generated.resources.menu_library
import com.snuggle.shared.generated.resources.menu_love_song
import com.snuggle.shared.generated.resources.menu_minimize
import com.snuggle.shared.generated.resources.menu_miniplayer
import com.snuggle.shared.generated.resources.menu_mute
import com.snuggle.shared.generated.resources.menu_new_playlist
import com.snuggle.shared.generated.resources.menu_next
import com.snuggle.shared.generated.resources.menu_paste
import com.snuggle.shared.generated.resources.menu_pause
import com.snuggle.shared.generated.resources.menu_play
import com.snuggle.shared.generated.resources.menu_play_next
import com.snuggle.shared.generated.resources.menu_previous
import com.snuggle.shared.generated.resources.menu_redo
import com.snuggle.shared.generated.resources.menu_reload
import com.snuggle.shared.generated.resources.menu_remove_download
import com.snuggle.shared.generated.resources.menu_repeat
import com.snuggle.shared.generated.resources.menu_repeat_all
import com.snuggle.shared.generated.resources.menu_repeat_off
import com.snuggle.shared.generated.resources.menu_repeat_one
import com.snuggle.shared.generated.resources.menu_report_issue
import com.snuggle.shared.generated.resources.menu_select_all
import com.snuggle.shared.generated.resources.menu_set_volume_maximum
import com.snuggle.shared.generated.resources.menu_set_volume_minimum
import com.snuggle.shared.generated.resources.menu_share
import com.snuggle.shared.generated.resources.menu_show_album_in_library
import com.snuggle.shared.generated.resources.menu_show_artist_in_library
import com.snuggle.shared.generated.resources.menu_show_in_youtube_music
import com.snuggle.shared.generated.resources.menu_show_lyrics
import com.snuggle.shared.generated.resources.menu_show_playing_next
import com.snuggle.shared.generated.resources.menu_shuffle
import com.snuggle.shared.generated.resources.menu_shuffle_off
import com.snuggle.shared.generated.resources.menu_shuffle_on
import com.snuggle.shared.generated.resources.menu_sign_in
import com.snuggle.shared.generated.resources.menu_sign_out
import com.snuggle.shared.generated.resources.menu_song
import com.snuggle.shared.generated.resources.menu_stop
import com.snuggle.shared.generated.resources.menu_switch_account
import com.snuggle.shared.generated.resources.menu_undo
import com.snuggle.shared.generated.resources.menu_unlove_song
import com.snuggle.shared.generated.resources.menu_unmute
import com.snuggle.shared.generated.resources.menu_view
import com.snuggle.shared.generated.resources.menu_window
import com.snuggle.shared.generated.resources.menu_zoom
import com.snuggle.shared.generated.resources.search
import com.snuggle.shared.generated.resources.settings
import com.snuggle.shared.generated.resources.statistics
import com.snuggle.shared.generated.resources.tray_quit_metrolist
import com.snuggle.shared.generated.resources.user
import com.snuggle.shared.model.RepeatMode
import com.snuggle.shared.settings.NavigationId
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.state.SongLikeState
import com.snuggle.shared.ui.components.isLikedAsState
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.navigation.Navigator
import com.snuggle.shared.ui.navigation.Screen
import com.snuggle.shared.ui.navigation.screenForNavigationId
import com.snuggle.shared.utils.OsUtil
import com.snuggle.shared.utils.ShareUrls
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import java.awt.Desktop
import java.net.URI

@Composable
private fun rememberMenuPainter(
    image: ImageVector,
    tint: Color,
): Painter {
    val vectorPainter = rememberVectorPainter(image)
    return remember(vectorPainter, tint) {
        object : Painter() {
            override val intrinsicSize: Size
                get() = vectorPainter.intrinsicSize

            override fun DrawScope.onDraw() {
                with(vectorPainter) {
                    draw(size = size, colorFilter = ColorFilter.tint(tint))
                }
            }
        }
    }
}

@Composable
fun FrameWindowScope.DesktopMenuBar(
    navigator: Navigator,
    windowState: WindowState,
    toggleWindowFullscreen: () -> Unit,
    onRefresh: () -> Unit,
    onCloseWindow: () -> Unit,
    onQuit: () -> Unit,
) {
    val currentTrack = PlayerState.currentTrack
    val isTrackActive = currentTrack != null
    val isListenTogetherGuest = ListenTogetherState.isListenTogetherGuest()
    val isLiked =
        currentTrack?.let {
            SongLikeState.isLikedAsState(it.id)
        } == true
    val isDownloaded =
        currentTrack?.let {
            LibraryState.downloadStates[it.id] == DownloadState.DOWNLOADED
        } == true

    val isDark = Settings.shared.systemInDarkTheme || ThemeUtils.getCurrentThemeIsDark()
    val iconColor = if (isDark) Color(0xFFE8E8E8) else Color(0xFF242424)
    val likedColor = Color(0xFFFF2D55)

    val newPlaylistPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Outlined.PlaylistAdd, iconColor)
    val playNextPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Filled.PlaylistPlay, iconColor)
    val searchPainter = rememberMenuPainter(SnuggleIcons.Outlined.Search, iconColor)
    val reloadPainter = rememberMenuPainter(SnuggleIcons.Outlined.Refresh, iconColor)
    val settingsPainter = rememberMenuPainter(SnuggleIcons.Outlined.Settings, iconColor)
    val playPainter = rememberMenuPainter(SnuggleIcons.Outlined.PlayArrow, iconColor)
    val pausePainter = rememberMenuPainter(SnuggleIcons.Filled.Pause, iconColor)
    val stopPainter = rememberMenuPainter(SnuggleIcons.Filled.Pause, iconColor)
    val nextPainter = rememberMenuPainter(SnuggleIcons.Filled.SkipNext, iconColor)
    val previousPainter = rememberMenuPainter(SnuggleIcons.Rounded.SkipPrevious, iconColor)
    val musicNotePainter = rememberMenuPainter(SnuggleIcons.Outlined.MusicNote, iconColor)
    val volumeUpPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Outlined.VolumeUp, iconColor)
    val volumeDownPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Outlined.VolumeDown, iconColor)
    val volumeOffPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Outlined.VolumeOff, iconColor)
    val shufflePainter = rememberMenuPainter(SnuggleIcons.Rounded.Shuffle, iconColor)
    val repeatPainter = rememberMenuPainter(SnuggleIcons.Rounded.Repeat, iconColor)
    val backPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Filled.KeyboardArrowLeft, iconColor)
    val forwardPainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Filled.KeyboardArrowRight, iconColor)
    val sharePainter = rememberMenuPainter(SnuggleIcons.Outlined.Share, iconColor)
    val queuePainter = rememberMenuPainter(SnuggleIcons.AutoMirrored.Outlined.QueueMusic, iconColor)
    val sensorsPainter = rememberMenuPainter(SnuggleIcons.Outlined.Sensors, iconColor)
    val personPainter = rememberMenuPainter(SnuggleIcons.Outlined.Person, iconColor)
    val albumPainter = rememberMenuPainter(SnuggleIcons.Outlined.Album, iconColor)
    val favoriteFilledPainter = rememberMenuPainter(SnuggleIcons.Filled.Favorite, likedColor)
    val favoriteBorderPainter = rememberMenuPainter(SnuggleIcons.Outlined.FavoriteBorder, iconColor)
    val downloadPainter = rememberMenuPainter(SnuggleIcons.Outlined.Download, iconColor)
    val offlinePinPainter = rememberMenuPainter(SnuggleIcons.Outlined.OfflinePin, iconColor)
    val lyricsPainter = rememberMenuPainter(SnuggleIcons.Filled.Lyrics, iconColor)
    val homePainter = rememberMenuPainter(SnuggleIcons.Outlined.Home, iconColor)
    val libraryPainter = rememberMenuPainter(SnuggleIcons.Outlined.LibraryMusic, iconColor)
    val historyPainter = rememberMenuPainter(SnuggleIcons.Outlined.History, iconColor)
    val statsPainter = rememberMenuPainter(SnuggleIcons.Outlined.BarChart, iconColor)
    val fullscreenPainter = rememberMenuPainter(SnuggleIcons.Outlined.Fullscreen, iconColor)
    val miniplayerPainter = rememberMenuPainter(SnuggleIcons.Filled.PictureInPicture, iconColor)
    val infoPainter = rememberMenuPainter(SnuggleIcons.Outlined.Info, iconColor)

    val isMac = OsUtil.isMac

    fun menuIcon(painter: Painter): Painter? = if (isMac) null else painter

    LaunchedEffect(
        Settings.shared.appLanguage,
        currentTrack?.id,
        isLiked,
        isDownloaded,
        PlayerState.isPlaying,
        PlayerState.volume,
        PlayerState.repeatMode,
        PlayerState.shuffleEnabled,
        PlayerState.isExpanded,
        UiState.showLyricsDrawer,
        UiState.showPersistentPlayerDrawer,
        navigator.canGoBack,
        navigator.canGoForward,
        AuthState.isSignedIn,
        AuthState.profilePicUrl,
        windowState.placement,
        Settings.shared.systemInDarkTheme,
    ) {
        MacMenuBarTemplateHelper.applyNativeIconsAndTemplates()
    }

    MenuBar {
        Menu(stringResource(Res.string.menu_file)) {
            Item(
                text = stringResource(Res.string.menu_new_playlist),
                icon = menuIcon(newPlaylistPainter),
                onClick = {
                    UiState.createPlaylistRequested = true
                    navigateToMainTab(NavigationId.LIBRARY, navigator)
                },
                shortcut = KeyShortcut(Key.N, meta = true),
            )
            Item(
                text = stringResource(Res.string.search),
                icon = menuIcon(searchPainter),
                onClick = { triggerSearchShortcut() },
                shortcut = KeyShortcut(Key.K, meta = true),
            )
            Item(
                text = stringResource(Res.string.menu_reload),
                icon = menuIcon(reloadPainter),
                onClick = onRefresh,
                shortcut = KeyShortcut(Key.R, meta = true),
            )
            Separator()
            Item(
                text = stringResource(Res.string.settings),
                icon = menuIcon(settingsPainter),
                onClick = { DesktopNavigation.openSettings() },
                shortcut = KeyShortcut(Key.Comma, meta = true),
            )
            Separator()
            Item(
                text = stringResource(Res.string.close),
                onClick = onCloseWindow,
                shortcut = KeyShortcut(Key.W, meta = true),
            )
            Item(
                text = stringResource(Res.string.tray_quit_metrolist),
                onClick = onQuit,
                shortcut = KeyShortcut(Key.Q, meta = true),
            )
        }

        Menu(stringResource(Res.string.menu_edit)) {
            Item(
                text = stringResource(Res.string.menu_undo),
                onClick = {},
                enabled = false,
            )
            Item(
                text = stringResource(Res.string.menu_redo),
                onClick = {},
                enabled = false,
            )
            Separator()
            Item(
                text = stringResource(Res.string.menu_cut),
                onClick = {},
                enabled = false,
            )
            Item(
                text = stringResource(Res.string.menu_copy),
                onClick = {},
                enabled = false,
            )
            Item(
                text = stringResource(Res.string.menu_paste),
                onClick = {},
                enabled = false,
            )
            Item(
                text = stringResource(Res.string.menu_select_all),
                onClick = {},
                enabled = false,
            )
        }

        Menu(stringResource(Res.string.menu_song)) {
            Item(
                text = stringResource(Res.string.menu_add_to_playlist),
                icon = menuIcon(newPlaylistPainter),
                onClick = {
                    currentTrack?.let { PlayerState.showAddToPlaylistSong = it }
                },
                enabled = isTrackActive,
            )
            Menu(stringResource(Res.string.menu_share), enabled = isTrackActive) {
                Item(
                    text = stringResource(Res.string.menu_copy_link),
                    icon = menuIcon(sharePainter),
                    onClick = {
                        currentTrack?.let { AppState.copyToClipboard(ShareUrls.song(it.id)) }
                    },
                )
            }
            Separator()
            Item(
                text = stringResource(Res.string.menu_play_next),
                icon = menuIcon(playNextPainter),
                onClick = {
                    currentTrack?.let { PlayerState.playNext(it) }
                },
                enabled = isTrackActive,
            )
            Item(
                text = stringResource(Res.string.menu_add_to_queue),
                icon = menuIcon(queuePainter),
                onClick = {
                    currentTrack?.let { PlayerState.addToQueue(it) }
                },
                enabled = isTrackActive,
            )
            Item(
                text = stringResource(Res.string.menu_create_station),
                icon = menuIcon(sensorsPainter),
                onClick = {
                    currentTrack?.let { PlayerState.startRadio(it) }
                },
                enabled = isTrackActive,
            )
            Separator()
            Item(
                text = stringResource(Res.string.menu_show_artist_in_library),
                icon = menuIcon(personPainter),
                onClick = {
                    currentTrack?.artists?.firstOrNull { it.id != null }?.let {
                        ArtistState.fetchArtistData(it.id!!)
                    }
                },
                enabled = currentTrack?.artists?.any { it.id != null } == true,
            )
            Item(
                text = stringResource(Res.string.menu_show_album_in_library),
                icon = menuIcon(albumPainter),
                onClick = {
                    currentTrack?.album?.id?.let {
                        PlaylistAlbumState.fetchAlbumData(it)
                    }
                },
                enabled = currentTrack?.album?.id != null,
            )
            Item(
                text = stringResource(Res.string.menu_show_in_youtube_music),
                icon = menuIcon(musicNotePainter),
                onClick = {
                    currentTrack?.let {
                        try {
                            Desktop.getDesktop().browse(URI(ShareUrls.youtubeMusicSong(it.id)))
                        } catch (_: Exception) {
                        }
                    }
                },
                enabled = isTrackActive,
            )
            Separator()
            Item(
                text =
                    if (isLiked) {
                        stringResource(Res.string.menu_unlove_song)
                    } else {
                        stringResource(Res.string.menu_love_song)
                    },
                icon = menuIcon(if (isLiked) favoriteFilledPainter else favoriteBorderPainter),
                onClick = {
                    currentTrack?.let { PlayerState.toggleLike(it) }
                },
                enabled = isTrackActive,
            )
            Item(
                text =
                    if (isDownloaded) {
                        stringResource(Res.string.menu_remove_download)
                    } else {
                        stringResource(Res.string.menu_download)
                    },
                icon = menuIcon(if (isDownloaded) offlinePinPainter else downloadPainter),
                onClick = {
                    currentTrack?.let {
                        if (isDownloaded) {
                            DownloadManager.deleteDownload(it.id)
                        } else {
                            DownloadManager.download(it)
                        }
                    }
                },
                enabled = isDownloaded || currentTrack?.let(DownloadManager::isDownloadableSong) == true,
            )
        }

        Menu(stringResource(Res.string.menu_view)) {
            Item(
                text =
                    if (UiState.showLyricsDrawer) {
                        stringResource(Res.string.menu_hide_lyrics)
                    } else {
                        stringResource(Res.string.menu_show_lyrics)
                    },
                icon = menuIcon(lyricsPainter),
                onClick = { LyricsState.toggleLyricsDrawer() },
            )
            Item(
                text =
                    if (UiState.showPersistentPlayerDrawer) {
                        stringResource(Res.string.menu_hide_playing_next)
                    } else {
                        stringResource(Res.string.menu_show_playing_next)
                    },
                icon = menuIcon(queuePainter),
                onClick = UiState::togglePersistentPlayerDrawer,
            )
            Item(
                text = stringResource(Res.string.menu_fullscreen_player),
                icon = menuIcon(fullscreenPainter),
                onClick = { PlayerState.toggleExpandedMode() },
            )
            Separator()
            Item(
                text = stringResource(Res.string.home),
                icon = menuIcon(homePainter),
                onClick = { navigateToMainTab(NavigationId.HOME, navigator) },
            )
            Item(
                text = stringResource(Res.string.menu_library),
                icon = menuIcon(libraryPainter),
                onClick = { navigateToMainTab(NavigationId.LIBRARY, navigator) },
            )
            Item(
                text = stringResource(Res.string.menu_history),
                icon = menuIcon(historyPainter),
                onClick = { navigateToMainTab(NavigationId.HISTORY, navigator) },
            )
            Item(
                text = stringResource(Res.string.statistics),
                icon = menuIcon(statsPainter),
                onClick = { navigateToMainTab(NavigationId.STATISTICS, navigator) },
            )
            Separator()
            Item(
                text =
                    if (windowState.placement == WindowPlacement.Fullscreen) {
                        stringResource(Res.string.menu_exit_full_screen)
                    } else {
                        stringResource(Res.string.menu_enter_full_screen)
                    },
                icon = menuIcon(fullscreenPainter),
                onClick = toggleWindowFullscreen,
                shortcut = KeyShortcut(Key.F, meta = true, ctrl = true),
            )
        }

        Menu(stringResource(Res.string.menu_controls)) {
            Item(
                text =
                    if (PlayerState.isPlaying) {
                        stringResource(Res.string.menu_pause)
                    } else {
                        stringResource(Res.string.menu_play)
                    },
                icon = menuIcon(if (PlayerState.isPlaying) pausePainter else playPainter),
                onClick = { PlayerState.togglePlay() },
                enabled = isTrackActive && !isListenTogetherGuest,
            )
            Item(
                text = stringResource(Res.string.menu_stop),
                icon = menuIcon(stopPainter),
                onClick = { PlayerState.stop() },
                shortcut = KeyShortcut(Key.Period, meta = true),
                enabled = isTrackActive && !isListenTogetherGuest,
            )
            Item(
                text = stringResource(Res.string.menu_next),
                icon = menuIcon(nextPainter),
                onClick = { PlayerState.skipNext() },
                shortcut = KeyShortcut(Key.DirectionRight, meta = true),
                enabled = isTrackActive && !isListenTogetherGuest,
            )
            Item(
                text = stringResource(Res.string.menu_previous),
                icon = menuIcon(previousPainter),
                onClick = { PlayerState.skipPrevious() },
                shortcut = KeyShortcut(Key.DirectionLeft, meta = true),
                enabled = isTrackActive && !isListenTogetherGuest,
            )
            Item(
                text = stringResource(Res.string.menu_go_to_current_song),
                icon = menuIcon(musicNotePainter),
                onClick = {
                    if (isTrackActive) {
                        PlayerState.enterExpanded()
                    }
                },
                shortcut = KeyShortcut(Key.L, meta = true),
                enabled = isTrackActive,
            )
            Separator()
            Item(
                text = stringResource(Res.string.menu_set_volume_maximum),
                icon = menuIcon(volumeUpPainter),
                onClick = { PlayerState.setVolumeLevel(1f) },
                shortcut = KeyShortcut(Key.DirectionUp, meta = true, shift = true),
            )
            Item(
                text = stringResource(Res.string.menu_set_volume_minimum),
                icon = menuIcon(volumeOffPainter),
                onClick = { PlayerState.setVolumeLevel(0f) },
                shortcut = KeyShortcut(Key.DirectionDown, meta = true, shift = true),
            )
            Item(
                text = stringResource(Res.string.menu_increase_volume),
                icon = menuIcon(volumeUpPainter),
                onClick = { PlayerState.setVolumeLevel((PlayerState.volume + 0.1f).coerceIn(0f, 1f)) },
                shortcut = KeyShortcut(Key.DirectionUp, meta = true),
            )
            Item(
                text = stringResource(Res.string.menu_decrease_volume),
                icon = menuIcon(volumeDownPainter),
                onClick = { PlayerState.setVolumeLevel((PlayerState.volume - 0.1f).coerceIn(0f, 1f)) },
                shortcut = KeyShortcut(Key.DirectionDown, meta = true),
            )
            Item(
                text =
                    if (PlayerState.volume > 0f) {
                        stringResource(Res.string.menu_mute)
                    } else {
                        stringResource(Res.string.menu_unmute)
                    },
                icon = menuIcon(if (PlayerState.volume > 0f) volumeOffPainter else volumeUpPainter),
                onClick = {
                    if (PlayerState.volume > 0f) {
                        PlayerState.previousVolume = PlayerState.volume
                        PlayerState.setVolumeLevel(0f)
                    } else {
                        PlayerState.setVolumeLevel(PlayerState.previousVolume)
                    }
                },
            )
            if (!isListenTogetherGuest) {
                Separator()
                Menu(stringResource(Res.string.menu_shuffle)) {
                    RadioButtonItem(
                        text = stringResource(Res.string.menu_shuffle_off),
                        icon = menuIcon(shufflePainter),
                        selected = !PlayerState.shuffleEnabled,
                        onClick = {
                            if (PlayerState.shuffleEnabled) PlayerState.toggleShuffle()
                        },
                    )
                    RadioButtonItem(
                        text = stringResource(Res.string.menu_shuffle_on),
                        icon = menuIcon(shufflePainter),
                        selected = PlayerState.shuffleEnabled,
                        onClick = {
                            if (!PlayerState.shuffleEnabled) PlayerState.toggleShuffle()
                        },
                    )
                }
                Menu(stringResource(Res.string.menu_repeat)) {
                    RadioButtonItem(
                        text = stringResource(Res.string.menu_repeat_off),
                        icon = menuIcon(repeatPainter),
                        selected = PlayerState.repeatMode == RepeatMode.OFF,
                        onClick = { PlayerState.repeatMode = RepeatMode.OFF },
                    )
                    RadioButtonItem(
                        text = stringResource(Res.string.menu_repeat_all),
                        icon = menuIcon(repeatPainter),
                        selected = PlayerState.repeatMode == RepeatMode.ALL,
                        onClick = { PlayerState.repeatMode = RepeatMode.ALL },
                    )
                    RadioButtonItem(
                        text = stringResource(Res.string.menu_repeat_one),
                        icon = menuIcon(repeatPainter),
                        selected = PlayerState.repeatMode == RepeatMode.ONE,
                        onClick = { PlayerState.repeatMode = RepeatMode.ONE },
                    )
                }
            }
            Separator()
            Item(
                text = stringResource(Res.string.menu_back),
                icon = menuIcon(backPainter),
                onClick = { navigator.goBack() },
                shortcut = KeyShortcut(Key.LeftBracket, meta = true),
                enabled = navigator.canGoBack,
            )
            Item(
                text = stringResource(Res.string.menu_forward),
                icon = menuIcon(forwardPainter),
                onClick = { navigator.goForward() },
                shortcut = KeyShortcut(Key.RightBracket, meta = true),
                enabled = navigator.canGoForward,
            )
        }

        Menu(stringResource(Res.string.menu_account)) {
            if (AuthState.isSignedIn) {
                val accountDisplayName =
                    Settings.shared.accountName.ifBlank {
                        Settings.shared.accountEmail.ifBlank { stringResource(Res.string.user) }
                    }
                val accountSubtitle =
                    Settings.shared.accountChannelHandle.ifBlank {
                        Settings.shared.accountEmail
                    }

                Item(
                    text = accountDisplayName,
                    icon = menuIcon(personPainter),
                    onClick = {
                        navigateToMainTab(NavigationId.LIBRARY, navigator)
                    },
                )
                if (accountSubtitle.isNotBlank() && accountSubtitle != accountDisplayName) {
                    Item(
                        text = accountSubtitle,
                        onClick = {},
                        enabled = false,
                    )
                }
                Separator()
                Item(
                    text = stringResource(Res.string.menu_switch_account),
                    onClick = { UiState.showSwitchChannel = true },
                )
                Item(
                    text = stringResource(Res.string.settings),
                    icon = menuIcon(settingsPainter),
                    onClick = {
                        DesktopNavigation.openSettings()
                    },
                )
                Separator()
                Item(
                    text = stringResource(Res.string.menu_sign_out),
                    onClick = {
                        AppState.scope.launch {
                            AuthState.signOut()
                        }
                    },
                )
            } else {
                Item(
                    text = stringResource(Res.string.menu_sign_in),
                    icon = menuIcon(personPainter),
                    onClick = { UiState.showSignIn = true },
                )
            }
        }

        Menu(stringResource(Res.string.menu_window)) {
            Item(
                text = stringResource(Res.string.menu_minimize),
                onClick = { windowState.isMinimized = true },
                shortcut = KeyShortcut(Key.M, meta = true),
            )
            Item(
                text = stringResource(Res.string.menu_zoom),
                onClick = {
                    windowState.placement =
                        if (windowState.placement == WindowPlacement.Maximized) {
                            WindowPlacement.Floating
                        } else {
                            WindowPlacement.Maximized
                        }
                },
            )
            Separator()
            Item(
                text = stringResource(Res.string.menu_miniplayer),
                icon = menuIcon(miniplayerPainter),
                onClick = { PlayerState.showMiniplayer = !PlayerState.showMiniplayer },
                shortcut = KeyShortcut(Key.M, meta = true, shift = true),
            )
        }

        Menu(stringResource(Res.string.menu_help)) {
            Item(
                text = stringResource(Res.string.menu_keyboard_shortcuts),
                onClick = { UiState.showShortcutsDialog = true },
                shortcut = KeyShortcut(Key.Slash, meta = true),
            )
            Item(
                text = stringResource(Res.string.menu_application_logs),
                onClick = { UiState.showLogViewer = true },
                shortcut = KeyShortcut(Key.L, meta = true, shift = true),
            )
            Separator()
            Item(
                text = stringResource(Res.string.menu_report_issue),
                onClick = {
                    try {
                        Desktop.getDesktop().browse(URI("https://github.com/prasanna172605/issues"))
                    } catch (_: Exception) {
                    }
                },
            )
            Item(
                text = stringResource(Res.string.menu_about_metrolist),
                icon = menuIcon(infoPainter),
                onClick = {
                    DesktopNavigation.openSettings(openAbout = true)
                },
            )
        }
    }
}

private fun navigateToMainTab(
    navId: String,
    navigator: Navigator,
) {
    screenForNavigationId(navId)?.let(navigator::navigate)
}
