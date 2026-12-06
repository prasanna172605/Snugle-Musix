@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.snuggle.desktop.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.state.auth.AuthState
import com.snuggle.desktop.storage.DownloadManager
import com.snuggle.desktop.storage.SongCacheManager
import com.snuggle.desktop.update.DesktopUpdateManager
import com.snuggle.desktop.update.GitHubDesktopRelease
import com.snuggle.desktop.utils.DesktopImageLoader
import com.snuggle.desktop.utils.SentryManager
import com.snuggle.shared.BuildConfig
import com.snuggle.shared.api.lyrics.AiProviderPresets
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.deviceconnect.DeviceConnectManager
import com.snuggle.shared.deviceconnect.deviceConnectDeviceMetadata
import com.snuggle.shared.deviceconnect.deviceConnectPeerStatus
import com.snuggle.shared.discord.DiscordRpcManager
import com.snuggle.shared.scrobble.ScrobbleProvider
import com.snuggle.shared.scrobble.ScrobbleSessions
import com.snuggle.desktop.deviceconnect.DesktopDeviceConnect
import com.snuggle.shared.ui.settings.DeviceConnectSettingsHost
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.icons.SnuggleIconsBrand
import com.snuggle.shared.ui.settings.AiLyricsConnectionTestSetting
import com.snuggle.shared.ui.settings.OpenRouterAuthSetting
import com.snuggle.shared.ui.settings.rememberAiLyricsConnectionTestState
import com.snuggle.shared.utils.XdgUtils
import com.snuggle.shared.utils.tryOpenUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.awt.Desktop
import java.io.File

