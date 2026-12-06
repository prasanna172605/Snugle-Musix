@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@file:Suppress("FunctionName", "unused")

package com.snuggle.shared.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snuggle.shared.BuildConfig
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.settings.ThemeMode
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.settings.SettingsChangeEffect
import com.snuggle.shared.ui.settings.SettingsChoice
import com.snuggle.shared.ui.settings.SettingsHostChoice
import com.snuggle.shared.ui.settings.SettingsPlatform
import com.snuggle.shared.ui.settings.SnugglePlaybackLogsScreen
import com.snuggle.shared.ui.settings.SnuggleUptimeScreen

/**
 * Minimal iOS/commonMain compatibility layer so `MobileApp.kt` (iOS) and shared ListenTogether
 * subpages compile cleanly while Android and Desktop run their dedicated full implementations.
 */
enum class SnuggleSettingsRoute {
    ROOT,
    ABOUT,
    APPEARANCE,
    PLAYER,
    CONTENT,
    STORAGE,
    BACKUP_RESTORE,
    EQUALIZER,
    PLAYBACK_LOGS,
    SERVICE_UPTIME,
}

data class SnuggleSettingsHost(
    val platform: SettingsPlatform = SettingsPlatform.IOS,
    val onClose: () -> Unit,
    val isLoggedIn: Boolean = false,
    val accountName: String = "",
    val accountEmail: String = "",
    val accountHandle: String = "",
    val accountAvatarUrl: String? = null,
    val onOpenAccountLogin: () -> Unit = {},
    val onLogoutAccount: () -> Unit = {},
    val onOpenWrapped: () -> Unit = {},
    val onOpenListeningSummary: () -> Unit = {},
    val onOpenListenTogether: () -> Unit = {},
    val onOpenDeviceConnect: () -> Unit = {},
    val isAudioProcessingAvailable: Boolean = true,
    val hostChoices: Map<SettingsHostChoice, List<SettingsChoice>> = emptyMap(),
    val onOpenUrl: (String) -> Unit = {},
    val onRegionChanged: () -> Unit = {},
    val onSettingChanged: (SettingsChangeEffect, Boolean?) -> Unit = { _, _ -> },
)

data class Material3SettingsItem(
    val icon: ImageVector? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val enabled: Boolean = true,
    val onClick: (() -> Unit)? = null,
)

@Composable
fun snuggleSwitchItem(
    title: String,
    description: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
): Material3SettingsItem =
    Material3SettingsItem(
        title = { Text(title) },
        description = description?.let { { Text(it) } },
        enabled = enabled,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = if (enabled) onCheckedChange else null,
                enabled = enabled,
            )
        },
        onClick = if (enabled) { { onCheckedChange(!checked) } } else null,
    )

@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (!title.isNullOrBlank()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                items.forEach { item ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.enabled && item.onClick != null) {
                                    item.onClick?.invoke()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            item.title()
                            item.description?.invoke()
                        }
                        item.trailingContent?.invoke()
                    }
                }
            }
        }
    }
}

@Composable
fun SnuggleSettingsSubpageScaffold(
    title: String,
    onBack: () -> Unit,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                        Icon(SnuggleIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        val mod =
            if (scrollable) {
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)
            } else {
                Modifier.fillMaxSize().padding(padding)
            }
        Column(modifier = mod, content = content)
    }
}

