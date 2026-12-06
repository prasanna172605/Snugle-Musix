@file:OptIn(ExperimentalMaterial3Api::class)

package com.snuggle.android.ui.snuggle.settings

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import com.snuggle.android.ui.snuggle.compat.JellyfinRepository
import com.snuggle.android.ui.snuggle.compat.NavController
import com.snuggle.android.ui.snuggle.compat.NavidromeRepository
import com.snuggle.android.ui.snuggle.settings.cloud.JellyfinDashboardScreen
import com.snuggle.android.ui.snuggle.settings.cloud.JellyfinLoginScreen
import com.snuggle.android.ui.snuggle.settings.cloud.NavidromeDashboardScreen
import com.snuggle.android.ui.snuggle.settings.cloud.NavidromeLoginScreen
import com.snuggle.android.ui.snuggle.settings.integrations.ListenTogetherSettings
import com.snuggle.shared.ui.equalizer.SnuggleEqScreen
import com.snuggle.shared.ui.settings.SettingsPageId

private fun SettingsPageId?.toSnuggleRoute(): String =
    when (this) {
        null -> "settings"
        SettingsPageId.APPEARANCE -> "settings/appearance"
        SettingsPageId.APPEARANCE_NAVIGATION -> "settings/appearance"
        SettingsPageId.FONTS -> "settings/appearance/font"
        SettingsPageId.PLAYER_STYLE -> "settings/appearance"
        SettingsPageId.PLAYER_ARTWORK -> "settings/appearance"
        SettingsPageId.MINI_PLAYER_STYLE -> "settings/appearance"
        SettingsPageId.PLAYER -> "settings/player"
        SettingsPageId.PLAYER_QUEUE -> "settings/player"
        SettingsPageId.EQUALIZER -> "settings/equalizer"
        SettingsPageId.CONTENT -> "settings/content"
        SettingsPageId.CONTENT_HOME -> "settings/content"
        SettingsPageId.EXTENSIONS -> "settings/extensions"
        SettingsPageId.DEVICE_CONNECT -> "settings/echo_connect"
        SettingsPageId.LYRICS -> "settings/content"
        SettingsPageId.LYRICS_SOURCES -> "settings/content"
        SettingsPageId.LYRICS_AI_TRANSLATION -> "settings/ai"
        SettingsPageId.LYRICS_AI_SETUP -> "settings/ai"
        SettingsPageId.LYRICS_ROMANIZATION -> "settings/ai"
        SettingsPageId.DISCORD -> "settings/discord"
        SettingsPageId.LAST_FM -> "settings/lastfm"
        SettingsPageId.LISTEN_BRAINZ -> "settings/lastfm"
        SettingsPageId.PRIVACY -> "settings/privacy"
        SettingsPageId.STORAGE -> "settings/storage"
        SettingsPageId.BACKUP_RESTORE -> "settings/backup_restore"
        SettingsPageId.ABOUT -> "settings/about"
        SettingsPageId.UPDATES -> "settings/update"
        SettingsPageId.UPDATE_DETAILS -> "settings/update"
        SettingsPageId.PLAYBACK_LOGS -> "settings/content"
        SettingsPageId.SERVICE_UPTIME -> "uptime"
        SettingsPageId.DEVTOOLS -> "settings/devtools"
        else -> "settings"
    }

