@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.desktop.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.snuggle.desktop.crash.DesktopCrashRecovery
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.utils.DesktopRenderBackend
import com.snuggle.desktop.utils.desktopRenderBackends
import com.metrolist.innertubex.extraction.strategy.PlaybackClientCatalog
import com.metrolist.innertubex.extraction.strategy.PlaybackClientManifest
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.crash_logs
import com.snuggle.shared.generated.resources.crash_restart
import com.snuggle.shared.generated.resources.devtools_playback_client
import com.snuggle.shared.generated.resources.devtools_playback_client_automatic
import com.snuggle.shared.generated.resources.devtools_playback_client_automatic_description
import com.snuggle.shared.generated.resources.devtools_playback_client_diagnostics_description
import com.snuggle.shared.generated.resources.devtools_playback_client_legend_access
import com.snuggle.shared.generated.resources.devtools_playback_client_legend_content
import com.snuggle.shared.generated.resources.devtools_playback_client_sabr_first
import com.snuggle.shared.generated.resources.devtools_playback_client_sabr_first_description
import com.snuggle.shared.generated.resources.devtools_render_backend
import com.snuggle.shared.generated.resources.devtools_render_backend_auto
import com.snuggle.shared.generated.resources.devtools_render_backend_description
import com.snuggle.shared.generated.resources.devtools_render_backend_direct3d
import com.snuggle.shared.generated.resources.devtools_render_backend_metal
import com.snuggle.shared.generated.resources.devtools_render_backend_opengl
import com.snuggle.shared.generated.resources.devtools_render_backend_software
import com.snuggle.shared.generated.resources.devtools_switch_description
import com.snuggle.shared.generated.resources.devtools_title
import com.snuggle.shared.generated.resources.settings_crash_reports_summary
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.crash.CrashLogsScreen
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.settings.CapabilityStatusKey
import com.snuggle.shared.ui.settings.ClientAccessKey
import com.snuggle.shared.ui.settings.ClientAccessLabel
import com.snuggle.shared.ui.settings.ClientCapabilityChips
import com.snuggle.shared.ui.utils.DragScrollableColumn
import org.jetbrains.compose.resources.stringResource

