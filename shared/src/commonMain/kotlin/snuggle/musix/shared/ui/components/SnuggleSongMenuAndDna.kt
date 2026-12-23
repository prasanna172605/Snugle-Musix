package snuggle.musix.shared.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Tune
import snuggle.musix.shared.model.SnuggleSharePayload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import snuggle.musix.shared.model.SnuggleDestination
import snuggle.musix.shared.model.SnuggleTrack
import snuggle.musix.shared.platform.SnuggleRemoteImage
import snuggle.musix.shared.state.SnuggleAppController
import snuggle.musix.shared.state.SnuggleUiState
import snuggle.musix.shared.ui.LocalSnugglePalette
import snuggle.musix.shared.ui.SnuggleBackdropState
import snuggle.musix.shared.ui.snuggleLiquidGlass
import kotlin.math.roundToInt

private data class GlassSongMenuAction(
  val label: String,
  val subtitle: String? = null,
  val icon: ImageVector,
  val tint: Color? = null,
  val onClick: () -> Unit,
)

/**
 * Full shared Android Song Action Menu presented as a centered, tall, softly rounded
 * Liquid Glass card (matching SimpMusic Desktop's glass song menu card).
 * Never duplicates `Jump to Best Part` (handled by its dedicated pill), and ALWAYS places
 * `Song Details` LAST to open the real Android Song DNA screen.
 */