@Composable
fun SnuggleMobileSettingsHost(
    initialPage: SettingsPageId? = null,
    onNavigateBack: () -> Unit,
    onNavigateToDownloads: () -> Unit = {},
    onNavigateToArtist: (String) -> Unit = {},
    onNavigateToWrapped: () -> Unit = {},
    onNavigateToStatistics: () -> Unit = {},
    onNavigateToListenTogether: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    onNavigateToSwitchChannel: () -> Unit = {},
    onNavigateToTokenLogin: () -> Unit = {},
    onNavigateToPlaylistImport: () -> Unit = {},
    onNavigateToAndroidAuto: () -> Unit = {},
    onNavigateToDevtools: () -> Unit = {},
    onNavigateToUpdates: () -> Unit = {},
    onNavigateToRecognition: () -> Unit = {},
    onNavigateToEqualizer: () -> Unit = {},
    onRefreshFeeds: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val savedStack = androidx.compose.runtime.saveable.rememberSaveable(initialPage) {
        mutableListOf(initialPage.toSnuggleRoute())
    }
    val navController = remember(initialPage) {
        NavController(
            initialRoute = initialPage.toSnuggleRoute(),
            onExternalRoute = { route ->
                val base = route.substringBefore("?")
                when {
                    base == "wrapped" -> onNavigateToWrapped()
                    base == "settings/listening_summary" -> onNavigateToStatistics()
                    base == "settings/equalizer" || base == "equalizer" -> onNavigateToEqualizer()
                    base == "login" -> onNavigateToLogin()
                    base == "update" -> onNavigateToUpdates()
                    base == "recognition" || base == "recognition_history" -> onNavigateToRecognition()
                    base == "settings/spotify_import" -> onNavigateToPlaylistImport()
                    base == "settings/android_auto" -> onNavigateToAndroidAuto()
                    base == "settings/devtools" -> onNavigateToDevtools()
                    base == "downloads" -> onNavigateToDownloads()
                    base.startsWith("artist/") -> onNavigateToArtist(base.removePrefix("artist/"))
                    base == "listen_together" -> onNavigateToListenTogether()
                }
            },
            onExitRoot = onNavigateBack,
        ).apply {
            if (savedStack.isNotEmpty()) {
                stack.clear()
                stack.addAll(savedStack)
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(navController.stack.toList()) {
        savedStack.clear()
        savedStack.addAll(navController.stack)
    }

    BackHandler {
        navController.navigateUp()
    }

    val currentRoute = navController.currentRoute
    val parsedUri = remember(currentRoute) { Uri.parse("snuggle://$currentRoute") }
    val baseRoute = remember(currentRoute) { currentRoute.substringBefore("?") }
    val highlightKey = remember(parsedUri) { parsedUri.getQueryParameter("highlightKey") }
    val navidromeRepo = remember(context) { NavidromeRepository(context.applicationContext) }
    val jellyfinRepo = remember(context) { JellyfinRepository(context.applicationContext) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (baseRoute) {
                "settings" -> SettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/update" -> UpdateSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/echo_connect" -> EchoConnectSettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/account" -> AccountSettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/integrations" -> AccountSettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey ?: "Integrations",
                )

                "ambient_settings", "settings/ambient" -> AmbientSettingsScreen(
                    navController = navController,
                )

                "settings/appearance" -> if (activity != null) {
                    AppearanceSettings(
                        navController = navController,
                        scrollBehavior = scrollBehavior,
                        activity = activity,
                        snackbarHostState = snackbarHostState,
                        highlightKey = highlightKey,
                    )
                }

                "settings/appearance/theme" -> ThemeScreen(navController = navController)

                "settings/appearance/haptics" -> if (activity != null) {
                    HapticsSettings(
                        navController = navController,
                        scrollBehavior = scrollBehavior,
                        activity = activity,
                        snackbarHostState = snackbarHostState,
                        highlightKey = highlightKey,
                    )
                }

                "settings/appearance/app_icon" -> if (activity != null) {
                    AppIconSettingsScreen(
                        navController = navController,
                        activity = activity,
                        snackbarHostState = snackbarHostState,
                    )
                }

                "settings/appearance/font" -> FontSelectionScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/appearance/liquidglass" -> GlassEffectSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/content" -> ContentSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "uptime" -> UptimeScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/ai" -> AiSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/player" -> PlayerSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/storage" -> StorageSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    autoOpenExportPicker = parsedUri.getBooleanQueryParameter("autoOpenExportPicker", false),
                    highlightKey = highlightKey,
                )

                "settings/privacy" -> PrivacySettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/backup_restore" -> BackupAndRestore(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/extensions" -> ExtensionSettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/discord" -> DiscordSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/discord/experimental" -> DiscordExperimental(
                    navController = navController,
                )

                "settings/lastfm" -> LastFMSettingsScreen(
                    navController = navController,
                )

                "settings/integrations/listen_together" -> ListenTogetherSettings(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                )

                "settings/about" -> AboutScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )

                "settings/equalizer", "equalizer" -> SnuggleEqScreen()

                "settings/blocked_artists" -> BlockedArtistsScreen(
                    navController = navController,
                )

                "settings/disliked_songs" -> DislikedSongsScreen(
                    navController = navController,
                )

                "settings/navidrome_login" -> NavidromeLoginScreen(
                    navController = navController,
                    repository = navidromeRepo,
                )

                "settings/navidrome_dashboard" -> NavidromeDashboardScreen(
                    navController = navController,
                    repository = navidromeRepo,
                )

                "settings/jellyfin_login" -> JellyfinLoginScreen(
                    navController = navController,
                    repository = jellyfinRepo,
                )

                "settings/jellyfin_dashboard" -> JellyfinDashboardScreen(
                    navController = navController,
                    repository = jellyfinRepo,
                )

                else -> SettingsScreen(
                    navController = navController,
                    scrollBehavior = scrollBehavior,
                    highlightKey = highlightKey,
                )
            }
        }
    }
}
