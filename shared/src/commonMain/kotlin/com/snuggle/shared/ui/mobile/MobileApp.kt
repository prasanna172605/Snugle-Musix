@file:Suppress("FunctionName")

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.shared.ui.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleStartEffect
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import com.metrolist.innertubex.utils.YouTubeUrlParser
import com.snuggle.shared.api.artwork.AnimatedArtworkService
import com.snuggle.shared.auth.YouTubeSessionState
import com.snuggle.shared.constants.MiniPlayerHeight
import com.snuggle.shared.constants.ModernMiniPlayerBottomSpacing
import com.snuggle.shared.constants.modernMiniPlayerHeight
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.isHistoryPlaylistId
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.account
import com.snuggle.shared.generated.resources.action_login
import com.snuggle.shared.generated.resources.action_not_now
import com.snuggle.shared.generated.resources.added_songs_to_playlist
import com.snuggle.shared.generated.resources.app_font_import_custom
import com.snuggle.shared.generated.resources.app_font_picker_desc
import com.snuggle.shared.generated.resources.app_font_reset
import com.snuggle.shared.generated.resources.app_font_reset_description
import com.snuggle.shared.generated.resources.app_language_system
import com.snuggle.shared.generated.resources.app_name
import com.snuggle.shared.generated.resources.back
import com.snuggle.shared.generated.resources.calculating
import com.snuggle.shared.generated.resources.cancel
import com.snuggle.shared.generated.resources.clear
import com.snuggle.shared.generated.resources.continue_playback_message
import com.snuggle.shared.generated.resources.continue_playback_title
import com.snuggle.shared.generated.resources.device_language
import com.snuggle.shared.generated.resources.devtools_title
import com.snuggle.shared.generated.resources.downloaded
import com.snuggle.shared.generated.resources.error
import com.snuggle.shared.generated.resources.error_occurred
import com.snuggle.shared.generated.resources.error_unknown
import com.snuggle.shared.generated.resources.export_logs
import com.snuggle.shared.generated.resources.filter_library
import com.snuggle.shared.generated.resources.home
import com.snuggle.shared.generated.resources.home_load_failed
import com.snuggle.shared.generated.resources.lastfm_session_expired_description
import com.snuggle.shared.generated.resources.lastfm_session_expired_title
import com.snuggle.shared.generated.resources.library
import com.snuggle.shared.generated.resources.liked_songs
import com.snuggle.shared.generated.resources.listen_together
import com.snuggle.shared.generated.resources.loading
import com.snuggle.shared.generated.resources.logo
import com.snuggle.shared.generated.resources.mysterious_fourth_tab
import com.snuggle.shared.generated.resources.mysterious_fourth_tab_description
import com.snuggle.shared.generated.resources.offline_mode
import com.snuggle.shared.generated.resources.play
import com.snuggle.shared.generated.resources.playback_error_no_playable_stream
import com.snuggle.shared.generated.resources.playback_error_unable_to_play_link
import com.snuggle.shared.generated.resources.playlist_cover_updated
import com.snuggle.shared.generated.resources.queue
import com.snuggle.shared.generated.resources.queued_downloads
import com.snuggle.shared.generated.resources.removed_downloads
import com.snuggle.shared.generated.resources.retry
import com.snuggle.shared.generated.resources.search
import com.snuggle.shared.generated.resources.search_history_removal_failed
import com.snuggle.shared.generated.resources.settings_diagnostic_logging_description
import com.snuggle.shared.generated.resources.settings_storage_summary
import com.snuggle.shared.generated.resources.share
import com.snuggle.shared.generated.resources.shuffle
import com.snuggle.shared.generated.resources.subscribed_to_artist
import com.snuggle.shared.generated.resources.youtube_session_expired_message
import com.snuggle.shared.generated.resources.youtube_session_expired_title
import com.snuggle.shared.listentogether.ListenTogetherManager
import com.snuggle.shared.listentogether.ListenTogetherRoomRole
import com.snuggle.shared.model.AlbumItem
import com.snuggle.shared.model.EpisodeItem
import com.snuggle.shared.model.PlaylistItem
import com.snuggle.shared.model.SongItem
import com.snuggle.shared.model.YTItem
import com.snuggle.shared.model.isAvailableOffline
import com.snuggle.shared.model.toSongItem
import com.snuggle.shared.playback.LocalPlayerSession
import com.snuggle.shared.playlist.PlaylistPartiallyUpdatedException
import com.snuggle.shared.playlist.deleteStoredPlaylist
import com.snuggle.shared.playlist.renameStoredPlaylist
import com.snuggle.shared.playlist.updateStoredPlaylist
import com.snuggle.shared.playlistimport.PlaylistImportProgressCard
import com.snuggle.shared.repository.LyricsRepository
import com.snuggle.shared.scrobble.ScrobbleSessions
import com.snuggle.shared.settings.MiniPlayerType
import com.snuggle.shared.settings.ResumeOnOpenMode
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.settings.defaultOpenTabRoot
import com.snuggle.shared.settings.displayName
import com.snuggle.shared.state.GlobalYouTube
import com.snuggle.shared.state.GlobalYouTubeRepository
import com.snuggle.shared.state.SongLikeState
import com.snuggle.shared.state.UploadNotificationState
import com.snuggle.shared.state.rememberArtistSubscription
import com.snuggle.shared.state.toggleArtistSubscription
import com.snuggle.shared.storage.isAvailableCachedAudio
import com.snuggle.shared.storage.isAvailableDownload
import com.snuggle.shared.ui.TokenLoginScreen
import com.snuggle.shared.ui.YouTubeSyncSnackbar
import com.snuggle.shared.ui.components.AccountPopupDialog
import com.snuggle.shared.ui.components.AlertDialog
import com.snuggle.shared.ui.components.BottomSheet
import com.snuggle.shared.ui.components.COLLAPSED_ANCHOR
import com.snuggle.shared.ui.components.ChipShelf
import com.snuggle.shared.ui.components.DynamicNotificationPill
import com.snuggle.shared.ui.components.EXPANDED_ANCHOR
import com.snuggle.shared.ui.components.HomeLoadingPlaceholder
import com.snuggle.shared.ui.components.MiniPlayer
import com.snuggle.shared.ui.components.PopupContent
import com.snuggle.shared.ui.components.PopupVisibility
import com.snuggle.shared.ui.components.RefreshIndicator
import com.snuggle.shared.ui.components.SongSwipeActions
import com.snuggle.shared.ui.components.SwipeBackLayout
import com.snuggle.shared.ui.components.UnavailableSongSnackbar
import com.snuggle.shared.ui.components.images.AsyncImage
import com.snuggle.shared.ui.components.isLikedAsState
import com.snuggle.shared.ui.components.lyrics.LyricsTranslationSnackbar
import com.snuggle.shared.ui.components.rememberBottomSheetState
import com.snuggle.shared.ui.design.expressive.components.ExpressiveMiniPlayerHeight
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.listentogether.ListenTogetherGlobalEvents
import com.snuggle.shared.ui.localizedYouTubeRequestError
import com.snuggle.shared.ui.menu.ContentUndoHintsSnackbar
import com.snuggle.shared.ui.menu.HiddenHomeItemsSnackbar
import com.snuggle.shared.ui.menu.settingsPage
import com.snuggle.shared.ui.navigation.AdaptiveFormFactor
import com.snuggle.shared.ui.navigation.AdaptiveNavigationItem
import com.snuggle.shared.ui.navigation.AdaptiveNavigationScaffold
import com.snuggle.shared.ui.navigation.LocalContentObscured
import com.snuggle.shared.ui.navigation.LocalNavigationContainerState
import com.snuggle.shared.ui.navigation.NavSharedTransitionLayout
import com.snuggle.shared.ui.navigation.NavigationBackHandler
import com.snuggle.shared.ui.navigation.NavigationContainerState
import com.snuggle.shared.ui.navigation.NavigationContentProvider
import com.snuggle.shared.ui.navigation.NavigationDestination
import com.snuggle.shared.ui.navigation.currentAdaptiveLayout
import com.snuggle.shared.ui.navigation.isNavigationBar
import com.snuggle.shared.ui.navigation.navigationPopupSource
import com.snuggle.shared.ui.navigation.rememberNavigationMotion
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import com.snuggle.shared.ui.glass.GlassComponent
import com.snuggle.shared.ui.glass.LocalGlassEffectConfig
import com.snuggle.shared.ui.glass.snuggleLiquidGlass
import com.snuggle.shared.ui.player.SnuggleFloatingMiniPlayer
import com.snuggle.shared.ui.playback.LocalPlaybackController
import com.snuggle.shared.ui.playback.PlaybackController
import com.snuggle.shared.ui.playback.PlaybackControllerPlayerSession
import com.snuggle.shared.ui.playback.PlaybackUiState
import com.snuggle.shared.ui.player.LocalPlayerPlatform
import com.snuggle.shared.ui.player.PlayerScreen
import com.snuggle.shared.ui.player.collectWhilePlayerActive
import com.snuggle.shared.ui.screens.AboutScreen
import com.snuggle.shared.ui.screens.HomeContent
import com.snuggle.shared.ui.screens.SearchScreen
import com.snuggle.shared.ui.screens.SupportPrompt
import com.snuggle.shared.ui.screens.homeContentText
import com.snuggle.shared.ui.screens.pageKey
import com.snuggle.shared.ui.screens.searchScreenText
import com.snuggle.shared.ui.screens.toHomeSection
import com.snuggle.shared.ui.settings.DevtoolsEnabledSwitch
import com.snuggle.shared.ui.settings.IntegrationPlaybackState
import com.snuggle.shared.ui.settings.IosPlayerVisibilityEffect
import com.snuggle.shared.ui.settings.LocalSettingsPageBottomPadding
import com.snuggle.shared.ui.settings.PlaybackEventLogSection
import com.snuggle.shared.ui.settings.PlayerLyricsSettingsPreview
import com.snuggle.shared.ui.settings.SettingsChangeEffect
import com.snuggle.shared.ui.settings.SettingsChoice
import com.snuggle.shared.ui.settings.SettingsHostChoice
import com.snuggle.shared.ui.settings.SettingsPageId
import com.snuggle.shared.ui.settings.SettingsPlatform
import com.snuggle.shared.ui.screens.settings.SnuggleSettingsHost
import com.snuggle.shared.ui.screens.settings.SnuggleSettingsNavHost
import com.snuggle.shared.ui.screens.settings.SnuggleSettingsRoute
import com.snuggle.shared.ui.settings.applyIosAppLanguage
import com.snuggle.shared.ui.settings.rememberIosAppIconActions
import com.snuggle.shared.ui.settings.rememberIosFontActions
import com.snuggle.shared.ui.settings.rememberIosLogExportAction
import com.snuggle.shared.ui.theme.MdSpacing
import com.snuggle.shared.ui.theme.SnuggleTheme
import com.snuggle.shared.ui.theme.rememberArtworkSeedColor
import com.snuggle.shared.ui.theme.resolveThemeSeedColor
import com.snuggle.shared.ui.utils.rememberFileSizeFormatter
import com.snuggle.shared.ui.utils.setText
import com.snuggle.shared.ui.wrapped.WrappedHomeCard
import com.snuggle.shared.ui.wrapped.WrappedScreen
import com.snuggle.shared.utils.BlockScreenshots
import com.snuggle.shared.utils.openUrl
import com.snuggle.shared.utils.parseYouTubeUrl
import com.snuggle.shared.utils.tryOpenUrl
import com.snuggle.shared.viewmodels.HomeViewModel
import com.snuggle.shared.viewmodels.LibraryViewModel
import com.snuggle.shared.viewmodels.PlayerPlatformServices
import com.snuggle.shared.viewmodels.PlayerViewModel
import com.snuggle.shared.viewmodels.SearchViewModel
import com.snuggle.shared.youtube.playback.PlaybackEventLog
import com.snuggle.shared.youtube.playback.PlaybackNetworkStateStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalComposeUiApi::class)
@Composable
fun MobileApp(
    database: MusicDatabase,
    playbackController: PlaybackController,
    listenTogetherManager: ListenTogetherManager,
    playerServices: PlayerPlatformServices,
    lyricsShareAction: @Composable (PlayerViewModel) -> ((String) -> Unit)?,
    onExportStatistics: suspend (ImageBitmap) -> Boolean,
    onPickPlaylistCover: suspend () -> ByteArray?,
    onSavePlaylistCover: suspend (PlaylistItem, ByteArray?, Boolean) -> Result<Unit>,
    touchExplorationEnabled: Boolean,
    resolveAndPlayVideo: suspend (String) -> Boolean,
    systemCountry: String,
    systemLanguage: String,
    contentLanguageChoices: List<SettingsChoice>,
    contentCountryChoices: List<SettingsChoice>,
    appLanguageChoices: List<SettingsChoice>,
    storageTotalBytes: Long?,
    storageFreeBytes: Long?,
    onRemoveDownloads: suspend (List<String>) -> Int,
    onDownloadSongs: suspend (List<SongItem>) -> Int,
    onDownloadPlaylist: suspend (String) -> Int,
    onRemovePlaylistDownloads: suspend (String, List<String>) -> Int,
    iosSettingsPageContent: @Composable (SettingsPageId, onDownloads: () -> Unit) -> Unit,
    formatHistoryMonth: (Long) -> String,
    oauthCallbackUrls: Flow<String> = emptyFlow(),
    initialSettingsPage: SettingsPageId? = null,
    loginContent: @Composable (
        isSwitchingChannel: Boolean,
        onBack: () -> Unit,
        onComplete: () -> Unit,
        onTokenLogin: () -> Unit,
    ) -> Unit,
) {
    var detailsSong by remember { mutableStateOf<SongItem?>(null) }
    val formatFileSize = rememberFileSizeFormatter()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    // The expanded player sheet covers the scaffold, so its own host takes over snackbars while it is open.
    var playerSheetCoversSnackbars by remember { mutableStateOf(false) }
    HiddenHomeItemsSnackbar(snackbarHostState)
    UnavailableSongSnackbar(snackbarHostState)
    ListenTogetherGlobalEvents(listenTogetherManager) { snackbarHostState.showSnackbar(it) }
    val onSwipeFeedback: (String) -> Unit = { message ->
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short) }
    }
    val reportDownloads: (PluralStringResource, suspend () -> Int) -> Unit = { message, action ->
        scope.launch {
            val count = action()
            onSwipeFeedback(getPluralString(message, count, count))
        }
    }
    val downloadSongs: (List<SongItem>) -> Unit = { songs -> reportDownloads(Res.plurals.queued_downloads) { onDownloadSongs(songs) } }
    val removeDownloads: (List<String>) -> Unit = { ids -> reportDownloads(Res.plurals.removed_downloads) { onRemoveDownloads(ids) } }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val clipboard = LocalClipboard.current
    val likedSongsName = stringResource(Res.string.liked_songs)
    val account = remember { MobileAccountWorkflow() }
    val authManager = account.authManager
    remember(systemCountry, systemLanguage) {
        GlobalYouTube.applyContentRegion(
            contentCountry = Settings.shared.contentCountry,
            contentLanguage = Settings.shared.contentLanguage,
            systemCountry = systemCountry,
            systemLanguage = systemLanguage,
        )
    }
    val homeViewModel = remember(database, scope) { HomeViewModel(database, scope, likedSongsName = likedSongsName) }
    val searchViewModel = remember(scope) { SearchViewModel(scope) }
    val libraryViewModel = remember(database, scope) { LibraryViewModel(scope, database) }
    val lyricsRepository = remember { KoinPlatform.getKoin().get<LyricsRepository>() }
    val platformContext = LocalPlatformContext.current
    val playerSession = remember(playbackController, scope) { PlaybackControllerPlayerSession(playbackController, scope) }
    val playerViewModel =
        remember(playerSession, lyricsRepository, scope) {
            PlayerViewModel(
                playerConnection = playerSession,
                imageLoader = SingletonImageLoader.get(platformContext),
                platformContext = platformContext,
                platform = playerServices,
                lyricsRepository = lyricsRepository,
                animatedArtworkService =
                    KoinPlatform.getKoinOrNull()?.getOrNull<AnimatedArtworkService>() ?: AnimatedArtworkService(GlobalYouTube.client),
                musicVideoResolver = KoinPlatform.getKoin().get(),
                viewModelScope = scope,
            )
        }
    val homeState by homeViewModel.uiState.collectAsState()
    LyricsTranslationSnackbar(snackbarHostState, playerViewModel.lyricsTranslationFailures)
    val searchState by searchViewModel.uiState.collectAsState()
    val historyRemovalFailed = stringResource(Res.string.search_history_removal_failed)
    LaunchedEffect(searchState.historyMutationFailures) {
        if (searchState.historyMutationFailures > 0) snackbarHostState.showSnackbar(historyRemovalFailed)
    }
    val playerState by remember(playbackController) {
        playbackController.state.map { it.copy(positionMs = 0L, bufferedPositionMs = 0L) }.distinctUntilChanged()
    }.collectAsState(initial = playbackController.state.value.copy(positionMs = 0L, bufferedPositionMs = 0L))
    val listenTogetherRole by listenTogetherManager.role.collectAsState()
    val inListenTogetherRoom by listenTogetherManager.isInRoom.collectAsState()
    val isListenTogetherGuest = inListenTogetherRoom && listenTogetherRole == ListenTogetherRoomRole.GUEST
    val homeListState = rememberLazyListState()
    val visibleTabRoutes =
        buildList {
            if (Settings.shared.showBottomNavHome) add(MobileRoute.Home)
            if (Settings.shared.showBottomNavSearch) add(MobileRoute.Search)
            if (Settings.shared.showBottomNavLibrary) add(MobileRoute.Library)
            if (isEmpty()) add(MobileRoute.EasterEgg)
        }
    val defaultTab =
        when (defaultOpenTabRoot(Settings.shared.defaultOpenTab)) {
            "SEARCH" -> MobileRoute.Search
            "LIBRARY" -> MobileRoute.Library
            else -> MobileRoute.Home
        }.takeIf { it in visibleTabRoutes } ?: visibleTabRoutes.first()
    var selectedTab by remember { mutableStateOf(defaultTab) }
    val downloadsTitle = stringResource(Res.string.downloaded)
    val routeStack =
        remember {
            mutableStateListOf<MobileRouteEntry>().apply {
                if (initialSettingsPage != null) {
                    add(MobileRouteEntry(MobileRoute.Settings(initialPage = initialSettingsPage)))
                } else if (Settings.shared.defaultOpenTab == "DOWNLOADS" && MobileRoute.Library in visibleTabRoutes) {
                    add(MobileRouteEntry(MobileRoute.SongCollection("downloaded", downloadsTitle)))
                }
            }
        }
    val containers = remember { NavigationContainerState() }
    val currentRoute = routeStack.lastOrNull()?.route ?: selectedTab
    val detailSession by GlobalYouTube.innerTube.sessionFlow.collectAsState()
    val detailStates = remember(scope, detailSession) { MobileDetailStateStore(scope) }
    DisposableEffect(detailStates) { onDispose { detailStates.close() } }
    LaunchedEffect(detailStates, routeStack.toList()) { detailStates.retain(routeStack.toList()) }
    var showPlayer by remember { mutableStateOf(false) }
    val libraryNeeded =
        currentRoute == MobileRoute.Library ||
            (currentRoute is MobileRoute.SongCollection && currentRoute.localPlaylistId?.let(::isHistoryPlaylistId) == true)
    val libraryActive = libraryNeeded && !(showPlayer && playerState.currentSong != null)
    LifecycleStartEffect(libraryViewModel, libraryActive) {
        libraryViewModel.setActive(libraryActive)
        onStopOrDispose { libraryViewModel.setActive(false) }
    }
    val latestVideoResolver = rememberUpdatedState(resolveAndPlayVideo)
    val videoLookup =
        remember(scope) {
            MobileVideoLookup(scope, { latestVideoResolver.value(it) }) {
                if (routeStack.lastOrNull()?.route == MobileRoute.Wrapped) routeStack.removeAt(routeStack.lastIndex)
                showPlayer = true
            }
        }

    fun cancelVideoLookup() = videoLookup.cancel()

    fun setPlayerVisible(visible: Boolean) {
        cancelVideoLookup()
        showPlayer = visible
    }

    fun playVideo(videoId: String) = videoLookup.play(videoId)

    fun playAlbum(album: AlbumItem) {
        scope.launch {
            val songs = runCatching { GlobalYouTubeRepository.instance.getAlbum(album.id)?.songs }.getOrNull().orEmpty()
            if (songs.isNotEmpty()) playbackController.play(songs.first(), songs)
        }
    }
    var showAccountMenu by remember { mutableStateOf(false) }

    var menuItem by remember { mutableStateOf<Pair<YTItem, (() -> Unit)?>?>(null) }
    var menuRemoveLabel by remember { mutableStateOf<String?>(null) }
    val playlistWorkflow = rememberMobilePlaylistWorkflow(database, scope)
    val pickPlaylistCover = rememberUpdatedState(onPickPlaylistCover)
    val savePlaylistCover = rememberUpdatedState(onSavePlaylistCover)
    val coverUpdatedMessage = rememberUpdatedState(stringResource(Res.string.playlist_cover_updated))
    val playlistEditor =
        remember(database, scope) {
            MobilePlaylistEditor(
                scope = scope,
                canEditRemote = { GlobalYouTubeRepository.instance.canManagePlaylists() },
                pickCover = { pickPlaylistCover.value() },
                saveCover = { playlist, bytes, uploadToYouTube ->
                    savePlaylistCover.value(playlist, bytes, uploadToYouTube).onSuccess {
                        libraryViewModel.refresh(force = true)
                        onSwipeFeedback(coverUpdatedMessage.value)
                    }
                },
                update = { playlist, name, description ->
                    val id = playlist.id
                    val result =
                        if (playlist.isLocal) {
                            renameStoredPlaylist(database, GlobalYouTubeRepository.instance, id, name)
                        } else {
                            updateStoredPlaylist(
                                database,
                                GlobalYouTubeRepository.instance,
                                id,
                                playlist.title,
                                playlist.description,
                                name,
                                description,
                            )
                        }
                    result.also {
                        val updatedName =
                            if (result.isSuccess) name else (result.exceptionOrNull() as? PlaylistPartiallyUpdatedException)?.updatedName
                        if (updatedName != null) {
                            routeStack.indices.forEach { index ->
                                val route = routeStack[index].route
                                if (route is MobileRoute.SongCollection && route.localPlaylistId == id) {
                                    routeStack[index].route = route.copy(title = updatedName)
                                } else if (route is MobileRoute.Playlist && route.id.removePrefix("VL") == id.removePrefix("VL")) {
                                    routeStack[index].route = route.copy(title = updatedName)
                                }
                            }
                            libraryViewModel.refresh(force = true)
                        }
                    }
                },
                delete = { id ->
                    deleteStoredPlaylist(database, GlobalYouTubeRepository.instance, id).onSuccess {
                        routeStack.removeAll { entry ->
                            val it = entry.route
                            (it is MobileRoute.SongCollection && it.localPlaylistId == id) ||
                                (it is MobileRoute.Playlist && it.id.removePrefix("VL") == id.removePrefix("VL"))
                        }
                        libraryViewModel.refresh(force = true)
                    }
                },
            )
        }
    val playlistCompletion = playlistWorkflow.completion
    LaunchedEffect(playlistCompletion, playlistWorkflow.completionIndex) {
        playlistCompletion?.let { completion ->
            onSwipeFeedback(
                getPluralString(
                    Res.plurals.added_songs_to_playlist,
                    completion.count,
                    completion.count,
                    completion.playlistName,
                ),
            )
            playlistWorkflow.consumeCompletion()
        }
    }
    var appRevision by remember { mutableIntStateOf(0) }
    val systemDark = isSystemInDarkTheme()

    val playbackNetworkState by PlaybackNetworkStateStore.state.collectAsState()
    val cachedAudio by remember(database) { database.dao().cachedAudio() }.collectAsState(initial = emptyList())
    val cachedSongIds = remember(cachedAudio) { cachedAudio.filter(::isAvailableCachedAudio).mapTo(mutableSetOf()) { it.songId } }
    val downloadedSongIds = remember(cachedAudio) { cachedAudio.filter(::isAvailableDownload).mapTo(mutableSetOf()) { it.songId } }
    val isOffline = !playbackNetworkState.connected
    val isHomeItemEnabled: (YTItem) -> Boolean = { item ->
        (!isOffline || item.isAvailableOffline(cachedSongIds)) &&
            (item is SongItem || item is EpisodeItem || routeForMobileItem(item) != null)
    }

    val shouldOfferContinuePlayback =
        Settings.shared.resumeOnOpenMode == ResumeOnOpenMode.ASK && Settings.shared.pendingContinuePlayback
    var continuePlaybackPromptHandled by rememberSaveable { mutableStateOf(false) }
    var showContinuePlaybackPrompt by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(playerState.currentSong, playerState.isPlaying, shouldOfferContinuePlayback) {
        if (
            shouldOfferContinuePlayback &&
            !continuePlaybackPromptHandled &&
            playerState.currentSong != null &&
            !playerState.isPlaying
        ) {
            continuePlaybackPromptHandled = true
            showContinuePlaybackPrompt = true
        }
    }

    if (Settings.shared.blockScreenshots) {
        BlockScreenshots()
    }

    fun open(route: MobileRoute) {
        if (route is MobileRoute.ListenTogether && !Settings.shared.listenTogetherEnabled) return
        setPlayerVisible(false)
        cancelVideoLookup()
        containers.pendingPopup = null
        if (routeStack.lastOrNull()?.route != route) routeStack += MobileRouteEntry(route)
    }

    ContentUndoHintsSnackbar(snackbarHostState) { page ->
        open(
            page.settingsPage?.let { MobileRoute.Settings(initialPage = it) }
                ?: MobileRoute.ListenTogether(initialBlockedUsers = true),
        )
    }

    fun dismissKeyboard() {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    fun back() {
        cancelVideoLookup()
        dismissKeyboard()
        containers.pendingPopup = null
        if (routeStack.isNotEmpty()) routeStack.removeAt(routeStack.lastIndex)
    }

    fun selectTab(route: MobileRoute) {
        setPlayerVisible(false)
        cancelVideoLookup()
        dismissKeyboard()
        if (selectedTab == route && routeStack.isEmpty()) {
            when (route) {
                MobileRoute.Home -> {
                    scope.launch { homeListState.animateScrollToItem(0) }
                }

                MobileRoute.Search -> {
                    searchViewModel.resetSearch()
                }

                MobileRoute.Library -> {
                    libraryViewModel.refresh()
                }

                else -> {}
            }
        } else {
            containers.pendingPopup = null
            routeStack.clear()
            selectedTab = route
        }
    }

    LaunchedEffect(oauthCallbackUrls) {
        oauthCallbackUrls.collect { callback ->
            val link = resolveMobileDeepLink(callback)
            if (account.handleDiscordCallback(callback)) return@collect
            if (link != null) {
                when (link) {
                    is MobileDeepLink.Tab -> {
                        selectTab(link.route)
                        link.query?.let { query ->
                            searchViewModel.onQueryChange(query)
                            searchViewModel.searchQuery(query)
                        }
                    }

                    is MobileDeepLink.Destination -> {
                        open(link.route)
                    }

                    is MobileDeepLink.Video -> {
                        playVideo(link.id)
                    }

                    MobileDeepLink.Player -> {
                        if (routeStack.lastOrNull()?.route == MobileRoute.Wrapped) back()
                        setPlayerVisible(true)
                    }
                }
            } else {
                when (val parsed = parseYouTubeUrl(callback)) {
                    is YouTubeUrlParser.ParsedUrl.Video -> {
                        playVideo(parsed.id)
                    }

                    is YouTubeUrlParser.ParsedUrl.Playlist -> {
                        if (parsed.id.startsWith("MPSP")) {
                            open(MobileRoute.Podcast(id = parsed.id, title = ""))
                        } else {
                            open(MobileRoute.Playlist(id = parsed.id, title = ""))
                        }
                    }

                    is YouTubeUrlParser.ParsedUrl.Album -> {
                        open(MobileRoute.Album(id = parsed.id, title = ""))
                    }

                    is YouTubeUrlParser.ParsedUrl.Artist -> {
                        open(MobileRoute.Artist(id = parsed.id, name = ""))
                    }

                    null -> {
                        if (callback.contains("music.youtube.com/browse/MPSP") || callback.contains("/podcast/")) {
                            val podcastId = callback.substringAfter("browse/").substringBefore('?').substringBefore('&')
                            if (podcastId.startsWith("MPSP")) {
                                open(MobileRoute.Podcast(id = podcastId, title = ""))
                            }
                        }
                    }
                }
            }
        }
    }

    val discordSession = account.pendingSession
    LaunchedEffect(discordSession) {
        if (discordSession != null) {
            delay(120_000L.milliseconds)
            account.expire(discordSession)
        }
    }

    @Suppress("UNUSED_EXPRESSION")
    appRevision
    Settings.shared.systemInDarkTheme = systemDark
    val darkTheme = Settings.shared.getCurrentThemeIsDark()
    val pureBlack = Settings.shared.isPureBlackTheme()

    fun openItem(item: YTItem) {
        when (item) {
            is SongItem -> playbackController.play(item)
            is EpisodeItem -> playbackController.play(item.toSongItem())
            else -> routeForMobileItem(item)?.let(::open)
        }
    }

    LaunchedEffect(Unit) {
        account.restoreSession()
        GlobalYouTube.applyContentRegion(
            contentCountry = Settings.shared.contentCountry,
            contentLanguage = Settings.shared.contentLanguage,
            systemCountry = systemCountry,
            systemLanguage = systemLanguage,
        )
        playbackController.setPlaybackSpeed(Settings.shared.playbackSpeed)
        playbackController.setPlaybackPitch(Settings.shared.playbackPitch)
        GlobalYouTubeRepository.streamResolver?.prewarm()
        runCatching { UploadNotificationState.refreshOnAppOpen(GlobalYouTubeRepository.instance) }
    }

    LaunchedEffect(homeState.isLoading, homeState.sections.isEmpty()) {
        if (!homeState.isLoading && homeState.sections.isNotEmpty()) {
            libraryViewModel.refreshAfterHomeLoaded()
        }
    }

    LaunchedEffect(visibleTabRoutes) {
        if (selectedTab !in visibleTabRoutes) {
            cancelVideoLookup()
            selectedTab = visibleTabRoutes.first()
        }
    }

    val adaptiveLayout =
        currentAdaptiveLayout(
            AdaptiveFormFactor.TOUCH,
            forceBottomNavBar = Settings.shared.forceBottomNavBar,
            slimNavBar = Settings.shared.slimNavBar,
        )
    val navigationItems: List<AdaptiveNavigationItem<MobileRoute>> =
        listOf(
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Home,
                stringResource(Res.string.home),
                SnuggleIcons.Outlined.Home,
                SnuggleIcons.Filled.Home,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Search,
                stringResource(Res.string.search),
                SnuggleIcons.Outlined.Search,
                SnuggleIcons.Filled.Search,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.Library,
                stringResource(Res.string.library),
                SnuggleIcons.Outlined.LibraryMusic,
                SnuggleIcons.Filled.LibraryMusic,
            ),
            AdaptiveNavigationItem<MobileRoute>(
                MobileRoute.EasterEgg,
                stringResource(Res.string.mysterious_fourth_tab),
                SnuggleIcons.Filled.QuestionMark,
                SnuggleIcons.Filled.QuestionMark,
            ),
        ).filter { it.key in visibleTabRoutes }

    var miniPlayerBounds by remember { mutableStateOf<Rect?>(null) }
    var floatingNavBarHeight by remember { mutableStateOf(0.dp) }
    val useFloatingNavBar = Settings.shared.floatingNavBar && adaptiveLayout.navigationSuiteType.isNavigationBar
    val floatingContentInset = if (useFloatingNavBar && routeStack.isEmpty()) floatingNavBarHeight else 0.dp
    val miniPlayerHeight =
        when (Settings.shared.miniPlayerType) {
            MiniPlayerType.MODERN -> modernMiniPlayerHeight(LocalDensity.current)
            MiniPlayerType.EXPRESSIVE -> ExpressiveMiniPlayerHeight
            else -> MiniPlayerHeight
        }
    var playerSheetSettled by remember { mutableStateOf(false) }
    val playbackState = playerState
    val artworkSeedColor =
        rememberArtworkSeedColor(
            playbackState.currentSong
                ?.thumbnail
                ?.takeIf { Settings.shared.materialYouEnabled && Settings.shared.dynamicTheme },
        )
    SnuggleTheme(
        seedColor =
            resolveThemeSeedColor(
                materialYouEnabled = Settings.shared.materialYouEnabled,
                songArtworkColorsEnabled = Settings.shared.dynamicTheme,
                selectedThemeColor = Settings.shared.selectedThemeColor,
                artworkSeedColor = artworkSeedColor,
            ),
        darkTheme = darkTheme,
        pureBlack = pureBlack,
        seedFromArtwork = artworkSeedColor != null,
    ) {
        NavigationContentProvider(
            LocalNavigationContainerState provides containers,
            LocalPlaybackController provides playbackController,
            LocalContentObscured provides
                (playerState.currentSong != null && playerSheetSettled),
        ) {
            val isTopLevelRoute =
                routeStack.isEmpty() &&
                    (
                        selectedTab == MobileRoute.Home ||
                            selectedTab == MobileRoute.Library ||
                            selectedTab == MobileRoute.EasterEgg
                    )
            AdaptiveNavigationScaffold(
                layout = adaptiveLayout,
                items = navigationItems,
                selectedKey = selectedTab,
                onSelect = ::selectTab,
                navigationVisible = routeStack.isEmpty(),
                floatingNavigation = useFloatingNavBar,
                floatingSeparateKey = MobileRoute.Search.takeIf { it in visibleTabRoutes },
                onFloatingVoiceClick = { selectTab(MobileRoute.Search) },
                showFloatingPlayerAccessory = useFloatingNavBar && Settings.shared.liquidGlassEnabled && playbackState.currentSong != null && routeStack.isEmpty() && currentRoute !is MobileRoute.Settings,
                onFloatingPlayerAccessoryClick = { showPlayer = true },
                onFloatingNavigationHeightChanged = { floatingNavBarHeight = it },
                navigationSuiteType = adaptiveLayout.navigationSuiteType,
                navigationItemVerticalArrangement = Arrangement.Center,
                containerColor = MaterialTheme.colorScheme.surface,
            ) {
                Scaffold(
                    snackbarHost = {
                        Column(Modifier.fillMaxWidth()) {
                            PlaylistImportProgressCard()
                            if (!playerSheetCoversSnackbars) {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) { snackbarData ->
                                    DynamicNotificationPill(snackbarData)
                                }
                            }
                        }
                    },
                    // The floating bar already reserves the bottom system inset.
                    modifier = Modifier.consumeWindowInsets(PaddingValues(bottom = floatingContentInset)),
                    containerColor = MaterialTheme.colorScheme.surface,
                    topBar = {
                        if (isTopLevelRoute) {
                            TopAppBar(
                                title = {
                                    Text(
                                        text =
                                            when (selectedTab) {
                                                MobileRoute.Home -> {
                                                    stringResource(Res.string.home)
                                                }

                                                MobileRoute.Library -> {
                                                    stringResource(Res.string.filter_library)
                                                }

                                                MobileRoute.EasterEgg -> {
                                                    stringResource(Res.string.mysterious_fourth_tab)
                                                }

                                                else -> {
                                                    ""
                                                }
                                            },
                                        style = MaterialTheme.typography.titleLargeEmphasized,
                                    )
                                },
                                subtitle = {
                                    if (selectedTab == MobileRoute.Home && !playbackNetworkState.connected) {
                                        Text(stringResource(Res.string.offline_mode))
                                    }
                                },
                                actions = {
                                    if (Settings.shared.devtoolsUnlocked) {
                                        IconButton(
                                            onClick = { open(MobileRoute.Settings(initialPage = SettingsPageId.DEVTOOLS)) },
                                            shapes = IconButtonDefaults.shapes(),
                                        ) {
                                            Icon(
                                                SnuggleIcons.Outlined.Settings,
                                                contentDescription = stringResource(Res.string.devtools_title),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { open(MobileRoute.Settings(initialPage = SettingsPageId.DEVICE_CONNECT)) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        Icon(
                                            SnuggleIcons.Outlined.Devices,
                                            contentDescription = "Snuggle Connect",
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    if (Settings.shared.listenTogetherEnabled) {
                                        IconButton(onClick = { open(MobileRoute.ListenTogether()) }, shapes = IconButtonDefaults.shapes()) {
                                            Icon(
                                                SnuggleIcons.Outlined.Group,
                                                contentDescription = stringResource(Res.string.listen_together),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    Box {
                                        IconButton(
                                            modifier = Modifier.navigationPopupSource(),
                                            onClick = { showAccountMenu = true },
                                            shapes = IconButtonDefaults.shapes(),
                                        ) {
                                            if (authManager.isLoggedIn && authManager.accountThumbnail.isNotBlank()) {
                                                AsyncImage(
                                                    url = authManager.accountThumbnail,
                                                    modifier = Modifier.size(32.dp).clip(CircleShape),
                                                    contentDescription = stringResource(Res.string.account),
                                                )
                                            } else {
                                                Icon(
                                                    SnuggleIcons.Outlined.AccountCircle,
                                                    contentDescription = stringResource(Res.string.account),
                                                    modifier = Modifier.size(24.dp),
                                                )
                                            }
                                        }
                                        if (showAccountMenu) {
                                            AccountPopupDialog(
                                                isSignedIn = authManager.isLoggedIn,
                                                accountName = authManager.accountName,
                                                accountSubtitle =
                                                    authManager.accountChannelHandle.ifBlank { authManager.accountEmail },
                                                accountImageUrl = authManager.accountThumbnail,
                                                onDismiss = { showAccountMenu = false },
                                                onSignIn = { open(MobileRoute.Login(isSwitchingChannel = false)) },
                                                onTokenLogin = { open(MobileRoute.TokenLogin) },
                                                onSwitchChannel = { open(MobileRoute.Login(isSwitchingChannel = true)) },
                                                onNavigateToHistory = { open(MobileRoute.History) },
                                                onNavigateToStatistics = { open(MobileRoute.Statistics) },
                                                onNavigateToIntegrations = { open(MobileRoute.Integrations) },
                                                onNavigateToSettings = { open(MobileRoute.Settings()) },
                                                onLogout = { complete ->
                                                    scope.launch {
                                                        account.logout()
                                                        appRevision++
                                                        homeViewModel.refresh {}
                                                        libraryViewModel.refresh()
                                                        complete()
                                                    }
                                                },
                                                showStatistics = true,
                                                showIntegrations = true,
                                            )
                                        }
                                    }
                                },
                                colors =
                                    TopAppBarDefaults.topAppBarColors(
                                        containerColor =
                                            if (pureBlack) {
                                                Color.Black
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                            )
                        }
                    },
                    bottomBar = {
                        // The floating bar's height sits under the mini player slot; lists scroll behind both.
                        if (playbackState.currentSong == null || currentRoute == MobileRoute.Wrapped || currentRoute is MobileRoute.Settings) {
                            Spacer(Modifier.fillMaxWidth().height(floatingContentInset))
                        } else {
                            val isModernMiniPlayer = Settings.shared.miniPlayerType == MiniPlayerType.MODERN
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .then(
                                        // Without a bar below it, the mini player keeps clear of the home indicator itself.
                                        if (isModernMiniPlayer &&
                                            (routeStack.isNotEmpty() || !adaptiveLayout.navigationSuiteType.isNavigationBar)
                                        ) {
                                            Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                                        } else {
                                            Modifier
                                        },
                                    ).padding(bottom = floatingContentInset)
                                    .padding(bottom = if (isModernMiniPlayer) ModernMiniPlayerBottomSpacing else 0.dp)
                                    .onGloballyPositioned { miniPlayerBounds = it.boundsInRoot() }
                                    .height(miniPlayerHeight),
                            )
                        }
                    },
                ) { padding ->
                    val playerContentPadding =
                        if (Settings.shared.miniPlayerType == MiniPlayerType.EXPRESSIVE && playbackState.currentSong != null) {
                            minOf(miniPlayerHeight + floatingContentInset, padding.calculateBottomPadding())
                        } else {
                            minOf(floatingContentInset, padding.calculateBottomPadding())
                        }
                    val layoutDirection = LocalLayoutDirection.current
                    val routePadding =
                        PaddingValues(
                            start = padding.calculateStartPadding(layoutDirection),
                            top = padding.calculateTopPadding(),
                            end = padding.calculateEndPadding(layoutDirection),
                            bottom = padding.calculateBottomPadding() - playerContentPadding,
                        )
                    val previousRoute =
                        when {
                            routeStack.size > 1 -> routeStack[routeStack.size - 2].route
                            routeStack.size == 1 -> selectedTab
                            else -> null
                        }

                    NavigationBackHandler(enabled = showPlayer) {
                        setPlayerVisible(false)
                    }

                    NavigationBackHandler(enabled = !showPlayer && routeStack.isNotEmpty()) {
                        back()
                    }

                    @Composable
                    fun RenderRoute(
                        route: MobileRoute,
                        entry: MobileRouteEntry?,
                    ) {
                        DisposableEffect(detailStates, entry) {
                            entry?.let(detailStates::attach)
                            onDispose { entry?.let(detailStates::detach) }
                        }
                        when (route) {
                            MobileRoute.Home -> {
                                val text = homeContentText()
                                var isRefreshing by remember { mutableStateOf(false) }
                                var showFloatingActions by remember { mutableStateOf(true) }
                                val fabNestedScrollConnection =
                                    remember {
                                        object : NestedScrollConnection {
                                            override fun onPreScroll(
                                                available: Offset,
                                                source: NestedScrollSource,
                                            ): Offset {
                                                if (source == NestedScrollSource.UserInput) {
                                                    when {
                                                        available.y < -1f -> showFloatingActions = false
                                                        available.y > 1f -> showFloatingActions = true
                                                    }
                                                }
                                                return Offset.Zero
                                            }
                                        }
                                    }

                                if (homeState.showLoadingPlaceholder) {
                                    HomeLoadingPlaceholder(Modifier.fillMaxSize().padding(routePadding))
                                } else {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(routePadding)
                                                .nestedScroll(fabNestedScrollConnection),
                                    ) {
                                        val pullToRefreshState = rememberPullToRefreshState()
                                        PullToRefreshBox(
                                            isRefreshing = isRefreshing,
                                            onRefresh = {
                                                isRefreshing = true
                                                homeViewModel.refresh { isRefreshing = false }
                                            },
                                            state = pullToRefreshState,
                                            indicator = {
                                                RefreshIndicator(
                                                    state = pullToRefreshState,
                                                    isRefreshing = isRefreshing,
                                                    modifier = Modifier.align(Alignment.TopCenter),
                                                )
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            HomeContent(
                                                uiState = homeState,
                                                text = text,
                                                onItemClick = ::openItem,
                                                onLocalShelfClick = { shelf ->
                                                    open(MobileRoute.LocalShelf(shelf.pageKey, shelf.toHomeSection()))
                                                },
                                                onItemLongClick = { menuItem = it to null },
                                                onShuffleSongs = { songs ->
                                                    playbackController.shuffleQueue(songs)
                                                },
                                                onPlaySongs = { songs ->
                                                    songs.firstOrNull()?.let { playbackController.play(it, songs) }
                                                },
                                                onLibraryClick = { filter ->
                                                    filter?.let { Settings.shared.libraryFilter = it }
                                                    selectTab(MobileRoute.Library)
                                                },
                                                onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                                onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                                onPlayAlbum = ::playAlbum,
                                                currentSongId =
                                                    remember(
                                                        playbackController,
                                                    ) { derivedStateOf { playerState.currentSong?.id } },
                                                isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                                isItemEnabled = isHomeItemEnabled,
                                                contentPadding = PaddingValues(bottom = playerContentPadding),
                                                listState = homeListState,
                                                onLoadMore = homeViewModel::loadMoreSections,
                                                modifier = Modifier.fillMaxSize(),
                                                header = { _ ->
                                                    if (homeState.error != null) {
                                                        item(key = "home_error") {
                                                            Column(
                                                                Modifier.fillMaxWidth().padding(24.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                                            ) {
                                                                Text(
                                                                    homeState.error?.localizedYouTubeRequestError(
                                                                        Res.string.home_load_failed,
                                                                    )
                                                                        ?: text.homeUnavailable,
                                                                )
                                                                Button(
                                                                    onClick = { homeViewModel.refresh {} },
                                                                    shapes = ButtonDefaults.shapes(),
                                                                ) { Text(text.tryAgain) }
                                                            }
                                                        }
                                                    }
                                                    if (homeState.chips.isNotEmpty()) {
                                                        item(key = "home_chips") {
                                                            ChipShelf(
                                                                options = homeState.chips,
                                                                selectedOption = homeState.selectedChip,
                                                                onSelectionChange = homeViewModel::toggleChip,
                                                                label = { it.title },
                                                                modifier = Modifier.padding(top = MdSpacing.xs + MdSpacing.xxs),
                                                            )
                                                        }
                                                    }
                                                    item(key = "wrapped_card") {
                                                        WrappedHomeCard(
                                                            onClick = { open(MobileRoute.Wrapped) },
                                                            onDismissed = { scope.launch { snackbarHostState.showSnackbar(it) } },
                                                        )
                                                    }
                                                },
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = showFloatingActions,
                                            enter = fadeIn() + slideInVertically { it / 2 },
                                            exit = fadeOut() + slideOutVertically { it / 2 },
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(
                                                        end = 16.dp,
                                                        bottom =
                                                            padding.calculateBottomPadding() + playerContentPadding + 16.dp,
                                                    ),
                                        ) {
                                            FloatingActionButton(
                                                onClick = {
                                                    val songs = homeState.loadedHomeSongs().filter(isHomeItemEnabled)
                                                    playbackController.shuffleQueue(songs)
                                                },
                                                shape = RoundedCornerShape(16.dp),
                                            ) {
                                                Icon(
                                                    SnuggleIcons.Rounded.Shuffle,
                                                    contentDescription = stringResource(Res.string.shuffle),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            MobileRoute.Search -> {
                                val searchFocusRequester = remember { FocusRequester() }
                                LaunchedEffect(searchViewModel) {
                                    searchViewModel.refreshSearchHistory()
                                    searchFocusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                                SearchScreen(
                                    focusRequester = searchFocusRequester,
                                    itemContainer = { item, content ->
                                        if (item is SongItem) SongSwipeActions(item, onSwipeFeedback, content = content) else content()
                                    },
                                    uiState = searchState,
                                    text = searchScreenText(),
                                    onQueryChange = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.onQueryChange(query)
                                    },
                                    onSearch = { query ->
                                        cancelVideoLookup()
                                        resolveMobilePodcastBrowseLink(query)?.let { route ->
                                            open(route)
                                            return@SearchScreen
                                        }
                                        when (val parsed = parseYouTubeUrl(query)) {
                                            is YouTubeUrlParser.ParsedUrl.Video -> {
                                                playVideo(parsed.id)
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Playlist -> {
                                                if (parsed.id.startsWith("MPSP")) {
                                                    open(MobileRoute.Podcast(id = parsed.id, title = ""))
                                                } else {
                                                    open(MobileRoute.Playlist(id = parsed.id, title = ""))
                                                }
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Album -> {
                                                open(MobileRoute.Album(id = parsed.id, title = ""))
                                            }

                                            is YouTubeUrlParser.ParsedUrl.Artist -> {
                                                open(MobileRoute.Artist(id = parsed.id, name = ""))
                                            }

                                            null -> {
                                                searchViewModel.searchQuery(query)
                                            }
                                        }
                                    },
                                    onBack = {
                                        cancelVideoLookup()
                                        searchViewModel.resetSearch()
                                    },
                                    onItemClick = { item ->
                                        if (item is SongItem) searchViewModel.addPlayedSearchSong(item)
                                        openItem(item)
                                    },
                                    onItemLongClick = { menuItem = it to null },
                                    onSongSave = { playlistWorkflow.select(it) },
                                    onHistoryItemClick = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.searchFromHistory(query)
                                    },
                                    onHistoryItemInsert = { query ->
                                        cancelVideoLookup()
                                        searchViewModel.onQueryChange(query)
                                        searchFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    },
                                    onClearHistory = searchViewModel::clearSearchHistory,
                                    onFilterSelected = { filter ->
                                        cancelVideoLookup()
                                        if (filter == null) {
                                            searchViewModel.clearFilter()
                                        } else {
                                            searchViewModel.searchFiltered(filter)
                                        }
                                    },
                                    onLoadMore = searchViewModel::loadMoreFilteredResults,
                                    onRetryLoadMore = searchViewModel::retryLoadMoreFilteredResults,
                                    onRemoveHistoryItem = searchViewModel::removeSearchHistoryItem,
                                    onRemoveRecentItem = searchViewModel::removeRecentPlayedSearchSong,
                                    onClearRecentItems = searchViewModel::clearRecentPlayedSearchSongs,
                                    currentSongId = playerState.currentSong?.id,
                                    isPlaying = playerState.isPlaying,
                                    onAlbumPlay = ::playAlbum,
                                    contentPadding = PaddingValues(bottom = playerContentPadding),
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.Library -> {
                                MobileLibrary(
                                    bottomContentPadding = playerContentPadding,
                                    database = database,
                                    viewModel = libraryViewModel,
                                    playbackController = playbackController,
                                    guestPlaybackLocked = isListenTogetherGuest,
                                    onSwipeFeedback = onSwipeFeedback,
                                    onItemClick = ::openItem,
                                    onItemLongClick = { menuItem = it to null },
                                    onAutoPlaylistClick = { type, title -> open(MobileRoute.SongCollection(type, title)) },
                                    onCreatePlaylist = playlistWorkflow::showCreate,
                                    onPlayAlbum = ::playAlbum,
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.EasterEgg -> {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(padding),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.mysterious_fourth_tab_description),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(32.dp),
                                    )
                                }
                            }

                            MobileRoute.History -> {
                                MobileHistoryScreen(
                                    bottomContentPadding = playerContentPadding,
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    formatMonth = formatHistoryMonth,
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            MobileRoute.Wrapped -> {
                                WrappedScreen(
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onExport = onExportStatistics,
                                    exportLabel = stringResource(Res.string.share),
                                    bottomContentPadding = playerContentPadding,
                                    showBackButton = true,
                                    onHomeCardRetired = { scope.launch { snackbarHostState.showSnackbar(it) } },
                                )
                            }

                            MobileRoute.Statistics -> {
                                MobileStatisticsScreen(
                                    onError = onSwipeFeedback,
                                    bottomContentPadding = playerContentPadding,
                                    onExport = onExportStatistics,
                                    onItemMenu = { menuItem = it to null },
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onBrowse = { open(MobileRoute.Browse(it)) },
                                    onAlbumClick = { id, title -> open(MobileRoute.Album(id, title)) },
                                    onArtistClick = { id, name -> open(MobileRoute.Artist(id, name)) },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                    onOpenWrapped = { open(MobileRoute.Wrapped) },
                                )
                            }

                            is MobileRoute.ListenTogether -> {
                                MobileListenTogetherScreen(
                                    manager = listenTogetherManager,
                                    initialRoomCode = route.initialRoomCode,
                                    initialBlockedUsers = route.initialBlockedUsers,
                                    onBack = ::back,
                                    onCopyText = { _, text -> scope.launch { clipboard.setText(text) } },
                                    onShareText = playerServices::shareText,
                                    onMessage = onSwipeFeedback,
                                    bottomInset = padding.calculateBottomPadding(),
                                )
                            }

                            MobileRoute.Integrations -> {
                                androidx.compose.material3.Scaffold(
                                    topBar = {
                                        androidx.compose.material3.TopAppBar(
                                            title = { androidx.compose.material3.Text("Extensions") },
                                            navigationIcon = {
                                                androidx.compose.material3.IconButton(onClick = ::back) {
                                                    androidx.compose.material3.Icon(
                                                        SnuggleIcons.AutoMirrored.Filled.ArrowBack,
                                                        contentDescription = "Back",
                                                    )
                                                }
                                            },
                                        )
                                    },
                                ) { innerPadding ->
                                    com.snuggle.shared.ui.settings.SnuggleExtensionsScreen(
                                        modifier = Modifier.padding(innerPadding).padding(bottom = padding.calculateBottomPadding()),
                                    )
                                }
                            }

                            is MobileRoute.Settings -> {
                                val iconError = stringResource(Res.string.error_unknown)
                                val appIcons = rememberIosAppIconActions { onSwipeFeedback(iconError) }
                                val systemDefaultLabel = stringResource(Res.string.app_language_system)
                                val deviceLanguageLabel = stringResource(Res.string.device_language)
                                val languageChoices =
                                    remember(contentLanguageChoices, systemDefaultLabel) {
                                        listOf(SettingsChoice(GlobalYouTube.SYSTEM, systemDefaultLabel)) + contentLanguageChoices
                                    }
                                val countryChoices =
                                    remember(contentCountryChoices, systemDefaultLabel) {
                                        listOf(SettingsChoice(GlobalYouTube.SYSTEM, systemDefaultLabel)) + contentCountryChoices
                                    }
                                val lyricsLanguageChoices =
                                    remember(languageChoices, deviceLanguageLabel) {
                                        listOf(SettingsChoice("device", deviceLanguageLabel)) + languageChoices.drop(1)
                                    }
                                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                                val initialSnuggleRoute =
                                    when (route.initialPage) {
                                        SettingsPageId.ABOUT -> SnuggleSettingsRoute.ABOUT
                                        SettingsPageId.APPEARANCE -> SnuggleSettingsRoute.APPEARANCE
                                        SettingsPageId.PLAYER -> SnuggleSettingsRoute.PLAYER
                                        SettingsPageId.CONTENT -> SnuggleSettingsRoute.CONTENT
                                        SettingsPageId.STORAGE -> SnuggleSettingsRoute.STORAGE
                                        SettingsPageId.BACKUP_RESTORE -> SnuggleSettingsRoute.BACKUP_RESTORE
                                        SettingsPageId.EQUALIZER -> SnuggleSettingsRoute.EQUALIZER
                                        SettingsPageId.PLAYBACK_LOGS -> SnuggleSettingsRoute.PLAYBACK_LOGS
                                        SettingsPageId.SERVICE_UPTIME -> SnuggleSettingsRoute.SERVICE_UPTIME
                                        else -> SnuggleSettingsRoute.ROOT
                                    }
                                SnuggleSettingsNavHost(
                                    host =
                                        SnuggleSettingsHost(
                                            platform = SettingsPlatform.IOS,
                                            onClose = ::back,
                                            isLoggedIn = Settings.shared.accountName.isNotBlank() || Settings.shared.dataSyncId.isNotBlank(),
                                            accountName = Settings.shared.accountName,
                                            accountEmail = Settings.shared.accountEmail,
                                            accountHandle = Settings.shared.accountChannelHandle,
                                            accountAvatarUrl = Settings.shared.accountThumbnail.ifBlank { null },
                                            onOpenAccountLogin = { open(MobileRoute.Login(isSwitchingChannel = false)) },
                                            onLogoutAccount = {},
                                            onOpenWrapped = { open(MobileRoute.Wrapped) },
                                            onOpenListeningSummary = { open(MobileRoute.Statistics) },
                                            onOpenListenTogether = { open(MobileRoute.ListenTogether()) },
                                            onOpenDeviceConnect = { open(MobileRoute.Integrations) },
                                            isAudioProcessingAvailable = playerState.isAudioProcessingAvailable,
                                            hostChoices =
                                                mapOf(
                                                    SettingsHostChoice.CONTENT_LANGUAGE to languageChoices,
                                                    SettingsHostChoice.CONTENT_COUNTRY to countryChoices,
                                                    SettingsHostChoice.APP_LANGUAGE to
                                                        listOf(
                                                            SettingsChoice(
                                                                GlobalYouTube.SYSTEM,
                                                                stringResource(Res.string.app_language_system),
                                                            ),
                                                        ) + appLanguageChoices,
                                                    SettingsHostChoice.LYRICS_TARGET_LANGUAGE to lyricsLanguageChoices,
                                                ),
                                            onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } },
                                            onRegionChanged = {
                                                GlobalYouTube.applyContentRegion(
                                                    Settings.shared.contentCountry,
                                                    Settings.shared.contentLanguage,
                                                    systemCountry,
                                                    systemLanguage,
                                                )
                                                homeViewModel.refresh {}
                                                libraryViewModel.refresh()
                                            },
                                            onSettingChanged = { effect, value ->
                                                if (effect == SettingsChangeEffect.SENTRY) Settings.shared.sentryEnabled = value ?: false
                                                appRevision++
                                                if (effect == SettingsChangeEffect.CONTENT) {
                                                    GlobalYouTube.applyContentRegion(
                                                        Settings.shared.contentCountry,
                                                        Settings.shared.contentLanguage,
                                                        systemCountry,
                                                        systemLanguage,
                                                    )
                                                    homeViewModel.refresh {}
                                                    libraryViewModel.refresh()
                                                }
                                            },
                                        ),
                                    initialRoute = initialSnuggleRoute,
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(bottom = padding.calculateBottomPadding())
                                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                                )
                            }

                            is MobileRoute.Login -> {
                                loginContent(
                                    route.isSwitchingChannel,
                                    ::back,
                                    {
                                        back()
                                        appRevision++
                                        homeViewModel.refresh {}
                                        libraryViewModel.refresh()
                                    },
                                    {
                                        back()
                                        open(MobileRoute.TokenLogin)
                                    },
                                )
                            }

                            MobileRoute.TokenLogin -> {
                                TokenLoginScreen(
                                    onNavigateBack = {
                                        back()
                                        homeViewModel.refresh {}
                                        libraryViewModel.refresh()
                                    },
                                    bottomContentPadding = padding.calculateBottomPadding(),
                                )
                            }

                            MobileRoute.About -> {
                                AboutScreen(
                                    logo = painterResource(Res.drawable.logo),
                                    appName = stringResource(Res.string.app_name),
                                    onNavigateBack = ::back,
                                    bottomInset = padding.calculateBottomPadding(),
                                    onDevtoolsUnlocked = {
                                        Settings.shared.devtoolsUnlocked = true
                                        appRevision++
                                    },
                                    onPlayFavoriteSong = ::playVideo,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            is MobileRoute.Browse -> {
                                MobileBrowseScreen(
                                    bottomContentPadding = playerContentPadding,
                                    model =
                                        remember(
                                            detailStates,
                                            entry,
                                        ) { detailStates.entry(checkNotNull(entry)).browse(route.destination) },
                                    destination = route.destination,
                                    currentSongId = remember(playbackController) { derivedStateOf { playerState.currentSong?.id } },
                                    isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                    onBack = ::back,
                                    onItemClick = { item, queue ->
                                        when (item) {
                                            is SongItem -> playbackController.play(item, queue)
                                            is EpisodeItem -> playbackController.play(item.toSongItem(), queue)
                                            else -> openItem(item)
                                        }
                                    },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.LocalShelf -> {
                                MobileLocalShelfScreen(
                                    bottomContentPadding = playerContentPadding,
                                    model = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)).shelf(route.section) },
                                    title = route.section.title,
                                    currentSongId = remember(playbackController) { derivedStateOf { playerState.currentSong?.id } },
                                    isPlaying = remember(playbackController) { derivedStateOf { playerState.isPlaying } },
                                    isItemEnabled = isHomeItemEnabled,
                                    onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                    onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                    onAlbumPlay = ::playAlbum,
                                    onBack = ::back,
                                    onItemClick = { item, queue ->
                                        when (item) {
                                            is SongItem -> playbackController.play(item, queue)
                                            is EpisodeItem -> playbackController.play(item.toSongItem(), queue)
                                            else -> openItem(item)
                                        }
                                    },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.SongCollection -> {
                                MobileSongCollectionScreen(
                                    bottomContentPadding = playerContentPadding,
                                    onDownload = downloadSongs,
                                    onRemoveDownloads = removeDownloads,
                                    onAddToPlaylist = playlistWorkflow::select,
                                    onSwipeFeedback = onSwipeFeedback,
                                    type = route.type,
                                    title = route.title,
                                    localPlaylistId = route.localPlaylistId,
                                    database = database,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onMoreOptions = { menuItem = it to null },
                                    onSongMenu = { song, remove, removeLabel ->
                                        menuItem = song to remove
                                        menuRemoveLabel = removeLabel
                                    },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }

                            is MobileRoute.Album -> {
                                MobileAlbumScreen(
                                    bottomContentPadding = playerContentPadding,
                                    loader = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)).album(route.id) },
                                    onSwipeFeedback = onSwipeFeedback,
                                    onDownload = downloadSongs,
                                    onAddToPlaylist = playlistWorkflow::select,
                                    albumId = route.id,
                                    fallbackTitle = route.title,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                    onAlbumClick = { open(MobileRoute.Album(it, "")) },
                                    onMoreOptions = { menuItem = it to null },
                                    onSongMenu = { menuItem = it to null },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                    downloadedSongIds = downloadedSongIds,
                                )
                            }

                            is MobileRoute.Artist -> {
                                val detail = remember(detailStates, entry) { detailStates.entry(checkNotNull(entry)) }
                                MobileArtistScreen(
                                    loader = remember(detail) { detail.artist(route.id, database) },
                                    database = database,
                                    subscription = detail.subscription,
                                    onError = onSwipeFeedback,
                                    onAbout = { artist, titles -> open(MobileRoute.AboutArtist(artist, titles)) },
                                    artistId = route.id,
                                    fallbackTitle = route.name,
                                    playbackController = playbackController,
                                    onBack = ::back,
                                    onItemClick = ::openItem,
                                    onSongMenu = { menuItem = it to null },
                                    onBrowse = { open(MobileRoute.Browse(it)) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            is MobileRoute.AboutArtist -> {
                                Box(Modifier.fillMaxSize().padding(routePadding)) {
                                    MobileAboutArtistScreen(route, onBack = ::back, bottomContentPadding = playerContentPadding)
                                }
                            }

                            is MobileRoute.Playlist -> {
                                if (route.id.startsWith("MPSP")) {
                                    MobilePodcastScreen(
                                        bottomContentPadding = playerContentPadding,
                                        podcastId = route.id,
                                        fallbackTitle = route.title,
                                        database = database,
                                        playbackController = playbackController,
                                        onSaveError = onSwipeFeedback,
                                        onBack = ::back,
                                        onShare = { scope.launch { clipboard.setText(it) } },
                                        onSongMenu = { menuItem = it to null },
                                        onChannelClick = { open(MobileRoute.Artist(it, "")) },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                } else if (route.id.isLikedMusicPlaylistId()) {
                                    MobileSongCollectionScreen(
                                        bottomContentPadding = playerContentPadding,
                                        onDownload = downloadSongs,
                                        onRemoveDownloads = removeDownloads,
                                        onAddToPlaylist = playlistWorkflow::select,
                                        onSwipeFeedback = onSwipeFeedback,
                                        type = "liked",
                                        title = route.title.ifBlank { likedSongsName },
                                        localPlaylistId = null,
                                        database = database,
                                        playbackController = playbackController,
                                        onBack = ::back,
                                        onMoreOptions = { menuItem = it to null },
                                        onSongMenu = { song, remove, removeLabel ->
                                            menuItem = song to remove
                                            menuRemoveLabel = removeLabel
                                        },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                } else {
                                    MobilePlaylistScreen(
                                        bottomContentPadding = playerContentPadding,
                                        onDownload = downloadSongs,
                                        onAddToPlaylist = playlistWorkflow::select,
                                        database = database,
                                        onSwipeFeedback = onSwipeFeedback,
                                        playlistId = route.id,
                                        fallbackTitle = route.title,
                                        playbackController = playbackController,
                                        onBack = ::back,
                                        onArtistClick = { open(MobileRoute.Artist(it, "")) },
                                        onMoreOptions = { menuItem = it to null },
                                        onEdit = { playlistEditor.show(it, deleting = false) },
                                        onSongMenu = { menuItem = it to null },
                                        modifier = Modifier.fillMaxSize().padding(routePadding),
                                    )
                                }
                            }

                            is MobileRoute.Podcast -> {
                                MobilePodcastScreen(
                                    bottomContentPadding = playerContentPadding,
                                    podcastId = route.id,
                                    fallbackTitle = route.title,
                                    database = database,
                                    playbackController = playbackController,
                                    onSaveError = onSwipeFeedback,
                                    onBack = ::back,
                                    onShare = { scope.launch { clipboard.setText(it) } },
                                    onSongMenu = { menuItem = it to null },
                                    onChannelClick = { open(MobileRoute.Artist(it, "")) },
                                    modifier = Modifier.fillMaxSize().padding(routePadding),
                                )
                            }
                        }
                    }

                    SwipeBackLayout(
                        enabled = routeStack.isNotEmpty(),
                        onBack = ::back,
                        previousContent = { Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) },
                    ) {
                        val navigationMotion = rememberNavigationMotion()
                        NavSharedTransitionLayout {
                            AnimatedContent(
                                targetState = Triple(routeStack.size, routeStack.lastOrNull(), currentRoute),
                                transitionSpec = { navigationMotion.transition() },
                                label = "mobileNavigation",
                            ) { (_, entry, route) ->
                                NavigationDestination(route.motionScreen, this) { RenderRoute(route, entry) }
                            }
                        }
                    }
                }
            }

            PopupContent(menuItem) { (item, removeFromPlaylist) ->
                MobileItemMenu(
                    item = item,
                    onShowSongDetails = { detailsSong = it },
                    onError = onSwipeFeedback,
                    removeFromPlaylist = removeFromPlaylist,
                    removeLabel = menuRemoveLabel,
                    onRenamePlaylist = { playlistEditor.show(it, deleting = false) },
                    onDeletePlaylist = { playlistEditor.show(it, deleting = true) },
                    database = database,
                    playbackController = playbackController,
                    playerSession = playerSession,
                    listenTogetherManager = listenTogetherManager,
                    downloadedSongIds = downloadedSongIds,
                    onDownloadSong = { song -> downloadSongs(listOf(song)) },
                    onRemoveDownloads = removeDownloads,
                    onDownloadSongs = downloadSongs,
                    onDownloadPlaylist = { id -> reportDownloads(Res.plurals.queued_downloads) { onDownloadPlaylist(id) } },
                    onRemovePlaylistDownloads = { id, ids ->
                        reportDownloads(Res.plurals.removed_downloads) { onRemovePlaylistDownloads(id, ids) }
                    },
                    onDismiss = {
                        menuItem = null
                        menuRemoveLabel = null
                    },
                    onAddToPlaylist = playlistWorkflow::select,
                    onOpenItem = ::openItem,
                    onOpenArtist = { open(MobileRoute.Artist(it, "")) },
                    onOpenAlbum = { id, title -> open(MobileRoute.Album(id, title)) },
                    onCopyText = { text -> scope.launch { clipboard.setText(text) } },
                    onShareText = playerServices::shareText,
                    scope = scope,
                )
            }

            PopupContent(detailsSong) { song ->
                val state by playbackController.state.collectAsState()
                MobileSongDetailsSheet(
                    state = state,
                    song = song,
                    database = database,
                    onDismiss = { detailsSong = null },
                )
            }
            MobilePlaylistEditDialog(playlistEditor)

            PopupContent(videoLookup.failedVideoId) { videoId ->
                AlertDialog(
                    onDismissRequest = videoLookup::dismissFailure,
                    title = { Text(stringResource(Res.string.error)) },
                    text = { Text(stringResource(Res.string.playback_error_unable_to_play_link)) },
                    confirmButton = {
                        TextButton(
                            onClick = { playVideo(videoId) },
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.retry)) }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = videoLookup::dismissFailure,
                            shapes = ButtonDefaults.shapes(),
                        ) { Text(stringResource(Res.string.cancel)) }
                    },
                )
            }

            if (playlistWorkflow.song != null || playlistWorkflow.creating || playlistWorkflow.duplicate != null) {
                MobilePlaylistActions(playlistWorkflow, database)
            }

            YouTubeSyncSnackbar(snackbarHostState)
            PopupVisibility(visible = YouTubeSessionState.showExpiredSessionNotice.collectAsState().value) {
                AlertDialog(
                    onDismissRequest = YouTubeSessionState::dismissExpiredSessionNotice,
                    title = { Text(stringResource(Res.string.youtube_session_expired_title)) },
                    text = { Text(stringResource(Res.string.youtube_session_expired_message)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                YouTubeSessionState.dismissExpiredSessionNotice()
                                open(MobileRoute.Login(isSwitchingChannel = false))
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_login))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = YouTubeSessionState::dismissExpiredSessionNotice, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }
            PopupVisibility(
                visible =
                    ScrobbleSessions.showLastFmExpiredNotice.collectAsState().value &&
                        !YouTubeSessionState.showExpiredSessionNotice.collectAsState().value,
            ) {
                AlertDialog(
                    onDismissRequest = ScrobbleSessions::dismissLastFmExpiredNotice,
                    title = { Text(stringResource(Res.string.lastfm_session_expired_title)) },
                    text = { Text(stringResource(Res.string.lastfm_session_expired_description)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                ScrobbleSessions.dismissLastFmExpiredNotice()
                                open(MobileRoute.Settings(initialPage = SettingsPageId.LAST_FM))
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_login))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = ScrobbleSessions::dismissLastFmExpiredNotice, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }

            SupportPrompt()

            PopupVisibility(visible = showContinuePlaybackPrompt) {
                AlertDialog(
                    onDismissRequest = {
                        Settings.shared.pendingContinuePlayback = false
                        showContinuePlaybackPrompt = false
                    },
                    title = { Text(stringResource(Res.string.continue_playback_title)) },
                    text = {
                        Text(
                            stringResource(
                                Res.string.continue_playback_message,
                                playerState.currentSong?.title.orEmpty(),
                            ),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                Settings.shared.pendingContinuePlayback = false
                                showContinuePlaybackPrompt = false
                                if (!playerState.isPlaying) {
                                    playbackController.togglePlayPause()
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.play))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                Settings.shared.pendingContinuePlayback = false
                                showContinuePlaybackPrompt = false
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(stringResource(Res.string.action_not_now))
                        }
                    },
                )
            }

            if (playbackState.currentSong != null && miniPlayerBounds != null && currentRoute != MobileRoute.Wrapped && currentRoute !is MobileRoute.Settings && currentRoute != MobileRoute.Integrations) {
                var playerRootOffset by remember { mutableStateOf(Offset.Zero) }
                BoxWithConstraints(
                    Modifier.fillMaxSize().onGloballyPositioned { playerRootOffset = it.positionInRoot() },
                ) {
                    val density = LocalDensity.current
                    val playerWidth = maxWidth
                    val useDockedFloatingMiniPlayer = useFloatingNavBar && Settings.shared.liquidGlassEnabled && routeStack.isEmpty()
                    val collapsedBounds = miniPlayerBounds!!
                    val collapsedBound =
                        if (useDockedFloatingMiniPlayer) {
                            0.dp
                        } else {
                            maxHeight - with(density) { (collapsedBounds.top - playerRootOffset.y).toDp() }
                        }
                    val collapsedLeft = with(density) { (collapsedBounds.left - playerRootOffset.x).toDp() }.coerceIn(0.dp, playerWidth)
                    val collapsedRight =
                        (playerWidth - with(density) { (collapsedBounds.right - playerRootOffset.x).toDp() }).coerceIn(0.dp, playerWidth)
                    val sheetState =
                        rememberBottomSheetState(
                            dismissedBound = 0.dp,
                            collapsedBound = collapsedBound.coerceIn(0.dp, maxHeight),
                            expandedBound = maxHeight,
                            initialAnchor = COLLAPSED_ANCHOR,
                        )
                    LaunchedEffect(sheetState) {
                        snapshotFlow { sheetState.targetAnchor }.drop(1).collect { anchor ->
                            showPlayer = anchor == EXPANDED_ANCHOR
                        }
                    }
                    LaunchedEffect(showPlayer) {
                        if (showPlayer && sheetState.targetAnchor != EXPANDED_ANCHOR) {
                            sheetState.expandSoft()
                        } else if (!showPlayer && sheetState.targetAnchor != COLLAPSED_ANCHOR) {
                            sheetState.collapseSoft()
                        }
                    }
                    SideEffect { playerSheetSettled = sheetState.isSettledExpanded }
                    DisposableEffect(Unit) {
                        onDispose {
                            playerSheetSettled = false
                            playerSheetCoversSnackbars = false
                        }
                    }
                    val playerPlatform =
                        remember(
                            database,
                            downloadSongs,
                            removeDownloads,
                            listenTogetherManager,
                            touchExplorationEnabled,
                            lyricsShareAction,
                        ) {
                            MobilePlayerPlatform(
                                database,
                                downloadSongs,
                                removeDownloads,
                                playlistWorkflow::select,
                                listenTogetherManager,
                                touchExplorationEnabled,
                                lyricsShareAction,
                            )
                        }
                    val playerUiState by playerViewModel.uiState.collectAsState()
                    val expandedPlayerVisible by remember(sheetState) {
                        derivedStateOf { sheetState.progress > 0f && !sheetState.isCollapsed }
                    }
                    SideEffect { playerSheetCoversSnackbars = expandedPlayerVisible }
                    IosPlayerVisibilityEffect(
                        expandedPlayerVisible = expandedPlayerVisible,
                        lyricsVisible = playerUiState.isLyricsVisible,
                        lyricsFullscreenVisible = playerUiState.isLyricsVisible && playerUiState.isLyricsExpanded,
                        isPlaying = playerUiState.isPlaying,
                    )
                    CompositionLocalProvider(
                        LocalContentObscured provides false,
                        LocalPlayerSession provides playerSession,
                        LocalPlayerPlatform provides playerPlatform,
                    ) {
                        BottomSheet(
                            state = sheetState,
                            modifier =
                                Modifier.drawWithContent {
                                    val bottom =
                                        if (sheetState.progress <= 0f) {
                                            collapsedBounds.bottom - playerRootOffset.y
                                        } else {
                                            size.height
                                        }
                                    clipRect(bottom = bottom.coerceIn(0f, size.height)) {
                                        this@drawWithContent.drawContent()
                                    }
                                },
                            collapsedHeaderHeight = miniPlayerHeight,
                            isCollapsedContentClickable = false,
                            preserveContentWhenCollapsed = true,
                            morphCollapsedContainer = true,
                            collapsedContent = {
                                val glassConfig = LocalGlassEffectConfig.current
                                val useGlass = glassConfig.isEnabledFor(GlassComponent.MINI_PLAYER)
                                val contentColor =
                                    if (glassConfig.textColor.isSpecified) {
                                        glassConfig.textColor
                                    } else if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
                                        Color.Black
                                    } else {
                                        Color.White
                                    }
                                val pillModifier =
                                    if (useGlass) {
                                        Modifier.snuggleLiquidGlass(
                                            config = glassConfig,
                                            shape = RoundedCornerShape(percent = 50),
                                        )
                                    } else {
                                        Modifier
                                            .clip(RoundedCornerShape(percent = 50))
                                            .background(
                                                if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                RoundedCornerShape(percent = 50),
                                            )
                                    }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .absolutePadding(
                                                left = collapsedLeft,
                                                right = collapsedRight,
                                            ).padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    SnuggleFloatingMiniPlayer(
                                        isInline = false,
                                        contentColor = contentColor,
                                        onClick = { setPlayerVisible(true) },
                                        modifier = Modifier.fillMaxWidth().then(pillModifier),
                                    )
                                }
                            },
                        ) {
                            PlayerScreen(
                                viewModel = playerViewModel,
                                bottomSheetState = sheetState,
                                onClose = { setPlayerVisible(false) },
                                onNavigateToListenTogether = {
                                    showPlayer = false
                                    open(MobileRoute.ListenTogether())
                                },
                                onNavigateToArtist = { artistId ->
                                    showPlayer = false
                                    open(
                                        MobileRoute.Artist(
                                            artistId,
                                            playerState.currentSong
                                                ?.artists
                                                ?.firstOrNull { it.id == artistId }
                                                ?.name ?: "",
                                        ),
                                    )
                                },
                                onNavigateToAlbum = { albumId ->
                                    showPlayer = false
                                    open(
                                        MobileRoute.Album(
                                            albumId,
                                            playerState.currentSong?.album?.name ?: (playerState.currentSong?.title ?: ""),
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    if (expandedPlayerVisible) {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .windowInsetsPadding(
                                        WindowInsets.statusBars.union(
                                            WindowInsets.displayCutout.only(WindowInsetsSides.Top),
                                        ),
                                    ).padding(top = 12.dp, start = 16.dp, end = 16.dp)
                                    .zIndex(100f),
                        ) { snackbarData ->
                            DynamicNotificationPill(snackbarData)
                        }
                    }
                }
            }
        }
    }
}