@Composable
fun SnuggleGlassSongMenuOverlay(
  track: SnuggleTrack,
  state: SnuggleUiState,
  controller: SnuggleAppController,
  backdrop: SnuggleBackdropState,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  val clipboard = LocalClipboardManager.current
  val glassOn = state.settings.liquidGlassEnabled
  val liked = state.isLiked(track.id)
  val disliked = state.isDisliked(track.id)
  val downloaded = state.isDownloaded(track.id)
  val fg = if (glassOn) Color(0xFFF5F6F8) else palette.textPrimary
  val fgSub = if (glassOn) Color(0xFFB8BDC7) else palette.textSecondary

  val timerLabel = if (state.sleepTimerRemainingSec > 0) {
    val m = state.sleepTimerRemainingSec / 60
    val s = state.sleepTimerRemainingSec % 60
    "${m}:${s.toString().padStart(2, '0')}"
  } else null

  val actions = listOf(
    GlassSongMenuAction(
      label = if (liked) "Unlike" else "Like",
      icon = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
      tint = if (liked) Color(0xFFFF4D6D) else fg,
    ) {
      controller.toggleLike(track)
    },
    GlassSongMenuAction(
      label = if (downloaded) "Remove download" else "Download",
      icon = if (downloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
      tint = if (downloaded) palette.accent else fg,
    ) {
      controller.toggleDownload(track)
      onDismiss()
    },
    GlassSongMenuAction(
      label = "Add to a playlist",
      icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
    ) {
      onDismiss()
      controller.openPlaylistPicker(track)
    },
    GlassSongMenuAction(
      label = "Play next",
      icon = Icons.Rounded.PlaylistPlay,
    ) {
      controller.playNext(track)
      onDismiss()
    },
    GlassSongMenuAction(
      label = "Add to queue",
      icon = Icons.AutoMirrored.Rounded.QueueMusic,
    ) {
      controller.addToQueue(track)
      onDismiss()
    },
    GlassSongMenuAction(
      label = "Artists",
      subtitle = track.artist,
      icon = Icons.Rounded.Person,
    ) {
      onDismiss()
      controller.openArtistForTrack(track)
    },
    GlassSongMenuAction(
      label = "Album",
      subtitle = track.album ?: "Unavailable",
      icon = Icons.Rounded.Album,
    ) {
      onDismiss()
      controller.openAlbumForTrack(track)
    },
    GlassSongMenuAction(
      label = "Start radio",
      icon = Icons.Rounded.Radio,
    ) {
      onDismiss()
      controller.startRadio(track)
    },
    GlassSongMenuAction(
      label = "Main Lyrics Provider",
      subtitle = state.settings.mainLyricsProvider,
      icon = Icons.Rounded.Lyrics,
    ) {
      controller.cycleLyricsProvider()
    },
    GlassSongMenuAction(
      label = "Add lyrics",
      subtitle = if (state.customLyrics.containsKey(track.id)) "Custom lyrics saved" else null,
      icon = Icons.Rounded.EditNote,
    ) {
      onDismiss()
      controller.openCustomLyricsEditor(track)
    },
    GlassSongMenuAction(
      label = "Sleep Timer",
      subtitle = timerLabel,
      icon = Icons.Rounded.Bedtime,
    ) {
      onDismiss()
      controller.openSleepTimerDialog()
    },
    GlassSongMenuAction(
      label = "Playback speed & pitch",
      subtitle = "${((state.settings.playbackSpeed * 100).roundToInt() / 100f)}x",
      icon = Icons.Rounded.Speed,
    ) {
      onDismiss()
      controller.openSpeedPitchDialog()
    },
    GlassSongMenuAction(
      label = "Audio Lab & Equalizer",
      icon = Icons.Rounded.Tune,
    ) {
      onDismiss()
      controller.navigate(SnuggleDestination.SettingsSubpage("equalizer", "Equalizer"))
    },
    GlassSongMenuAction(
      label = if (disliked) "Remove dislike" else "Dislike song",
      icon = Icons.Rounded.ThumbDown,
    ) {
      controller.toggleDislike(track)
      onDismiss()
    },
    GlassSongMenuAction(
      label = "Block artist",
      icon = Icons.Rounded.Block,
      tint = Color(0xFFFF8A80),
    ) {
      val firstArtist = track.resolvedArtistRefs().firstOrNull()
      controller.blockArtist(firstArtist?.id.orEmpty(), firstArtist?.name ?: track.artist)
      onDismiss()
    },
    GlassSongMenuAction(
      label = "Share",
      icon = Icons.Rounded.Share,
    ) {
      val shareUrl = track.id.takeIf {
        it.isNotBlank() && !it.startsWith("local_") && !it.startsWith("addon_")
      }?.let { "https://music.youtube.com/watch?v=$it" }
      onDismiss()
      controller.openShareSheet(
        SnuggleSharePayload(
          kind = "Song",
          title = track.title,
          subtitle = track.artist.ifBlank { null },
          url = shareUrl,
          imageUrl = track.thumbnailUrl,
        ),
      )
    },
    // Song Details — ALWAYS LAST, opens real Android Song DNA screen!
    GlassSongMenuAction(
      label = "Song Details",
      subtitle = "Song DNA, credits & insights",
      icon = Icons.Rounded.Info,
      tint = palette.accent,
    ) {
      onDismiss()
      controller.openSongDna(track)
    },
  )

  val cardShape = RoundedCornerShape(28.dp)
  val cardTint = if (glassOn) Color(0xFF10131C).copy(alpha = 0.34f) else Color(0xFF181A22)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.42f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      )
      .onPreviewKeyEvent { ev ->
        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
          onDismiss()
          true
        } else false
      },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(min = 340.dp, max = 410.dp)
        .heightIn(max = 620.dp)
        .snuggleLiquidGlass(
          backdrop = backdrop,
          shape = cardShape,
          enabled = glassOn,
          blurRadiusDp = 12f,
          tintColor = cardTint,
          refractionHeightDp = 18f,
          refractionAmountDp = 28f,
          chromaticAberration = 0.10f,
          interactive = true,
          pressedScale = 1.01f,
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Track header
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          SnuggleRemoteImage(
            url = track.thumbnailUrl,
            contentDescription = track.title,
            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)),
            contentScale = ContentScale.Crop,
            fallbackIcon = Icons.Rounded.MusicNote,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = track.title,
              color = fg,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            SnuggleClickableArtistsText(
              track = track,
              style = MaterialTheme.typography.bodySmall,
              color = fgSub,
              onArtistClick = { ref ->
                onDismiss()
                controller.resolveAndOpenArtist(ref, ref.name)
              },
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = fgSub, modifier = Modifier.size(18.dp))
          }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(vertical = 8.dp),
        ) {
          items(actions, key = { it.label }) { item ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = item.onClick)
                .padding(horizontal = 20.dp, vertical = 11.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Icon(item.icon, contentDescription = null, tint = item.tint ?: fg, modifier = Modifier.size(20.dp))
              Text(
                text = item.label,
                color = item.tint ?: fg,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!item.subtitle.isNullOrBlank()) {
                Text(
                  text = item.subtitle,
                  color = fgSub,
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.widthIn(max = 120.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Ported Android `SongDnaBottomSheet` (`app/.../ui/component/SongDnaBottomSheet.kt`)
 * presented as a rounded Liquid Glass card on Desktop when Song Details is clicked.
 */
@Composable
fun SnuggleGlassSongDnaOverlay(
  state: SnuggleUiState,
  controller: SnuggleAppController,
  backdrop: SnuggleBackdropState,
  onDismiss: () -> Unit,
) {
  val track = state.songDnaTrack ?: return
  val dna = state.songDnaData
  val palette = LocalSnugglePalette.current
  val glassOn = state.settings.liquidGlassEnabled
  val cardShape = RoundedCornerShape(28.dp)
  val cardTint = if (glassOn) Color(0xFF10131C).copy(alpha = 0.36f) else Color(0xFF181A22)
  val fg = Color(0xFFF5F6F8)
  val fgSub = Color(0xFFB8BDC7)
  val subSurface = Color.White.copy(alpha = if (glassOn) 0.08f else 0.06f)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.45f))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      )
      .onPreviewKeyEvent { ev ->
        if (ev.type == KeyEventType.KeyDown && ev.key == Key.Escape) {
          onDismiss()
          true
        } else false
      },
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .padding(24.dp)
        .widthIn(min = 380.dp, max = 520.dp)
        .heightIn(max = 680.dp)
        .snuggleLiquidGlass(
          backdrop = backdrop,
          shape = cardShape,
          enabled = glassOn,
          blurRadiusDp = 14f,
          tintColor = cardTint,
          refractionHeightDp = 18f,
          refractionAmountDp = 28f,
          chromaticAberration = 0.10f,
          interactive = false,
        )
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
              modifier = Modifier.size(34.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.20f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
            }
            Text("Song DNA", color = fg, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = fg, modifier = Modifier.size(18.dp))
          }
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // 1. Spotify-Style Track Overview Card
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = subSurface,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                SnuggleRemoteImage(
                  url = dna?.albumThumbnailUrl ?: track.thumbnailUrl,
                  contentDescription = track.title,
                  modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                  contentScale = ContentScale.Crop,
                  fallbackIcon = Icons.Rounded.MusicNote,
                )
                Column(modifier = Modifier.weight(1f).padding(start = 14.dp)) {
                  Text(dna?.trackTitle ?: track.title, color = fg, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Spacer(Modifier.height(3.dp))
                  Text(
                    text = dna?.performers?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: track.artist,
                    color = fgSub,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val meta = listOfNotNull(dna?.albumTitle ?: track.album, dna?.releaseDate).joinToString(" • ")
                  if (meta.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(meta, color = fgSub.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }

          // 2. Spotify-Style About the Artist Card
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = subSurface,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Text("ABOUT THE ARTIST", color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                  SnuggleRemoteImage(
                    url = dna?.artistAvatarUrl ?: track.thumbnailUrl,
                    contentDescription = dna?.artistName,
                    modifier = Modifier.size(52.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    fallbackIcon = Icons.Rounded.Person,
                  )
                  Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(dna?.artistName ?: track.resolvedArtistRefs().firstOrNull()?.name ?: "Artist", color = fg, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    dna?.artistListenersOrSubs?.takeIf { it.isNotBlank() }?.let { stats ->
                      Spacer(Modifier.height(2.dp))
                      Text(stats, color = fgSub, style = MaterialTheme.typography.bodySmall)
                    }
                  }
                  Surface(
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.38f)),
                    modifier = Modifier.clickable {
                      onDismiss()
                      controller.openArtistForTrack(track)
                    },
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                      Text("View Artist", color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                      Spacer(Modifier.width(3.dp))
                      Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                    }
                  }
                }
                Spacer(Modifier.height(12.dp))
                var expandedBio by remember { mutableStateOf(false) }
                val bio = dna?.artistBio
                when {
                  !bio.isNullOrBlank() -> {
                    Text(
                      text = bio,
                      color = fgSub,
                      style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                      maxLines = if (expandedBio) Int.MAX_VALUE else 4,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.animateContentSize(),
                    )
                    if (bio.length > 200) {
                      Spacer(Modifier.height(6.dp))
                      Text(
                        text = if (expandedBio) "Show less" else "Read more",
                        color = palette.accent,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { expandedBio = !expandedBio },
                      )
                    }
                  }
                  state.isLoadingSongDna -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                      Text("Loading artist insights...", color = fgSub.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                    }
                  }
                  else -> Text("Biography is not available for this artist yet.", color = fgSub.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
                }
              }
            }
          }

          // 3. Spotify-Style Credits Card
          item {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = subSurface,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("CREDITS", color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                DnaCreditRow("Performed by", (dna?.performers?.takeIf { it.isNotEmpty() } ?: listOf(track.artist)), "Artist", fg, fgSub)
                dna?.songwriters?.takeIf { it.isNotEmpty() }?.let { DnaCreditRow("Written by", it, "Composer / Lyricist", fg, fgSub) }
                dna?.producers?.takeIf { it.isNotEmpty() }?.let { DnaCreditRow("Produced by", it, "Producer", fg, fgSub) }
                dna?.recordLabel?.takeIf { it.isNotBlank() }?.let { DnaCreditRow("Source", listOf(it), "Record Label", fg, fgSub) }
              }
            }
          }

          // 4. Behind the Music / Song Story Card
          if (!dna?.songStory.isNullOrBlank()) {
            item {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = subSurface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(16.dp)) {
                  Text("BEHIND THE MUSIC", color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                  dna?.songStoryTitle?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = fg, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  }
                  Spacer(Modifier.height(8.dp))
                  Text(dna?.songStory.orEmpty(), color = fgSub, style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DnaCreditRow(role: String, names: List<String>, badge: String, fg: Color, fgSub: Color) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text(role, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
      Surface(shape = RoundedCornerShape(6.dp), color = Color.White.copy(alpha = 0.08f)) {
        Text(badge, color = fgSub, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
      }
    }
    Spacer(Modifier.height(4.dp))
    Text(names.joinToString(", "), color = fgSub, style = MaterialTheme.typography.bodyMedium)
  }
}

@Composable
fun SnugglePlaylistPickerDialog(
  track: SnuggleTrack,
  state: SnuggleUiState,
  onSelectPlaylist: (String) -> Unit,
  onCreateAndAdd: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var newName by remember { mutableStateOf("") }
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = palette.surfaceElevated,
      border = BorderStroke(0.75.dp, palette.glassBorder),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Add to a playlist", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (state.userPlaylists.isEmpty()) {
          Text("No playlists yet. Create one below:", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        } else {
          LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(state.userPlaylists, key = { it.id }) { pl ->
              Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onSelectPlaylist(pl.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text(pl.name, color = palette.textPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${pl.tracks.size}", color = palette.textMuted, style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            placeholder = { Text("New playlist name") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = { if (newName.isNotBlank()) onCreateAndAdd(newName.trim()) },
            enabled = newName.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
          ) { Text("Create") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Close", color = palette.textSecondary) }
        }
      }
    }
  }
}

@Composable
fun SnuggleCustomLyricsDialog(
  track: SnuggleTrack,
  initialText: String,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var text by remember(track.id) { mutableStateOf(initialText) }
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = palette.surfaceElevated,
      border = BorderStroke(0.75.dp, palette.glassBorder),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Add lyrics · ${track.title}", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          placeholder = { Text("Paste plain or LRC lyrics...") },
          minLines = 6,
          maxLines = 10,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          TextButton(onClick = onDismiss) { Text("Cancel", color = palette.textSecondary) }
          Spacer(Modifier.width(8.dp))
          Button(onClick = { onSave(text) }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent)) {
            Text("Save")
          }
        }
      }
    }
  }
}

