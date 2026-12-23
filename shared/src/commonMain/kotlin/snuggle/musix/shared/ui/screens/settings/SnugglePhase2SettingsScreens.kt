package snuggle.musix.shared.ui.screens.settings

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explicit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import snuggle.musix.shared.model.RegionProfile
import snuggle.musix.shared.model.SnuggleEqualizerState
import snuggle.musix.shared.model.SnuggleIconVariant
import snuggle.musix.shared.platform.loadAppIconBitmap
import snuggle.musix.shared.platform.openExternalUrl
import snuggle.musix.shared.ui.components.SharedDefaultDialog
import snuggle.musix.shared.ui.components.SharedEnumDialog
import snuggle.musix.shared.ui.components.SharedMaterial3SettingsGroup
import snuggle.musix.shared.ui.components.SharedSettingsItem

/**
 * Phase 2 Android-matching UI ports for the remaining 8 Settings screens:
 * Content, Equalizer, Storage, Privacy, Account, Spotify Login, Backup & Restore, and About.
 * Keeps existing Windows backends intact and clearly documents Phase 3 deferred auth/connect gaps.
 */

// 1. CONTENT (compact region selector dialog, NOT oversized inline list!)
@Composable
fun SharedContentSettingsScreen(
  activeRegion: RegionProfile,
  hideExplicit: Boolean,
  hideVideoSongs: Boolean,
  blockedCount: Int,
  dislikedCount: Int,
  onSelectRegion: (RegionProfile) -> Unit,
  onHideExplicitChange: (Boolean) -> Unit,
  onHideVideoChange: (Boolean) -> Unit,
  onOpenBlockedArtists: () -> Unit,
  onOpenDislikedSongs: () -> Unit,
  bottomPadding: Dp = 116.dp,
) {
  var showRegionDialog by remember { mutableStateOf(false) }

  if (showRegionDialog) {
    SharedEnumDialog(
      title = "Music Region Recommendation",
      onDismiss = { showRegionDialog = false },
      selected = activeRegion,
      values = RegionProfile.entries,
      valueText = { "${it.displayName} (${it.languageDisplayName})" },
      onSelect = { region ->
        onSelectRegion(region)
        showRegionDialog = false
      },
    )
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))

    SharedMaterial3SettingsGroup(
      title = "Privacy",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Block,
          title = { Text("Blocked Artists") },
          description = { Text("$blockedCount blocked artist(s) hidden from Home & autoplay") },
          onClick = onOpenBlockedArtists,
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.ThumbDown,
          title = { Text("Disliked Songs") },
          description = { Text("$dislikedCount disliked song(s) skipped automatically") },
          onClick = onOpenDislikedSongs,
        ),
      ),
    )

    SharedMaterial3SettingsGroup(
      title = "General",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Language,
          title = { Text("Content language") },
          description = { Text(activeRegion.languageDisplayName) },
          onClick = { showRegionDialog = true },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Public,
          title = { Text("Suggestions Region") },
          description = { Text("${activeRegion.displayName} (${activeRegion.regionCode})") },
          onClick = { showRegionDialog = true },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Explicit,
          title = { Text("Hide explicit") },
          description = { Text("Filter explicit songs from recommendations & search") },
          trailingContent = { Switch(checked = hideExplicit, onCheckedChange = onHideExplicitChange) },
          onClick = { onHideExplicitChange(!hideExplicit) },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.VideocamOff,
          title = { Text("Hide video songs") },
          description = { Text("Prefer studio audio tracks over music videos") },
          trailingContent = { Switch(checked = hideVideoSongs, onCheckedChange = onHideVideoChange) },
          onClick = { onHideVideoChange(!hideVideoSongs) },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Lyrics,
          title = { Text("Lyrics provider priority") },
          description = { Text("LRCLIB → BetterLyrics → KuGou → SimpMusic → YouLy+") },
        ),
      ),
    )

    Spacer(Modifier.height(bottomPadding))
  }
}