@Composable
fun DevtoolsSettingsScreen(colorScheme: ColorScheme) {
    var showCrashLogs by remember { mutableStateOf(false) }
    if (showCrashLogs) {
        CrashLogsScreen(DesktopCrashRecovery.store, onClose = { showCrashLogs = false }, onShare = DesktopCrashRecovery::share)
        return
    }
    var devtoolsEnabled by remember { mutableStateOf(true) }
    val storedClientId = Settings.shared.devtoolsPlaybackClient
    val initialClientId =
        storedClientId.takeIf(PlaybackClientCatalog::isDevtoolsSelectionAllowed)
            ?: PlaybackClientCatalog.AUTOMATIC_ID
    var selectedClientId by remember {
        mutableStateOf(initialClientId)
    }
    LaunchedEffect(initialClientId, storedClientId) {
        if (initialClientId != storedClientId) {
            Settings.shared.devtoolsPlaybackClient = initialClientId
        }
    }
    val automaticTitle = stringResource(Res.string.devtools_playback_client_automatic)
    val automaticDescription = stringResource(Res.string.devtools_playback_client_automatic_description)
    val sabrFirstTitle = stringResource(Res.string.devtools_playback_client_sabr_first)
    val sabrFirstDescription = stringResource(Res.string.devtools_playback_client_sabr_first_description)
    val options =
        remember(automaticTitle, automaticDescription, sabrFirstTitle, sabrFirstDescription) {
            listOf(
                ClientRow(
                    id = PlaybackClientCatalog.AUTOMATIC_ID,
                    title = automaticTitle,
                    description = automaticDescription,
                ),
                ClientRow(
                    id = PlaybackClientCatalog.SABR_FIRST_ID,
                    title = sabrFirstTitle,
                    description = sabrFirstDescription,
                ),
            ) +
                PlaybackClientCatalog.devtoolsOverrideOptions.map { option ->
                    ClientRow(
                        id = option.id,
                        title = option.displayName,
                        description =
                            "${option.client.clientName} ·\u00a0${option.client.clientVersion} ·\u00a0" +
                                if (option.client.useSabr) "SABR" else "Direct",
                        manifest = option.manifest,
                    )
                }
        }

    DragScrollableColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            DesktopSettingsCard(
                title = stringResource(Res.string.devtools_title),
                icon = SnuggleIcons.Outlined.Adb,
                colorScheme = colorScheme,
            ) {
                DesktopToggleRow(
                    title = stringResource(Res.string.devtools_title),
                    subtitle = stringResource(Res.string.devtools_switch_description),
                    checked = devtoolsEnabled,
                    colorScheme = colorScheme,
                    onCheckedChange = { enabled ->
                        devtoolsEnabled = enabled
                        Settings.shared.setDevtoolsEnabled(enabled)
                    },
                )
                TextButton(onClick = { showCrashLogs = true }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.crash_logs))
                }
                Text(
                    stringResource(Res.string.settings_crash_reports_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!devtoolsEnabled) return@DragScrollableColumn
        item {
            RenderBackendSettings(colorScheme)
        }
        item {
            PlaybackEventLogSection()
        }
        item {
            DesktopSettingsCard(
                title = stringResource(Res.string.devtools_playback_client),
                icon = SnuggleIcons.Outlined.MusicNote,
                colorScheme = colorScheme,
            ) {
                Text(
                    stringResource(Res.string.devtools_playback_client_diagnostics_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Res.string.devtools_playback_client_legend_content), style = MaterialTheme.typography.labelLarge)
                    CapabilityStatusKey(Modifier.padding(top = 4.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Res.string.devtools_playback_client_legend_access), style = MaterialTheme.typography.labelLarge)
                    ClientAccessKey(Modifier.padding(top = 4.dp))
                }
                options.forEach { option ->
                    val selected = selectedClientId == option.id
                    DesktopActionRow(
                        title = if (selected) "✓ ${option.title}" else option.title,
                        subtitle = option.description,
                        enabled = option.enabled,
                        colorScheme = colorScheme,
                        onClick = {
                            selectedClientId = option.id
                            Settings.shared.devtoolsPlaybackClient = option.id
                        },
                    )
                    option.manifest?.let { manifest ->
                        Column(
                            modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ClientCapabilityChips(manifest)
                            ClientAccessLabel(manifest.authentication)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderBackendSettings(colorScheme: ColorScheme) {
    val backends = remember { desktopRenderBackends() }
    var selected by remember {
        mutableStateOf(backends.firstOrNull { it.name == Settings.shared.desktopRenderBackend } ?: DesktopRenderBackend.AUTO)
    }
    DesktopSettingsCard(
        title = stringResource(Res.string.devtools_render_backend),
        icon = SnuggleIcons.Outlined.Computer,
        colorScheme = colorScheme,
    ) {
        DesktopActionRow(
            title = stringResource(Res.string.devtools_render_backend_description),
            colorScheme = colorScheme,
            trailingContent = {
                TextButton(onClick = { UiState.restartRequested = true }, shapes = ButtonDefaults.shapes()) {
                    Text(stringResource(Res.string.crash_restart))
                }
            },
        )
        backends.forEach { backend ->
            val label =
                stringResource(
                    when (backend) {
                        DesktopRenderBackend.AUTO -> Res.string.devtools_render_backend_auto
                        DesktopRenderBackend.DIRECT3D -> Res.string.devtools_render_backend_direct3d
                        DesktopRenderBackend.OPENGL -> Res.string.devtools_render_backend_opengl
                        DesktopRenderBackend.SOFTWARE -> Res.string.devtools_render_backend_software
                        DesktopRenderBackend.METAL -> Res.string.devtools_render_backend_metal
                    },
                )
            DesktopActionRow(
                title = if (selected == backend) "✓ $label" else label,
                colorScheme = colorScheme,
                onClick = {
                    selected = backend
                    Settings.shared.desktopRenderBackend = backend.name
                },
            )
        }
    }
}

private data class ClientRow(
    val id: String,
    val title: String,
    val description: String,
    val manifest: PlaybackClientManifest? = null,
    val enabled: Boolean = true,
)
