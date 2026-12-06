package com.snuggle.android.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.snuggle.android.extensions.findActivity
import com.snuggle.android.locale.AppLocale
import com.snuggle.android.locale.rememberAppLanguageChoices
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.back
import com.snuggle.shared.generated.resources.brand_discord
import com.snuggle.shared.generated.resources.brand_google
import com.snuggle.shared.generated.resources.brand_lastfm
import com.snuggle.shared.generated.resources.continue_action
import com.snuggle.shared.generated.resources.finish
import com.snuggle.shared.generated.resources.no
import com.snuggle.shared.generated.resources.onboarding_begin_setup
import com.snuggle.shared.generated.resources.onboarding_continue_without_migration
import com.snuggle.shared.generated.resources.onboarding_crash_reports_description
import com.snuggle.shared.generated.resources.onboarding_crash_reports_title
import com.snuggle.shared.generated.resources.onboarding_finish_description
import com.snuggle.shared.generated.resources.onboarding_finish_title
import com.snuggle.shared.generated.resources.onboarding_language_lyrics_description
import com.snuggle.shared.generated.resources.onboarding_library_migrated_description
import com.snuggle.shared.generated.resources.onboarding_library_migrated_title
import com.snuggle.shared.generated.resources.onboarding_migrate_library
import com.snuggle.shared.generated.resources.onboarding_migration_complete_description
import com.snuggle.shared.generated.resources.onboarding_migration_complete_title
import com.snuggle.shared.generated.resources.onboarding_migration_description
import com.snuggle.shared.generated.resources.onboarding_migration_failed
import com.snuggle.shared.generated.resources.onboarding_migration_recovery_description
import com.snuggle.shared.generated.resources.onboarding_migration_title
import com.snuggle.shared.generated.resources.onboarding_notifications_denied
import com.snuggle.shared.generated.resources.onboarding_notifications_description
import com.snuggle.shared.generated.resources.onboarding_notifications_title
import com.snuggle.shared.generated.resources.onboarding_playback_description
import com.snuggle.shared.generated.resources.onboarding_welcome_description
import com.snuggle.shared.generated.resources.settings_localization
import com.snuggle.shared.generated.resources.settings_playback
import com.snuggle.shared.generated.resources.side_menu_welcome
import com.snuggle.shared.generated.resources.yes
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.icons.SnuggleIconsBrand
import com.snuggle.shared.ui.onboarding.OnboardingPage
import com.snuggle.shared.ui.onboarding.OnboardingPageContent
import com.snuggle.shared.ui.settings.SettingsHostChoice
import com.snuggle.shared.ui.settings.SettingsPageId
import com.snuggle.shared.ui.settings.SettingsPlatform
import com.snuggle.shared.ui.settings.SharedSettingsHost
import com.snuggle.shared.utils.isCrashReportingAvailable
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun OnboardingScreen(
    migration: LegacyInstallMigration,
    onComplete: (sendCrashReports: Boolean, destination: OnboardingDestination) -> Unit,
    hasLegacyInstallationOverride: Boolean? = null,
) {
    val languages = rememberAppLanguageChoices()
    val context = LocalContext.current
    val hasLegacyInstallation =
        rememberSaveable {
            hasLegacyInstallationOverride ?: migration.hasLegacyInstallation()
        }
    var libraryStartedFresh by rememberSaveable { mutableStateOf(false) }
    val pages =
        remember {
            listOf(
                OnboardingPage.WELCOME,
                OnboardingPage.NOTIFICATIONS,
                OnboardingPage.COMMUNITY,
                OnboardingPage.FEATURES,
            )
        }
    var currentPageName by rememberSaveable { mutableStateOf(OnboardingPage.WELCOME.name) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            },
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                            PackageManager.PERMISSION_GRANTED
                    Settings.shared.updateNotifications = hasNotificationPermission
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun nextPage() {
        error = null
        val currentIndex = pages.indexOfFirst { it.name == currentPageName }.coerceAtLeast(0)
        if (currentIndex < pages.lastIndex) {
            currentPageName = pages[currentIndex + 1].name
        } else {
            onComplete(false, OnboardingDestination.HOME)
        }
    }

    val notificationsLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasNotificationPermission = granted
            Settings.shared.updateNotifications = granted
        }

    fun toggleNotificationPermission() {
        if (hasNotificationPermission) {
            val intent =
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                }
            runCatching { context.startActivity(intent) }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
            Settings.shared.updateNotifications = true
        }
    }

    val safePageIndex = pages.indexOfFirst { it.name == currentPageName }.coerceAtLeast(0)
    val page = pages[safePageIndex]

    @Composable
    fun pageContent(index: Int): OnboardingPageContent {
        val page = pages[index]
        val pageError = error.takeIf { index == safePageIndex }
        return OnboardingPageContent(
            page = page,
            title = page.title(),
            description = page.description(),
            icon =
                when (page) {
                    OnboardingPage.WELCOME -> SnuggleIcons.Outlined.MusicNote
                    OnboardingPage.NOTIFICATIONS -> SnuggleIcons.Outlined.NotificationsNone
                    OnboardingPage.COMMUNITY -> SnuggleIcons.Outlined.Group
                    else -> SnuggleIcons.Filled.Check
                },
            step = index + 1,
            stepCount = pages.size,
            primaryLabel =
                when (page) {
                    OnboardingPage.WELCOME -> stringResource(Res.string.onboarding_begin_setup)
                    OnboardingPage.FEATURES -> "Get Started"
                    else -> "Next"
                },
            secondaryLabel = null,
            isWorking = false,
            error = pageError,
            backLabel = stringResource(Res.string.back),
            onPrimary = { nextPage() },
            onSecondary = null,
            onBack =
                when {
                    index > 0 -> (
                        {
                            error = null
                            currentPageName = pages[index - 1].name
                        }
                    )

                    else -> null
                },
        )
    }
    val content = pageContent(safePageIndex)
    val previousContent = if (safePageIndex > 0) pageContent(safePageIndex - 1) else null

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        OnboardingContent(
            content = content,
            previousContent = previousContent,
            preferences = { targetPage ->
                if (targetPage == OnboardingPage.NOTIFICATIONS) {
                    com.snuggle.shared.ui.onboarding.SnugglePermissionsPage(
                        hasNotificationPermission = hasNotificationPermission,
                        onToggleNotificationPermission = ::toggleNotificationPermission,
                    )
                }
            },
            accounts = emptyList(),
            onLogin = { onComplete(false, OnboardingDestination.LOGIN) },
            onRestore = { onComplete(false, OnboardingDestination.BACKUP_RESTORE) },
        )
    }
}