// 2. EQUALIZER (Android AxionEqScreen presentation: curve Canvas + Simple/Advanced + vertical 10-band faders!)
@Composable
fun SharedAxionEqScreen(
  eq: SnuggleEqualizerState,
  onUpdateEq: (SnuggleEqualizerState) -> Unit,
  bottomPadding: Dp = 116.dp,
) {
  var advancedMode by remember { mutableStateOf(true) }
  val cs = MaterialTheme.colorScheme

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))

    SharedMaterial3SettingsGroup(
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.GraphicEq,
          title = { Text("Enable Equalizer") },
          description = { Text("Pro-grade 10-band Biquad DSP acoustic tuning") },
          trailingContent = { Switch(checked = eq.enabled, onCheckedChange = { onUpdateEq(eq.copy(enabled = it)) }) },
          onClick = { onUpdateEq(eq.copy(enabled = !eq.enabled)) },
        ),
      ),
    )

    // Connected Simple / Advanced toggle matching Android AxionEqScreen
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = !advancedMode,
        onClick = { advancedMode = false },
        label = { Text("Simple") },
        modifier = Modifier.weight(1f),
      )
      FilterChip(
        selected = advancedMode,
        onClick = { advancedMode = true },
        label = { Text("Advanced") },
        modifier = Modifier.weight(1f),
      )
    }

    // Frequency response curve visualizer
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text(eq.presetName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          IconButton(onClick = { onUpdateEq(eq.copy(presetName = "Flat", preampDb = 0f, bandsDb = List(10) { 0f })) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Rounded.Replay, contentDescription = "Reset Flat", modifier = Modifier.size(18.dp))
          }
        }
        val curveColor = if (eq.enabled) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.45f)
        Canvas(modifier = Modifier.fillMaxWidth().height(104.dp)) {
          val midY = size.height / 2f
          drawLine(cs.outlineVariant.copy(alpha = 0.35f), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1.dp.toPx())
          val stepX = size.width / (eq.bandsDb.size - 1).coerceAtLeast(1)
          val path = Path()
          eq.bandsDb.forEachIndexed { idx, db ->
            val x = idx * stepX
            val y = midY - (db / 12f) * (size.height * 0.42f)
            if (idx == 0) path.moveTo(x, y) else {
              val prevX = (idx - 1) * stepX
              val prevY = midY - (eq.bandsDb[idx - 1] / 12f) * (size.height * 0.42f)
              val cx = (prevX + x) / 2f
              path.cubicTo(cx, prevY, cx, y, x, y)
            }
          }
          drawPath(path, curveColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
          eq.bandsDb.forEachIndexed { idx, db ->
            val x = idx * stepX
            val y = midY - (db / 12f) * (size.height * 0.42f)
            drawCircle(curveColor, radius = 4.dp.toPx(), center = Offset(x, y))
          }
        }
      }
    }

    // Preset chips
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SnuggleEqualizerState.PRESETS.forEach { (preset, pair) ->
        FilterChip(
          selected = eq.presetName == preset,
          onClick = { onUpdateEq(eq.copy(enabled = true, presetName = preset, preampDb = pair.first, bandsDb = pair.second)) },
          label = { Text(preset) },
        )
      }
    }

    // Vertical band faders (Advanced) or simple Bass/Vocal/Treble controls (Simple)
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Preamp: ${if (eq.preampDb >= 0) "+" else ""}${(eq.preampDb * 10).roundToInt() / 10f} dB", style = MaterialTheme.typography.labelLarge)
        Slider(value = eq.preampDb, onValueChange = { onUpdateEq(eq.copy(preampDb = it, presetName = "Custom")) }, valueRange = -12f..12f, enabled = eq.enabled)

        if (advancedMode) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            eq.bandsDb.forEachIndexed { idx, db ->
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(46.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text("${if (db >= 0) "+" else ""}${db.roundToInt()}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                Slider(
                  value = db,
                  onValueChange = { next ->
                    val updated = eq.bandsDb.toMutableList()
                    updated[idx] = next
                    onUpdateEq(eq.copy(bandsDb = updated, presetName = "Custom"))
                  },
                  valueRange = -12f..12f,
                  enabled = eq.enabled,
                  modifier = Modifier
                    .width(120.dp)
                    .height(34.dp)
                    .graphicsLayer { rotationZ = -90f },
                )
                Text(SnuggleEqualizerState.FREQ_LABELS.getOrElse(idx) { "" }, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
              }
            }
          }
        } else {
          val bass = ((eq.bandsDb.getOrElse(0) { 0f } + eq.bandsDb.getOrElse(1) { 0f }) / 2f)
          val vocal = ((eq.bandsDb.getOrElse(4) { 0f } + eq.bandsDb.getOrElse(5) { 0f }) / 2f)
          val treble = ((eq.bandsDb.getOrElse(8) { 0f } + eq.bandsDb.getOrElse(9) { 0f }) / 2f)
          Text("Bass (${bass.roundToInt()} dB)", style = MaterialTheme.typography.labelMedium)
          Slider(value = bass, onValueChange = { v ->
            val u = eq.bandsDb.toMutableList(); u[0] = v; u[1] = v; u[2] = v * 0.6f
            onUpdateEq(eq.copy(bandsDb = u, presetName = "Custom"))
          }, valueRange = -12f..12f, enabled = eq.enabled)
          Text("Vocal (${vocal.roundToInt()} dB)", style = MaterialTheme.typography.labelMedium)
          Slider(value = vocal, onValueChange = { v ->
            val u = eq.bandsDb.toMutableList(); u[4] = v; u[5] = v; u[6] = v * 0.7f
            onUpdateEq(eq.copy(bandsDb = u, presetName = "Custom"))
          }, valueRange = -12f..12f, enabled = eq.enabled)
          Text("Treble (${treble.roundToInt()} dB)", style = MaterialTheme.typography.labelMedium)
          Slider(value = treble, onValueChange = { v ->
            val u = eq.bandsDb.toMutableList(); u[8] = v; u[9] = v; u[7] = v * 0.6f
            onUpdateEq(eq.copy(bandsDb = u, presetName = "Custom"))
          }, valueRange = -12f..12f, enabled = eq.enabled)
        }
      }
    }

    Spacer(Modifier.height(bottomPadding))
  }
}

