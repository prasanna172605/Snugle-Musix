package snuggle.musix.aberrant.playback

import androidx.media3.common.MediaItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import snuggle.musix.aberrant.extensions.toMediaItem
import snuggle.musix.aberrant.models.MediaMetadata
import snuggle.musix.aberrant.playback.queues.Queue
import snuggle.musix.aberrant.playback.queues.SearchContextPolicy
import snuggle.musix.aberrant.playback.queues.SearchContextQueue

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [33])
class SearchContextQueueRegressionTest {
  private fun song(id: String, title: String = "Song", artist: String = "a") =
    MediaMetadata(id, title, listOf(MediaMetadata.Artist(artist, artist)), 180)

  private class FakeRadio(private val songs: List<MediaMetadata>) : Queue {
    override val preloadItem = null
    var calls = 0
    override suspend fun getInitialStatus(): Queue.Status {
      calls++
      return Queue.Status("Radio", songs.map { it.toMediaItem() }, 0)
    }
    override fun hasNextPage() = false
    override suspend fun nextPage(): List<MediaItem> = emptyList()
  }

  private fun queue(query: String, seed: MediaMetadata, results: List<MediaMetadata>, radio: FakeRadio) =
    SearchContextQueue(query, seed, results, emptyList(), radio, facts = { item ->
      SearchContextPolicy.Facts(item.id, item.title,
        credits = item.artists.map { SearchContextPolicy.Credit(it.id, it.name) },
        releaseYear = if (item.id == "new") 2026 else null)
    })

  @Test fun searchResultsFillQueueBeforeRadioReturns() = runBlocking {
    val seed = song("seed")
    val radio = FakeRadio(listOf(song("irrelevant", artist = "b")))
    val q = queue("80s Tamil songs", seed, listOf(seed, song("match"), song("match"),
      song("new"), song("wrong", "Song (Hindi)")), radio)
    val initial = q.getInitialStatus()
    assertEquals(listOf("seed", "match"), initial.items.map { it.mediaId })
    assertEquals(0, initial.mediaItemIndex)
    assertEquals(0, radio.calls)
    assertTrue(q.nextPage().isEmpty())
  }

  @Test fun oneResultUsesRelatedCreditWithoutRandomArtist() = runBlocking {
    val seed = song("seed")
    val radio = FakeRadio(listOf(seed, song("related"), song("random", artist = "b")))
    val q = queue("Exact song title", seed, listOf(seed), radio)
    assertEquals(listOf("seed", "related"), q.getInitialStatus().items.map { it.mediaId })
  }
}
