package snuggle.musix.shared.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import snuggle.musix.shared.model.SnuggleArtistRef
import snuggle.musix.shared.model.SnuggleDestination
import snuggle.musix.shared.model.SnuggleLyricsLine
import snuggle.musix.shared.model.SnuggleRepeatMode
import snuggle.musix.shared.model.SnuggleThemeStyle
import snuggle.musix.shared.model.SnuggleTrack
import snuggle.musix.shared.platform.SnuggleRemoteImage
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.state.SnuggleUiState
import snuggle.musix.shared.ui.LocalSnugglePalette
import snuggle.musix.shared.ui.SnuggleBackdropState
import snuggle.musix.shared.ui.rememberSnuggleBackdrop
import snuggle.musix.shared.ui.snuggleBackdropSource
import snuggle.musix.shared.ui.snuggleLiquidGlass
import kotlin.math.roundToInt

enum class RightPanelMode {
  PLAYER,
  LYRICS,
  QUEUE,
}

/**
 * Renders individual credited artists as separately clickable spans, matching Android
 * `Player.kt:2009-2075`. Clicking `Sai Abhyankkar` opens Sai Abhyankkar's real page;
 * clicking a co-artist opens that specific artist. Never navigates using a combined comma string.
 */
@Composable
fun SnuggleClickableArtistsText(
  track: SnuggleTrack,
  style: TextStyle,
  color: Color,
  onArtistClick: (SnuggleArtistRef) -> Unit,
  modifier: Modifier = Modifier,
  maxLines: Int = 1,
) {
  val refs = remember(track.id, track.artist, track.artists) { track.resolvedArtistRefs() }
  if (refs.isEmpty()) return

  val annotated = remember(refs, color) {
    buildAnnotatedString {
      refs.forEachIndexed { index, ref ->
        pushStringAnnotation(tag = "artist", annotation = index.toString())
        withStyle(SpanStyle(color = color)) {
          append(ref.name)
        }
        pop()
        if (index != refs.lastIndex) {
          withStyle(SpanStyle(color = color.copy(alpha = 0.72f))) {
            append(", ")
          }
        }
      }
    }
  }

  var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
  Text(
    text = annotated,
    style = style,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    onTextLayout = { layoutResult = it },
    modifier = modifier.pointerInput(annotated, refs) {
      detectTapGestures { tapOffset ->
        val layout = layoutResult ?: return@detectTapGestures
        val idx = layout.getOffsetForPosition(tapOffset)
        val hit = annotated.getStringAnnotations(tag = "artist", start = idx, end = idx).firstOrNull()
        val ref = hit?.item?.toIntOrNull()?.let(refs::getOrNull) ?: refs.firstOrNull()
        if (ref != null) {
          onArtistClick(ref)
        }
      }
    },
  )
}

/**
 * Reuses Android `PlayerMenu.kt` multi-artist picker (`ListDialog`) for generic
 * "Go to Artist" actions on tracks with multiple credited artists.
 */
@Composable
fun SnuggleArtistPickerDialog(
  artists: List<SnuggleArtistRef>,
  onSelect: (SnuggleArtistRef) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = palette.surfaceElevated,
      border = BorderStroke(0.75.dp, palette.glassBorder),
      tonalElevation = 8.dp,
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Text(
          text = "Select artist",
          color = palette.textPrimary,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
          items(artists, key = { "${it.id}_${it.name}" }) { artist ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onDismiss()
                  onSelect(artist)
                }
                .padding(horizontal = 24.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Rounded.Person, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
              Text(
                text = artist.name,
                color = palette.textPrimary,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Cancel", color = palette.textSecondary)
          }
        }
      }
    }
  }
}