@Composable
fun DesktopAccountSection(colorScheme: ColorScheme) {
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    val signedIn = AuthState.isSignedIn
    val lastFm by ScrobbleSessions.lastFmAccount.collectAsState()
    val listenBrainz by ScrobbleSessions.listenBrainzAccount.collectAsState()
    var lbTokenInput by remember(settings.listenBrainzToken) { mutableStateOf(settings.listenBrainzToken) }
    var signingOut by remember { mutableStateOf(false) }

    DesktopSettingsCard(
        title = "Account",
        icon = SnuggleIcons.Outlined.Person,
        colorScheme = colorScheme,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val avatar = AuthState.profilePicUrl ?: settings.accountThumbnail.ifBlank { null }
            if (signedIn && !avatar.isNullOrBlank()) {
                AsyncImage(
                    model = avatar,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(settings.accountName.ifBlank { "Signed in" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val info = listOf(settings.accountEmail, settings.accountChannelHandle).filter { it.isNotBlank() }.joinToString(" • ")
                    if (info.isNotBlank()) {
                        Text(info, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                    }
                }
                FilledTonalButton(
                    enabled = !signingOut,
                    onClick = {
                        scope.launch {
                            signingOut = true
                            AuthState.signOut()
                            signingOut = false
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = SnuggleIcons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (signingOut) "Signing out..." else "Sign out")
                }
            } else {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Not signed in", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text("Sign in to see your library. Browsing and playing work without it.", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        UiState.showSettings = false
                        UiState.showSignIn = true
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text("Sign in")
                }
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (signedIn) {
                FilledTonalButton(
                    onClick = {
                        UiState.showSettings = false
                        UiState.showSwitchChannel = true
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Switch Channel") }
                OutlinedButton(
                    onClick = {
                        UiState.showSettings = false
                        UiState.showTokenLogin = true
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Edit Token") }
            } else {
                OutlinedButton(
                    onClick = {
                        UiState.showSettings = false
                        UiState.showTokenLogin = true
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Token Login") }
            }
        }

        DesktopToggleRow(
            title = "YTM Sync",
            subtitle = "Keep library playlists, likes, and playback history synchronized.",
            checked = settings.ytmSync,
            colorScheme = colorScheme,
            onCheckedChange = { settings.ytmSync = it },
        )
    }

    DesktopSettingsCard(
        title = "Scrobbling",
        icon = SnuggleIcons.Outlined.BarChart,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            icon = SnuggleIconsBrand.LastFm,
            title = "Last.fm Scrobbling",
            subtitle = lastFm?.let { "Connected as ${it.account}" } ?: "Not signed in",
            checked = settings.lastFmEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.lastFmEnabled = it },
        )
        if (lastFm != null) {
            OutlinedButton(
                onClick = { scope.launch { ScrobbleSessions.disconnect(ScrobbleProvider.LAST_FM) } },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Disconnect Last.fm")
            }
        }

        DesktopToggleRow(
            title = "ListenBrainz Scrobbling",
            subtitle = listenBrainz?.let { "Connected (${it.account})" } ?: "Enter your ListenBrainz user token below.",
            checked = settings.listenBrainzEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.listenBrainzEnabled = it },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = lbTokenInput,
                onValueChange = { lbTokenInput = it },
                label = { Text("ListenBrainz Token") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                enabled = lbTokenInput.isNotBlank(),
                onClick = {
                    scope.launch {
                        ScrobbleSessions.connectListenBrainz("ListenBrainz", lbTokenInput.trim(), settings.listenBrainzApiUrl)
                    }
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Save")
            }
        }
    }
}

@Composable
private fun rememberDeviceConnectSettingsHost(): DeviceConnectSettingsHost {
    val manager = DesktopDeviceConnect.manager
    val scope = rememberCoroutineScope()
    LaunchedEffect(Settings.shared.deviceConnectEnabled) {
        if (Settings.shared.deviceConnectEnabled) manager.refreshPairingState()
    }
    return DeviceConnectSettingsHost(
        state = manager.state,
        playbackState = manager.remote.state,
        onEnabledChange = { enabled ->
            if (enabled) scope.launch { manager.enable(Unit) } else manager.disable()
        },
        onUpdateName = manager::updateDeviceName,
        onRescan = manager::rescan,
        onConnectDirect = manager::connectDirect,
        onPair = manager::pair,
        onCancelPairing = manager::rejectPairing,
        onForget = { id -> scope.launch { manager.forget(id) } },
    )
}

@Composable
fun DesktopSnuggleConnectSection(colorScheme: ColorScheme) {
    val host = rememberDeviceConnectSettingsHost()
    val state by host.state.collectAsState()
    val enabled = Settings.shared.deviceConnectEnabled
    var deviceName by remember(Settings.shared.deviceConnectDeviceName, state.localDeviceName) {
        mutableStateOf(Settings.shared.deviceConnectDeviceName.ifBlank { state.localDeviceName })
    }
    var directAddress by remember { mutableStateOf("") }
    val pairedIds = remember(state.pairedDevices) { state.pairedDevices.mapTo(mutableSetOf()) { it.deviceId } }

    DesktopSettingsCard(
        title = "Snuggle Connect",
        icon = SnuggleIcons.Outlined.Devices,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Enable Snuggle Connect",
            subtitle = if (state.serverRunning) "Discovery & server active" else "Pair with your phone over Wi-Fi for handoff and sync.",
            checked = enabled,
            colorScheme = colorScheme,
            onCheckedChange = host.onEnabledChange,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text("Desktop Device Name") },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = { host.onUpdateName(deviceName.trim()) },
                enabled = enabled && deviceName.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Rename")
            }
            OutlinedButton(
                onClick = host.onRescan,
                enabled = enabled && state.serverRunning,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Rescan")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = directAddress,
                onValueChange = { directAddress = it },
                label = { Text("Direct Connect IP:Port") },
                singleLine = true,
                enabled = enabled && state.serverRunning,
                modifier = Modifier.weight(1f),
            )
            FilledTonalButton(
                onClick = { host.onConnectDirect(directAddress.trim()) },
                enabled = enabled && state.serverRunning && directAddress.isNotBlank(),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Connect")
            }
        }

        if (state.peers.isNotEmpty() || state.pairedDevices.isNotEmpty()) {
            Text("Devices", style = MaterialTheme.typography.titleSmall, color = colorScheme.primary)
            state.peers.forEach { peer ->
                val paired = peer.id in pairedIds
                val req = state.pairingRequests.firstOrNull { it.deviceId == peer.id }
                val status =
                    deviceConnectPeerStatus(
                        peer = peer,
                        isPaired = paired,
                        pairingRequest = req,
                        showConnected = true,
                        showAvailable = peer.state != DeviceConnectManager.PeerState.DISCONNECTED,
                    )
                DesktopActionRow(
                    title = peer.name.ifBlank { peer.id },
                    subtitle = "${deviceConnectDeviceMetadata(peer.deviceType, peer.model)} • $status",
                    trailingContent = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (req != null) {
                                TextButton(onClick = { host.onCancelPairing(req.requestId) }) { Text("Cancel") }
                            }
                            FilledTonalButton(
                                onClick = { if (paired) host.onForget(peer.id) else host.onPair(peer.id) },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(if (paired) "Forget" else "Pair")
                            }
                        }
                    },
                    colorScheme = colorScheme,
                )
            }
        } else if (enabled) {
            Text(
                "No devices found yet on local network. Ensure Wi-Fi / LAN matches on both devices.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DesktopAiSection(
    colorScheme: ColorScheme,
    onOpenQuickSetup: () -> Unit,
) {
    val settings = Settings.shared
    val currentProvider = settings.lyricsAiProvider
    val testState = rememberAiLyricsConnectionTestState(currentProvider)

    var modelInput by remember(currentProvider, settings.lyricsAiModel) { mutableStateOf(settings.lyricsAiModel) }
    var apiKeyInput by remember(currentProvider) { mutableStateOf(settings.lyricsAiApiKeyFor(currentProvider)) }
    var baseUrlInput by remember(currentProvider, settings.lyricsAiBaseUrl) { mutableStateOf(settings.lyricsAiBaseUrl) }
    var showMcpAdvanced by remember { mutableStateOf(false) }

    // 1:1 port of mcpsettings.go card
    DesktopSettingsCard(
        title = "AI Control (MCP)",
        icon = SnuggleIcons.Outlined.AutoAwesome,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Local MCP server",
            subtitle = "Expose a local Model Context Protocol (MCP) endpoint so AI assistants like Claude, Cursor, or Antigravity can search YouTube Music, manage your queue, and control playback.",
            checked = settings.desktopMcpControlEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.desktopMcpControlEnabled = it },
        )
        if (settings.desktopMcpControlEnabled) {
            Text(
                text = "Preference saved. Standalone --mcp stdio transport is not bundled in KMP Desktop yet.",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
            )
        }
        var mcpCopiedNotice by remember { mutableStateOf<String?>(null) }
        val mcpConfigJson =
            "{\n  \"mcpServers\": {\n    \"snugglemusix\": {\n      \"command\": \"Snuggle Musix\",\n      \"args\": [\"--mcp\"]\n    }\n  }\n}"
        val mcpSetupPrompt =
            """Connect my running Snuggle Musix desktop app to this client as a local stdio MCP server named snugglemusix.

Snuggle Musix must be open with Settings > AI Control switched on.

$mcpConfigJson

Add or update only the snugglemusix entry."""
        Text(
            text = "All requests stay local on your machine. Paste the setup prompt below into your AI assistant and keep Snuggle Musix open while connected.",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(
                onClick = {
                    runCatching {
                        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
                            java.awt.datatransfer.StringSelection(mcpSetupPrompt),
                            null,
                        )
                    }
                    mcpCopiedNotice = "Setup prompt copied"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Copy setup prompt")
            }
            TextButton(onClick = { showMcpAdvanced = !showMcpAdvanced }, shapes = ButtonDefaults.shapes()) {
                Text(if (showMcpAdvanced) "Hide Advanced" else "Advanced")
            }
            mcpCopiedNotice?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = colorScheme.primary)
            }
        }
        if (showMcpAdvanced) {
            Surface(shape = RoundedCornerShape(16.dp), color = colorScheme.surfaceContainerHighest) {
                Text(
                    text = mcpConfigJson,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                )
            }
            FilledTonalButton(
                onClick = {
                    runCatching {
                        java.awt.Toolkit.getDefaultToolkit().systemClipboard.setContents(
                            java.awt.datatransfer.StringSelection(mcpConfigJson),
                            null,
                        )
                    }
                    mcpCopiedNotice = "JSON config copied"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Copy JSON config")
            }
        }
    }

    // AI Lyrics Translation & Providers card
    DesktopSettingsCard(
        title = "AI Lyrics Translation",
        icon = SnuggleIcons.Outlined.Translate,
        colorScheme = colorScheme,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Lyrics Translation", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("Translate lyrics live using your chosen provider", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(onClick = onOpenQuickSetup, shapes = ButtonDefaults.shapes()) {
                    Text("Guided Setup Wizard")
                }
                Switch(
                    checked = settings.lyricsAiTranslationEnabled,
                    onCheckedChange = {
                        settings.lyricsAiTranslationEnabled = it
                        if (it) settings.lyricsShowTranslations = true
                    },
                )
            }
        }

        Text("Provider Preset", style = MaterialTheme.typography.labelLarge, color = colorScheme.onSurface)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AiProviderPresets.all.forEach { preset ->
                FilterChip(
                    selected = currentProvider == preset.id,
                    onClick = {
                        settings.lyricsAiProvider = preset.id
                        if (preset.endpoint.isNotBlank()) settings.lyricsAiBaseUrl = preset.endpoint
                        if (preset.defaultModel.isNotBlank()) settings.lyricsAiModel = preset.defaultModel
                        modelInput = settings.lyricsAiModel
                        baseUrlInput = settings.lyricsAiBaseUrl
                        apiKeyInput = settings.lyricsAiApiKeyFor(preset.id)
                    },
                    label = { Text(preset.id) },
                )
            }
        }

        OutlinedTextField(
            value = modelInput,
            onValueChange = {
                modelInput = it
                settings.lyricsAiModel = it.trim()
            },
            label = { Text("Model ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = apiKeyInput,
            onValueChange = {
                apiKeyInput = it
                settings.setLyricsAiApiKey(currentProvider, it.trim())
            },
            label = { Text("$currentProvider API Key") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = baseUrlInput,
            onValueChange = {
                baseUrlInput = it
                settings.lyricsAiBaseUrl = it.trim()
            },
            label = { Text("Endpoint URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (currentProvider == "OpenRouter") {
            Surface(shape = RoundedCornerShape(14.dp), color = colorScheme.surfaceContainerHigh) {
                OpenRouterAuthSetting()
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = colorScheme.surfaceContainerHigh) {
            AiLyricsConnectionTestSetting(
                provider = currentProvider,
                oauthConnected = settings.lyricsOpenRouterOAuthKey.isNotBlank(),
                state = testState,
            )
        }

        DesktopToggleRow(
            title = "Enable Lyrics Romanization",
            checked = settings.lyricsRomanizationEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.lyricsRomanizationEnabled = it },
        )
        DesktopToggleRow(
            title = "Show Original Lyrics Alongside Translation",
            checked = settings.lyricsShowOriginalLyrics,
            colorScheme = colorScheme,
            onCheckedChange = { settings.lyricsShowOriginalLyrics = it },
        )
    }
}

@Composable
fun DesktopBehaviorAndShortcutsSection(colorScheme: ColorScheme) {
    val settings = Settings.shared
    val discordUser by DiscordRpcManager.currentUser.collectAsState()
    val discordStatus by DiscordRpcManager.connectionStatus.collectAsState()
    var detailsTpl by remember(settings.discordDetailsTemplate) { mutableStateOf(settings.discordDetailsTemplate) }
    var stateTpl by remember(settings.discordStateTemplate) { mutableStateOf(settings.discordStateTemplate) }

    // Exact match to settingspage.go L874 desktopCard
    DesktopSettingsCard(
        title = "Desktop",
        icon = SnuggleIcons.Outlined.Computer,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Track notifications",
            subtitle = "Announce each new track. Clicking one brings Snuggle Musix back.",
            checked = settings.desktopNotifyTrack,
            colorScheme = colorScheme,
            onCheckedChange = { settings.desktopNotifyTrack = it },
        )
        DesktopToggleRow(
            title = "Menu bar & tray icon",
            subtitle = "Keep Snuggle Musix in the tray with play, next and quit.",
            checked = settings.desktopShowTray,
            colorScheme = colorScheme,
            onCheckedChange = { settings.desktopShowTray = it },
        )
        DesktopToggleRow(
            title = "Close to tray",
            subtitle = "Closing the window keeps Snuggle Musix running in the tray instead of quitting.",
            checked = settings.minimizeToTrayOnClose,
            colorScheme = colorScheme,
            onCheckedChange = { settings.minimizeToTrayOnClose = it },
        )
        DesktopToggleRow(
            title = "Taskbar progress indicator",
            checked = settings.showTaskbarProgress,
            colorScheme = colorScheme,
            onCheckedChange = { settings.showTaskbarProgress = it },
        )
        DesktopToggleRow(
            title = "Use system window frame",
            subtitle = "Show native OS title bar (restart to apply).",
            checked = settings.enableSystemWindowFrame,
            colorScheme = colorScheme,
            onCheckedChange = { settings.enableSystemWindowFrame = it },
        )
        DesktopToggleRow(
            title = "Discord Rich Presence",
            subtitle =
                when {
                    discordUser != null -> "Connected as ${discordUser?.name ?: discordUser?.username}"
                    discordStatus == DiscordRpcManager.Status.Authorizing -> "Authorizing..."
                    discordStatus == DiscordRpcManager.Status.Connected -> "Connected"
                    else -> "Share the track, artist, cover and elapsed time while music plays."
                },
            checked = settings.enableDiscordIntegration,
            colorScheme = colorScheme,
            onCheckedChange = { enabled ->
                settings.enableDiscordIntegration = enabled
                if (enabled && settings.discordAccessToken.isBlank()) {
                    val session = DiscordRpcManager.auth.createSession()
                    tryOpenUrl(session.authorizeUrl) {}
                }
            },
        )
        if (settings.enableDiscordIntegration) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (settings.discordAccessToken.isBlank()) {
                    FilledTonalButton(
                        onClick = {
                            val session = DiscordRpcManager.auth.createSession()
                            tryOpenUrl(session.authorizeUrl) {}
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("Connect Discord") }
                } else {
                    OutlinedButton(onClick = { DiscordRpcManager.disconnect() }, shapes = ButtonDefaults.shapes()) {
                        Text("Disconnect Discord")
                    }
                }
            }
            DesktopToggleRow(
                title = "Show artist icon in presence",
                checked = settings.discordRpcShowArtistIcon,
                colorScheme = colorScheme,
                onCheckedChange = {
                    settings.discordRpcShowArtistIcon = it
                    DiscordRpcManager.notifySettingsChanged()
                },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = detailsTpl,
                    onValueChange = {
                        detailsTpl = it
                        settings.discordDetailsTemplate = it
                        DiscordRpcManager.notifySettingsChanged()
                    },
                    label = { Text("Details Template") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = stateTpl,
                    onValueChange = {
                        stateTpl = it
                        settings.discordStateTemplate = it
                        DiscordRpcManager.notifySettingsChanged()
                    },
                    label = { Text("State Template") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    val customShortcutsMap = remember(settings.desktopCustomShortcutsJson) {
        com.snuggle.desktop.input.parseCustomDesktopShortcuts(settings.desktopCustomShortcutsJson)
    }
    var recordingActionId by remember { mutableStateOf<String?>(null) }
    var shortcutProblem by remember { mutableStateOf<String?>(null) }
    val defaultShortcutActions =
        remember {
            listOf(
                Triple("play_pause", "Play or pause", "Space / K"),
                Triple("previous_track", "Previous track", "P / Shift + Left"),
                Triple("next_track", "Next track", "N / Shift + Right"),
                Triple("volume_up", "Volume up", "Up"),
                Triple("volume_down", "Volume down", "Down"),
                Triple("mute", "Mute", "M"),
                Triple("shuffle", "Shuffle", "S"),
                Triple("repeat", "Repeat", "R"),
                Triple("search", "Search", "Ctrl + K / Ctrl + F"),
                Triple("home", "Home", "Alt + 1"),
                Triple("explore", "Explore", "Alt + 2"),
                Triple("library", "Library", "Alt + 3"),
                Triple("settings", "Settings", "Ctrl + ,"),
                Triple("refresh", "Refresh the page", "F5 / Ctrl + R"),
                Triple("close_player", "Close the player panel", "Escape"),
                Triple("zoom_in", "Zoom in", "Ctrl + ="),
                Triple("zoom_out", "Zoom out", "Ctrl + -"),
                Triple("actual_size", "Actual size", "Ctrl + 0"),
            )
        }

    DesktopSettingsCard(
        title = "Keyboard",
        icon = SnuggleIcons.Outlined.Edit,
        colorScheme = colorScheme,
    ) {
        DesktopSettingRow(
            title = "Shortcuts",
            subtitle = "Choose a shortcut to change it, then press the new key combination.",
            colorScheme = colorScheme,
        ) {
            OutlinedButton(
                onClick = {
                    recordingActionId = null
                    shortcutProblem = null
                    settings.desktopCustomShortcutsJson = "{}"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Reset all")
            }
        }
        shortcutProblem?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.error)
        }
        defaultShortcutActions.forEach { (actionId, title, defaultLabel) ->
            val overrideLabel = customShortcutsMap[actionId]
            val isRecording = recordingActionId == actionId
            val focusRequester = remember(actionId) { FocusRequester() }
            LaunchedEffect(isRecording) {
                if (isRecording) runCatching { focusRequester.requestFocus() }
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .focusRequester(focusRequester)
                        .focusable()
                        .onPreviewKeyEvent { event ->
                            if (!isRecording || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val formatted = com.snuggle.desktop.input.formatDesktopShortcutEvent(event)
                            if (formatted != null) {
                                val next = customShortcutsMap.toMutableMap()
                                next[actionId] = formatted
                                settings.desktopCustomShortcutsJson = com.snuggle.desktop.input.encodeCustomDesktopShortcuts(next)
                                recordingActionId = null
                                shortcutProblem = null
                                true
                            } else if (event.key == Key.Escape) {
                                recordingActionId = null
                                true
                            } else {
                                false
                            }
                        },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (isRecording) {
                    Button(
                        onClick = { recordingActionId = null },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("Press the new keys…")
                    }
                } else {
                    FilledTonalButton(
                        onClick = {
                            shortcutProblem = null
                            recordingActionId = actionId
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(overrideLabel ?: defaultLabel)
                    }
                }
                if (overrideLabel != null) {
                    TextButton(
                        onClick = {
                            val next = customShortcutsMap.toMutableMap()
                            next.remove(actionId)
                            settings.desktopCustomShortcutsJson = com.snuggle.desktop.input.encodeCustomDesktopShortcuts(next)
                            if (recordingActionId == actionId) recordingActionId = null
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("Reset")
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = { UiState.showShortcutsDialog = true },
            shapes = ButtonDefaults.shapes(),
        ) {
            Text("View Full Shortcuts Sheet")
        }
    }
}

@Composable
fun DesktopStoragePrivacySection(
    colorScheme: ColorScheme,
    onOpenStats: () -> Unit,
    onOpenWrapped: () -> Unit,
) {
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val playEventCount by database.dao().eventCount().collectAsState(initial = 0)

    var confirmingClearHistory by remember { mutableStateOf(false) }
    var confirmingClearDownloads by remember { mutableStateOf(false) }
    var songCacheMb by remember { mutableIntStateOf(SongCacheManager.getCacheSizeMB().toInt()) }
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    DesktopSettingsCard(
        title = "Playback cache",
        icon = SnuggleIcons.Outlined.Storage,
        colorScheme = colorScheme,
    ) {
        var keepRecentText by remember { mutableStateOf(settings.desktopKeepRecentSongs.toString()) }
        var keepRecentError by remember { mutableStateOf<String?>(null) }
        var customCacheDir by remember { mutableStateOf(settings.desktopCacheDirectory) }

        Text("Keep recent songs", style = MaterialTheme.typography.bodyLarge, color = colorScheme.onSurface)
        Text(
            text = "Enter any non-negative whole number and apply. Set 0 to turn the song cache off.",
            style = MaterialTheme.typography.bodySmall,
            color = colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = keepRecentText,
                onValueChange = {
                    keepRecentText = it
                    keepRecentError = null
                },
                singleLine = true,
                label = { Text("Songs") },
                modifier = Modifier.width(140.dp),
            )
            FilledTonalButton(
                onClick = {
                    val parsed = keepRecentText.trim().toIntOrNull()
                    if (parsed != null && parsed >= 0) {
                        settings.desktopKeepRecentSongs = parsed
                        settings.songCacheEnabled = parsed > 0
                        keepRecentError = null
                        cacheNotice = if (parsed == 0) "Song cache turned off" else "Keeping up to $parsed recent songs"
                    } else {
                        keepRecentError = "Enter a whole number of 0 or more."
                    }
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Apply")
            }
        }
        keepRecentError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.error)
        }

        DesktopActionRow(
            title = "Cache folder",
            subtitle = customCacheDir.ifBlank { "Default: ${SongCacheManager.cacheDir.absolutePath}" },
            colorScheme = colorScheme,
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                val chooser = javax.swing.JFileChooser().apply {
                                    dialogTitle = "Choose audio cache folder"
                                    fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
                                    isAcceptAllFileFilterUsed = false
                                    if (customCacheDir.isNotBlank()) currentDirectory = java.io.File(customCacheDir)
                                }
                                if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                                    val chosen = chooser.selectedFile?.absolutePath.orEmpty()
                                    if (chosen.isNotBlank()) {
                                        settings.desktopCacheDirectory = chosen
                                        customCacheDir = chosen
                                        cacheNotice = "Cache folder updated (applies on next launch)"
                                    }
                                }
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("Choose folder")
                    }
                    if (customCacheDir.isNotBlank()) {
                        TextButton(
                            onClick = {
                                settings.desktopCacheDirectory = ""
                                customCacheDir = ""
                                cacheNotice = "Reset to default cache folder (applies on next launch)"
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("Reset")
                        }
                    }
                }
            },
        )

        DesktopToggleRow(
            title = "Song Cache",
            subtitle = "Cached: $songCacheMb MB (Max: ${settings.maxSongCacheSize} MB)",
            checked = settings.songCacheEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { settings.songCacheEnabled = it },
        )
        Text("Max Song Cache Size", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(256, 512, 1024, 2048, 4096).forEach { mb ->
                FilterChip(
                    selected = settings.maxSongCacheSize == mb,
                    onClick = { settings.maxSongCacheSize = mb },
                    label = { Text(if (mb >= 1024) "${mb / 1024} GB" else "$mb MB") },
                )
            }
        }
        Text("Image Cache Limit", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            desktopImageCacheLimitOptions(settings.maxImageCacheSize).forEach { mb ->
                FilterChip(
                    selected = settings.maxImageCacheSize.toLong() == mb,
                    onClick = { settings.maxImageCacheSize = mb.toInt() },
                    label = { Text(if (mb == 0L) "Off" else if (mb >= 1024L) "${mb / 1024} GB" else "$mb MB") },
                )
            }
        }

        val downloadDir = remember { DownloadManager.getDownloadDir().absolutePath }
        DesktopActionRow(
            title = "Cache & downloads folder",
            subtitle = downloadDir,
            colorScheme = colorScheme,
            trailingContent = {
                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val dir = DownloadManager.getDownloadDir().apply { mkdirs() }
                            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(dir)
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text("Open folder")
                }
            },
        )
        DesktopToggleRow(
            title = "Auto-download liked songs",
            checked = settings.autoDownloadOnLike,
            colorScheme = colorScheme,
            onCheckedChange = { settings.autoDownloadOnLike = it },
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    SongCacheManager.clearCache()
                    songCacheMb = 0
                    cacheNotice = "Song cache cleared"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Clear Song Cache")
            }
            OutlinedButton(
                onClick = {
                    DesktopImageLoader.clearCache()
                    cacheNotice = "Image cache cleared"
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Clear Image Cache")
            }
            if (!confirmingClearDownloads) {
                OutlinedButton(onClick = { confirmingClearDownloads = true }, shapes = ButtonDefaults.shapes()) {
                    Text("Clear All Downloads", color = colorScheme.error)
                }
            } else {
                OutlinedButton(onClick = { confirmingClearDownloads = false }, shapes = ButtonDefaults.shapes()) {
                    Text("Keep Downloads")
                }
                Button(
                    onClick = {
                        confirmingClearDownloads = false
                        runCatching { DownloadManager.clearAllDownloads() }
                        cacheNotice = "All downloads deleted"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text("Delete All Downloads")
                }
            }
        }
        cacheNotice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.primary) }
    }

    DesktopSettingsCard(
        title = "Privacy",
        icon = SnuggleIcons.Outlined.Shield,
        colorScheme = colorScheme,
    ) {
        var usagePingOn by remember { mutableStateOf(settings.desktopUsagePingEnabled) }
        var usagePingDetails by remember { mutableStateOf(settings.desktopUsagePingDetails) }
        DesktopToggleRow(
            title = "Anonymous ping",
            subtitle = "Opt in to anonymous usage telemetry. Carries a random ID and nothing personal.",
            checked = usagePingOn,
            colorScheme = colorScheme,
            onCheckedChange = {
                usagePingOn = it
                settings.desktopUsagePingEnabled = it
            },
        )
        if (usagePingOn) {
            DesktopToggleRow(
                title = "System details",
                subtitle = "Include the OS, architecture and Snuggle Musix version with the ping.",
                checked = usagePingDetails,
                colorScheme = colorScheme,
                onCheckedChange = {
                    usagePingDetails = it
                    settings.desktopUsagePingDetails = it
                },
            )
        }
        DesktopToggleRow(
            title = "Crash reports",
            subtitle = "When Snuggle Musix crashes, send anonymized details to Sentry. Off unless you turn it on.",
            checked = settings.sentryEnabled,
            colorScheme = colorScheme,
            onCheckedChange = { SentryManager.setEnabled(it) },
        )
        DesktopToggleRow(
            title = "Verbose diagnostic logging",
            checked = settings.enableLogging,
            colorScheme = colorScheme,
            onCheckedChange = { settings.enableLogging = it },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = { tryOpenUrl("https://prasanna0705.netlify.app/Snuggle-Musix") {} },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("What is sent")
            }
        }
    }

    // 1:1 port of historysettings.go card
    DesktopSettingsCard(
        title = "Listening history",
        icon = SnuggleIcons.Outlined.History,
        colorScheme = colorScheme,
    ) {
        DesktopToggleRow(
            title = "Pause listen history",
            checked = settings.pauseListenHistory,
            colorScheme = colorScheme,
            onCheckedChange = { settings.pauseListenHistory = it },
        )
        DesktopToggleRow(
            title = "Pause search history",
            checked = settings.pauseSearchHistory,
            colorScheme = colorScheme,
            onCheckedChange = { settings.pauseSearchHistory = it },
        )
        DesktopToggleRow(
            title = "Hide recent searches",
            checked = settings.hideRecentSearches,
            colorScheme = colorScheme,
            onCheckedChange = { settings.hideRecentSearches = it },
        )

        DesktopSettingRow(
            title = "Plays",
            subtitle = if (playEventCount == 0) "No plays are kept on this device." else "$playEventCount plays are kept on this device, for the stats.",
            colorScheme = colorScheme,
        ) {
            if (playEventCount == 0) {
                FilledTonalButton(onClick = {}, enabled = false, shapes = ButtonDefaults.shapes()) {
                    Text("Clear history")
                }
            } else if (!confirmingClearHistory) {
                FilledTonalButton(onClick = { confirmingClearHistory = true }, shapes = ButtonDefaults.shapes()) {
                    Text("Clear history")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { confirmingClearHistory = false }, shapes = ButtonDefaults.shapes()) {
                        Text("Keep")
                    }
                    Button(
                        onClick = {
                            confirmingClearHistory = false
                            scope.launch {
                                withContext(Dispatchers.IO) { database.dao().clearListenHistory() }
                                cacheNotice = "Listening history cleared"
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text("Delete all plays")
                    }
                }
            }
        }

        DesktopSettingRow(
            title = "Listening stats",
            subtitle = "Plays per day, most played tracks and artists.",
            colorScheme = colorScheme,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onOpenStats, shapes = ButtonDefaults.shapes()) {
                    Text("Show stats")
                }
                FilledTonalButton(onClick = onOpenWrapped, shapes = ButtonDefaults.shapes()) {
                    Text("Snuggle Wrapped")
                }
            }
        }
    }
}

@Composable
fun DesktopAboutSection(
    colorScheme: ColorScheme,
    onOpenPlaybackLogs: () -> Unit,
    onOpenAppLogs: () -> Unit,
    onOpenUptime: () -> Unit,
    onOpenDevtools: () -> Unit,
) {
    val settings = Settings.shared
    val scope = rememberCoroutineScope()
    var tapCount by remember { mutableIntStateOf(0) }
    var releases by remember { mutableStateOf<List<GitHubDesktopRelease>>(emptyList()) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateMessage by remember { mutableStateOf<String?>(null) }
    var canInstallUpdate by remember { mutableStateOf(false) }
    val downloadProgress by DesktopUpdateManager.downloadProgress.collectAsState()

    LaunchedEffect(Unit) {
        releases = DesktopUpdateManager.cachedReleases()
        val latest = releases.firstOrNull()
        if (latest != null) {
            canInstallUpdate = DesktopUpdateManager.canInstall(latest)
        }
    }

    // 1:1 port of settingsabout.go aboutCard
    DesktopSettingsCard(
        title = "Snuggle Musix",
        icon = SnuggleIcons.Outlined.Info,
        colorScheme = colorScheme,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        tapCount++
                        if (tapCount >= 7) {
                            tapCount = 0
                            settings.setDevtoolsEnabled(true)
                            onOpenDevtools()
                        }
                    }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Snuggle Musix ${BuildConfig.APP_VERSION}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("Developed by Abberant (Prasanna).", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.12f))
        DesktopSettingRow(
            title = "Website",
            subtitle = "prasanna0705.netlify.app/Snuggle-Musix",
            colorScheme = colorScheme,
        ) {
            FilledTonalButton(onClick = { tryOpenUrl("https://prasanna0705.netlify.app/Snuggle-Musix") {} }, shapes = ButtonDefaults.shapes()) {
                Text("Visit")
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.12f))
        DesktopSettingRow(
            title = "GitHub",
            subtitle = "github.com/prasanna172605",
            colorScheme = colorScheme,
        ) {
            FilledTonalButton(onClick = { tryOpenUrl("https://github.com/prasanna172605") {} }, shapes = ButtonDefaults.shapes()) {
                Text("Visit")
            }
        }
    }

    // Updates card matching settingsabout.go updatesCard
    DesktopSettingsCard(
        title = "Updates",
        icon = SnuggleIcons.Outlined.Refresh,
        colorScheme = colorScheme,
    ) {
        DesktopSettingRow(
            title = "Snuggle Musix ${BuildConfig.APP_VERSION}",
            subtitle = updateMessage ?: "Checks version tags from GitHub releases.",
            colorScheme = colorScheme,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val latest = releases.firstOrNull()
                if (latest != null && canInstallUpdate) {
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                DesktopUpdateManager.downloadAndLaunch(latest.version)
                                    .onFailure { updateMessage = it.message ?: "Update launch failed" }
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(downloadProgress?.let { "Downloading $it%" } ?: "Install v${latest.version}")
                    }
                }
                FilledTonalButton(
                    enabled = !checkingUpdate,
                    onClick = {
                        scope.launch {
                            checkingUpdate = true
                            updateMessage = null
                            DesktopUpdateManager.check().fold(
                                onSuccess = { list ->
                                    releases = list
                                    val newest = list.firstOrNull()
                                    canInstallUpdate = newest?.let { DesktopUpdateManager.canInstall(it) } ?: false
                                    updateMessage =
                                        if (newest == null) "You are on the latest version."
                                        else "Snuggle Musix v${newest.version} is available."
                                },
                                onFailure = { err ->
                                    updateMessage = "Update check failed: ${err.message}"
                                },
                            )
                            checkingUpdate = false
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (checkingUpdate) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text(if (checkingUpdate) "Checking…" else "Check for updates")
                    }
                }
            }
        }
        DesktopToggleRow(
            title = "Check automatically",
            subtitle = "Check GitHub releases for a new version once a day.",
            checked = settings.checkForUpdates,
            colorScheme = colorScheme,
            onCheckedChange = { settings.checkForUpdates = it },
        )
    }

    // Playback tools card matching settingsabout.go toolsCard
    var ffmpegVersion by remember { mutableStateOf("Looking up…") }
    var ytDlpVersion by remember { mutableStateOf("Looking up…") }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            ffmpegVersion =
                runCatching {
                    val proc = ProcessBuilder("ffmpeg", "-version").redirectErrorStream(true).start()
                    proc.inputStream.bufferedReader().readLine()?.takeIf { it.isNotBlank() } ?: "Not on PATH"
                }.getOrElse { "Bundled / JVM" }
            ytDlpVersion =
                runCatching {
                    val proc = ProcessBuilder("yt-dlp", "--version").redirectErrorStream(true).start()
                    proc.inputStream.bufferedReader().readLine()?.takeIf { it.isNotBlank() } ?: "Not on PATH"
                }.getOrElse { "Native NewPipe / Innertube" }
        }
    }
    DesktopSettingsCard(
        title = "Playback tools",
        icon = SnuggleIcons.Outlined.Settings,
        colorScheme = colorScheme,
    ) {
        DesktopActionRow(
            title = "Stream resolver",
            subtitle = "Finds the audio of each track via NewPipe / Innertube or yt-dlp if installed.",
            trailingText = ytDlpVersion,
            colorScheme = colorScheme,
        )
        DesktopActionRow(
            title = "ffmpeg",
            subtitle = "Decodes audio for playback.",
            trailingText = ffmpegVersion,
            colorScheme = colorScheme,
        )
    }

    // Diagnostics card matching settingsabout.go reportCard
    DesktopSettingsCard(
        title = "Diagnostics",
        icon = SnuggleIcons.Outlined.Warning,
        colorScheme = colorScheme,
    ) {
        DesktopSettingRow(
            title = "Something not working?",
            subtitle = "Open GitHub with the Snuggle Musix version details. Nothing about your account or listening is included.",
            colorScheme = colorScheme,
        ) {
            FilledTonalButton(
                onClick = { tryOpenUrl("https://github.com/prasanna172605/Snugle-Musix/issues/new") {} },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Report a problem")
            }
        }
    }

    // Logs & Diagnostics card matching settingsabout.go logsCard
    DesktopSettingsCard(
        title = "Logs & Diagnostics",
        icon = SnuggleIcons.Outlined.Description,
        colorScheme = colorScheme,
    ) {
        DesktopSettingRow(
            title = "Log files",
            subtitle = "Snuggle Musix keeps a log of what it does and what goes wrong, with no passwords or cookies in it.",
            colorScheme = colorScheme,
        ) {
            FilledTonalButton(
                onClick = {
                    runCatching {
                        val dir = com.snuggle.desktop.utils.AppLogger.getLogDirectory()
                        if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(dir)
                    }
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text("Open logs folder")
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = onOpenPlaybackLogs, shapes = ButtonDefaults.shapes()) {
                Text("Playback Logs")
            }
            OutlinedButton(onClick = onOpenAppLogs, shapes = ButtonDefaults.shapes()) {
                Text("Application Logs")
            }
            OutlinedButton(onClick = onOpenUptime, shapes = ButtonDefaults.shapes()) {
                Text("Service Uptime")
            }
            if (settings.devtoolsUnlocked) {
                OutlinedButton(onClick = onOpenDevtools, shapes = ButtonDefaults.shapes()) {
                    Text("Developer Options")
                }
            }
        }
    }
}