@Composable
fun SnuggleSleepTimerDialog(
  remainingSec: Int,
  onSelectMinutes: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(24.dp), color = palette.surfaceElevated, border = BorderStroke(0.75.dp, palette.glassBorder)) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sleep Timer", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (remainingSec > 0) {
          Text("Active: ${remainingSec / 60}m ${(remainingSec % 60)}s remaining", color = palette.accent, style = MaterialTheme.typography.bodySmall)
        }
        listOf(15, 30, 45, 60).forEach { mins ->
          OutlinedButton(onClick = { onSelectMinutes(mins) }, modifier = Modifier.fillMaxWidth()) {
            Text("$mins minutes", color = palette.textPrimary)
          }
        }
        if (remainingSec > 0) {
          TextButton(onClick = { onSelectMinutes(0) }, modifier = Modifier.align(Alignment.End)) {
            Text("Turn off timer", color = palette.error)
          }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
          Text("Close", color = palette.textSecondary)
        }
      }
    }
  }
}

@Composable
fun SnuggleSpeedPitchDialog(
  speed: Float,
  pitch: Float,
  onApply: (Float, Float) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalSnugglePalette.current
  var curSpeed by remember { mutableFloatStateOf(speed) }
  var curPitch by remember { mutableFloatStateOf(pitch) }
  Dialog(onDismissRequest = onDismiss) {
    Surface(shape = RoundedCornerShape(24.dp), color = palette.surfaceElevated, border = BorderStroke(0.75.dp, palette.glassBorder)) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Playback speed & pitch", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Speed: ${((curSpeed * 20f).roundToInt() / 20f)}x", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        Slider(value = curSpeed, onValueChange = { curSpeed = it; onApply(curSpeed, curPitch) }, valueRange = 0.5f..2.0f)
        Text("Pitch: ${((curPitch * 20f).roundToInt() / 20f)}x", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
        Slider(value = curPitch, onValueChange = { curPitch = it; onApply(curSpeed, curPitch) }, valueRange = 0.5f..2.0f)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          TextButton(onClick = { curSpeed = 1f; curPitch = 1f; onApply(1f, 1f) }) { Text("Reset", color = palette.accent) }
          TextButton(onClick = onDismiss) { Text("Done", color = palette.textPrimary) }
        }
      }
    }
  }
}