@Composable
private fun OnboardingPage.title(): String =
    stringResource(
        when (this) {
            OnboardingPage.WELCOME -> Res.string.side_menu_welcome
            OnboardingPage.NOTIFICATIONS -> Res.string.onboarding_notifications_title
            else -> Res.string.onboarding_finish_title
        },
    )

@Composable
private fun OnboardingPage.description(): String =
    stringResource(
        when (this) {
            OnboardingPage.WELCOME -> Res.string.onboarding_welcome_description
            OnboardingPage.NOTIFICATIONS -> Res.string.onboarding_notifications_description
            else -> Res.string.onboarding_finish_description
        },
    )

@Composable
private fun savedAccounts(): List<OnboardingAccount> {
    val google = stringResource(Res.string.brand_google)
    val lastFm = stringResource(Res.string.brand_lastfm)
    val discord = stringResource(Res.string.brand_discord)
    return buildList {
        if (
            Settings.shared.accountName.isNotBlank() ||
            Settings.shared.accountEmail.isNotBlank() ||
            Settings.shared.accountThumbnail.isNotBlank()
        ) {
            add(
                OnboardingAccount(
                    service = google,
                    displayName = Settings.shared.accountName.ifBlank { Settings.shared.accountEmail },
                    imageUrl = Settings.shared.accountThumbnail.ifBlank { null },
                    fallbackIcon = SnuggleIcons.Outlined.AccountCircle,
                    fetchGoogleImage = true,
                ),
            )
        }
        if (Settings.shared.lastFmUsername.isNotBlank() || Settings.shared.lastFmSession.isNotBlank()) {
            add(
                OnboardingAccount(
                    service = lastFm,
                    displayName = Settings.shared.lastFmUsername.ifBlank { lastFm },
                    imageUrl = null,
                    fallbackIcon = SnuggleIconsBrand.LastFm,
                    fetchLastFmImage = true,
                ),
            )
        }
        if (
            Settings.shared.discordName.isNotBlank() ||
            Settings.shared.discordUsername.isNotBlank() ||
            Settings.shared.discordAvatar.isNotBlank()
        ) {
            add(
                OnboardingAccount(
                    service = discord,
                    displayName = Settings.shared.discordName.ifBlank { Settings.shared.discordUsername },
                    imageUrl = Settings.shared.discordAvatar.ifBlank { null },
                    fallbackIcon = SnuggleIconsBrand.Discord,
                ),
            )
        }
    }
}