@Composable
fun SnuggleSettingsNavHost(
    host: SnuggleSettingsHost,
    initialRoute: SnuggleSettingsRoute = SnuggleSettingsRoute.ROOT,
    modifier: Modifier = Modifier,
) {
    val stack = remember { mutableStateListOf(SnuggleSettingsRoute.ROOT).apply { if (initialRoute != SnuggleSettingsRoute.ROOT) add(initialRoute) } }
    val current = stack.lastOrNull() ?: SnuggleSettingsRoute.ROOT
    val pop: () -> Unit = {
        if (stack.size > 1) stack.removeAt(stack.lastIndex) else host.onClose()
    }
    val settings = Settings.shared

    Column(modifier = modifier.fillMaxSize()) {
        when (current) {
            SnuggleSettingsRoute.ROOT -> {
                SnuggleSettingsSubpageScaffold(title = "Settings", onBack = host.onClose) {
                    Material3SettingsGroup(
                        title = "Account & Insights",
                        items =
                            listOf(
                                Material3SettingsItem(
                                    title = { Text(if (host.isLoggedIn && host.accountName.isNotBlank()) host.accountName else "Sign in") },
                                    description = { Text(host.accountEmail.ifBlank { "YouTube Music account" }) },
                                    onClick = host.onOpenAccountLogin,
                                ),
                                Material3SettingsItem(
                                    title = { Text("Listening Summary") },
                                    description = { Text("Your stats and top artists") },
                                    onClick = host.onOpenListeningSummary,
                                ),
                                Material3SettingsItem(
                                    title = { Text("Snuggle Wrapped") },
                                    description = { Text("Your year in sound") },
                                    onClick = host.onOpenWrapped,
                                ),
                            ),
                    )
                    Spacer(Modifier.height(12.dp))
                    Material3SettingsGroup(
                        title = "General",
                        items =
                            listOf(
                                Material3SettingsItem(title = { Text("Appearance") }, onClick = { stack.add(SnuggleSettingsRoute.APPEARANCE) }),
                                Material3SettingsItem(title = { Text("Player & Audio") }, onClick = { stack.add(SnuggleSettingsRoute.PLAYER) }),
                                Material3SettingsItem(title = { Text("Listen Together") }, onClick = host.onOpenListenTogether),
                                Material3SettingsItem(title = { Text("Snuggle Connect") }, onClick = host.onOpenDeviceConnect),
                                Material3SettingsItem(title = { Text("Content") }, onClick = { stack.add(SnuggleSettingsRoute.CONTENT) }),
                                Material3SettingsItem(title = { Text("Playback Logs") }, onClick = { stack.add(SnuggleSettingsRoute.PLAYBACK_LOGS) }),
                                Material3SettingsItem(title = { Text("Service Uptime") }, onClick = { stack.add(SnuggleSettingsRoute.SERVICE_UPTIME) }),
                                Material3SettingsItem(title = { Text("About") }, onClick = { stack.add(SnuggleSettingsRoute.ABOUT) }),
                            ),
                    )
                }
            }
            SnuggleSettingsRoute.APPEARANCE -> {
                SnuggleSettingsSubpageScaffold(title = "Appearance", onBack = pop) {
                    Material3SettingsGroup(
                        items =
                            listOf(
                                snuggleSwitchItem(
                                    title = "Dark Theme",
                                    checked = settings.themeMode == ThemeMode.DARK || settings.themeMode == ThemeMode.PURE_BLACK,
                                    onCheckedChange = { dark ->
                                        settings.themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
                                        host.onSettingChanged(SettingsChangeEffect.SENTRY, null)
                                    },
                                ),
                                snuggleSwitchItem(
                                    title = "Dynamic Song Colors",
                                    checked = settings.dynamicTheme,
                                    onCheckedChange = { settings.dynamicTheme = it },
                                ),
                            ),
                    )
                }
            }
            SnuggleSettingsRoute.PLAYER -> {
                SnuggleSettingsSubpageScaffold(title = "Player & Audio", onBack = pop) {
                    Material3SettingsGroup(
                        items =
                            listOf(
                                snuggleSwitchItem(
                                    title = "Audio Normalization",
                                    checked = settings.audioNormalization,
                                    onCheckedChange = { settings.audioNormalization = it },
                                ),
                                snuggleSwitchItem(
                                    title = "Skip Silence",
                                    checked = settings.skipSilence,
                                    onCheckedChange = { settings.skipSilence = it },
                                ),
                                snuggleSwitchItem(
                                    title = "Persistent Queue",
                                    checked = settings.persistentQueue,
                                    onCheckedChange = { settings.persistentQueue = it },
                                ),
                            ),
                    )
                }
            }
            SnuggleSettingsRoute.CONTENT -> {
                SnuggleSettingsSubpageScaffold(title = "Content", onBack = pop) {
                    Material3SettingsGroup(
                        items =
                            listOf(
                                snuggleSwitchItem(
                                    title = "Hide Explicit",
                                    checked = settings.hideExplicit,
                                    onCheckedChange = {
                                        settings.hideExplicit = it
                                        host.onSettingChanged(SettingsChangeEffect.CONTENT, null)
                                    },
                                ),
                                snuggleSwitchItem(
                                    title = "Reset Feed Region",
                                    checked = false,
                                    onCheckedChange = { host.onRegionChanged() },
                                ),
                            ),
                    )
                }
            }
            SnuggleSettingsRoute.PLAYBACK_LOGS -> {
                SnuggleSettingsSubpageScaffold(title = "Playback Logs", onBack = pop, scrollable = false) {
                    SnugglePlaybackLogsScreen()
                }
            }
            SnuggleSettingsRoute.SERVICE_UPTIME -> {
                SnuggleSettingsSubpageScaffold(title = "Service Uptime", onBack = pop, scrollable = false) {
                    SnuggleUptimeScreen()
                }
            }
            SnuggleSettingsRoute.ABOUT,
            SnuggleSettingsRoute.STORAGE,
            SnuggleSettingsRoute.BACKUP_RESTORE,
            SnuggleSettingsRoute.EQUALIZER,
            -> {
                SnuggleSettingsSubpageScaffold(title = "About Snuggle Musix", onBack = pop) {
                    Material3SettingsGroup(
                        items =
                            listOf(
                                Material3SettingsItem(
                                    title = { Text("Snuggle Musix ${BuildConfig.APP_VERSION}") },
                                    description = { Text("Developed by Abberant") },
                                    onClick = { host.onOpenUrl("https://prasanna0705.netlify.app/Snuggle-Musix") },
                                ),
                            ),
                    )
                }
            }
        }
    }
}
