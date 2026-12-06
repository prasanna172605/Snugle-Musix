@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.shared.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.app_name
import com.snuggle.shared.generated.resources.back
import com.snuggle.shared.generated.resources.finish
import com.snuggle.shared.generated.resources.log_in
import com.snuggle.shared.generated.resources.logo
import com.snuggle.shared.generated.resources.no
import com.snuggle.shared.generated.resources.onboarding_begin_setup
import com.snuggle.shared.generated.resources.onboarding_crash_reports_description
import com.snuggle.shared.generated.resources.onboarding_crash_reports_title
import com.snuggle.shared.generated.resources.onboarding_finish_description
import com.snuggle.shared.generated.resources.onboarding_finish_title
import com.snuggle.shared.generated.resources.onboarding_sentry_diagnostics
import com.snuggle.shared.generated.resources.onboarding_sentry_opt_in
import com.snuggle.shared.generated.resources.onboarding_sentry_private
import com.snuggle.shared.generated.resources.onboarding_settings_hint
import com.snuggle.shared.generated.resources.onboarding_welcome_privacy_description
import com.snuggle.shared.generated.resources.privacy_policy
import com.snuggle.shared.generated.resources.restore_from_backup
import com.snuggle.shared.generated.resources.side_menu_welcome
import com.snuggle.shared.generated.resources.yes
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.utils.isCrashReportingAvailable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun IosOnboarding(onComplete: (sendCrashReports: Boolean, login: Boolean, restore: Boolean) -> Unit) {
    val pages =
        buildList {
            add(OnboardingPage.WELCOME)
            add(OnboardingPage.COMMUNITY)
            add(OnboardingPage.FEATURES)
        }
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    var consent by rememberSaveable { mutableStateOf(false) }
    val page = pages[pageIndex]

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        OnboardingContent(
            content =
                OnboardingPageContent(
                    page = page,
                    title =
                        stringResource(
                            when (page) {
                                OnboardingPage.WELCOME -> Res.string.side_menu_welcome
                                OnboardingPage.CRASH_REPORTS -> Res.string.onboarding_crash_reports_title
                                else -> Res.string.onboarding_finish_title
                            },
                        ),
                    description =
                        stringResource(
                            when (page) {
                                OnboardingPage.WELCOME -> Res.string.onboarding_welcome_privacy_description
                                OnboardingPage.CRASH_REPORTS -> Res.string.onboarding_crash_reports_description
                                else -> Res.string.onboarding_finish_description
                            },
                        ),
                    icon =
                        when (page) {
                            OnboardingPage.WELCOME -> SnuggleIcons.Outlined.MusicNote
                            OnboardingPage.CRASH_REPORTS -> SnuggleIcons.Outlined.Security
                            else -> SnuggleIcons.Filled.Check
                        },
                    step = pageIndex + 1,
                    stepCount = pages.size,
                    primaryLabel =
                        when (page) {
                            OnboardingPage.WELCOME -> stringResource(Res.string.onboarding_begin_setup)
                            OnboardingPage.FEATURES -> "Get Started"
                            else -> "Next"
                        },
                    secondaryLabel = null,
                    isWorking = false,
                    error = null,
                    backLabel = stringResource(Res.string.back),
                    onPrimary = {
                        if (pageIndex < pages.lastIndex) {
                            pageIndex++
                        } else {
                            onComplete(false, false, false)
                        }
                    },
                    onSecondary = null,
                    onBack = if (pageIndex > 0) ({ pageIndex-- }) else null,
                ),
            welcomeContent = { modifier ->
                Image(
                    painterResource(Res.drawable.logo),
                    contentDescription = "Snuggle Musix",
                    modifier = modifier,
                )
            },
            featureContent = { featurePage ->
                when (featurePage) {
                    OnboardingPage.COMMUNITY -> {
                        com.snuggle.shared.ui.onboarding.SnuggleCommunityPage()
                    }
                    OnboardingPage.FEATURES -> {
                        com.snuggle.shared.ui.onboarding.SnuggleFeaturesPage()
                    }
                    else -> {
                    }
                }
            },
        )
    }
}
