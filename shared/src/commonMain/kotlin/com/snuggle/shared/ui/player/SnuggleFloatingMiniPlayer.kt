package com.snuggle.shared.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.components.images.AsyncImage
import com.snuggle.shared.ui.glass.GlassComponent
import com.snuggle.shared.ui.glass.LocalGlassEffectConfig
import com.snuggle.shared.ui.glass.rememberGlassInteraction
import com.snuggle.shared.ui.glass.snuggleGlassSurfaceDeformation
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.playback.LocalPlaybackController
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.time.Clock

@Composable
fun SnuggleFloatingMiniPlayer(
    isInline: Boolean,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val controller = LocalPlaybackController.current
    val playbackState by controller.state.collectAsState()
    val currentSong = playbackState.currentSong ?: return
    val isPlaying = playbackState.isPlaying

    val swipeSensitivity = Settings.shared.swipeSensitivity
    val swipeEnabled = Settings.shared.swipeThumbnail
    val glassConfig = LocalGlassEffectConfig.current
    val useGlass = glassConfig.isEnabledFor(GlassComponent.MINI_PLAYER)
    val glassInteraction = rememberGlassInteraction()

    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()

    val offsetXAnimatable = remember { Animatable(0f) }
    var dragStartTime by remember { mutableLongStateOf(0L) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }
    val animationSpec = remember {
        spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    }
    val autoSwipeThreshold =
        remember(swipeSensitivity) {
            (600 / (1f + exp(-(-11.44748 * swipeSensitivity + 9.04945)))).roundToInt()
        }

    val artSize = if (isInline) 32.dp else 44.dp
    val artCornerRadius = if (isInline) 8.dp else 10.dp
    val controlSize = if (isInline) 32.dp else 40.dp

    val resolvedTitle = currentSong.title
    val resolvedArtist = currentSong.artists.joinToString { it.name }
    val resolvedArtwork = currentSong.thumbnail

    val effectiveContentColor =
        if (contentColor.isSpecified && contentColor != Color.Transparent) {
            contentColor
        } else {
            if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color.Black else Color.White
        }

    val pressInteractionSource = remember { MutableInteractionSource() }
    val isPressed by pressInteractionSource.collectIsPressedAsState()
    val pressScale by
        animateFloatAsState(
            targetValue = if (isPressed && !useGlass) 1.03f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "accessoryPressScale",
        )

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .snuggleGlassSurfaceDeformation(
                    interaction = glassInteraction,
                    enabled = useGlass,
                    pressedScaleBoost = 0.03f,
                )
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    val dragPull = (offsetXAnimatable.value / 140f).fastCoerceIn(-0.04f, 0.04f)
                    scaleX += abs(dragPull)
                    scaleY -= abs(dragPull) * 0.45f
                }
                .then(modifier)
                .clipToBounds()
                .then(
                    if (swipeEnabled) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragStartTime = Clock.System.now().toEpochMilliseconds()
                                    totalDragDistance = 0f
                                },
                                onDragCancel = {
                                    coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    val adjustedDragAmount =
                                        if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                    totalDragDistance += abs(adjustedDragAmount)
                                    coroutineScope.launch {
                                        offsetXAnimatable.snapTo(offsetXAnimatable.value + adjustedDragAmount)
                                    }
                                },
                                onDragEnd = {
                                    val dragDuration = Clock.System.now().toEpochMilliseconds() - dragStartTime
                                    val velocity = if (dragDuration > 0) totalDragDistance / dragDuration else 0f
                                    val currentOffset = offsetXAnimatable.value
                                    val minDistanceThreshold = 50f
                                    val velocityThreshold = (swipeSensitivity * -8.25f) + 8.5f

                                    val shouldChangeSong =
                                        (abs(currentOffset) > minDistanceThreshold && velocity > velocityThreshold) ||
                                            (abs(currentOffset) > autoSwipeThreshold)

                                    if (shouldChangeSong) {
                                        if (currentOffset > 0) {
                                            controller.skipToPrevious()
                                        } else {
                                            controller.skipToNext()
                                        }
                                    }
                                    coroutineScope.launch { offsetXAnimatable.animateTo(0f, animationSpec) }
                                },
                            )
                        }
                    } else {
                        Modifier
                    },
                ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.fillMaxWidth()
                    .offset { IntOffset(offsetXAnimatable.value.roundToInt(), 0) }
                    .clickable(
                        interactionSource = pressInteractionSource,
                        indication = null,
                        onClick = onClick,
                    )
                    .padding(
                        horizontal = if (isInline) 8.dp else 12.dp,
                        vertical = if (isInline) 4.dp else 8.dp,
                    ),
        ) {
            AsyncImage(
                url = resolvedArtwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.size(artSize)
                        .clip(RoundedCornerShape(artCornerRadius))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            )

            Spacer(Modifier.width(if (isInline) 8.dp else 12.dp))

            if (isInline) {
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = effectiveContentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = resolvedTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = effectiveContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (resolvedArtist.isNotBlank()) {
                        Text(
                            text = resolvedArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = effectiveContentColor.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            IconButton(
                onClick = { controller.togglePlayPause() },
                modifier = Modifier.size(controlSize),
            ) {
                Icon(
                    imageVector = if (isPlaying) SnuggleIcons.Rounded.Pause else SnuggleIcons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = effectiveContentColor,
                )
            }

            if (!isInline) {
                IconButton(
                    onClick = { controller.skipToNext() },
                    modifier = Modifier.size(controlSize),
                ) {
                    Icon(
                        imageVector = SnuggleIcons.Rounded.SkipNext,
                        contentDescription = null,
                        tint = effectiveContentColor,
                    )
                }
            }
        }
    }
}
