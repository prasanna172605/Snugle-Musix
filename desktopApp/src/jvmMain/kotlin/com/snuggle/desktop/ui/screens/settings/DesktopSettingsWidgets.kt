@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.snuggle.desktop.ui.screens.settings

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.shared.ui.icons.SnuggleIcons
import kotlin.math.roundToInt

val LocalSettingsSearchQuery = compositionLocalOf { "" }

enum class DesktopSettingsCategory(
    val label: String,
    val subtitle: String,
) {
    ACCOUNT("Account", "Manage your YouTube Music session and connected profile."),
    SNUGGLE_CONNECT("Snuggle Connect", "Pair with your phone over Wi-Fi for playback handoff, account login, and playlist sync."),
    APPEARANCE("Appearance", "Customize theme mode, dynamic colors, player progress bar, and UI zoom."),
    PLAYBACK_SOUND("Playback & Sound", "Configure audio quality, crossfade, AI track filtering, loudness, and equalizer."),
    AI_CONTROL("AI Control", "Connect local AI assistants via Model Context Protocol (MCP) & configure AI lyrics."),
    DESKTOP_SHORTCUTS("Desktop & Shortcuts", "System integrations, notifications, tray, Discord Rich Presence, and keyboard shortcuts."),
    STORAGE_PRIVACY("Storage & Privacy", "Manage song cache, diagnostics telemetry, backup & listening history."),
    ABOUT("About", "App info, updates, diagnostics, and logs."),
    DEVTOOLS("Developer Options", "Playback client overrides, render backend & crash logs."),
}

enum class DesktopSettingsSubpage {
    NONE,
    EQUALIZER,
    STATS,
    WRAPPED,
    PLAYBACK_LOGS,
    UPTIME,
    DEVTOOLS,
    AI_SETUP,
}

data class DesktopSearchEntry(
    val category: DesktopSettingsCategory,
    val sectionHeading: String,
    val title: String,
    val subtitle: String,
    val keywords: List<String> = emptyList(),
)

// Exact 12 swatches from D:\Snuggle-Musix-Desktop-1.0 settingspage.go
val DesktopSeedSwatches: List<Pair<String, Long>> =
    listOf(
        "Violet" to 0xFF6750A4L,
        "Indigo" to 0xFF4C5ED6L,
        "Blue" to 0xFF1B6EF3L,
        "Sky" to 0xFF0288D1L,
        "Teal" to 0xFF00897BL,
        "Green" to 0xFF2E8B3AL,
        "Lime" to 0xFF7A9A00L,
        "Amber" to 0xFFD99A00L,
        "Orange" to 0xFFE0620DL,
        "Red" to 0xFFD6323AL,
        "Rose" to 0xFFD81B78L,
        "Orchid" to 0xFFA73FC0L,
    )

fun hueFromArgbColor(argb: Long): Float {
    val c = Color((0xFF000000L or (argb and 0xFFFFFFL)))
    val r = c.red
    val g = c.green
    val b = c.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    if (d <= 1e-4f) return 14f
    val h =
        when (max) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f))
            g -> ((b - r) / d + 2f)
            else -> ((r - g) / d + 4f)
        }
    return ((h * 60f) % 360f).coerceIn(0f, 360f)
}

fun argbFromHue(hue: Float, saturation: Float = 0.72f, value: Float = 0.90f): Long {
    val c = Color.hsv(hue.coerceIn(0f, 360f), saturation, value)
    return c.toArgb().toLong() and 0xFFFFFFFFL
}

internal fun desktopSettingsCardColor(colorScheme: ColorScheme): Color =
    if (colorScheme.surfaceContainerLow == Color.Black) Color(0xFF1B1B22) else colorScheme.surfaceContainerLow

@Composable
fun DesktopSettingsCard(
    title: String,
    icon: ImageVector = SnuggleIcons.Outlined.Settings,
    colorScheme: ColorScheme,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = desktopSettingsCardColor(colorScheme),
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.18f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
            }
            content()
        }
    }
}

@Composable
fun DesktopSegmentedButtons(
    options: List<String>,
    selectedIndex: Int,
    colorScheme: ColorScheme,
    onSelect: (Int) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Surface(
                    shape = CircleShape,
                    color = if (selected) colorScheme.secondaryContainer else Color.Transparent,
                    modifier =
                        Modifier
                            .clip(CircleShape)
                            .clickable { onSelect(index) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DesktopSettingRow(
    title: String,
    subtitle: String? = null,
    colorScheme: ColorScheme,
    trailingContent: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        trailingContent()
    }
}

@Composable
fun DesktopToggleRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    colorScheme: ColorScheme,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.38f),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) colorScheme.onSurfaceVariant else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = if (enabled) onCheckedChange else null,
            thumbContent = {
                Icon(
                    imageVector = if (checked) SnuggleIcons.Filled.Check else SnuggleIcons.Filled.Close,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            },
        )
    }
}

