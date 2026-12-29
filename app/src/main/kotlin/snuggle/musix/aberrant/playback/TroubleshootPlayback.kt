package snuggle.musix.aberrant.playback

/** A local-player-only recovery policy. Never modifies the queue, data or sign-in state. */
internal enum class RecoveryPlaybackState { IDLE, BUFFERING, READY, ENDED, UNKNOWN }

internal data class RecoveryPlaybackSnapshot(
  val playerReady: Boolean,
  val remotePlayback: Boolean,
  val hasCurrentItem: Boolean,
  val actuallyPlaying: Boolean,
  val state: RecoveryPlaybackState,
)

internal interface RecoveryPlaybackTarget {
  fun snapshot(): RecoveryPlaybackSnapshot
  fun stop()
  fun prepare()
  fun play()
}

internal enum class RecoveryPlaybackResult {
  NO_PLAYER, REMOTE_PLAYBACK, NO_SONG, ALREADY_PLAYING, QUEUE_ENDED, RETRY_REQUESTED, FAILED,
  PLAYBACK_RUNNING, RETRY_NOT_CONFIRMED,
}

internal fun retryLocalPlayback(target: RecoveryPlaybackTarget?): RecoveryPlaybackResult {
  if (target == null) return RecoveryPlaybackResult.NO_PLAYER
  return try {
    val state = target.snapshot()
    when {
      state.remotePlayback -> RecoveryPlaybackResult.REMOTE_PLAYBACK
      !state.playerReady -> RecoveryPlaybackResult.NO_PLAYER
      !state.hasCurrentItem -> RecoveryPlaybackResult.NO_SONG
      state.actuallyPlaying -> RecoveryPlaybackResult.ALREADY_PLAYING
      state.state == RecoveryPlaybackState.ENDED -> RecoveryPlaybackResult.QUEUE_ENDED
      state.state == RecoveryPlaybackState.UNKNOWN -> RecoveryPlaybackResult.FAILED
      else -> {
        // Media3 stop() retains the current playlist and playback position. Restart only a
        // stalled buffer; do not interrupt healthy playback or rewrite the user's queue.
        if (state.state == RecoveryPlaybackState.BUFFERING) target.stop()
        if (state.state != RecoveryPlaybackState.READY) target.prepare()
        target.play()
        RecoveryPlaybackResult.RETRY_REQUESTED
      }
    }
  } catch (_: Exception) {
    // Do not display/resurface provider errors that may include sensitive account information.
    RecoveryPlaybackResult.FAILED
  }
}
