package snuggle.musix.aberrant.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import snuggle.musix.aberrant.LocalPlayerAwareWindowInsets
import snuggle.musix.aberrant.LocalPlayerConnection
import snuggle.musix.aberrant.R
import snuggle.musix.aberrant.playback.PlayerConnection
import snuggle.musix.aberrant.playback.RecoveryPlaybackResult
import snuggle.musix.aberrant.playback.RecoveryPlaybackSnapshot
import snuggle.musix.aberrant.playback.RecoveryPlaybackState
import snuggle.musix.aberrant.playback.RecoveryPlaybackTarget
import snuggle.musix.aberrant.playback.retryLocalPlayback

private class LocalPlayerRecoveryTarget(private val connection: PlayerConnection) : RecoveryPlaybackTarget {
  override fun snapshot(): RecoveryPlaybackSnapshot {
    val remote =
      connection.service.castConnectionHandler?.isCasting?.value == true ||
        connection.lanSync.isRemoteControlling.value
    val ready = connection.service.isPlayerReady.value
    if (!ready || remote) {
      return RecoveryPlaybackSnapshot(ready, remote, false, false, RecoveryPlaybackState.UNKNOWN)
    }
    val player = connection.player
    val state = when (player.playbackState) {
      Player.STATE_IDLE -> RecoveryPlaybackState.IDLE
      Player.STATE_BUFFERING -> RecoveryPlaybackState.BUFFERING
      Player.STATE_READY -> RecoveryPlaybackState.READY
      Player.STATE_ENDED -> RecoveryPlaybackState.ENDED
      else -> RecoveryPlaybackState.UNKNOWN
    }
    return RecoveryPlaybackSnapshot(
      ready, remote, player.currentMediaItem != null, player.isPlaying, state,
    )
  }

  override fun stop() = connection.player.stop()
  override fun prepare() = connection.player.prepare()
  override fun play() = connection.player.play()
}

private fun recoveryMessage(result: RecoveryPlaybackResult): Int = when (result) {
  RecoveryPlaybackResult.NO_PLAYER -> R.string.troubleshoot_no_player
  RecoveryPlaybackResult.REMOTE_PLAYBACK -> R.string.troubleshoot_remote
  RecoveryPlaybackResult.NO_SONG -> R.string.troubleshoot_no_song
  RecoveryPlaybackResult.ALREADY_PLAYING -> R.string.troubleshoot_already_playing
  RecoveryPlaybackResult.QUEUE_ENDED -> R.string.troubleshoot_queue_ended
  RecoveryPlaybackResult.RETRY_REQUESTED -> R.string.troubleshoot_retrying
  RecoveryPlaybackResult.FAILED -> R.string.troubleshoot_failed
  RecoveryPlaybackResult.PLAYBACK_RUNNING -> R.string.troubleshoot_playback_running
  RecoveryPlaybackResult.RETRY_NOT_CONFIRMED -> R.string.troubleshoot_unconfirmed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TroubleshootSettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
) {
  val connection = LocalPlayerConnection.current
  val recoveryTarget = remember(connection) { connection?.let(::LocalPlayerRecoveryTarget) }
  val scope = rememberCoroutineScope()
  var result by remember { mutableStateOf<RecoveryPlaybackResult?>(null) }
  var retrying by remember { mutableStateOf(false) }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.troubleshoot_title)) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    Column(
      modifier = Modifier
        .padding(padding)
        .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(stringResource(R.string.troubleshoot_playback_title), style = MaterialTheme.typography.titleMedium)
          Text(
            stringResource(R.string.troubleshoot_playback_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = {
              result = retryLocalPlayback(recoveryTarget)
              if (result == RecoveryPlaybackResult.RETRY_REQUESTED) {
                retrying = true
                scope.launch {
                  try {
                    val playing = withTimeoutOrNull(5_000L) {
                      while (runCatching { recoveryTarget?.snapshot()?.actuallyPlaying }.getOrNull() != true) {
                        delay(250L)
                      }
                      true
                    } == true
                    result = if (playing) RecoveryPlaybackResult.PLAYBACK_RUNNING else RecoveryPlaybackResult.RETRY_NOT_CONFIRMED
                  } finally {
                    retrying = false
                  }
                }
              }
            },
            enabled = !retrying,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(stringResource(if (retrying) R.string.troubleshoot_retrying else R.string.troubleshoot_fix_button))
          }
          result?.let { Text(stringResource(recoveryMessage(it)), style = MaterialTheme.typography.bodySmall) }
        }
      }
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(stringResource(R.string.troubleshoot_signin_title), style = MaterialTheme.typography.titleMedium)
          Text(
            stringResource(R.string.troubleshoot_signin_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate("settings/account") },
          ) {
            Text(stringResource(R.string.troubleshoot_open_account))
          }
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}