@Composable
fun DesktopActionRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    enabled: Boolean = true,
    colorScheme: ColorScheme,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .then(if (enabled && onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colorScheme.onSurface else colorScheme.onSurface.copy(alpha = 0.38f),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) colorScheme.onSurfaceVariant else colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        } else if (!trailingText.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
fun DesktopMorphingSwatch(
    name: String,
    argb: Long,
    selected: Boolean,
    colorScheme: ColorScheme,
    onClick: () -> Unit,
) {
    val fill = Color((0xFF000000L or (argb and 0xFFFFFFL)))
    val luminance = (0.299f * fill.red + 0.587f * fill.green + 0.114f * fill.blue)
    val checkTint = if (luminance > 0.65f) Color(0xFF18181B) else Color.White
    val cornerRadius by animateDpAsState(targetValue = if (selected) 14.dp else 24.dp, label = "swatchRadius")
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .clip(shape)
                .background(fill)
                .border(
                    width = 2.5.dp,
                    color = if (selected) colorScheme.surface else colorScheme.outlineVariant.copy(alpha = 0.25f),
                    shape = shape,
                )
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(SnuggleIcons.Filled.Check, contentDescription = name, tint = checkTint, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
fun DesktopHueSlider(
    hue: Float,
    colorScheme: ColorScheme,
    onHueChange: (Float) -> Unit,
) {
    val spectrum =
        listOf(
            Color.Red,
            Color.Yellow,
            Color.Green,
            Color.Cyan,
            Color.Blue,
            Color.Magenta,
            Color.Red,
        )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Hue",
            style = MaterialTheme.typography.labelLarge,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(36.dp),
        )
        Box(modifier = Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp).clip(CircleShape)) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(spectrum),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
            }
            Slider(
                value = hue.coerceIn(0f, 360f),
                onValueChange = onHueChange,
                valueRange = 0f..360f,
                colors =
                    SliderDefaults.colors(
                        thumbColor = Color(argbFromHue(hue)),
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            text = "${hue.roundToInt()}°",
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(36.dp),
        )
    }
}

fun buildDesktopSearchEntries(includeDevtools: Boolean): List<DesktopSearchEntry> =
    buildList {
        add(DesktopSearchEntry(DesktopSettingsCategory.ACCOUNT, "Account and Sync", "Account & YTM Sync", "Sign in, switch channel, Last.fm & ListenBrainz scrobbling", listOf("login", "account", "channel", "lastfm", "listenbrainz", "sync")))
        add(DesktopSearchEntry(DesktopSettingsCategory.SNUGGLE_CONNECT, "Account and Sync", "Snuggle Connect", "Pair with your phone for playback handoff, playlists & remote control", listOf("connect", "pair", "handoff", "mobile", "lan", "sync")))
        add(DesktopSearchEntry(DesktopSettingsCategory.APPEARANCE, "Appearance and sound", "Appearance", "Theme, colour source, 12 swatches, hue slider, palette tiles, wavy progress bar & zoom", listOf("theme", "dark", "light", "color", "colour", "violet", "orange", "hue", "palette", "matugen", "artwork", "wavy", "zoom")))
        add(DesktopSearchEntry(DesktopSettingsCategory.PLAYBACK_SOUND, "Playback", "Playback & Audio", "Audio quality, Force Opus, normalize loudness, equaliser, crossfade & AI filter", listOf("playback", "opus", "quality", "equalizer", "equaliser", "normalize", "crossfade", "ai", "skip", "extensions")))
        add(DesktopSearchEntry(DesktopSettingsCategory.AI_CONTROL, "System", "AI Control (MCP) & Lyrics", "Local MCP server for Claude, Cursor & Antigravity + AI lyrics translation", listOf("mcp", "ai", "agent", "claude", "cursor", "antigravity", "translate", "lyrics", "openrouter", "deepl")))
        add(DesktopSearchEntry(DesktopSettingsCategory.DESKTOP_SHORTCUTS, "System", "Desktop & Shortcuts", "Track notifications, system tray icon, Discord Rich Presence & keyboard shortcuts", listOf("desktop", "tray", "notifications", "discord", "rpc", "shortcuts", "keys")))
        add(DesktopSearchEntry(DesktopSettingsCategory.STORAGE_PRIVACY, "Storage and privacy", "Storage, Privacy & History", "Playback cache, download folder, telemetry, clear listening history & stats", listOf("storage", "cache", "downloads", "privacy", "telemetry", "sentry", "history", "stats", "wrapped")))
        add(DesktopSearchEntry(DesktopSettingsCategory.ABOUT, "About", "About, Updates & Logs", "Version info, Abberant, GitHub, updates, playback tools & logs folder", listOf("about", "version", "abberant", "github", "website", "updates", "logs", "uptime")))
        if (includeDevtools) {
            add(DesktopSearchEntry(DesktopSettingsCategory.DEVTOOLS, "About", "Developer Options", "Playback client override, render backend & crash logs", listOf("devtools", "debug", "client", "render")))
        }
    }