/**
 * Compact floating rounded capsule mini-player modeled directly after SimpMusic Desktop
 * (~1030x75 physical px at 1920x1080 / 60.dp x 824.dp at 125% DPI, scaling responsively).
 * - Hidden completely when there is no valid retained/active track or dismissed via X.
 * - Transport, seek, and volume controls live EXCLUSIVELY here on Desktop.
 * - Right side contains EXACTLY 4 controls in order: Like, Queue, Volume (hover), X.
 * - Neutral white foreground independent of app accent / manual palette / album art.
 */
@Composable
fun SnuggleCompactFloatingMiniPlayer(
  state: SnuggleUiState,
  backdrop: SnuggleBackdropState,
  onOpenPanelMode: (RightPanelMode) -> Unit,
  onPlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrev: () -> Unit,
  onSeek: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleLike: (SnuggleTrack) -> Unit,
  onArtistClick: (SnuggleArtistRef) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pb = state.playback
  val track = pb.currentTrack ?: return
  if (state.miniPlayerDismissed) return

  val g = state.settings.glass
  val useGlass = state.settings.liquidGlassEnabled && g.miniPlayerEnabled
  val capsuleShape = RoundedCornerShape(50)

  var lastNonZeroVolume by remember { mutableFloatStateOf(0.85f) }
  LaunchedEffect(pb.volume) { if (pb.volume > 0.01f) lastNonZeroVolume = pb.volume }

  val speakerHoverSource = remember { MutableInteractionSource() }
  val speakerHovered by speakerHoverSource.collectIsHoveredAsState()
  val popoverHoverSource = remember { MutableInteractionSource() }
  val popoverHovered by popoverHoverSource.collectIsHoveredAsState()
  var volumePopoverVisible by remember { mutableStateOf(false) }

  LaunchedEffect(speakerHovered, popoverHovered) {
    if (speakerHovered || popoverHovered) {
      volumePopoverVisible = true
    } else if (volumePopoverVisible) {
      delay(260L)
      volumePopoverVisible = false
    }
  }

  // SimpMusic optical balance: low scrim (0.12-0.16) + crisp blur so vivid blue/warm/dark
  // artwork regions refract distinctly with curved perimeter lenses instead of gray haze.
  val targetAmbient = state.pageAmbientColor ?: Color(0xFF0C0E14)
  val smoothAmbient by animateColorAsState(targetAmbient, animationSpec = tween(420))
  val glassTint = if (useGlass) {
    val baseTint = Color(0xFF0C0E14)
    if (state.pageAmbientColor != null) {
      lerpColor(baseTint, smoothAmbient, 0.13f).copy(alpha = g.tintOpacity.coerceIn(0.11f, 0.15f))
    } else {
      baseTint.copy(alpha = g.tintOpacity.coerceIn(0.11f, 0.15f))
    }
  } else {
    Color(0xFF14161D)
  }
  val fgWhite = Color(0xFFF5F6F8)
  val fgMuted = Color(0xFFA6ABB5)
  val fgDivider = Color(0x2AFFFFFF)
  val likedHeartColor = fgWhite

  Box(
    modifier = modifier
      .widthIn(min = 580.dp, max = 824.dp)
      .fillMaxWidth(0.76f)
      .height(60.dp)
      .snuggleLiquidGlass(
        backdrop = backdrop,
        shape = capsuleShape,
        enabled = useGlass,
        blurRadiusDp = 7.5f,
        tintColor = glassTint,
        refractionHeightDp = 16f,
        refractionAmountDp = 28f,
        chromaticAberration = 0.10f,
        interactive = true,
        pressedScale = 1.032f,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // LEFT GROUP: compact white transport controls (Play/Pause as compact white icon)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        MiniIconBtn(Icons.Rounded.Shuffle, "Shuffle", if (pb.shuffleEnabled) fgWhite else fgMuted, 16.dp, onToggleShuffle)
        MiniIconBtn(Icons.Rounded.SkipPrevious, "Previous", fgWhite, 21.dp, onPrev)
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onPlayPause),
          contentAlignment = Alignment.Center,
        ) {
          if (pb.isBuffering) {
            CircularProgressIndicator(color = fgWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
          } else {
            Icon(
              imageVector = if (pb.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (pb.isPlaying) "Pause" else "Play",
              tint = fgWhite,
              modifier = Modifier.size(25.dp),
            )
          }
        }
        MiniIconBtn(Icons.Rounded.SkipNext, "Next", fgWhite, 21.dp, onNext)
        MiniIconBtn(
          if (pb.repeatMode == SnuggleRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
          "Repeat",
          if (pb.repeatMode != SnuggleRepeatMode.OFF) fgWhite else fgMuted,
          16.dp,
          onCycleRepeat,
        )
      }

      Box(Modifier.width(1.dp).height(24.dp).background(fgDivider))

      // CENTER: 34dp artwork + title + clickable individual artists + slim progress line
      Row(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(10.dp))
          .clickable { onOpenPanelMode(RightPanelMode.PLAYER) }
          .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        SnuggleRemoteImage(
          url = track.thumbnailUrl,
          contentDescription = track.title,
          modifier = Modifier.size(36.dp).clip(RoundedCornerShape(8.dp)),
          contentScale = ContentScale.Crop,
          fallbackIcon = Icons.Rounded.MusicNote,
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.Center,
        ) {
          Text(
            text = track.title,
            color = fgWhite,
            style = MaterialTheme.typography.titleSmall,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          when {
            pb.errorMessage != null -> Text(pb.errorMessage, color = Color(0xFFFFB4AB), style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            pb.isBuffering -> Text("Buffering...", color = fgMuted, style = MaterialTheme.typography.bodySmall, fontSize = 11.sp, maxLines = 1)
            else -> Text(
              text = track.artist,
              color = fgMuted,
              style = MaterialTheme.typography.bodySmall,
              fontSize = 11.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          val fraction = if (pb.durationMs > 0L) (pb.positionMs.toFloat() / pb.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
          SlimSeekBar(
            fraction = fraction,
            activeColor = fgWhite,
            inactiveColor = Color(0x38FFFFFF),
            enabled = pb.durationMs > 0L,
            onSeekFraction = { f -> onSeek((f * pb.durationMs).toLong()) },
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
          )
        }
      }

      Box(Modifier.width(1.dp).height(24.dp).background(fgDivider))

      // RIGHT GROUP: EXACTLY 4 controls in order -> Like, Queue, Volume (hover), X
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        val liked = state.isLiked(track.id)
        MiniIconBtn(
          if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          "Favorite",
          if (liked) likedHeartColor else fgWhite,
          17.dp,
        ) { onToggleLike(track) }

        MiniIconBtn(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", fgWhite, 18.dp) {
          onOpenPanelMode(RightPanelMode.QUEUE)
        }

        Box(modifier = Modifier.hoverable(speakerHoverSource)) {
          val volIcon = when {
            pb.volume <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
            pb.volume < 0.45f -> Icons.AutoMirrored.Rounded.VolumeMute
            else -> Icons.AutoMirrored.Rounded.VolumeUp
          }
          MiniIconBtn(volIcon, "Volume", if (pb.volume <= 0.01f) fgMuted else fgWhite, 18.dp) {
            if (pb.volume > 0.01f) {
              lastNonZeroVolume = pb.volume
              onVolumeChange(0f)
            } else {
              onVolumeChange(lastNonZeroVolume.coerceAtLeast(0.3f))
            }
          }
          if (volumePopoverVisible) {
            Popup(
              alignment = Alignment.TopCenter,
              offset = IntOffset(0, -210),
              properties = PopupProperties(focusable = false),
            ) {
              Box(
                modifier = Modifier
                  .hoverable(popoverHoverSource)
                  .width(46.dp)
                  .height(172.dp)
                  .snuggleLiquidGlass(
                    backdrop = backdrop,
                    shape = RoundedCornerShape(23.dp),
                    enabled = useGlass,
                    blurRadiusDp = 8f,
                    tintColor = Color(0xFF141820).copy(alpha = if (useGlass) 0.24f else 0.96f),
                    refractionHeightDp = 12f,
                    refractionAmountDp = 22f,
                    chromaticAberration = 0.09f,
                    interactive = true,
                    pressedScale = 1.02f,
                  )
                  .padding(vertical = 12.dp, horizontal = 8.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text("${(pb.volume * 100).roundToInt()}%", color = fgWhite, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp)
                  VerticalVolumeSlider(
                    value = pb.volume,
                    activeColor = fgWhite,
                    inactiveColor = Color(0x38FFFFFF),
                    onValueChange = onVolumeChange,
                    modifier = Modifier.weight(1f).width(24.dp),
                  )
                }
              }
            }
          }
        }

        MiniIconBtn(Icons.Rounded.Close, "Close mini-player", fgWhite.copy(alpha = 0.82f), 17.dp, onClose)
      }
    }
  }
}

@Composable
private fun MiniIconBtn(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  tint: Color,
  size: androidx.compose.ui.unit.Dp,
  onClick: () -> Unit,
) {
  IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
    Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size))
  }
}

