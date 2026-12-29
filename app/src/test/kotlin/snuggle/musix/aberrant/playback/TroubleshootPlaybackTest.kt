package snuggle.musix.aberrant.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class TroubleshootPlaybackTest {
  private class FakePlayer(
    var snapshot: RecoveryPlaybackSnapshot,
    val failPrepare: Boolean = false,
  ) : RecoveryPlaybackTarget {
    val actions = mutableListOf<String>()
    val queue = listOf("first", "current", "next")
    val position = 1234L
    override fun snapshot() = snapshot
    override fun stop() { actions += "stop" }
    override fun prepare() {
      actions += "prepare"
      if (failPrepare) error("test error")
    }
    override fun play() { actions += "play" }
  }

  private fun state(
    playerReady: Boolean = true,
    remote: Boolean = false,
    hasTrack: Boolean = true,
    playing: Boolean = false,
    state: RecoveryPlaybackState = RecoveryPlaybackState.BUFFERING,
  ) = RecoveryPlaybackSnapshot(playerReady, remote, hasTrack, playing, state)

  @Test fun prerequisitesPreventMutation() {
    assertEquals(RecoveryPlaybackResult.NO_PLAYER, retryLocalPlayback(null))
    listOf(
      state(playerReady = false) to RecoveryPlaybackResult.NO_PLAYER,
      state(remote = true) to RecoveryPlaybackResult.REMOTE_PLAYBACK,
      state(hasTrack = false) to RecoveryPlaybackResult.NO_SONG,
      state(playing = true) to RecoveryPlaybackResult.ALREADY_PLAYING,
      state(state = RecoveryPlaybackState.ENDED) to RecoveryPlaybackResult.QUEUE_ENDED,
    ).forEach { (snapshot, expected) ->
      val player = FakePlayer(snapshot)
      assertEquals(expected, retryLocalPlayback(player))
      assertEquals(emptyList<String>(), player.actions)
    }
  }

  @Test fun stalledBufferRestartsWithoutChangingQueueOrPosition() {
    val player = FakePlayer(state())
    assertEquals(RecoveryPlaybackResult.RETRY_REQUESTED, retryLocalPlayback(player))
    assertEquals(listOf("stop", "prepare", "play"), player.actions)
    assertEquals(listOf("first", "current", "next"), player.queue)
    assertEquals(1234L, player.position)
  }

  @Test fun idlePreparesButReadyOnlyResumes() {
    val idle = FakePlayer(state(state = RecoveryPlaybackState.IDLE))
    assertEquals(RecoveryPlaybackResult.RETRY_REQUESTED, retryLocalPlayback(idle))
    assertEquals(listOf("prepare", "play"), idle.actions)
    val ready = FakePlayer(state(state = RecoveryPlaybackState.READY))
    assertEquals(RecoveryPlaybackResult.RETRY_REQUESTED, retryLocalPlayback(ready))
    assertEquals(listOf("play"), ready.actions)
  }

  @Test fun errorDoesNotClaimRecoveryOrLeakMessage() {
    val player = FakePlayer(state(), failPrepare = true)
    assertEquals(RecoveryPlaybackResult.FAILED, retryLocalPlayback(player))
    assertEquals(listOf("stop", "prepare"), player.actions)
  }
}