// 3. STORAGE
@Composable
fun SharedStorageSettingsScreen(
  totalBytes: Long,
  onOpenFolder: () -> Unit,
  onClearCache: () -> Unit,
  onClearHistory: () -> Unit,
  formatSize: (Long) -> String,
  bottomPadding: Dp = 116.dp,
) {
  var confirmClearCache by remember { mutableStateOf(false) }
  var confirmClearHistory by remember { mutableStateOf(false) }

  if (confirmClearCache) {
    SharedDefaultDialog(
      onDismiss = { confirmClearCache = false },
      buttons = {
        TextButton(onClick = { confirmClearCache = false }) { Text("Cancel") }
        TextButton(onClick = { confirmClearCache = false; onClearCache() }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
      },
    ) {
      Text("Clear cache?", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(8.dp))
      Text("Temporary artwork and cached streams will be removed. Your likes, playlists, and settings stay intact.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
  if (confirmClearHistory) {
    SharedDefaultDialog(
      onDismiss = { confirmClearHistory = false },
      buttons = {
        TextButton(onClick = { confirmClearHistory = false }) { Text("Cancel") }
        TextButton(onClick = { confirmClearHistory = false; onClearHistory() }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
      },
    ) {
      Text("Clear listening history?", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(8.dp))
      Text("This clears your local listening history list.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))
    SharedMaterial3SettingsGroup(
      title = "Usage",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Storage,
          title = { Text("App cache & local data") },
          description = { Text(formatSize(totalBytes)) },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.FolderOpen,
          title = { Text("Open data folder") },
          description = { Text("Inspect local Snuggle Musix storage on disk") },
          onClick = onOpenFolder,
        ),
      ),
    )
    SharedMaterial3SettingsGroup(
      title = "Cleanup",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.DeleteForever,
          title = { Text("Clear image & stream cache") },
          description = { Text("Free temporary cached media without deleting your library") },
          onClick = { confirmClearCache = true },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.History,
          title = { Text("Clear listening history") },
          description = { Text("Remove played songs from History") },
          onClick = { confirmClearHistory = true },
        ),
      ),
    )
    Spacer(Modifier.height(bottomPadding))
  }
}

// 4. PRIVACY
@Composable
fun SharedPrivacySettingsScreen(
  pauseHistory: Boolean,
  onPauseHistoryChange: (Boolean) -> Unit,
  onClearHistory: () -> Unit,
  onClearSearchHistory: () -> Unit,
  bottomPadding: Dp = 116.dp,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))
    SharedMaterial3SettingsGroup(
      title = "History",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.History,
          title = { Text("Pause listen history") },
          description = { Text("Stop recording played tracks to local History") },
          trailingContent = { Switch(checked = pauseHistory, onCheckedChange = onPauseHistoryChange) },
          onClick = { onPauseHistoryChange(!pauseHistory) },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.DeleteForever,
          title = { Text("Clear listen history") },
          onClick = onClearHistory,
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Search,
          title = { Text("Clear search history") },
          onClick = onClearSearchHistory,
        ),
      ),
    )
    SharedMaterial3SettingsGroup(
      title = "Local Storage",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Security,
          title = { Text("Local-first data") },
          description = { Text("All preferences, likes, playlists, and history stay in your local app folder.") },
        ),
      ),
    )
    Spacer(Modifier.height(bottomPadding))
  }
}

