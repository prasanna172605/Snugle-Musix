package com.music.innertube.pages

import com.music.innertube.models.Artist
import com.music.innertube.models.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SearchRankingTest {
  private fun track(title: String, artist: String = "Other", id: String = title) =
    SongItem(id = id, title = title, artists = listOf(Artist(artist, null)), thumbnail = "")

  @Test fun exactTitleMovesOnlyOneItem() {
    val first = track("Unrelated")
    val second = track("Follow You")
    val third = track("Follow You", id = "duplicate")
    assertEquals(listOf(second, first, third), SearchRanking.bestFirst("follow you", listOf(first, second, third)))
  }

  @Test fun decoratedTitleAndArtistMatch() {
    val items = listOf(track("Unrelated"), track("PIOVE (feat. Guest)", "Lazza"))
    assertEquals(items[1], SearchRanking.bestFirst("lazza piove", items).first())
  }

  @Test fun latinAccentsIgnoredButTamilVowelsRetained() {
    assertEquals("non sei piu tu", SearchRanking.comparable("Non sei più tu"))
    assertNotEquals(SearchRanking.comparable("கண்"), SearchRanking.comparable("காண்"))
    assertEquals("காண்", SearchRanking.bestFirst("காண்", listOf(track("கண்"), track("காண்"))).first().title)
  }

  @Test fun noMatchAndDistantNamesakesKeepOrder() {
    val items = List(12) { track("Song $it") } + track("Named")
    assertEquals(items, SearchRanking.bestFirst("named", items))
    assertEquals(items, SearchRanking.bestFirst("xyz", items))
  }

  @Test fun emptyQueryAndListAreSafe() {
    val items = listOf(track("A"))
    assertEquals(items, SearchRanking.bestFirst(" ", items))
    assertEquals(emptyList<SongItem>(), SearchRanking.bestFirst("A", emptyList()))
  }
}
