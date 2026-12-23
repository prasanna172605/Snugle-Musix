package snuggle.musix.aberrant

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.coroutineScope
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import snuggle.musix.aberrant.utils.HapticType
import snuggle.musix.aberrant.utils.rememberHapticHelper
import com.music.innertube.YouTube
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import snuggle.musix.aberrant.ai.AiRecommendationHelper
import snuggle.musix.aberrant.constants.*
import snuggle.musix.aberrant.constants.AiRecommendationsKey
import snuggle.musix.aberrant.constants.AlbumArtThemeRecoloringKey
import snuggle.musix.aberrant.constants.AppBarHeight
import snuggle.musix.aberrant.constants.AppLanguageKey
import snuggle.musix.aberrant.constants.CollapseNavBarOnScrollKey
import snuggle.musix.aberrant.constants.DarkModeKey
import snuggle.musix.aberrant.constants.DefaultOpenTabKey
import snuggle.musix.aberrant.constants.DisableScreenshotKey
import snuggle.musix.aberrant.constants.EnableHighRefreshRateKey
import snuggle.musix.aberrant.constants.FloatingToolbarBottomPadding
import snuggle.musix.aberrant.constants.FloatingToolbarHorizontalPadding
import snuggle.musix.aberrant.constants.IsMonochromeThemeKey
import snuggle.musix.aberrant.constants.LastAiRecommendationUpdateDayKey
import snuggle.musix.aberrant.constants.LiquidGlassBlurRadiusKey
import snuggle.musix.aberrant.constants.LiquidGlassChromaticAberrationKey
import snuggle.musix.aberrant.constants.LiquidGlassDepthEffectKey
import snuggle.musix.aberrant.constants.LiquidGlassGlobalEnabledKey
import snuggle.musix.aberrant.constants.LiquidGlassLensAmountKey
import snuggle.musix.aberrant.constants.LiquidGlassLensHeightKey
import snuggle.musix.aberrant.constants.LiquidGlassMiniPlayerEnabledKey
import snuggle.musix.aberrant.constants.LiquidGlassNavBarEnabledKey
import snuggle.musix.aberrant.constants.LiquidGlassPlayerEnabledKey
import snuggle.musix.aberrant.constants.LiquidGlassSurfaceOpacityKey
import snuggle.musix.aberrant.constants.LiquidGlassSurfaceTintColorKey
import snuggle.musix.aberrant.constants.LiquidGlassTextColorKey
import snuggle.musix.aberrant.constants.LiquidGlassVibrancyKey
import snuggle.musix.aberrant.constants.ListenTogetherInTopBarKey
import snuggle.musix.aberrant.constants.ListenTogetherUsernameKey
import snuggle.musix.aberrant.constants.MiniPlayerBottomSpacing
import snuggle.musix.aberrant.constants.MiniPlayerHeight
import snuggle.musix.aberrant.constants.NavigationBarAnimationSpec
import snuggle.musix.aberrant.constants.NavigationBarHeight
import snuggle.musix.aberrant.constants.PauseListenHistoryKey
import snuggle.musix.aberrant.constants.PauseSearchHistoryKey
import snuggle.musix.aberrant.constants.PureBlackKey
import snuggle.musix.aberrant.constants.SYSTEM_DEFAULT
import snuggle.musix.aberrant.constants.SelectedThemeColorKey
import snuggle.musix.aberrant.constants.StopMusicOnTaskClearKey
import snuggle.musix.aberrant.constants.UseFloatingNavBarKey
import snuggle.musix.aberrant.constants.UseNewMiniPlayerDesignKey
import snuggle.musix.aberrant.db.MusicDatabase
import snuggle.musix.aberrant.db.entities.SearchHistory
import snuggle.musix.aberrant.snugglemusix.AudioDeviceBottomSheet
import snuggle.musix.aberrant.snugglemusix.UpdateNotificationHelper
import snuggle.musix.aberrant.snugglemusix.updater.checkForUpdate
import snuggle.musix.aberrant.snugglemusix.updater.getAutoUpdateCheckSetting
import snuggle.musix.aberrant.snugglemusix.updater.getUpdateNotificationsSetting
import snuggle.musix.aberrant.snugglemusix.updater.saveUpdateAvailableState
import snuggle.musix.aberrant.extensions.toEnum
import snuggle.musix.aberrant.models.toMediaMetadata
import snuggle.musix.aberrant.playback.DownloadUtil
import snuggle.musix.aberrant.playback.MusicService
import snuggle.musix.aberrant.playback.MusicService.MusicBinder
import snuggle.musix.aberrant.playback.PlayerConnection
import snuggle.musix.aberrant.playback.queues.ListQueue
import snuggle.musix.aberrant.playback.queues.YouTubeQueue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import snuggle.musix.aberrant.ui.component.*
import snuggle.musix.aberrant.ui.component.AppFloatingNavBar
import snuggle.musix.aberrant.ui.component.GlassEffectConfig
import snuggle.musix.aberrant.ui.component.LocalAppBackdrop
import snuggle.musix.aberrant.ui.component.LocalMenuBackdrop
import snuggle.musix.aberrant.ui.component.LocalGlassEffectConfig
import snuggle.musix.aberrant.ui.component.RingtoneProgressDialog
import snuggle.musix.aberrant.ui.component.RingtoneTrimmerDialog
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import snuggle.musix.aberrant.ui.component.backdrop.backdrops.layerBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.backdrops.rememberLayerBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.drawBackdrop
import snuggle.musix.aberrant.ui.component.backdrop.effects.blur
import snuggle.musix.aberrant.ui.component.backdrop.effects.vibrancy
import snuggle.musix.aberrant.ui.component.floatingtabbar.rememberFloatingTabBarScrollConnection
import snuggle.musix.aberrant.ui.component.shimmer.getShimmerTheme
import snuggle.musix.aberrant.ui.menu.YouTubeSongMenu
import snuggle.musix.aberrant.ui.player.BottomSheetPlayer
import snuggle.musix.aberrant.ui.screens.Screens
import snuggle.musix.aberrant.ui.screens.SettingDialoge
import snuggle.musix.aberrant.ui.screens.WelcomeDialog
import snuggle.musix.aberrant.ui.screens.navigationBuilder
import snuggle.musix.aberrant.ui.settings.DarkMode
import snuggle.musix.aberrant.ui.settings.NavigationTab
import snuggle.musix.aberrant.ui.settings.RingtoneViewModel
import snuggle.musix.aberrant.ui.theme.ColorSaver
import snuggle.musix.aberrant.ui.theme.DefaultThemeColor
import snuggle.musix.aberrant.ui.theme.NothingRed
import snuggle.musix.aberrant.ui.theme.NothingTextStyles
import snuggle.musix.aberrant.ui.theme.snuggleMusixTheme
import snuggle.musix.aberrant.ui.theme.extractThemeColor
import snuggle.musix.aberrant.ui.theme.isNothingTheme
import snuggle.musix.aberrant.ui.theme.nothing
import snuggle.musix.aberrant.ui.utils.appBarScrollBehavior
import snuggle.musix.aberrant.ui.utils.resetHeightOffset
import snuggle.musix.aberrant.utils.SyncUtils
import snuggle.musix.aberrant.utils.dataStore
import snuggle.musix.aberrant.utils.get
import snuggle.musix.aberrant.utils.onlinePlaylistRoute
import snuggle.musix.aberrant.utils.rememberEnumPreference
import snuggle.musix.aberrant.utils.rememberPreference
import snuggle.musix.aberrant.utils.reportException
import snuggle.musix.aberrant.utils.setAppLocale
import snuggle.musix.aberrant.utils.validOnlinePlaylistId
import snuggle.musix.aberrant.viewmodels.HomeViewModel
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.compose.OnParticleSystemUpdateListener
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import timber.log.Timber