// 5. ACCOUNT
@Composable
fun SharedAccountSettingsScreen(
  displayName: String,
  onSaveDisplayName: (String) -> Unit,
  onOpenSpotifyLogin: () -> Unit,
  onOpenSnuggleConnect: () -> Unit,
  bottomPadding: Dp = 116.dp,
) {
  var draft by remember(displayName) { mutableStateOf(displayName) }
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))
    SharedMaterial3SettingsGroup(
      title = "Accounts",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.AccountCircle,
          title = { Text(displayName) },
          description = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
              Button(onClick = { onSaveDisplayName(draft.trim().ifBlank { "Snuggle Listener" }) }) { Text("Save Profile") }
            }
          },
        ),
      ),
    )
    SharedMaterial3SettingsGroup(
      title = "Integrations",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Lock,
          title = { Text("Spotify Login") },
          description = { Text("Authentication & Connect sync deferred to Phase 3") },
          onClick = onOpenSpotifyLogin,
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Public,
          title = { Text("Snuggle Connect") },
          description = { Text("Pair with phone over LAN (full sync deferred to Phase 3)") },
          onClick = onOpenSnuggleConnect,
        ),
      ),
    )
    Spacer(Modifier.height(bottomPadding))
  }
}

// 6. SPOTIFY LOGIN (one-click browser authentication matching Android, no manual Client ID input)
@Composable
fun SharedSpotifyLoginScreen(
  spotifyState: snuggle.musix.shared.model.SnuggleSpotifyState = snuggle.musix.shared.model.SnuggleSpotifyState(),
  onSignInPkce: (String) -> Unit = {},
  onSignOut: () -> Unit = {},
  onRefreshDevices: () -> Unit = {},
  onTransferDevice: (String) -> Unit = {},
  onRemoteControl: (String) -> Unit = {},
  bottomPadding: Dp = 116.dp,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))
    SharedMaterial3SettingsGroup(
      title = "Spotify Account",
      items = listOf(
        SharedSettingsItem(
          iconVector = if (spotifyState.isLoggedIn) Icons.Rounded.CheckCircle else Icons.Rounded.Login,
          title = {
            Text(
              if (spotifyState.isLoggedIn) "Signed in: ${spotifyState.displayName}"
              else "Login with Spotify",
            )
          },
          description = {
            Text(
              if (spotifyState.isLoggedIn) {
                buildString {
                  append(spotifyState.productType.ifBlank { "Spotify" }.replaceFirstChar { it.uppercase() })
                  if (spotifyState.email.isNotBlank()) append(" · ${spotifyState.email}")
                  append(" · ${spotifyState.playlists.size} playlists loaded")
                }
              } else {
                spotifyState.errorMessage ?: "Sign in with your Spotify account in the browser to load playlists and library content."
              },
            )
          },
          trailingContent = {
            if (spotifyState.isLoggedIn) {
              androidx.compose.material3.TextButton(onClick = onSignOut) {
                Text("Sign out")
              }
            } else {
              androidx.compose.material3.Button(
                onClick = { onSignInPkce("") },
                enabled = !spotifyState.isLoggingIn,
              ) {
                Text(if (spotifyState.isLoggingIn) "Waiting..." else "Login with Spotify")
              }
            }
          },
        ),
      ),
    )

    if (spotifyState.isLoggedIn) {
      SharedMaterial3SettingsGroup(
        title = "Spotify Connect Devices",
        items = buildList {
          add(
            SharedSettingsItem(
              iconVector = Icons.Rounded.SpeakerGroup,
              title = { Text("Refresh Spotify Connect Devices") },
              description = {
                Text(
                  if (spotifyState.devices.isEmpty()) "No active devices discovered yet"
                  else "${spotifyState.devices.size} device(s) available",
                )
              },
              onClick = onRefreshDevices,
            ),
          )
          spotifyState.devices.forEach { dev ->
            add(
              SharedSettingsItem(
                iconVector = if (dev.isActive) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                title = { Text("${dev.name} (${dev.type})") },
                description = {
                  Text(
                    when {
                      dev.isRestricted -> "Restricted device"
                      dev.isActive -> "Active Spotify Connect device"
                      else -> "Tap to transfer playback"
                    },
                  )
                },
                onClick = { if (!dev.isRestricted) onTransferDevice(dev.id) },
              ),
            )
          }
          if (spotifyState.activeDeviceId != null) {
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.SkipNext,
                title = { Text("Remote Playback Controls") },
                description = { Text("Play / Pause / Next on active Spotify Connect device") },
                trailingContent = {
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.material3.TextButton(onClick = { onRemoteControl("play") }) { Text("Play") }
                    androidx.compose.material3.TextButton(onClick = { onRemoteControl("pause") }) { Text("Pause") }
                    androidx.compose.material3.TextButton(onClick = { onRemoteControl("next") }) { Text("Next") }
                  }
                },
              ),
            )
          }
        },
      )
    }
    Spacer(Modifier.height(bottomPadding))
  }
}