@Composable
private fun SlimSeekBar(
  fraction: Float,
  activeColor: Color,
  inactiveColor: Color,
  enabled: Boolean,
  onSeekFraction: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var dragFraction by remember { mutableStateOf<Float?>(null) }
  val display = dragFraction ?: fraction
  Box(
    modifier = modifier
      .height(6.dp)
      .then(
        if (enabled) {
          Modifier
            .pointerInput(Unit) {
              detectTapGestures { offset -> onSeekFraction((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
              detectHorizontalDragGestures(
                onDragStart = { offset -> dragFraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                onHorizontalDrag = { change, _ -> change.consume(); dragFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                onDragEnd = { dragFraction?.let(onSeekFraction); dragFraction = null },
                onDragCancel = { dragFraction = null },
              )
            }
        } else Modifier,
      ),
    contentAlignment = Alignment.CenterStart,
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(3.dp)) {
      val r = CornerRadius(size.height / 2f, size.height / 2f)
      drawRoundRect(color = inactiveColor, cornerRadius = r)
      val w = size.width * display.coerceIn(0f, 1f)
      if (w > 1f) drawRoundRect(color = activeColor, size = Size(w, size.height), cornerRadius = r)
    }
  }
}

@Composable
private fun VerticalVolumeSlider(
  value: Float,
  activeColor: Color,
  inactiveColor: Color,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .pointerInput(Unit) {
        detectTapGestures { offset -> onValueChange((1f - offset.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)) }
      }
      .pointerInput(Unit) {
        detectVerticalDragGestures { change, _ -> change.consume(); onValueChange((1f - change.position.y / size.height.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)) }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.width(6.dp).fillMaxHeight()) {
      val r = CornerRadius(size.width / 2f, size.width / 2f)
      drawRoundRect(color = inactiveColor, cornerRadius = r)
      val h = size.height * value.coerceIn(0f, 1f)
      val topY = size.height - h
      if (h > 1f) drawRoundRect(color = activeColor, topLeft = Offset(0f, topY), size = Size(size.width, h), cornerRadius = r)
      drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(size.width / 2f, topY.coerceIn(5.dp.toPx(), size.height - 5.dp.toPx())))
    }
  }
}

/**
 * Reuses Android Snuggle's actual `BottomSheetPlayer` (`app/.../ui/player/Player.kt`) hierarchy
 * inside the phone-proportioned reflowing right panel:
 * - NO invented `Playing / Lyrics / Queue` top tabs!
 * - Full-width rounded artwork that smoothly animates into a compact `56.dp` cover + inline
 *   synced lyrics when Lyrics is toggled.
 * - `Song | Video` pill + `BestPartPill` above the track title (when not showing inline lyrics).
 * - Title + individually clickable artists (`SnuggleClickableArtistsText`) + Android's signature
 *   split pill action buttons (`[More | Favorite]`).
 * - Minimal Android bottom bar (`Lyrics`, `Queue`, `More`) — transport, seek & volume stay
 *   EXCLUSIVELY in the compact desktop mini-player!
 */
@Composable
fun SnuggleRightNowPlayingPanel(
  state: SnuggleUiState,
  controller: SnuggleAppController,
  mode: RightPanelMode,
  onModeChange: (RightPanelMode) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalSnugglePalette.current
  val pb = state.playback
  val track = pb.currentTrack
  val seed = if (state.settings.albumArtThemeRecoloring) (state.artworkSeedColor ?: palette.accent) else palette.accent
  val showInlineLyrics = mode == RightPanelMode.LYRICS
  val showQueue = mode == RightPanelMode.QUEUE
  val glassOn = state.settings.liquidGlassEnabled && state.settings.glass.playerEnabled
  val g = state.settings.glass
  val panelBackdrop = rememberSnuggleBackdrop()

  val panelBg = if (state.settings.pureBlack || state.settings.themeStyle == SnuggleThemeStyle.PURE_BLACK) {
    Color.Black
  } else {
    palette.background
  }

  Box(
    modifier = modifier
      .fillMaxHeight()
      .clip(RoundedCornerShape(16.dp))
      .border(0.75.dp, palette.divider, RoundedCornerShape(16.dp)),
  ) {
    // Player background layer matching Android `PlayerBackgroundStyle`
    Box(
      modifier = Modifier
        .matchParentSize()
        .snuggleBackdropSource(panelBackdrop)
        .background(
          when (state.settings.playerBgStyle) {
            "DEFAULT" -> Brush.verticalGradient(listOf(panelBg, panelBg))
            "APPLE_MUSIC", "LIVE_MESH", "GLOW_ANIMATED" -> Brush.verticalGradient(
              0f to seed.copy(alpha = if (palette.isDark) 0.56f else 0.30f),
              0.42f to lerpColor(seed, panelBg, 0.72f),
              1f to panelBg,
            )
            else -> Brush.verticalGradient(
              0f to seed.copy(alpha = if (palette.isDark) 0.42f else 0.24f),
              0.50f to panelBg,
              1f to panelBg,
            )
          },
        ),
    )

    Column(modifier = Modifier.fillMaxSize()) {
      // Minimal top bar: ONLY collapse chevron (NO fake top tabs!)
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier
            .size(36.dp)
            .snuggleLiquidGlass(panelBackdrop, CircleShape, glassOn, g.blurRadiusDp, Color(0x2812141C), 10f, 16f, g.chromaticAberration.coerceAtLeast(0.08f), interactive = true, pressedScale = 1.08f),
        ) {
          Icon(Icons.Rounded.KeyboardArrowRight, contentDescription = "Close player panel", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        val qualityBadge = listOfNotNull(
          pb.streamBitrateKbps?.let { "${it} kbps" },
          if (state.settings.audioDsp.spatial8dEnabled) "8D" else null,
          if (state.settings.equalizer.enabled) "EQ" else null,
        ).joinToString(" · ")
        if (qualityBadge.isNotEmpty()) {
          Text(
            text = qualityBadge,
            color = palette.textSecondary.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelSmall,
          )
        }
        Spacer(Modifier.size(34.dp))
      }

      if (track == null) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
          Text(
            text = "Play any track to open Now Playing here.",
            color = palette.textSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
          )
        }
      } else {
        // MAIN ANDROID PLAYER AREA (artwork smoothly morphs into compact thumbnail + inline lyrics)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          AnimatedContent(
            targetState = showInlineLyrics,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            modifier = Modifier.fillMaxSize(),
            label = "androidPlayerArtworkToLyrics",
          ) { lyricsMode ->
            if (!lyricsMode) {
              // Full Android rounded artwork or real synchronized video frame
              val vFrame by controller.videoFrame.collectAsState()
              Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
              ) {
                if (state.videoModeEnabled && vFrame != null) {
                  val frame = vFrame!!
                  val targetRatio = (frame.width.toFloat() / frame.height.coerceAtLeast(1).toFloat()).coerceIn(0.6f, 2.4f)
                  val animatedRatio by animateFloatAsState(targetRatio, tween(260), label = "videoRatio")
                  Image(
                    bitmap = frame,
                    contentDescription = track.title,
                    modifier = Modifier
                      .fillMaxWidth()
                      .aspectRatio(animatedRatio)
                      .clip(RoundedCornerShape(state.settings.thumbnailCornerRadiusDp.dp))
                      .background(Color.Black),
                    contentScale = ContentScale.Fit,
                  )
                } else {
                  SnuggleRemoteImage(
                    url = track.thumbnailUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                      .fillMaxWidth()
                      .aspectRatio(1f)
                      .clip(RoundedCornerShape(state.settings.thumbnailCornerRadiusDp.dp)),
                    contentScale = ContentScale.Crop,
                    fallbackIcon = Icons.Rounded.MusicNote,
                  )
                  if (state.videoModeEnabled) {
                    Surface(
                      color = Color.Black.copy(alpha = 0.62f),
                      shape = CircleShape,
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                      ) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Text("Loading video...", color = Color.White, style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }
                }
              }
            } else {
              // Inline synchronized lyrics filling the artwork slot (exact Android behavior!)
              SnuggleSyncedLyricsView(
                lines = state.lyrics,
                isLoading = state.isLoadingLyrics,
                positionMs = pb.positionMs,
                activeFontSizeSp = state.settings.lyricsFontSizeSp,
                autoScroll = state.settings.lyricsScroll,
                clickToSeek = state.settings.lyricsClick,
                onSeek = controller::seekTo,
                modifier = Modifier.fillMaxSize(),
              )
            }
          }

          // Slide-in Android Queue overlay when Queue toggle is active
          androidx.compose.animation.AnimatedVisibility(
            visible = showQueue,
            enter = slideInVertically { it } + fadeIn(tween(220)),
            exit = slideOutVertically { it } + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize(),
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .background(panelBg.copy(alpha = 0.96f))
                .padding(top = 6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("Queue (${pb.queue.size})", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    "Clear",
                    color = palette.accent,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(CircleShape).clickable { controller.clearQueue() }.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                  IconButton(onClick = { onModeChange(RightPanelMode.PLAYER) }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close queue", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                  }
                }
              }
              if (pb.queue.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                  Text("Queue is empty.", color = palette.textSecondary)
                }
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  itemsIndexed(pb.queue, key = { idx, t -> "rp_q_${idx}_${t.id}" }) { idx, item ->
                    val isCurrent = idx == pb.currentIndex
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCurrent) palette.accentSoft else Color.Transparent)
                        .clickable { controller.playTrack(item, pb.queue) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      SnuggleRemoteImage(item.thumbnailUrl, item.title, Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)), ContentScale.Crop, Icons.Rounded.MusicNote)
                      Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, color = if (isCurrent) palette.accent else palette.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.artist, color = palette.textMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                      }
                      if (isCurrent && pb.isPlaying) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                      }
                      IconButton(onClick = { controller.moveQueueItem(idx, idx - 1) }, enabled = idx > 0, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.ArrowUpward, "Move up", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                      }
                      IconButton(onClick = { controller.moveQueueItem(idx, idx + 1) }, enabled = idx < pb.queue.lastIndex, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.ArrowDownward, "Move down", tint = palette.textMuted, modifier = Modifier.size(14.dp))
                      }
                      IconButton(onClick = { controller.removeFromQueue(idx) }, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, "Remove", tint = palette.textMuted, modifier = Modifier.size(15.dp))
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Exact Android `Player.kt` pills row above title (`Song | Video` + `Best Part`) when !showInlineLyrics
        if (!showInlineLyrics && !showQueue) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 10.dp),
          ) {
            Row(
              modifier = Modifier
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .padding(3.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              listOf(false to "Song", true to "Video").forEach { (isVideo, label) ->
                val selected = state.videoModeEnabled == isVideo
                Box(
                  modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) palette.accent else Color.Transparent)
                    .clickable { controller.setVideoMode(isVideo) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                  Text(label, color = if (selected) palette.onAccent else palette.textPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
              }
            }
            Box(
              modifier = Modifier
                .snuggleLiquidGlass(
                  backdrop = panelBackdrop,
                  shape = CircleShape,
                  enabled = glassOn,
                  blurRadiusDp = 8f,
                  tintColor = Color(0xFF141820).copy(alpha = if (glassOn) 0.22f else 0.88f),
                  refractionHeightDp = 10f,
                  refractionAmountDp = 16f,
                  chromaticAberration = 0.08f,
                  interactive = true,
                  pressedScale = 1.05f,
                )
                .clickable { controller.jumpToBestPart() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.LocalFireDepartment, null, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text("Best Part", color = palette.textPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }

        // Exact Android `Player.kt:1844-2135` metadata + compact thumb (when lyrics ON) + split pill action buttons!
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AnimatedVisibility(visible = showInlineLyrics) {
            SnuggleRemoteImage(
              url = track.thumbnailUrl,
              contentDescription = track.title,
              modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { onModeChange(RightPanelMode.PLAYER) },
              contentScale = ContentScale.Crop,
              fallbackIcon = Icons.Rounded.MusicNote,
            )
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = track.title,
              color = palette.textPrimary,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            SnuggleClickableArtistsText(
              track = track,
              style = MaterialTheme.typography.titleSmall,
              color = palette.textPrimary.copy(alpha = 0.78f),
              onArtistClick = { ref -> controller.resolveAndOpenArtist(ref, ref.name) },
            )
          }

          // Combined rounded Liquid Glass [More | Like] pill with individually hit-tested halves & white heart
          val liked = state.isLiked(track.id)
          val pillBg = Color(0xFF141820).copy(alpha = if (glassOn) 0.22f else 0.90f)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .height(40.dp)
              .snuggleLiquidGlass(
                backdrop = panelBackdrop,
                shape = CircleShape,
                enabled = glassOn,
                blurRadiusDp = 8f,
                tintColor = pillBg,
                refractionHeightDp = 12f,
                refractionAmountDp = 20f,
                chromaticAberration = g.chromaticAberration.coerceAtLeast(0.08f),
                interactive = true,
                pressedScale = 1.06f,
              )
              .padding(horizontal = 4.dp),
          ) {
            IconButton(
              onClick = { controller.openSongDetail(track) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(Icons.Rounded.MoreVert, contentDescription = "Player menu", tint = Color.White, modifier = Modifier.size(19.dp))
            }
            Box(
              modifier = Modifier
                .padding(horizontal = 2.dp)
                .width(1.dp)
                .height(16.dp)
                .background(Color.White.copy(alpha = 0.22f)),
            )
            IconButton(
              onClick = { controller.toggleLike(track) },
              modifier = Modifier.size(36.dp),
            ) {
              Icon(
                imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = Color.White,
                modifier = Modifier.size(19.dp),
              )
            }
          }
        }

        // Exact Android `Queue` sheet collapsed bar buttons: Lyrics toggle + Queue toggle (with Liquid Glass!)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { onModeChange(if (showInlineLyrics) RightPanelMode.PLAYER else RightPanelMode.LYRICS) },
            modifier = Modifier
              .size(40.dp)
              .snuggleLiquidGlass(
                backdrop = panelBackdrop,
                shape = CircleShape,
                enabled = glassOn,
                blurRadiusDp = 8f,
                tintColor = if (showInlineLyrics) palette.accent.copy(alpha = 0.28f) else Color(0x2812141C),
                refractionHeightDp = 10f,
                refractionAmountDp = 16f,
                chromaticAberration = 0.08f,
                interactive = true,
                pressedScale = 1.08f,
              ),
          ) {
            Icon(
              Icons.Rounded.Lyrics,
              contentDescription = "Toggle lyrics",
              tint = if (showInlineLyrics) palette.accent else palette.textPrimary,
              modifier = Modifier.size(20.dp),
            )
          }

          IconButton(
            onClick = { onModeChange(if (showQueue) RightPanelMode.PLAYER else RightPanelMode.QUEUE) },
            modifier = Modifier
              .size(40.dp)
              .snuggleLiquidGlass(
                backdrop = panelBackdrop,
                shape = CircleShape,
                enabled = glassOn,
                blurRadiusDp = 8f,
                tintColor = if (showQueue) palette.accent.copy(alpha = 0.28f) else Color(0x2812141C),
                refractionHeightDp = 10f,
                refractionAmountDp = 16f,
                chromaticAberration = 0.08f,
                interactive = true,
                pressedScale = 1.08f,
              ),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.QueueMusic,
              contentDescription = "Toggle queue",
              tint = if (showQueue) palette.accent else palette.textPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }
  }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
  val f = t.coerceIn(0f, 1f)
  return Color(
    red = a.red + (b.red - a.red) * f,
    green = a.green + (b.green - a.green) * f,
    blue = a.blue + (b.blue - a.blue) * f,
    alpha = a.alpha + (b.alpha - a.alpha) * f,
  )
}

/**
 * Smooth synchronized lyrics view with active-line emphasis, smooth scroll centering
 * (triggered ONLY when `activeIndex` changes — never restarts per clock tick!), and click-to-seek.
 */
@Composable
fun SnuggleSyncedLyricsView(
  lines: List<SnuggleLyricsLine>,
  isLoading: Boolean,
  positionMs: Long,
  activeFontSizeSp: Int,
  autoScroll: Boolean,
  clickToSeek: Boolean,
  onSeek: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalSnugglePalette.current
  if (isLoading) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = palette.accent)
    }
    return
  }
  if (lines.isEmpty()) {
    Box(modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Lyrics, null, tint = palette.textMuted, modifier = Modifier.size(34.dp))
        Text("No synchronized lyrics available for this track.", color = palette.textSecondary, textAlign = TextAlign.Center)
      }
    }
    return
  }

  val isSynced = lines.any { it.timeMs > 0L }
  val activeIndex = if (isSynced) {
    lines.indexOfLast { it.timeMs <= positionMs + 160L }.coerceAtLeast(0)
  } else -1

  val listState = rememberLazyListState()
  LaunchedEffect(activeIndex, autoScroll) {
    if (autoScroll && isSynced && activeIndex >= 0) {
      runCatching {
        val target = (activeIndex - 3).coerceAtLeast(0)
        listState.animateScrollToItem(index = target)
      }
    }
  }

  LazyColumn(
    state = listState,
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 40.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    itemsIndexed(lines, key = { i, l -> "lyr_${i}_${l.timeMs}" }) { idx, line ->
      val isActive = idx == activeIndex
      val alpha by animateFloatAsState(
        targetValue = if (!isSynced || isActive) 1f else 0.36f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyricAlpha",
      )
      val scale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 0.96f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "lyricScale",
      )
      Text(
        text = line.text.ifBlank { "♪" },
        color = if (isActive) palette.textPrimary else palette.textSecondary,
        fontSize = (if (isActive) activeFontSizeSp + 2 else activeFontSizeSp - 2).sp,
        lineHeight = (if (isActive) activeFontSizeSp + 9 else activeFontSizeSp + 4).sp,
        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
          .fillMaxWidth()
          .graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0.5f)
          }
          .clip(RoundedCornerShape(10.dp))
          .clickable(enabled = clickToSeek && isSynced && line.timeMs >= 0L) { onSeek(line.timeMs) }
          .padding(vertical = 4.dp),
      )
    }
  }
}
