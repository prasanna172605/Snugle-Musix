@file:OptIn(ExperimentalMaterial3Api::class)

package com.snuggle.shared.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.snuggle.shared.model.SongItem
import com.snuggle.shared.ui.components.images.AsyncImage
import com.snuggle.shared.ui.icons.SnuggleIcons
import kotlinx.coroutines.delay

@Composable
fun SnuggleHeroCarousel(
    songs: List<SongItem>,
    onSongClick: (SongItem) -> Unit,
    activeSongId: String? = null,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (songs.isEmpty()) return
    val currentSongs by rememberUpdatedState(songs)
    val carouselState = rememberCarouselState { currentSongs.size }
    val songIds = remember(songs) { songs.map { it.id } }

    LaunchedEffect(carouselState, songIds) {
        if (carouselState.currentItem >= currentSongs.size) {
            carouselState.scrollToItem(0)
        }
        while (true) {
            delay(5000)
            val size = currentSongs.size
            if (size > 1 && !carouselState.isScrollInProgress) {
                val nextIndex = (carouselState.currentItem + 1) % size
                carouselState.animateScrollToItem(nextIndex)
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroWidth = (maxWidth - 32.dp).coerceAtLeast(240.dp).coerceAtMost(480.dp)
        HorizontalMultiBrowseCarousel(
            state = carouselState,
            preferredItemWidth = heroWidth,
            itemSpacing = 8.dp,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth().height(360.dp),
        ) { index ->
            val song = songs.getOrNull(index) ?: return@HorizontalMultiBrowseCarousel
            val isActive = song.id == activeSongId

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .maskClip(MaterialTheme.shapes.extraLarge)
                        .maskBorder(
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            MaterialTheme.shapes.extraLarge,
                        )
                        .focusable()
                        .clickable { onSongClick(song) },
            ) {
                AsyncImage(
                    url = song.thumbnail,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.7f),
                                        ),
                                ),
                            ),
                )

                if (isActive && isPlaying) {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(32.dp)
                                .background(MaterialTheme.colorScheme.onSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = SnuggleIcons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(
                        text = song.title,
                        style =
                            MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val artistLine = song.artists.joinToString { it.name }
                    if (artistLine.isNotBlank()) {
                        Text(
                            text = artistLine,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