// 7. BACKUP & RESTORE
@Composable
fun SharedBackupRestoreScreen(
  onExportJson: () -> Unit,
  onImportJson: () -> Unit,
  onOpenSpotifyLogin: () -> Unit,
  bottomPadding: Dp = 116.dp,
) {
  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Spacer(Modifier.height(8.dp))
    SharedMaterial3SettingsGroup(
      title = "Local Backup",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Upload,
          title = { Text("Local Backup") },
          description = { Text("Export likes, playlists, history & settings to JSON file") },
          onClick = onExportJson,
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Download,
          title = { Text("Import from Spotify") },
          description = { Text("Spotify auth & import deferred to Phase 3") },
          onClick = onOpenSpotifyLogin,
        ),
      ),
    )
    SharedMaterial3SettingsGroup(
      title = "Import Data",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.Restore,
          title = { Text("Import from local file") },
          description = { Text("Merge latest exported backup JSON into your library") },
          onClick = onImportJson,
        ),
      ),
    )
    Spacer(Modifier.height(bottomPadding))
  }
}

// 8. ABOUT (exact Android 3-card layout, circular desktop icon, NO Echo redirect!)
@Composable
fun SharedAboutScreen(
  iconVariant: SnuggleIconVariant,
  circularIcon: Boolean = true,
  bottomPadding: Dp = 116.dp,
) {
  val cs = MaterialTheme.colorScheme
  val iconBmp = remember(iconVariant) { loadAppIconBitmap(iconVariant) }
  var flipped by remember { mutableStateOf(false) }
  val rotation by animateFloatAsState(
    targetValue = if (flipped) 180f else 0f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
    label = "aboutFlip",
  )
  val interactionSource = remember { MutableInteractionSource() }
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.88f else 1f, label = "aboutScale")
  val iconShape = if (circularIcon) CircleShape else RoundedCornerShape(24.dp)

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Spacer(Modifier.height(8.dp))

    // Card 1: AboutAppCard
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(0.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(92.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; rotationY = rotation }
            .clip(iconShape)
            .clickable(interactionSource = interactionSource, indication = null) { flipped = !flipped },
          contentAlignment = Alignment.Center,
        ) {
          if (iconBmp != null) {
            Image(bitmap = iconBmp, contentDescription = "Snuggle Musix", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(iconShape))
          } else {
            Box(Modifier.fillMaxSize().background(cs.primary, iconShape), contentAlignment = Alignment.Center) {
              Text("S", color = cs.onPrimary, style = MaterialTheme.typography.displaySmall)
            }
          }
        }
        Text("Snuggle Musix", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Version 1.0.5 · Desktop", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
      }
    }

    // Card 2: DeveloperProfileCard
    Card(
      shape = RoundedCornerShape(28.dp),
      colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(0.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("DEVELOPER", style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
        Text("Prasanna (Aberrant)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Designed & built for Snuggle Musix", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
      }
    }

    // Card 3: Links (NO Echo redirect/section!)
    SharedMaterial3SettingsGroup(
      title = "Links",
      items = listOf(
        SharedSettingsItem(iconVector = Icons.Rounded.Code, title = { Text("GitHub") }, description = { Text("prasanna172605/Snugle-Musix") }, onClick = { openExternalUrl("https://github.com/prasanna172605/Snugle-Musix") }),
        SharedSettingsItem(iconVector = Icons.Rounded.Web, title = { Text("Portfolio") }, description = { Text("aberrant-portfolio-2026.web.app") }, onClick = { openExternalUrl("https://aberrant-portfolio-2026.web.app/") }),
        SharedSettingsItem(iconVector = Icons.Rounded.Web, title = { Text("Website") }, description = { Text("prasanna0705.netlify.app") }, onClick = { openExternalUrl("https://prasanna0705.netlify.app/Snuggle-Musix") }),
        SharedSettingsItem(iconVector = Icons.Rounded.Public, title = { Text("Instagram") }, description = { Text("@__prasannaaah__") }, onClick = { openExternalUrl("https://www.instagram.com/__prasannaaah__/?__pwa=1") }),
      ),
    )

    Spacer(Modifier.height(bottomPadding))
  }
}
