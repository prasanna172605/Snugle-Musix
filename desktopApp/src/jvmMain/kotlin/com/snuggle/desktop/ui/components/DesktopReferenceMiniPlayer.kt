@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.desktop.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.state.content.ArtistState
import com.snuggle.desktop.state.playback.ListenTogetherState
import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.expand
import com.snuggle.shared.generated.resources.fullscreen
import com.snuggle.shared.generated.resources.menu_repeat_all
import com.snuggle.shared.generated.resources.menu_repeat_off
import com.snuggle.shared.generated.resources.menu_repeat_one
import com.snuggle.shared.generated.resources.menu_shuffle_off
import com.snuggle.shared.generated.resources.menu_shuffle_on
import com.snuggle.shared.generated.resources.more
import com.snuggle.shared.generated.resources.next
import com.snuggle.shared.generated.resources.not_playing
import com.snuggle.shared.generated.resources.pause
import com.snuggle.shared.generated.resources.play
import com.snuggle.shared.generated.resources.previous
import com.snuggle.shared.generated.resources.queue
import com.snuggle.shared.generated.resources.repeat
import com.snuggle.shared.generated.resources.shuffle
import com.snuggle.shared.model.RepeatMode
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.settings.displayName
import com.snuggle.shared.ui.components.PopupVisibility
import com.snuggle.shared.ui.components.rememberTrackMarquee
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.menu.cursorContextMenu
import com.snuggle.shared.ui.menu.rememberCursorContextMenuState
import com.snuggle.shared.ui.navigation.navigationPopupSource
import com.snuggle.shared.ui.theme.uiEnhanced
import org.jetbrains.compose.resources.stringResource

/**
 * Persistent bottom player bar matching `D:\Snuggle-Musix-Desktop-1.0\internal\app\playerbar.go`
 * for the Desktop Settings surface shell.
 */
