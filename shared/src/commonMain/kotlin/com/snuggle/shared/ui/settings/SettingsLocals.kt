package com.snuggle.shared.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.snuggle.shared.model.SongItem

val LocalSettingsPageBottomPadding = compositionLocalOf { 0.dp }

val LocalSettingsPageHasTopBar = compositionLocalOf { false }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSettingsPageScrollBehavior(compactTopBar: Boolean = false): TopAppBarScrollBehavior? =
    if (compactTopBar) null else TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

fun connectedShape(
    first: Boolean,
    last: Boolean,
    outer: Dp = 20.dp,
    inner: Dp = 5.dp,
): Shape =
    RoundedCornerShape(
        topStart = if (first) outer else inner,
        topEnd = if (first) outer else inner,
        bottomStart = if (last) outer else inner,
        bottomEnd = if (last) outer else inner,
    )

@Composable
fun SettingsNavigationRow(
    title: String,
    icon: ImageVector,
    iconSize: Dp = 24.dp,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailingContent: (@Composable () -> Unit)? = null,
    first: Boolean = true,
    last: Boolean = true,
    onClick: () -> Unit,
    focusModifier: @Composable (Shape) -> Modifier = { Modifier },
    subtitle: String? = null,
) {
    val itemShape = connectedShape(first = first, last = last)
    Surface(
        shape = itemShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.then(focusModifier(itemShape)).fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailingContent?.invoke()
        }
    }
}

data class IntegrationPlaybackState(
    val song: SongItem,
    val artworkUrl: String? = song.thumbnail,
    val artistArtworkUrl: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val playbackSpeed: Float = 1f,
)

fun integrationStatus(
    enabled: Boolean,
    summary: String? = null,
): String =
    when {
        !enabled -> "Disabled"
        !summary.isNullOrBlank() -> summary
        else -> "Enabled"
    }

@Composable
fun SettingsPageScreen(
    page: SettingsPageRegistration,
    onNavigateBack: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
) {
    com.snuggle.shared.ui.screens.settings.SnuggleSettingsSubpageScaffold(
        title = page.title,
        onBack = onNavigateBack,
    ) {
        page.groups.forEach { group ->
            if (group.items.isNotEmpty()) {
                val items = group.items.mapNotNull { item ->
                    when (item.control) {
                        SettingsControl.ACTION -> com.snuggle.shared.ui.screens.settings.Material3SettingsItem(
                            title = { Text(item.title) },
                            description = item.description?.let { { Text(it) } },
                            enabled = group.enabled && item.enabled,
                            onClick = item.onClick,
                        )
                        SettingsControl.SWITCH, SettingsControl.MAIN_SWITCH -> com.snuggle.shared.ui.screens.settings.snuggleSwitchItem(
                            title = item.title,
                            description = item.description,
                            checked = item.checked == true,
                            enabled = group.enabled && item.enabled,
                            onCheckedChange = { checked -> item.onCheckedChange?.invoke(checked) },
                        )
                        else -> null
                    }
                }
                if (items.isNotEmpty()) {
                    com.snuggle.shared.ui.screens.settings.Material3SettingsGroup(
                        title = group.title.takeIf { it.isNotBlank() },
                        items = items,
                    )
                    Spacer(Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.size(bottomContentPadding))
    }
}
