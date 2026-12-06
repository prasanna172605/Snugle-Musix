package com.snuggle.shared.ui.ambient

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.snuggle.shared.ui.components.BlurredArtworkBackground
import com.snuggle.shared.ui.components.images.AsyncImage
import com.snuggle.shared.ui.icons.SnuggleIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientModeScreen(
    title: String?,
    artists: String?,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    currentLyricLine: String?,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isMobilePlatform) return

    AmbientModePlatformEffect()

    var showArt by remember { mutableStateOf(true) }
    var artScale by remember { mutableFloatStateOf(0.85f) }
    var showTitle by remember { mutableStateOf(true) }
    var showArtist by remember { mutableStateOf(true) }
    var showLyrics by remember { mutableStateOf(true) }
    var spacing by remember { mutableFloatStateOf(32f) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Subtle OLED burn-in protection shift every 60s
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(60_000L)
            shiftStep = (shiftStep + 1) % 4
        }
    }
    val offsetX = when (shiftStep) {
        1 -> 3
        2 -> -3
        else -> 0
    }
    val offsetY = when (shiftStep) {
        2 -> 3
        3 -> -3
        else -> 0
    }

    var swipeX by remember { mutableFloatStateOf(0f) }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            if (abs(swipeX) > 150f) {
                                if (swipeX > 0) onSkipPrevious() else onSkipNext()
                            }
                            swipeX = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            swipeX += dragAmount.x
                        },
                    )
                },
    ) {
        if (!thumbnailUrl.isNullOrBlank()) {
            BlurredArtworkBackground(
                url = thumbnailUrl,
                modifier = Modifier.fillMaxSize(),
                blurRadiusPx = 120f,
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
        }

        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .offset { IntOffset(offsetX, offsetY) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showArt) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = if (showLyrics) spacing.dp else 0.dp,
                                end = if (showLyrics) (spacing / 2).dp else 0.dp,
                                top = 32.dp,
                                bottom = 32.dp,
                            ),
                    contentAlignment = if (showLyrics) Alignment.CenterEnd else Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxHeight(artScale)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .pointerInput(Unit) {
                                        detectTapGestures(onDoubleTap = { onTogglePlayPause() })
                                    },
                        ) {
                            if (!thumbnailUrl.isNullOrBlank()) {
                                AsyncImage(
                                    url = thumbnailUrl,
                                    contentDescription = "Album Art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (showTitle || showArtist) {
                            Spacer(Modifier.height(14.dp))
                            if (showTitle && !title.isNullOrBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (showArtist && !artists.isNullOrBlank()) {
                                Text(
                                    text = artists,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (showLyrics) {
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                start = if (showArt) (spacing / 2).dp else 32.dp,
                                end = if (showArt) spacing.dp else 32.dp,
                                top = 32.dp,
                                bottom = 32.dp,
                            ),
                    contentAlignment = if (showArt) Alignment.CenterStart else Alignment.Center,
                ) {
                    val lyricText =
                        currentLyricLine?.takeIf { it.isNotBlank() }
                            ?: if (isPlaying) (title ?: "Now Playing") else "Paused"
                    val alpha by animateFloatAsState(if (isPlaying) 1f else 0.55f, tween(300))
                    Text(
                        text = lyricText,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = alpha),
                        textAlign = if (showArt) TextAlign.Start else TextAlign.Center,
                    )
                }
            }
        }

        Box(
            modifier = Modifier.align(Alignment.TopStart).safeDrawingPadding().padding(16.dp),
        ) {
            var expandedMenu by remember { mutableStateOf(false) }
            IconButton(onClick = { expandedMenu = true }) {
                Icon(
                    imageVector = SnuggleIcons.Outlined.MoreVert,
                    contentDescription = "Ambient Menu",
                    tint = Color.White.copy(alpha = 0.6f),
                )
            }
            DropdownMenu(expanded = expandedMenu, onDismissRequest = { expandedMenu = false }) {
                DropdownMenuItem(
                    text = { Text("Ambient Settings") },
                    onClick = {
                        expandedMenu = false
                        showSettingsSheet = true
                    },
                )
                DropdownMenuItem(
                    text = { Text("Exit Ambient Mode") },
                    onClick = {
                        expandedMenu = false
                        onExit()
                    },
                )
            }
        }

        if (showSettingsSheet) {
            ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Ambient Mode Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Artwork")
                        Switch(checked = showArt, onCheckedChange = { showArt = it })
                    }
                    if (showArt) {
                        Text("Artwork Size: ${(artScale * 100).toInt()}%")
                        Slider(value = artScale, onValueChange = { artScale = it }, valueRange = 0.4f..1.0f)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Title")
                        Switch(checked = showTitle, onCheckedChange = { showTitle = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Artist")
                        Switch(checked = showArtist, onCheckedChange = { showArtist = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Lyrics / Now Playing")
                        Switch(checked = showLyrics, onCheckedChange = { showLyrics = it })
                    }
                    Text("Spacing: ${spacing.toInt()} dp")
                    Slider(value = spacing, onValueChange = { spacing = it }, valueRange = 8f..72f)
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