@Composable
fun DesktopReferenceMiniPlayer(
    colorScheme: ColorScheme,
    containerColor: Color,
    toggleWindowFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = PlayerState.currentTrack
    val isListenTogetherGuest = ListenTogetherState.isListenTogetherGuest()
    val playerMenu = rememberCursorContextMenuState()
    var showSleepDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var previousNonZeroVolume by remember { mutableFloatStateOf(PlayerState.volume.takeIf { it > 0f } ?: 0.7f) }

    val shuffleStateDescription =
        stringResource(if (PlayerState.shuffleEnabled) Res.string.menu_shuffle_on else Res.string.menu_shuffle_off)
    val repeatStateDescription =
        stringResource(
            when (PlayerState.repeatMode) {
                RepeatMode.OFF -> Res.string.menu_repeat_off
                RepeatMode.ALL -> Res.string.menu_repeat_all
                RepeatMode.ONE -> Res.string.menu_repeat_one
            },
        )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .cursorContextMenu(playerMenu)
                .background(containerColor),
    ) {
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.25f))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 1020.dp
            val compact = maxWidth < 720.dp

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(78.dp)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left: track artwork + title + artist line
                Row(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = track != null) { PlayerState.enterExpanded() }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val coverInteractionSource = remember { MutableInteractionSource() }
                    val isCoverHovered by coverInteractionSource.collectIsHoveredAsState()
                    val overlayAlpha by animateFloatAsState(
                        targetValue = if (isCoverHovered) 1f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessHigh),
                    )
                    Box(
                        modifier =
                            Modifier
                                .songThumbSize(track, 44.dp)
                                .clip(RoundedCornerShape(uiEnhanced(6.dp, 8.dp)))
                                .hoverable(coverInteractionSource)
                                .clickable(enabled = track != null) { PlayerState.enterExpanded() },
                    ) {
                        AsyncImage(
                            url = PlayerState.currentArtworkUrl ?: "",
                            artworkPreview = PlayerState.artworkPreview,
                            modifier = Modifier.fillMaxSize().desktopPlayerArtwork(track?.id),
                            contentScale = if (Settings.shared.cropAlbumArt) ContentScale.Crop else ContentScale.Fit,
                        )
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = overlayAlpha }
                                    .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                SnuggleIcons.Outlined.KeyboardArrowUp,
                                contentDescription = stringResource(Res.string.expand),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f).clipToBounds(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        val trackMarquee =
                            rememberTrackMarquee(
                                track?.id.orEmpty(),
                                !UiState.videoFullscreenObscuresPlayer,
                                10_000L,
                            )
                        Text(
                            text = track?.title ?: stringResource(Res.string.not_playing),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier
                                    .wrapContentWidth(Alignment.Start)
                                    .then(trackMarquee)
                                    .clickable(
                                        enabled = track != null,
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() },
                                    ) { openCurrentTrackCollection() },
                        )
                        val artists = track?.artists ?: emptyList()
                        if (artists.isNotEmpty()) {
                            Row(
                                modifier = trackMarquee,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                artists.forEachIndexed { idx, artist ->
                                    Text(
                                        text = artist.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier =
                                            Modifier.clickable(
                                                enabled = artist.id != null,
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() },
                                            ) {
                                                artist.id?.let { ArtistState.fetchArtistData(it) }
                                            },
                                    )
                                    if (idx < artists.lastIndex) {
                                        Text(", ", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // Center: stacked transport row + time/slider/duration scrubber
                Column(
                    modifier =
                        Modifier
                            .weight(if (compact) 1.3f else 2f)
                            .widthIn(min = 180.dp, max = 600.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!isListenTogetherGuest) {
                            IconButton(
                                onClick = { PlayerState.toggleShuffle() },
                                modifier = Modifier.size(32.dp).semantics { stateDescription = shuffleStateDescription },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    SnuggleIcons.Rounded.Shuffle,
                                    contentDescription = stringResource(Res.string.shuffle),
                                    tint = if (PlayerState.shuffleEnabled) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { PlayerState.skipPrevious() },
                            enabled = !isListenTogetherGuest && PlayerState.canSkipPrevious,
                            modifier = Modifier.size(32.dp),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                SnuggleIcons.Rounded.SkipPrevious,
                                contentDescription = stringResource(Res.string.previous),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            modifier =
                                Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isListenTogetherGuest) { PlayerState.togglePlay() },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (PlayerState.isPlaybackLoading) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = colorScheme.onPrimaryContainer,
                                    )
                                } else {
                                    Icon(
                                        imageVector =
                                            if (PlayerState.isPlaying) {
                                                SnuggleIcons.Rounded.Pause
                                            } else {
                                                SnuggleIcons.Rounded.PlayArrow
                                            },
                                        contentDescription =
                                            stringResource(
                                                if (PlayerState.isPlaying) Res.string.pause else Res.string.play,
                                            ),
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { PlayerState.skipNext() },
                            enabled = !isListenTogetherGuest,
                            modifier = Modifier.size(32.dp),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                SnuggleIcons.Rounded.SkipNext,
                                contentDescription = stringResource(Res.string.next),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        if (!isListenTogetherGuest) {
                            IconButton(
                                onClick = { PlayerState.cycleRepeatMode() },
                                modifier = Modifier.size(32.dp).semantics { stateDescription = repeatStateDescription },
                                shapes = IconButtonDefaults.shapes(),
                            ) {
                                val repeatIcon =
                                    if (PlayerState.repeatMode == RepeatMode.ONE) {
                                        SnuggleIcons.Rounded.RepeatOne
                                    } else {
                                        SnuggleIcons.Rounded.Repeat
                                    }
                                Icon(
                                    repeatIcon,
                                    contentDescription = stringResource(Res.string.repeat),
                                    tint =
                                        if (PlayerState.repeatMode != RepeatMode.OFF) {
                                            colorScheme.primary
                                        } else {
                                            colorScheme.onSurfaceVariant
                                        },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    StandardPlayerProgress(
                        colorScheme = colorScheme,
                        horizontalPadding = 0.dp,
                        verticalPadding = 0.dp,
                        timeMinWidth = 36.dp,
                    )
                }

                // Right: volume slider + queue + fullscreen + more menu + expand
                Row(
                    modifier = if (compact) Modifier else Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val vol = PlayerState.volume.coerceIn(0f, 1f)
                    val volumeIcon =
                        when {
                            vol <= 0.001f -> SnuggleIcons.AutoMirrored.Filled.VolumeOff
                            vol < 0.45f -> SnuggleIcons.AutoMirrored.Filled.VolumeDown
                            else -> SnuggleIcons.AutoMirrored.Filled.VolumeUp
                        }
                    IconButton(
                        onClick = {
                            if (vol > 0.001f) {
                                previousNonZeroVolume = vol
                                PlayerState.setVolumeLevel(0f)
                            } else {
                                PlayerState.setVolumeLevel(previousNonZeroVolume.coerceAtLeast(0.2f))
                            }
                        },
                        modifier = Modifier.size(32.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            volumeIcon,
                            contentDescription = "Mute",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (wide) {
                        Slider(
                            value = vol,
                            onValueChange = {
                                if (it > 0.01f) previousNonZeroVolume = it
                                PlayerState.setVolumeLevel(it)
                            },
                            modifier = Modifier.width(88.dp).height(24.dp),
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = colorScheme.primary,
                                    activeTrackColor = colorScheme.primary,
                                    inactiveTrackColor = colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                                ),
                        )
                    }
                    IconButton(
                        onClick = { UiState.togglePersistentPlayerDrawer() },
                        modifier = Modifier.size(32.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            SnuggleIcons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = stringResource(Res.string.queue),
                            tint = if (UiState.showPersistentPlayerDrawer) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = toggleWindowFullscreen,
                        modifier = Modifier.size(32.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            SnuggleIcons.Outlined.Fullscreen,
                            contentDescription = stringResource(Res.string.fullscreen),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { playerMenu.openAnchored() },
                            modifier = Modifier.size(32.dp).navigationPopupSource(),
                            shapes = IconButtonDefaults.shapes(),
                        ) {
                            Icon(
                                SnuggleIcons.Default.MoreVert,
                                contentDescription = stringResource(Res.string.more),
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        PlayerMenuPanel(
                            expanded = playerMenu.expanded,
                            offset = playerMenu.offset,
                            onDismiss = playerMenu::dismiss,
                            onShowAddToPlaylistDialog = {
                                playerMenu.dismiss()
                                PlayerState.currentTrack?.let { PlayerState.showAddToPlaylistSong = it }
                            },
                            onShowDetailsDialog = {
                                playerMenu.dismiss()
                                showDetailsDialog = true
                            },
                            onShowSleepTimerDialog = {
                                playerMenu.dismiss()
                                showSleepDialog = true
                            },
                        )
                    }
                    IconButton(
                        onClick = { PlayerState.enterExpanded() },
                        modifier = Modifier.size(32.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            SnuggleIcons.Outlined.KeyboardArrowUp,
                            contentDescription = stringResource(Res.string.expand),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    PopupVisibility(visible = showSleepDialog) {
        SleepTimerDialog(onDismiss = { showSleepDialog = false })
    }

    PopupVisibility(visible = showDetailsDialog) {
        MediaDetailsDialog(
            song = PlayerState.currentTrack,
            onDismiss = { showDetailsDialog = false },
        )
    }
}