val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
  companion object {
    private const val EXTRA_VOICE_REQUEST_HANDLED = "echo.music.voice_request_handled"
    const val ACTION_SEARCH = "snuggle.musix.aberrant.action.SEARCH"
    const val ACTION_LIBRARY = "snuggle.musix.aberrant.action.LIBRARY"
    const val ACTION_RECOGNITION = "snuggle.musix.aberrant.action.RECOGNITION"
    const val ACTION_NOW_PLAYING = "snuggle.musix.aberrant.action.NOW_PLAYING"
    const val ACTION_QUEUE = "snuggle.musix.aberrant.action.QUEUE"
    const val ACTION_OUTPUT_SWITCHER = "snuggle.musix.aberrant.action.OUTPUT_SWITCHER"
    const val ACTION_SONG_OPTIONS = "snuggle.musix.aberrant.action.SONG_OPTIONS"
    const val ACTION_LYRICS = "snuggle.musix.aberrant.action.LYRICS"
    const val ACTION_MEDIA_OUTPUT = "com.android.settings.panel.action.MEDIA_OUTPUT"
    const val EXTRA_MEDIA_OUTPUT_PACKAGE_NAME = "com.android.settings.panel.extra.PACKAGE_NAME"
    const val EXTRA_AUTO_START_RECOGNITION = "auto_start_recognition"
  }

  @Inject lateinit var database: MusicDatabase
  @Inject lateinit var localTasteEngine: snuggle.musix.aberrant.generate.LocalTasteEngine

  @Inject lateinit var downloadUtil: DownloadUtil

  @Inject lateinit var syncUtils: SyncUtils

  @Inject
  lateinit var listenTogetherManager: snuggle.musix.aberrant.listentogether.ListenTogetherManager
  private lateinit var navController: NavHostController
  private var pendingIntent: Intent? = null

  private var playerConnection by mutableStateOf<PlayerConnection?>(null)

  /** Voice requests seen so far; only the latest one may start playback. */
  private var voiceRequestCount = 0

  private val serviceConnection =
    object : ServiceConnection {
      override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
        if (service is MusicBinder) {
          try {
            playerConnection =
              PlayerConnection(this@MainActivity, service, database, lifecycleScope)
            Timber.tag("MainActivity").d("PlayerConnection created successfully")

            listenTogetherManager.setPlayerConnection(playerConnection)
          } catch (e: Exception) {
            Timber.tag("MainActivity").e(e, "Failed to create PlayerConnection")

            lifecycleScope.launch {
              delay(500)
              try {
                playerConnection =
                  PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                listenTogetherManager.setPlayerConnection(playerConnection)
              } catch (e2: Exception) {
                Timber.tag("MainActivity").e(e2, "Failed to create PlayerConnection on retry")
              }
            }
          }
        }
      }

      override fun onServiceDisconnected(name: ComponentName?) {

        listenTogetherManager.setPlayerConnection(null)
        playerConnection?.dispose()
        playerConnection = null
      }
    }

  override fun onStart() {
    super.onStart()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      if (
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
      ) {
        ActivityCompat.requestPermissions(
          this,
          arrayOf(Manifest.permission.POST_NOTIFICATIONS),
          1000,
        )
      }
    }

    bindService(Intent(this, MusicService::class.java), serviceConnection, BIND_AUTO_CREATE)
  }

  override fun onStop() {
    unbindService(serviceConnection)
    super.onStop()
  }

  override fun onDestroy() {
    super.onDestroy()
    val wasPlaying = playerConnection?.isPlaying?.value == true
    listenTogetherManager.setPlayerConnection(null)
    playerConnection?.dispose()
    if (dataStore.get(StopMusicOnTaskClearKey, false) && wasPlaying && isFinishing) {
      stopService(Intent(this, MusicService::class.java))
      playerConnection = null
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (::navController.isInitialized) {
      handleDeepLinkIntent(intent, navController)
      handleRecognitionIntent(intent, navController)
      handleAssistantSearchIntent(intent, navController)
    } else {
      pendingIntent = intent
    }
  }

  private var isPlaying = false

  override fun startForegroundService(service: Intent): android.content.ComponentName? {
    return try {
      super.startForegroundService(service)
    } catch (e: Exception) {
      if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
          e is android.app.ForegroundServiceStartNotAllowedException
      ) {
        Timber.e(e, "Suppressed ForegroundServiceStartNotAllowedException in MainActivity")
        null
      } else {
        throw e
      }
    }
  }

  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  @OptIn(ExperimentalMaterial3Api::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)

    if (dataStore[snuggle.musix.aberrant.constants.IsFirstRunKey] != false) {
      startActivity(Intent(this, snuggle.musix.aberrant.WelcomeActivity::class.java))
      finish()
      return
    }

    try {
      startService(Intent(this, snuggle.musix.aberrant.playback.MusicService::class.java))
    } catch (e: Exception) {
      timber.log.Timber.e(e, "Failed to pre-start MusicService for warmup")
    }

    window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
    WindowCompat.setDecorFitsSystemWindows(window, false)

    listenTogetherManager.initialize()

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      val locale =
        dataStore[AppLanguageKey]
          ?.takeUnless { it == SYSTEM_DEFAULT }
          ?.let { Locale.forLanguageTag(it) } ?: Locale.getDefault()
      setAppLocale(this, locale)
    }

    if (java.io.File(filesDir, "clear_export_state").exists()) {
      lifecycleScope.launch(Dispatchers.IO) {
        dataStore.edit { preferences ->
          preferences.remove(snuggle.musix.aberrant.constants.ExportingSongIdsKey)
          preferences.remove(snuggle.musix.aberrant.constants.ExportedSongIdsKey)
          preferences.remove(snuggle.musix.aberrant.constants.ExportProgressKey)
        }
        java.io.File(filesDir, "clear_export_state").delete()
      }
    }

    lifecycleScope.launch(Dispatchers.IO) {
      dataStore.data
        .map {
          (try {
            it[DisableScreenshotKey]
          } catch (e: Exception) {
            null
          }) ?: false
        }
        .distinctUntilChanged()
        .collectLatest { secure ->
          withContext(Dispatchers.Main) {
            if (secure) {
              window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE,
              )
            } else {
              window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
          }
        }
    }

    lifecycleScope.launch(Dispatchers.IO) {
      val aiRecommendationsEnabled =
        dataStore.data.map { it[AiRecommendationsKey] ?: false }.first()
      if (aiRecommendationsEnabled) {
        val lastUpdate = dataStore.data.map { it[LastAiRecommendationUpdateDayKey] ?: 0L }.first()
        val currentDay = System.currentTimeMillis() / (1000 * 60 * 60 * 24)
        if (lastUpdate != currentDay) {
          dataStore.edit { it[LastAiRecommendationUpdateDayKey] = currentDay }
          AiRecommendationHelper.generateRecommendations(this@MainActivity)
        }
      }

      dataStore.data
        .map {
          (try {
            it[AiRecommendationsKey]
          } catch (e: Exception) {
            null
          }) ?: false
        }
        .distinctUntilChanged()
        .collectLatest { enabled ->
          try {
            val workManager = androidx.work.WorkManager.getInstance(this@MainActivity)
            if (enabled) {
              val request =
                androidx.work
                  .PeriodicWorkRequestBuilder<snuggle.musix.aberrant.ai.AiRecommendationWorker>(
                    1,
                    java.util.concurrent.TimeUnit.DAYS,
                  )
                  .setConstraints(
                    androidx.work.Constraints.Builder()
                      .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                      .build(),
                  )
                  .build()
              workManager.enqueueUniquePeriodicWork(
                "AiRecommendationWorker",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request,
              )
            } else {
              workManager.cancelUniqueWork("AiRecommendationWorker")
            }
          } catch (e: Exception) {
            Timber.e(e, "Failed to update AiRecommendationWorker schedule")
          }
        }
    }

    setContent {
      echomusicApp(
        playerConnection = playerConnection,
        database = database,
        downloadUtil = downloadUtil,
        syncUtils = syncUtils,
      )
    }
  }

  @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
  @OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
  @Composable
  private fun echomusicApp(
    playerConnection: PlayerConnection?,
    database: MusicDatabase,
    downloadUtil: DownloadUtil,
    syncUtils: SyncUtils,
  ) {
    val enableAlbumArtThemeRecoloring by
      rememberPreference(AlbumArtThemeRecoloringKey, defaultValue = false)
    val isEffectivelyPlaying by
      playerConnection?.isEffectivelyPlaying?.collectAsState(initial = false)
        ?: remember { mutableStateOf(false) }
    val enableHighRefreshRate by rememberPreference(EnableHighRefreshRateKey, defaultValue = true)
    val context = LocalContext.current
    var showUpdateDialog by remember { androidx.compose.runtime.mutableStateOf(false) }
    var availableUpdateVersion by remember { androidx.compose.runtime.mutableStateOf("") }
    var availableUpdateChangelog by remember {
      androidx.compose.runtime.mutableStateOf<
        List<snuggle.musix.aberrant.snugglemusix.updater.ChangelogSection>,
      >(
        emptyList(),
      )
    }
    var availableUpdateDescription by remember {
      androidx.compose.runtime.mutableStateOf<String?>(null)
    }
    var whatsNewInfo by remember {
      androidx.compose.runtime.mutableStateOf<snuggle.musix.aberrant.snugglemusix.updater.WhatsNewInfo?>(
        null,
      )
    }

    LaunchedEffect(Unit) {
      // Run one-time playback defaults on fresh installs / upgrades without Echo changelog popups.
      val currentVersion = BuildConfig.VERSION_NAME
      val lastSeenVersion =
        snuggle.musix.aberrant.snugglemusix.updater.getLastSeenChangelogVersion(context)
      if (lastSeenVersion.isEmpty() || lastSeenVersion != currentVersion) {
        context.dataStore.edit { preferences ->
          preferences[snuggle.musix.aberrant.constants.ForceOpusKey] = true
          preferences[snuggle.musix.aberrant.constants.EnableCronetKey] = true
        }
        snuggle.musix.aberrant.snugglemusix.updater.saveLastSeenChangelogVersion(context, currentVersion)
      }
    }

    // Echo automatic update check and October 14 developer birthday notification disabled for Snuggle Musix.

    LaunchedEffect(enableHighRefreshRate) {
      val window = this@MainActivity.window
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val layoutParams = window.attributes
        if (enableHighRefreshRate) {
          layoutParams.preferredDisplayModeId = 0
        } else {
          val modes = window.windowManager.defaultDisplay.supportedModes
          val mode60 =
            modes.firstOrNull { kotlin.math.abs(it.refreshRate - 60f) < 1f }
              ?: modes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }

          if (mode60 != null) {
            layoutParams.preferredDisplayModeId = mode60.modeId
          }
        }
        window.attributes = layoutParams
      } else {
        val params = window.attributes
        if (enableHighRefreshRate) {
          params.preferredRefreshRate = 0f
        } else {
          params.preferredRefreshRate = 60f
        }
        window.attributes = params
      }
    }

    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useDarkTheme =
      remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
      }

    LaunchedEffect(useDarkTheme) { setSystemBarAppearance(useDarkTheme) }

    val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
    val isNothingTheme by rememberPreference(IsNothingThemeKey, defaultValue = false)
    val pureBlack =
      remember(pureBlackEnabled, useDarkTheme, isNothingTheme) {
        (pureBlackEnabled || isNothingTheme) && useDarkTheme
      }
    val isMonochrome by rememberPreference(IsMonochromeThemeKey, defaultValue = false)

    val (selectedThemeColorInt) =
      rememberPreference(SelectedThemeColorKey, defaultValue = DefaultThemeColor.toArgb())
    val selectedThemeColor = Color(selectedThemeColorInt)

    var themeColor by
      rememberSaveable(stateSaver = ColorSaver) { mutableStateOf(selectedThemeColor) }

    LaunchedEffect(
      playerConnection,
      enableAlbumArtThemeRecoloring,
      isEffectivelyPlaying,
      selectedThemeColor,
      isNothingTheme,
    ) {
      val connection = playerConnection
      if (
        isNothingTheme ||
          !enableAlbumArtThemeRecoloring ||
          !isEffectivelyPlaying ||
          connection == null
      ) {
        themeColor = selectedThemeColor
        return@LaunchedEffect
      }

      connection.service.currentMediaMetadata.collectLatest { song ->
        val artworkThemeColor =
          if (song?.thumbnailUrl != null) {
            try {
              withContext(Dispatchers.IO) {
                val result =
                  imageLoader.execute(
                    ImageRequest.Builder(this@MainActivity)
                      .data(song.thumbnailUrl)
                      .allowHardware(false)
                      .memoryCachePolicy(CachePolicy.ENABLED)
                      .diskCachePolicy(CachePolicy.ENABLED)
                      .networkCachePolicy(CachePolicy.ENABLED)
                      .crossfade(false)
                      .build(),
                  )
                result.image?.toBitmap()?.extractThemeColor()
              }
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              null
            }
          } else {
            null
          }

        themeColor = artworkThemeColor ?: selectedThemeColor
      }
    }

    snuggleMusixTheme(
      darkTheme = useDarkTheme,
      pureBlack = pureBlack,
      isMonochrome = isMonochrome,
      isNothingTheme = isNothingTheme,
      themeColor = themeColor,
    ) {
      val hapticHelper = rememberHapticHelper()

      if (showUpdateDialog) {
        snuggle.musix.aberrant.snugglemusix.component.UpdateAvailableDialog(
          version = availableUpdateVersion,
          changelog = availableUpdateChangelog,
          description = availableUpdateDescription,
          onDismiss = { showUpdateDialog = false },
        )
      } else {
        whatsNewInfo?.let { info ->
          snuggle.musix.aberrant.snugglemusix.updater.WhatsNewDialog(
            version = BuildConfig.VERSION_NAME,
            info = info,
            onDismiss = {
              snuggle.musix.aberrant.snugglemusix.updater.saveLastSeenChangelogVersion(
                context,
                BuildConfig.VERSION_NAME,
              )
              whatsNewInfo = null
            },
          )
        }
      }
      val nothingTokens = MaterialTheme.nothing
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .background(
              when {
                isNothingTheme -> nothingTokens.canvas
                pureBlack -> Color.Black
                else -> MaterialTheme.colorScheme.surface
              },
            )
            .pointerInput(hapticHelper) {
              if (hapticHelper.masterEnabled && hapticHelper.clickEnabled) {
                awaitPointerEventScope {
                  while (true) {
                    val event =
                      awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    if (event.changes.any { it.changedToDown() }) {
                      hapticHelper.performHaptic(HapticType.CLICK)
                    }
                  }
                }
              }
            },
      ) {
        val focusManager = LocalFocusManager.current
        val density = LocalDensity.current
        val configuration = LocalWindowInfo.current
        val cutoutInsets = WindowInsets.displayCutout
        val windowsInsets = WindowInsets.systemBars
        val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
        val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

        val navController = rememberNavController()
        val blockedArtists by
          dataStore.data
            .map { it[BlockedArtistsKey] ?: emptySet() }
            .collectAsState(initial = emptySet())
        LaunchedEffect(blockedArtists) {
          com.music.innertube.YouTube.blockedArtists = blockedArtists
        }
        val dislikedSongs by
          dataStore.data
            .map { it[DislikedSongsKey] ?: emptySet() }
            .collectAsState(initial = emptySet())
        LaunchedEffect(dislikedSongs) {
          com.music.innertube.YouTube.dislikedSongs = dislikedSongs
        }
        val homeViewModel: HomeViewModel = hiltViewModel()
        val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        var homePlusMenuExpanded by remember { mutableStateOf(false) }
        var plusAnchorBounds by remember { mutableStateOf<Rect?>(null) }

        val (previousTab, setPreviousTab) = rememberSaveable { mutableStateOf("home") }

        val (listenTogetherInTopBar) =
          rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
        val navigationItems =
          remember(listenTogetherInTopBar) {
            if (listenTogetherInTopBar) {
              Screens.MainScreens.filter { it != Screens.ListenTogether }
            } else {
              Screens.MainScreens
            }
          }
        val (useNewMiniPlayerDesign) =
          rememberPreference(UseNewMiniPlayerDesignKey, defaultValue = true)
        val defaultOpenTab = remember {
          dataStore[DefaultOpenTabKey].toEnum(defaultValue = NavigationTab.HOME)
        }
        val tabOpenedFromShortcut = remember {
          when (intent?.action) {
            ACTION_SEARCH -> NavigationTab.LIBRARY
            ACTION_LIBRARY -> NavigationTab.SEARCH
            else -> null
          }
        }

        val topLevelScreens = remember {
          listOf(
            Screens.Home.route,
            Screens.Library.route,
            Screens.ListenTogether.route,
            "settings",
          )
        }

        val (query, onQueryChange) =
          rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }

        val onSearch: (String) -> Unit = remember {
          { searchQuery ->
            if (searchQuery.isNotEmpty()) {
              navController.navigate("search/${URLEncoder.encode(searchQuery, "UTF-8")}")

              if (dataStore[PauseSearchHistoryKey] != true) {
                lifecycleScope.launch(Dispatchers.IO) {
                  database.query { insert(SearchHistory(query = searchQuery)) }
                }
              }
            }
          }
        }

        val currentRoute by remember { derivedStateOf { navBackStackEntry?.destination?.route } }

        val inSearchScreen by remember {
          derivedStateOf { currentRoute?.startsWith("search/") == true }
        }
        val navigationItemRoutes =
          remember(navigationItems) { navigationItems.map { it.route }.toSet() }

        val shouldShowNavigationBar =
          remember(currentRoute, navigationItemRoutes) {
            currentRoute == null ||
              navigationItemRoutes.contains(currentRoute) ||
              currentRoute!!.startsWith("search/") ||
              currentRoute!!.startsWith("album/") ||
              currentRoute!!.startsWith("online_playlist/") ||
              currentRoute!!.startsWith("local_playlist/") ||
              currentRoute!!.startsWith("spotify_playlist/") ||
              currentRoute!!.startsWith("auto_playlist/") ||
              currentRoute!!.startsWith("cache_playlist/") ||
              currentRoute!!.startsWith("top_playlist/") ||
              currentRoute!!.startsWith("bottom_playlist/") ||
              currentRoute!!.startsWith("artist/")
          }

        // Unified floating pill navigation toolbar across both portrait and landscape views
        val showRail = false

        val navPadding =
          if (shouldShowNavigationBar && !showRail) {
            NavigationBarHeight + FloatingToolbarBottomPadding
          } else {
            0.dp
          }

        val navigationBarHeight by
          animateDpAsState(
            targetValue = if (shouldShowNavigationBar && !showRail) NavigationBarHeight else 0.dp,
            animationSpec = NavigationBarAnimationSpec,
            label = "navBarHeight",
          )

        val (useFloatingNavBar) = rememberPreference(UseFloatingNavBarKey, defaultValue = false)
        val (collapseNavBarOnScroll) =
          rememberPreference(CollapseNavBarOnScrollKey, defaultValue = true)
        val (liquidGlassGlobalEnabled) =
          rememberPreference(LiquidGlassGlobalEnabledKey, defaultValue = false)
        val (liquidGlassMiniPlayerEnabled) =
          rememberPreference(LiquidGlassMiniPlayerEnabledKey, defaultValue = true)
        val (liquidGlassNavBarEnabled) =
          rememberPreference(LiquidGlassNavBarEnabledKey, defaultValue = true)
        val floatingNavBarScrollConnection =
          rememberFloatingTabBarScrollConnection(scrollThreshold = 40.dp)
        // Never collapse the navbar into inline mode (which shrinks the miniplayer) when Liquid Glass is OFF.
        val isLiquidGlassMiniPlayerActive =
          !isNothingTheme && liquidGlassGlobalEnabled && liquidGlassMiniPlayerEnabled
        val isDefaultNavCollapsed =
          collapseNavBarOnScroll &&
            isLiquidGlassMiniPlayerActive &&
            !useFloatingNavBar &&
            !showRail &&
            shouldShowNavigationBar &&
            floatingNavBarScrollConnection.isInline

        val playerBottomSheetState =
          rememberBottomSheetState(
            dismissedBound = 0.dp,
            collapsedBound =
              if (useFloatingNavBar && !showRail && shouldShowNavigationBar) {
                0.dp
              } else if (isDefaultNavCollapsed) {
                bottomInset + FloatingToolbarBottomPadding + MiniPlayerHeight
              } else {
                bottomInset +
                  (if (!showRail && shouldShowNavigationBar) navPadding else 0.dp) +
                  (if (useNewMiniPlayerDesign) MiniPlayerBottomSpacing else 0.dp) +
                  MiniPlayerHeight
              },
            expandedBound = maxHeight,
            collapsedBoundAnimationSpec =
              if (!useFloatingNavBar && !showRail && shouldShowNavigationBar) {
                androidx.compose.animation.core.spring(
                  stiffness = 500f,
                  dampingRatio = 0.9f,
                )
              } else {
                NavigationBarAnimationSpec
              },
          )

        val onRailSearchLongClick: () -> Unit =
          remember(navController, playerBottomSheetState) {
            {
              if (playerBottomSheetState.isExpanded) {
                playerBottomSheetState.collapseSoft()
              }
              snuggle.musix.aberrant.ui.screens.search.SearchShortcutState.requestTypingMode()
              if (navController.currentDestination?.route != Screens.Search.route) {
                val popped = navController.popBackStack(Screens.Search.route, inclusive = false)
                if (!popped) {
                  navController.navigate(Screens.Search.route) {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                }
              }
            }
          }
        LaunchedEffect(currentRoute) {
          if (homePlusMenuExpanded) {
            homePlusMenuExpanded = false
          }
        }

        var expandQueueRequested by remember { mutableStateOf(false) }
        var showPlayerMenuRequested by remember { mutableStateOf(false) }
        var showAudioDeviceBottomSheet by remember { mutableStateOf(false) }
        var showLyricsRequested by remember { mutableStateOf(false) }

        val handleWidgetAction: (Intent) -> Unit = remember {
          { targetIntent ->
            when (targetIntent.action) {
              ACTION_NOW_PLAYING -> {
                playerBottomSheetState.expandSoft()
              }
              ACTION_QUEUE -> {
                playerBottomSheetState.expandSoft()
                expandQueueRequested = true
              }
              ACTION_SONG_OPTIONS -> {
                playerBottomSheetState.expandSoft()
                showPlayerMenuRequested = true
              }
              ACTION_OUTPUT_SWITCHER -> {
                var launchedSystemPanel = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                  try {
                    val panelIntent =
                      Intent(ACTION_MEDIA_OUTPUT).apply {
                        putExtra(EXTRA_MEDIA_OUTPUT_PACKAGE_NAME, packageName)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                      }
                    if (packageManager.resolveActivity(panelIntent, 0) != null) {
                      startActivity(panelIntent)
                      launchedSystemPanel = true
                    }
                  } catch (_: Exception) {}
                }
                if (!launchedSystemPanel) {
                  showAudioDeviceBottomSheet = true
                }
              }
              ACTION_LYRICS -> {
                playerBottomSheetState.expandSoft()
                showLyricsRequested = true
              }
            }
          }
        }

        val onShuffleClick: (() -> Unit)? =
          remember(playerConnection, playerBottomSheetState) {
            playerConnection?.let { connection ->
              {
                if (playerBottomSheetState.isExpanded) {
                  playerBottomSheetState.collapseSoft()
                }
                connection.player.shuffleModeEnabled = !connection.player.shuffleModeEnabled
              }
            }
          }
        val shuffleEnabled by
          playerConnection?.shuffleModeEnabled?.collectAsState()
            ?: remember { mutableStateOf(false) }

        val onMusicRecognitionClick: (() -> Unit) =
          remember(navController, playerBottomSheetState) {
            {
              if (playerBottomSheetState.isExpanded) {
                playerBottomSheetState.collapseSoft()
              }
              navController.navigate("recognition") { launchSingleTop = true }
            }
          }

        val mediaMetadata by
          playerConnection?.mediaMetadata?.collectAsState() ?: remember { mutableStateOf(null) }
        val hasDockedPlayerAccessory =
          useFloatingNavBar && mediaMetadata != null && !showRail && shouldShowNavigationBar

        val playerAwareWindowInsets =
          remember(
            bottomInset,
            shouldShowNavigationBar,
            playerBottomSheetState.isDismissed,
            showRail,
            hasDockedPlayerAccessory,
          ) {
            var bottom = bottomInset
            if (shouldShowNavigationBar && !showRail) {
              bottom += NavigationBarHeight
            }
            if (!playerBottomSheetState.isDismissed || hasDockedPlayerAccessory)
              bottom += MiniPlayerHeight
            windowsInsets
              .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
              .add(WindowInsets(top = AppBarHeight, bottom = bottom))
          }
        appBarScrollBehavior(
          canScroll = {
            !inSearchScreen &&
              (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
          },
        )

        val topAppBarScrollBehavior =
          appBarScrollBehavior(
            canScroll = {
              !inSearchScreen &&
                (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
            },
          )

        LaunchedEffect(navBackStackEntry) {
          if (inSearchScreen) {
            val searchQuery =
              withContext(Dispatchers.IO) {
                val rawQuery = navBackStackEntry?.arguments?.getString("query")!!
                try {
                  URLDecoder.decode(rawQuery, "UTF-8")
                } catch (e: IllegalArgumentException) {
                  rawQuery
                }
              }
            onQueryChange(TextFieldValue(searchQuery, TextRange(searchQuery.length)))
          } else if (
            navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }
          ) {
            onQueryChange(TextFieldValue())
          }

          if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
            if (navigationItems.fastAny { it.route == previousTab }) {
              topAppBarScrollBehavior.state.resetHeightOffset()
            }
          }

          topAppBarScrollBehavior.state.resetHeightOffset()

          navController.currentBackStackEntry?.destination?.route?.let { setPreviousTab(it) }
        }

        LaunchedEffect(mediaMetadata) {
          if (mediaMetadata == null) {
            if (!playerBottomSheetState.isDismissed) {
              playerBottomSheetState.dismiss()
            }
          } else {
            if (playerBottomSheetState.isDismissed) {
              playerBottomSheetState.collapseSoft()
            }
          }
        }

        var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(navBackStackEntry, listenTogetherInTopBar) {
          val currentRoute = navBackStackEntry?.destination?.route
          val isListenTogetherScreen =
            currentRoute == Screens.ListenTogether.route ||
              currentRoute == "listen_together_from_topbar"
          shouldShowTopBar =
            currentRoute in topLevelScreens &&
              currentRoute != "settings" &&
              !(isListenTogetherScreen && listenTogetherInTopBar)
        }

        val coroutineScope = rememberCoroutineScope()
        var sharedSong: SongItem? by remember { mutableStateOf(null) }
        val snackbarHostState = remember { SnackbarHostState() }
        var showSettingDialoge by remember { mutableStateOf(false) }

        var showWelcomeDialog by remember { mutableStateOf(false) }

        // WelcomeDialog disabled for Snuggle Musix — WelcomeActivity handles onboarding.

        LaunchedEffect(Unit) {
          val activeIntent = pendingIntent ?: intent
          if (activeIntent != null) {
            handleWidgetAction(activeIntent)
          }
          if (pendingIntent != null) {
            handleDeepLinkIntent(pendingIntent!!, navController)
            handleRecognitionIntent(pendingIntent!!, navController)
            handleAssistantSearchIntent(pendingIntent!!, navController)
            pendingIntent = null
          } else if (
            intent != null &&
              (intent.action == Intent.ACTION_VIEW || intent.action == Intent.ACTION_SEND)
          ) {
            handleDeepLinkIntent(intent, navController)
          } else if (intent != null && intent.action == ACTION_RECOGNITION) {
            handleRecognitionIntent(intent, navController)
          } else if (
            intent != null &&
              intent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH
          ) {
            handleAssistantSearchIntent(intent, navController)
          }
        }

        DisposableEffect(Unit) {
          val listener =
            Consumer<Intent> { newIntent ->
              handleWidgetAction(newIntent)
              if (
                newIntent.action == Intent.ACTION_VIEW || newIntent.action == Intent.ACTION_SEND
              ) {
                handleDeepLinkIntent(newIntent, navController)
              } else if (newIntent.action == ACTION_RECOGNITION) {
                handleRecognitionIntent(newIntent, navController)
              } else if (
                newIntent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH
              ) {
                handleAssistantSearchIntent(newIntent, navController)
              }
            }

          addOnNewIntentListener(listener)
          onDispose { removeOnNewIntentListener(listener) }
        }

        val currentTitle =
          when (navBackStackEntry?.destination?.route) {
            Screens.Home.route -> "Snuggle Musix"
            Screens.Search.route -> stringResource(R.string.search)
            Screens.Library.route -> stringResource(R.string.filter_library)
            Screens.ListenTogether.route -> stringResource(R.string.together)
            else -> ""
          }

        val pauseListenHistory by rememberPreference(PauseListenHistoryKey, defaultValue = false)
        val eventCount by database.eventCount().collectAsState(initial = 0)
        val showHistoryButton =
          remember(pauseListenHistory, eventCount) { !(pauseListenHistory && eventCount == 0) }

        val baseBg =
          when {
            isNothingTheme -> nothingTokens.canvas
            pureBlack -> Color.Black
            else -> MaterialTheme.colorScheme.surfaceContainer
          }

        val (liquidGlassVibrancy) = rememberPreference(LiquidGlassVibrancyKey, defaultValue = 1f)
        val (liquidGlassBlurRadius) =
          rememberPreference(LiquidGlassBlurRadiusKey, defaultValue = 8f)
        val (liquidGlassLensHeight) =
          rememberPreference(LiquidGlassLensHeightKey, defaultValue = 0.5f)
        val (liquidGlassLensAmount) =
          rememberPreference(LiquidGlassLensAmountKey, defaultValue = 0.5f)
        val (liquidGlassChromaticAberration) =
          rememberPreference(LiquidGlassChromaticAberrationKey, defaultValue = true)
        val (liquidGlassDepthEffect) =
          rememberPreference(LiquidGlassDepthEffectKey, defaultValue = true)
        val (liquidGlassSurfaceTintColorInt) =
          rememberPreference(LiquidGlassSurfaceTintColorKey, defaultValue = 0)
        val (liquidGlassSurfaceOpacity) =
          rememberPreference(LiquidGlassSurfaceOpacityKey, defaultValue = 0.4f)
        val (liquidGlassTextColorInt) =
          rememberPreference(LiquidGlassTextColorKey, defaultValue = 0)
        val (liquidGlassPlayerEnabled) =
          rememberPreference(LiquidGlassPlayerEnabledKey, defaultValue = true)

        val glassEffectConfig =
          remember(
            isNothingTheme,
            liquidGlassGlobalEnabled,
            useFloatingNavBar,
            liquidGlassVibrancy,
            liquidGlassBlurRadius,
            liquidGlassLensHeight,
            liquidGlassLensAmount,
            liquidGlassChromaticAberration,
            liquidGlassDepthEffect,
            liquidGlassSurfaceTintColorInt,
            liquidGlassSurfaceOpacity,
            liquidGlassTextColorInt,
            liquidGlassPlayerEnabled,
            liquidGlassMiniPlayerEnabled,
            liquidGlassNavBarEnabled,
          ) {
            if (isNothingTheme) {
              GlassEffectConfig(
                globalEnabled = false,
                playerEnabled = false,
                miniPlayerEnabled = false,
                navBarEnabled = false,
              )
            } else {
              GlassEffectConfig(
                globalEnabled = liquidGlassGlobalEnabled,
                vibrancy = liquidGlassVibrancy,
                blurRadius = liquidGlassBlurRadius,
                lensHeight = liquidGlassLensHeight,
                lensAmount = liquidGlassLensAmount,
                chromaticAberration = liquidGlassChromaticAberration,
                depthEffect = liquidGlassDepthEffect,
                surfaceTintColor =
                  if (liquidGlassSurfaceTintColorInt == 0) Color.Unspecified
                  else Color(liquidGlassSurfaceTintColorInt),
                surfaceOpacity = liquidGlassSurfaceOpacity,
                textColor =
                  if (liquidGlassTextColorInt == 0) Color.Unspecified
                  else Color(liquidGlassTextColorInt),
                playerEnabled = liquidGlassPlayerEnabled,
                miniPlayerEnabled = liquidGlassMiniPlayerEnabled,
                navBarEnabled = liquidGlassNavBarEnabled,
              )
            }
          }

        val appBackdrop = rememberLayerBackdrop {
          drawRect(baseBg)
          drawContent()
        }
        val menuBackdrop = rememberLayerBackdrop {
          drawRect(baseBg)
          drawContent()
        }

        val ringtoneViewModel: RingtoneViewModel = viewModel()
        val ringtoneUiState by ringtoneViewModel.uiState.collectAsState()

        val customHapticFeedback =
          remember(hapticHelper) {
            object : androidx.compose.ui.hapticfeedback.HapticFeedback {
              override fun performHapticFeedback(
                hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType,
              ) {
                when (hapticFeedbackType) {
                  androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress ->
                    hapticHelper.performHaptic(HapticType.LONG_PRESS)
                  androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove -> {
                    // Do not invoke hapticHelper for TextHandleMove
                  }
                  else -> hapticHelper.performHaptic(HapticType.CLICK)
                }
              }
            }
          }

        val expandPlayer =
          remember(playerBottomSheetState) { { playerBottomSheetState.expandSoft() } }
        val (lanSyncEnabled) =
          rememberPreference(snuggle.musix.aberrant.constants.LanSyncEnabledKey, defaultValue = true)
        val lanSyncManager =
          remember(context) { snuggle.musix.aberrant.lansync.LanSyncManager.getInstance(context) }
        LaunchedEffect(playerConnection) {
          lanSyncManager.attachPlayerConnection(playerConnection)
        }
        LaunchedEffect(lanSyncEnabled) {
          if (lanSyncEnabled) lanSyncManager.start() else lanSyncManager.stop()
        }

        CompositionLocalProvider(
          LocalHapticFeedback provides customHapticFeedback,
          LocalGlassEffectConfig provides glassEffectConfig,
          LocalAppBackdrop provides appBackdrop,
          LocalMenuBackdrop provides menuBackdrop,
          LocalRingtoneViewModel provides ringtoneViewModel,
          LocalDatabase provides database,
          LocalContentColor provides
            when {
              isNothingTheme -> nothingTokens.textPrimary
              pureBlack -> Color.White
              else -> contentColorFor(MaterialTheme.colorScheme.surface)
            },
          LocalPlayerConnection provides playerConnection,
          LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
          LocalDownloadUtil provides downloadUtil,
          LocalShimmerTheme provides getShimmerTheme(),
          LocalSyncUtils provides syncUtils,
          LocalListenTogetherManager provides listenTogetherManager,
          LocalExpandPlayer provides expandPlayer,
        ) {
          Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
              AnimatedVisibility(
                visible = shouldShowTopBar,
                enter = fadeIn(animationSpec = tween(durationMillis = 300)),
                exit = fadeOut(animationSpec = tween(durationMillis = 200)),
              ) {
                val topBarTint =
                  if (isNothingTheme) nothingTokens.canvas
                  else MaterialTheme.colorScheme.surface
                Box(modifier = Modifier.fillMaxWidth()) {
                  // Soft edge-free blurred backdrop fading smoothly into the feed below.
                  Box(
                    modifier =
                      Modifier.matchParentSize()
                        .graphicsLayer {
                          compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                          drawContent()
                          drawRect(
                            brush =
                              Brush.verticalGradient(
                                0f to Color.Black,
                                0.72f to Color.Black,
                                1f to Color.Transparent,
                              ),
                            blendMode = BlendMode.DstIn,
                          )
                        }
                        .then(
                          if (
                            !isNothingTheme && snuggle.musix.aberrant.ui.component.isGlassSupported()
                          ) {
                            Modifier.drawBackdrop(
                              backdrop = appBackdrop,
                              shape = { RectangleShape },
                              effects = {
                                vibrancy()
                                blur(18f.dp.toPx())
                              },
                              highlight = null,
                              shadow = null,
                              innerShadow = null,
                              onDrawSurface = {
                                drawRect(
                                  brush =
                                    Brush.verticalGradient(
                                      0f to topBarTint.copy(alpha = 0.72f),
                                      0.72f to topBarTint.copy(alpha = 0.44f),
                                      1f to Color.Transparent,
                                    ),
                                  size = size,
                                )
                              },
                            )
                          } else {
                            Modifier.background(
                              if (isNothingTheme) {
                                Brush.verticalGradient(listOf(nothingTokens.canvas, nothingTokens.canvas))
                              } else {
                                Brush.verticalGradient(
                                  0f to topBarTint.copy(alpha = 0.86f),
                                  0.72f to topBarTint.copy(alpha = 0.56f),
                                  1f to Color.Transparent,
                                )
                              },
                            )
                          },
                        ),
                  )
                  Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                  TopAppBar(
                    title = {
                      if (isNothingTheme) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement =
                            androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                          Box(
                            modifier = Modifier.size(7.dp).clip(CircleShape).background(NothingRed),
                          )
                          Text(
                            text = currentTitle.uppercase(),
                            style = NothingTextStyles.screenTitle,
                            color = nothingTokens.textPrimary,
                          )
                        }
                      } else {
                        Text(
                          text = currentTitle,
                          style =
                            MaterialTheme.typography.titleLarge.copy(
                              fontWeight = FontWeight.Bold,
                              fontSize = 24.sp,
                            ),
                        )
                      }
                    },
                    actions = {
                      val headerPillShape = CircleShape
                        val headerPillFallback =
                          if (isNothingTheme) nothingTokens.surface1
                          else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f)
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          modifier =
                            Modifier.padding(end = 10.dp)
                              .height(42.dp)
                              .snuggleGlassSurface(
                                shape = headerPillShape,
                                fallbackColor = headerPillFallback,
                                interactive = true,
                              )
                              .then(
                                if (isNothingTheme) {
                                  Modifier.border(1.dp, nothingTokens.border, headerPillShape)
                                } else {
                                  Modifier.border(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                    headerPillShape,
                                  )
                                },
                              )
                              .padding(horizontal = 4.dp),
                        ) {
                          IconButton(
                            onClick = { homePlusMenuExpanded = !homePlusMenuExpanded },
                            modifier =
                              Modifier.size(40.dp).onGloballyPositioned { coords ->
                                plusAnchorBounds = coords.boundsInWindow()
                              },
                          ) {
                            Icon(
                              painter = painterResource(R.drawable.add),
                              contentDescription = "Quick Actions",
                              tint =
                                if (isNothingTheme) nothingTokens.textPrimary
                                else MaterialTheme.colorScheme.onSurface,
                              modifier = Modifier.size(20.dp),
                            )
                          }
                          Box(
                            modifier =
                              Modifier.padding(horizontal = 2.dp)
                                .width(1.dp)
                                .height(18.dp)
                                .background(
                                  (if (isNothingTheme) nothingTokens.border
                                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
                                ),
                          )
                          IconButton(
                            onClick = {
                              homePlusMenuExpanded = false
                              navController.navigate("settings")
                            },
                            modifier = Modifier.size(40.dp),
                          ) {
                            if (accountImageUrl != null) {
                              AsyncImage(
                                model = accountImageUrl,
                                contentDescription = stringResource(R.string.settings),
                                modifier = Modifier.size(24.dp).clip(CircleShape),
                              )
                            } else {
                              Icon(
                                painter = painterResource(R.drawable.settings),
                                contentDescription = stringResource(R.string.settings),
                                modifier = Modifier.size(20.dp),
                                tint =
                                  if (isNothingTheme) nothingTokens.textPrimary
                                  else MaterialTheme.colorScheme.onSurface,
                              )
                            }
                          }
                        }
                    },
                    scrollBehavior = topAppBarScrollBehavior,
                    colors =
                      TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      ),
                    windowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top),
                    modifier =
                      Modifier.windowInsetsPadding(
                        if (showRail) {
                          WindowInsets(left = NavigationBarHeight)
                            .add(cutoutInsets.only(WindowInsetsSides.Start))
                        } else {
                          cutoutInsets.only(WindowInsetsSides.Start + WindowInsetsSides.End)
                        },
                      ),
                  )
                  }
                }
              }
            },
            bottomBar = {
              val onNavItemClick: (Screens, Boolean) -> Unit =
                remember(
                  navController,
                  coroutineScope,
                  topAppBarScrollBehavior,
                  playerBottomSheetState,
                ) {
                  { screen: Screens, isSelected: Boolean ->
                    if (playerBottomSheetState.isExpanded) {
                      playerBottomSheetState.collapseSoft()
                    }

                    if (isSelected && navController.currentDestination?.route == screen.route) {
                      navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("scrollToTop", true)
                      coroutineScope.launch { topAppBarScrollBehavior.state.resetHeightOffset() }
                    } else {
                      val popped = navController.popBackStack(screen.route, inclusive = false)
                      if (!popped) {
                        navController.navigate(screen.route) {
                          popUpTo(navController.graph.startDestinationId) { saveState = true }
                          launchSingleTop = true
                          restoreState = true
                        }
                      }
                    }
                  }
                }

              if (
                !showRail &&
                  currentRoute != "update" &&
                  currentRoute != "listen_together/chat" &&
                  currentRoute != "ambient_mode" &&
                  currentRoute != "music_video" &&
                  currentRoute != "uptime" &&
                  currentRoute != "wrapped" &&
                  currentRoute?.startsWith("settings") != true
              ) {
                Box {
                  BottomSheetPlayer(
                    state = playerBottomSheetState,
                    navController = navController,
                    pureBlack = pureBlack,
                    expandQueueRequested = expandQueueRequested,
                    onQueueExpanded = { expandQueueRequested = false },
                    showPlayerMenuRequested = showPlayerMenuRequested,
                    onPlayerMenuShown = { showPlayerMenuRequested = false },
                    showLyricsRequested = showLyricsRequested,
                    onLyricsShown = { showLyricsRequested = false },
                    isInlineWithNav = isDefaultNavCollapsed,
                  )

                  val navSlideDistance =
                    bottomInset + FloatingToolbarBottomPadding + NavigationBarHeight

                  val navOffsetY =
                    if (navigationBarHeight == 0.dp) {
                      navSlideDistance
                    } else {
                      val slideOffset =
                        navSlideDistance * playerBottomSheetState.progress.coerceIn(0f, 1f)
                      val hideOffset =
                        navSlideDistance *
                          (1 -
                            navigationBarHeight.coerceAtMost(NavigationBarHeight) /
                              NavigationBarHeight)
                      slideOffset + hideOffset
                    }

                  if (useFloatingNavBar) {
                    AppFloatingNavBar(
                      navigationItems = navigationItems,
                      currentRoute = currentRoute,
                      onItemClick = onNavItemClick,
                      scrollConnection = floatingNavBarScrollConnection,
                      pureBlack = pureBlack,
                      showPlayerAccessory = hasDockedPlayerAccessory,
                      onAccessoryClick = { playerBottomSheetState.expandSoft() },
                      onMusicRecognitionClick = onMusicRecognitionClick,
                      musicRecognitionContentDescription = stringResource(R.string.recognition),
                      onSearchLongClick = onRailSearchLongClick,
                      modifier =
                        Modifier.align(Alignment.BottomCenter)
                          .padding(horizontal = 16.dp)
                          .padding(bottom = bottomInset + 8.dp)
                          .graphicsLayer {
                            val hiddenOffset = size.height + (bottomInset + 8.dp).toPx()
                            val navBarHeightPx = navigationBarHeight.toPx()
                            translationY =
                              if (navBarHeightPx == 0f) {
                                hiddenOffset
                              } else {
                                val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                val slideOffset = hiddenOffset * progress
                                val hideOffset =
                                  hiddenOffset * (1 - navBarHeightPx / NavigationBarHeight.toPx())
                                slideOffset + hideOffset
                              }
                          },
                    )
                  } else {
                    Box(
                      modifier =
                        Modifier.align(Alignment.BottomCenter)
                          .zIndex(
                            if (
                              isDefaultNavCollapsed &&
                                !playerBottomSheetState.isExpanded &&
                                playerBottomSheetState.progress < 0.05f
                            ) {
                              2f
                            } else {
                              0f
                            },
                          )
                          .height(navSlideDistance)
                          .graphicsLayer {
                            val slidePx = navSlideDistance.toPx()
                            val navBarHeightPx = navigationBarHeight.toPx()
                            translationY =
                              if (navBarHeightPx == 0f) {
                                slidePx
                              } else {
                                val progress = playerBottomSheetState.progress.coerceIn(0f, 1f)
                                val slideOffset = slidePx * progress
                                val hideOffset =
                                  slidePx * (1f - navBarHeightPx / NavigationBarHeight.toPx())
                                slideOffset + hideOffset
                              }
                          },
                    ) {
                      FloatingNavigationToolbar(
                        items = navigationItems,
                        pureBlack = pureBlack,
                        onShuffleClick = onShuffleClick,
                        shuffleEnabled = shuffleEnabled,
                        shuffleIconRes = R.drawable.shuffle,
                        shuffleContentDescription = stringResource(R.string.shuffle),
                        onMusicRecognitionClick = onMusicRecognitionClick,
                        musicRecognitionContentDescription = stringResource(R.string.recognition),
                        onAiHubClick = {
                          navController.navigate("settings/ai") { launchSingleTop = true }
                        },
                        aiHubIconRes = R.drawable.ai_pfp,
                        aiHubContentDescription = stringResource(R.string.ai_lyrics_translation),
                        onWrappedClick = {
                          navController.navigate("wrapped") { launchSingleTop = true }
                        },
                        onSearchLongClick = onRailSearchLongClick,
                        isCollapsed =
                          isDefaultNavCollapsed &&
                            !playerBottomSheetState.isExpanded &&
                            playerBottomSheetState.progress < 0.05f,
                        onExpandClick = { floatingNavBarScrollConnection.expand() },
                        isSelected = { screen ->
                          currentRoute == screen.route ||
                            currentRoute?.startsWith("${screen.route}/") == true
                        },
                        onItemClick = onNavItemClick,
                        modifier =
                          Modifier.align(Alignment.BottomCenter)
                            .padding(
                              start = FloatingToolbarHorizontalPadding,
                              end = FloatingToolbarHorizontalPadding,
                              bottom = bottomInset + FloatingToolbarBottomPadding,
                            )
                            .height(NavigationBarHeight),
                      )
                    }

                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .align(Alignment.BottomCenter)
                          .height(bottomInsetDp)
                          .graphicsLayer {
                            val progress = playerBottomSheetState.progress
                            alpha =
                              if (
                                progress > 0f ||
                                  useFloatingNavBar ||
                                  !shouldShowNavigationBar ||
                                  (useNewMiniPlayerDesign && !shouldShowNavigationBar)
                              )
                                0f
                              else 1f
                          }
                          .background(baseBg),
                    )
                  }
                }
              } else {
                if (
                  currentRoute != "update" &&
                    currentRoute != "listen_together/chat" &&
                    currentRoute != "ambient_mode" &&
                    currentRoute != "music_video" &&
                    currentRoute != "uptime" &&
                    currentRoute != "wrapped" &&
                    currentRoute?.startsWith("settings") != true
                ) {
                  BottomSheetPlayer(
                    state = playerBottomSheetState,
                    navController = navController,
                    pureBlack = pureBlack,
                    expandQueueRequested = expandQueueRequested,
                    onQueueExpanded = { expandQueueRequested = false },
                    showPlayerMenuRequested = showPlayerMenuRequested,
                    onPlayerMenuShown = { showPlayerMenuRequested = false },
                    showLyricsRequested = showLyricsRequested,
                    onLyricsShown = { showLyricsRequested = false },
                    isInlineWithNav = isDefaultNavCollapsed,
                  )
                }

                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .align(Alignment.BottomCenter)
                      .height(bottomInsetDp)
                      .graphicsLayer {
                        val progress = playerBottomSheetState.progress
                        alpha =
                          if (
                            progress > 0f ||
                              useFloatingNavBar ||
                              !shouldShowNavigationBar ||
                              (useNewMiniPlayerDesign && !shouldShowNavigationBar)
                          )
                            0f
                          else 1f
                      }
                      .background(baseBg),
                )
              }
            },
            modifier =
              Modifier.fillMaxSize()
                .then(
                  if (glassEffectConfig.globalEnabled) Modifier.layerBackdrop(menuBackdrop)
                  else Modifier,
                )
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
                .then(
                  if (!showRail && shouldShowNavigationBar) {
                    Modifier.nestedScroll(floatingNavBarScrollConnection)
                  } else {
                    Modifier
                  },
                ),
          ) {
            Row(Modifier.fillMaxSize()) {
              val onRailItemClick: (Screens, Boolean) -> Unit =
                remember(
                  navController,
                  coroutineScope,
                  topAppBarScrollBehavior,
                  playerBottomSheetState,
                ) {
                  { screen: Screens, isSelected: Boolean ->
                    if (playerBottomSheetState.isExpanded) {
                      playerBottomSheetState.collapseSoft()
                    }

                    if (isSelected && navController.currentDestination?.route == screen.route) {
                      navController.currentBackStackEntry
                        ?.savedStateHandle
                        ?.set("scrollToTop", true)
                      coroutineScope.launch { topAppBarScrollBehavior.state.resetHeightOffset() }
                    } else {
                      val popped = navController.popBackStack(screen.route, inclusive = false)
                      if (!popped) {
                        navController.navigate(screen.route) {
                          popUpTo(navController.graph.startDestinationId) { saveState = true }
                          launchSingleTop = true
                          restoreState = true
                        }
                      }
                    }
                  }
                }

              if (showRail && currentRoute != "update") {
                AppNavigationRail(
                  navigationItems = navigationItems,
                  currentRoute = currentRoute,
                  onItemClick = onRailItemClick,
                  pureBlack = pureBlack,
                  onSearchLongClick = onRailSearchLongClick,
                  onMusicRecognitionClick = onMusicRecognitionClick,
                  musicRecognitionContentDescription = stringResource(R.string.recognition),
                  onShuffleClick = onShuffleClick,
                  shuffleEnabled = shuffleEnabled,
                  shuffleIconRes = R.drawable.shuffle,
                  shuffleContentDescription = stringResource(R.string.shuffle),
                  onAiHubClick = {
                    navController.navigate("settings/ai") { launchSingleTop = true }
                  },
                  aiHubIconRes = R.drawable.ai_pfp,
                  aiHubContentDescription = stringResource(R.string.ai_lyrics_translation),
                )
              }
              Box(Modifier.weight(1f)) {
                NavHost(
                  navController = navController,
                  startDestination =
                    when (tabOpenedFromShortcut ?: defaultOpenTab) {
                      NavigationTab.HOME -> Screens.Home
                      NavigationTab.LIBRARY -> Screens.Library
                      else -> Screens.Home
                    }.route,
                  enterTransition = {
                    val currentRouteIndex = navigationItems.indexOfFirst {
                      it.route == targetState.destination.route
                    }
                    val previousRouteIndex = navigationItems.indexOfFirst {
                      it.route == initialState.destination.route
                    }

                    if (currentRouteIndex == -1 || currentRouteIndex > previousRouteIndex)
                      slideInHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        it / 8
                      } + fadeIn(tween(400, easing = EmphasizedEasing))
                    else
                      slideInHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        -it / 8
                      } + fadeIn(tween(400, easing = EmphasizedEasing))
                  },
                  exitTransition = {
                    val currentRouteIndex = navigationItems.indexOfFirst {
                      it.route == initialState.destination.route
                    }
                    val targetRouteIndex = navigationItems.indexOfFirst {
                      it.route == targetState.destination.route
                    }

                    if (targetRouteIndex == -1 || targetRouteIndex > currentRouteIndex)
                      slideOutHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        -it / 8
                      } + fadeOut(tween(400, easing = EmphasizedEasing))
                    else
                      slideOutHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        it / 8
                      } + fadeOut(tween(400, easing = EmphasizedEasing))
                  },
                  popEnterTransition = {
                    val currentRouteIndex = navigationItems.indexOfFirst {
                      it.route == targetState.destination.route
                    }
                    val previousRouteIndex = navigationItems.indexOfFirst {
                      it.route == initialState.destination.route
                    }

                    if (previousRouteIndex != -1 && previousRouteIndex < currentRouteIndex)
                      slideInHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        it / 8
                      } + fadeIn(tween(400, easing = EmphasizedEasing))
                    else
                      slideInHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        -it / 8
                      } + fadeIn(tween(400, easing = EmphasizedEasing))
                  },
                  popExitTransition = {
                    val currentRouteIndex = navigationItems.indexOfFirst {
                      it.route == initialState.destination.route
                    }
                    val targetRouteIndex = navigationItems.indexOfFirst {
                      it.route == targetState.destination.route
                    }

                    if (currentRouteIndex != -1 && currentRouteIndex < targetRouteIndex)
                      slideOutHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        -it / 8
                      } + fadeOut(tween(400, easing = EmphasizedEasing))
                    else
                      slideOutHorizontally(animationSpec = tween(400, easing = EmphasizedEasing)) {
                        it / 8
                      } + fadeOut(tween(400, easing = EmphasizedEasing))
                  },
                  modifier =
                    Modifier.then(
                        if (
                          glassEffectConfig.globalEnabled ||
                            glassEffectConfig.isEnabledFor(
                              snuggle.musix.aberrant.ui.component.GlassComponent.NAV_BAR,
                            ) ||
                            glassEffectConfig.isEnabledFor(
                              snuggle.musix.aberrant.ui.component.GlassComponent.MINI_PLAYER,
                            ) ||
                            glassEffectConfig.isEnabledFor(
                              snuggle.musix.aberrant.ui.component.GlassComponent.PLAYER,
                            )
                        ) {
                          Modifier.layerBackdrop(appBackdrop)
                        } else {
                          Modifier
                        },
                      )
                      .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                ) {
                  navigationBuilder(
                    navController = navController,
                    scrollBehavior = topAppBarScrollBehavior,
                    activity = this@MainActivity,
                    snackbarHostState = snackbarHostState,
                  )
                }
              }
            }
          }

          BottomSheetMenu(
            state = LocalMenuState.current,
            modifier = Modifier.align(Alignment.BottomCenter),
          )

          // Apple-style pull/morph Liquid Glass popover expanding out of the Home '+' pill button.
          if (homePlusMenuExpanded) {
            Box(
              modifier =
                Modifier.fillMaxSize().clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = { homePlusMenuExpanded = false },
                ),
            )
          }
          Box(modifier = Modifier.fillMaxSize()) {
            val anchor = plusAnchorBounds
            val menuTopPx =
              if (anchor != null) (anchor.bottom + with(density) { 8.dp.toPx() }).toInt()
              else with(density) { 88.dp.roundToPx() }
            val menuRightOffsetPx = with(density) { 14.dp.roundToPx() }
            AnimatedVisibility(
              visible =
                homePlusMenuExpanded &&
                  (currentRoute == Screens.Home.route || currentRoute == Screens.Library.route),
              enter =
                scaleIn(
                  initialScale = 0.14f,
                  transformOrigin = TransformOrigin(0.82f, 0f),
                  animationSpec =
                    androidx.compose.animation.core.spring(
                      dampingRatio = 0.78f,
                      stiffness = 460f,
                    ),
                ) + fadeIn(tween(130)),
              exit =
                scaleOut(
                  targetScale = 0.14f,
                  transformOrigin = TransformOrigin(0.82f, 0f),
                  animationSpec =
                    androidx.compose.animation.core.spring(
                      dampingRatio = 0.86f,
                      stiffness = 540f,
                    ),
                ) + fadeOut(tween(110)),
              modifier =
                Modifier.align(Alignment.TopEnd)
                  .offset { androidx.compose.ui.unit.IntOffset(-menuRightOffsetPx, menuTopPx) },
            ) {
              val menuShape = RoundedCornerShape(22.dp)
              val menuFallback =
                if (isNothingTheme) nothingTokens.surface1
                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
              Column(
                modifier =
                  Modifier.width(216.dp)
                    .snuggleGlassSurface(
                      shape = menuShape,
                      fallbackColor = menuFallback,
                      interactive = true,
                      backdrop = LocalMenuBackdrop.current,
                      disableChromaticAberration = true,
                      customTintColor =
                        if (baseBg.red + baseBg.green + baseBg.blue > 1.5f) Color(0xD8F8FAFC)
                        else Color(0xA60E1218),
                      blurRadiusDp = 24f,
                    )
                    .then(
                      if (isNothingTheme) {
                        Modifier.border(1.dp, nothingTokens.border, menuShape)
                      } else {
                        Modifier.border(
                          0.75.dp,
                          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                          menuShape,
                        )
                      },
                    )
                    .padding(vertical = 6.dp),
              ) {
                val quickItems =
                  listOf(
                    Triple(R.drawable.music_history, stringResource(R.string.history), "history"),
                    Triple(R.drawable.stats, stringResource(R.string.stats), "stats"),
                    Triple(
                      R.drawable.group_outlined,
                      stringResource(R.string.listen_together),
                      "listen_together_from_topbar",
                    ),
                    Triple(
                      R.drawable.ic_snuggle_connect,
                      "Snuggle Connect",
                      "settings/echo_connect",
                    ),
                  )
                quickItems.forEachIndexed { idx, (iconRes, label, route) ->
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                      androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                    modifier =
                      Modifier.fillMaxWidth()
                        .clickable {
                          homePlusMenuExpanded = false
                          navController.navigate(route)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                  ) {
                    Icon(
                      painter = painterResource(iconRes),
                      contentDescription = label,
                      tint =
                        if (isNothingTheme) nothingTokens.textPrimary
                        else MaterialTheme.colorScheme.onSurface,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = label,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Medium,
                      color =
                        if (isNothingTheme) nothingTokens.textPrimary
                        else MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                    )
                  }
                  if (idx < quickItems.lastIndex) {
                    Box(
                      modifier =
                        Modifier.fillMaxWidth()
                          .padding(horizontal = 14.dp)
                          .height(0.5.dp)
                          .background(
                            (if (isNothingTheme) nothingTokens.border
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                          ),
                    )
                  }
                }
              }
            }
          }

          BottomSheetPage(
            state = LocalBottomSheetPageState.current,
            modifier = Modifier.align(Alignment.BottomCenter),
          )

          if (showAudioDeviceBottomSheet) {
            AudioDeviceBottomSheet(onDismiss = { showAudioDeviceBottomSheet = false })
          }

          val incomingPair by lanSyncManager.incomingPairRequest.collectAsState()
          incomingPair?.let { pairReq ->
            var codeInput by remember(pairReq.peer.id, pairReq.expiresAtMs) { mutableStateOf("") }
            androidx.compose.material3.AlertDialog(
              onDismissRequest = { lanSyncManager.dismissIncomingPairRequest() },
              title = { Text("Pair with ${pairReq.peer.name}") },
              text = {
                Column(
                  verticalArrangement =
                    androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    "Enter the 6-digit Snuggle Connect code shown on ${pairReq.peer.name} to bind devices and sync.",
                  )
                  androidx.compose.material3.OutlinedTextField(
                    value = codeInput,
                    onValueChange = { next ->
                      if (next.length <= 6 && next.all { it.isDigit() }) {
                        codeInput = next
                      }
                    },
                    label = { Text("6-digit code") },
                    singleLine = true,
                    keyboardOptions =
                      androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                      ),
                    modifier = Modifier.fillMaxWidth(),
                  )
                  if (!pairReq.error.isNullOrBlank()) {
                    Text(
                      text = pairReq.error!!,
                      color = MaterialTheme.colorScheme.error,
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                }
              },
              confirmButton = {
                androidx.compose.material3.Button(
                  onClick = { lanSyncManager.submitIncomingPairCode(codeInput) },
                  enabled = !pairReq.busy && codeInput.length == 6,
                ) {
                  Text(if (pairReq.busy) "Pairing..." else "Pair")
                }
              },
              dismissButton = {
                androidx.compose.material3.TextButton(
                  onClick = { lanSyncManager.dismissIncomingPairRequest() },
                ) {
                  Text("Cancel")
                }
              },
            )
          }

          sharedSong?.let { song ->
            playerConnection?.let {
              Dialog(
                onDismissRequest = { sharedSong = null },
                properties = DialogProperties(usePlatformDefaultWidth = false),
              ) {
                Surface(
                  modifier = Modifier.padding(24.dp),
                  shape = RoundedCornerShape(16.dp),
                  color = AlertDialogDefaults.containerColor,
                  tonalElevation = AlertDialogDefaults.TonalElevation,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    YouTubeSongMenu(
                      song = song,
                      navController = navController,
                      onDismiss = { sharedSong = null },
                    )
                  }
                }
              }
            }
          }

          RingtoneTrimmerDialog(
            isVisible = ringtoneUiState.showTrimmer,
            songId = ringtoneUiState.targetSongId,
            songTitle = ringtoneUiState.targetSongTitle,
            duration = ringtoneUiState.targetSongDuration,
            onDismiss = { ringtoneViewModel.hideTrimmer() },
            onResolveStreamUrl = { ringtoneViewModel.getStreamUrl(this@MainActivity, it) },
            onConfirm = { start, end ->
              ringtoneViewModel.setAsRingtone(this@MainActivity, start, end)
            },
          )

          if (ringtoneUiState.showProgress) {
            RingtoneProgressDialog(
              isVisible = ringtoneUiState.showProgress,
              progress = ringtoneUiState.progress,
              statusMessage = ringtoneUiState.statusMessage,
              isComplete = ringtoneUiState.isComplete,
              isSuccess = ringtoneUiState.isSuccess,
              onDismiss = { ringtoneViewModel.dismissProgress() },
              onOpenSettings = { ringtoneViewModel.openRingtoneSettings(this@MainActivity) },
            )
          }

          if (showSettingDialoge) {
            SettingDialoge(
              onDismissRequest = { showSettingDialoge = false },
              onNavigate = { route ->
                showSettingDialoge = false
                navController.navigate(route)
              },
              homeViewModel = homeViewModel,
            )
          }

          if (showWelcomeDialog) {
            WelcomeDialog(
              onDismissRequest = {
                showWelcomeDialog = false
                coroutineScope.launch {
                  context.dataStore.edit {
                    it[snuggle.musix.aberrant.constants.LastOpenedVersionCodeKey] =
                      BuildConfig.VERSION_CODE
                  }
                }
              },
            )
          }

          // Echo developer birthday confetti disabled for Snuggle Musix.
        }
      }
    }
  }

  private fun handleDeepLinkIntent(intent: Intent, navController: NavHostController) {
    var uri = intent.data
    if (uri == null) {
      val extraText = intent.extras?.getString(Intent.EXTRA_TEXT)
      if (extraText != null) {
        val urlRegex = "(https?://[^\\s]+)".toRegex()
        val match = urlRegex.find(extraText)
        if (match != null) {
          uri = match.value.toUri()
        }
      }
    }
    if (uri == null) return

    intent.data = null
    intent.removeExtra(Intent.EXTRA_TEXT)
    val coroutineScope = lifecycle.coroutineScope

    val listenCode =
      uri.getQueryParameter("code")
        ?: uri.getQueryParameter("room")
        ?: uri.pathSegments.getOrNull(1)
    val isListenLink =
      uri.pathSegments.firstOrNull() == "listen" ||
        uri.host?.equals("listen", ignoreCase = true) == true
    if (!listenCode.isNullOrBlank() && isListenLink) {
      val username = dataStore.get(ListenTogetherUsernameKey, "").ifBlank { "Guest" }
      listenTogetherManager.joinRoom(listenCode, username)
      return
    }

    when (val path = uri.pathSegments.firstOrNull()) {
      "playlist" -> {
        val playlistId = validOnlinePlaylistId(uri.getQueryParameter("list"))
        if (playlistId == null) {
          android.widget.Toast.makeText(
              this,
              R.string.invalid_playlist_url,
              android.widget.Toast.LENGTH_SHORT,
            )
            .show()
        } else {
          if (playlistId.startsWith("OLAK5uy_")) {
            coroutineScope.launch(Dispatchers.IO) {
              YouTube.albumSongs(playlistId)
                .onSuccess { songs ->
                  songs.firstOrNull()?.album?.id?.let { browseId ->
                    withContext(Dispatchers.Main) {
                      navController.navigate("album/${URLEncoder.encode(browseId, "UTF-8")}")
                    }
                  }
                }
                .onFailure { reportException(it) }
            }
          } else {
            onlinePlaylistRoute(playlistId)?.let { navController.navigate(it) }
          }
        }
      }
      "browse" ->
        uri.lastPathSegment?.let { browseId ->
          navController.navigate("album/${URLEncoder.encode(browseId, "UTF-8")}")
        }
      "channel",
      "c" ->
        uri.lastPathSegment?.let { artistId ->
          navController.navigate("artist/${URLEncoder.encode(artistId, "UTF-8")}")
        }
      "search" -> {
        uri.getQueryParameter("q")?.let {
          navController.navigate("search/${URLEncoder.encode(it, "UTF-8")}")
        }
      }
      else -> {
        val videoId =
          when {
            path == "watch" -> uri.getQueryParameter("v")
            uri.host == "youtu.be" || uri.host == "share.echomusic.fun" ->
              uri.pathSegments.firstOrNull()
            else -> null
          }

        val playlistId = uri.getQueryParameter("list")

        if (videoId != null) {
          coroutineScope.launch(Dispatchers.IO) {
            YouTube.queue(listOf(videoId), playlistId)
              .onSuccess { queue ->
                withContext(Dispatchers.Main) {
                  var attempts = 0
                  while (playerConnection == null && attempts < 20) {
                    delay(100)
                    attempts++
                  }
                  playerConnection?.playQueue(
                    YouTubeQueue(
                      WatchEndpoint(videoId = queue.firstOrNull()?.id, playlistId = playlistId),
                      queue.firstOrNull()?.toMediaMetadata(),
                    ),
                  )
                }
              }
              .onFailure { reportException(it) }
          }
        } else if (playlistId != null) {
          coroutineScope.launch(Dispatchers.IO) {
            YouTube.queue(null, playlistId)
              .onSuccess { queue ->
                val firstItem = queue.firstOrNull()
                withContext(Dispatchers.Main) {
                  var attempts = 0
                  while (playerConnection == null && attempts < 20) {
                    delay(100)
                    attempts++
                  }
                  playerConnection?.playQueue(
                    YouTubeQueue(
                      WatchEndpoint(videoId = firstItem?.id, playlistId = playlistId),
                      firstItem?.toMediaMetadata(),
                    ),
                  )
                }
              }
              .onFailure { reportException(it) }
          }
        }
      }
    }
  }

  @SuppressLint("ObsoleteSdkInt")
  private fun setSystemBarAppearance(isDark: Boolean) {
    WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
      isAppearanceLightStatusBars = !isDark
      isAppearanceLightNavigationBars = !isDark
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
      window.statusBarColor =
        (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
    }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      window.navigationBarColor =
        (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
    }
  }

  private fun handleRecognitionIntent(
    intent: Intent,
    navController: NavHostController,
  ) {
    if (intent.action != ACTION_RECOGNITION) return
    val autoStart = intent.getBooleanExtra(EXTRA_AUTO_START_RECOGNITION, false)

    intent.removeExtra(EXTRA_AUTO_START_RECOGNITION)
    navController.navigate(if (autoStart) "recognition?autoStart=true" else "recognition") {
      launchSingleTop = true
    }
  }

  private fun handleAssistantSearchIntent(
    intent: Intent,
    navController: NavHostController,
  ) {
    if (intent.action == android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) {
      // A recreated activity gets the same intent again: play it only once.
      if (intent.getBooleanExtra(EXTRA_VOICE_REQUEST_HANDLED, false)) return
      intent.putExtra(EXTRA_VOICE_REQUEST_HANDLED, true)
      val query = intent.getStringExtra(android.app.SearchManager.QUERY)
      val extras = intent.extras
      val request = ++voiceRequestCount
      lifecycleScope.launch {
        // On a cold start the voice request arrives before the service is connected.
        val connection = snapshotFlow { playerConnection }.filterNotNull().first()
        val queue =
          withContext(Dispatchers.IO) {
            runCatching {
                connection.service.mediaLibrarySessionCallback.voiceSearchQueue(query, extras)
              }
              .onFailure(::reportException)
              .getOrNull()
          }
        queue?.mediaItems?.getOrNull(queue.startIndex)?.let {
          connection.service.warmArtwork(it.mediaMetadata.artworkUri)
        }
        // A later request already took over.
        if (request != voiceRequestCount) return@launch
        when {
          queue != null ->
            connection.playQueue(
              ListQueue(
                items = queue.mediaItems,
                startIndex = queue.startIndex,
                position = queue.startPositionMs.coerceAtLeast(0L),
              ),
            )
          // Nothing to play: at least show what was asked for.
          !query.isNullOrBlank() ->
            navController.navigate("search/${URLEncoder.encode(query, "UTF-8")}")
        }
      }
    }
  }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalRingtoneViewModel =
  compositionLocalOf<RingtoneViewModel> { error("No RingtoneViewModel provided") }

val LocalPlayerConnection =
  staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }

val LocalPlayerAwareWindowInsets =
  compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }
val LocalListenTogetherManager =
  staticCompositionLocalOf<snuggle.musix.aberrant.listentogether.ListenTogetherManager?> { null }
val LocalIsPlayerExpanded = compositionLocalOf { false }
val LocalExpandPlayer = staticCompositionLocalOf<() -> Unit> { {} }
