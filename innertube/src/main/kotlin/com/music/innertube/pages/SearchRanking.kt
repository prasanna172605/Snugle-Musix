package com.music.innertube.pages

import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.YTItem
import java.text.Normalizer

/**
 * Local metadata ranking inspired by Echo Music v1.4.13 (GPL-3.0).
 * Only promote a close result that exactly matches the query; never add/fetch results.
 */
object SearchRanking {
  private const val LOOK_AT = 10
  private val decorations = Regex(
    """(?i)\s*[\(\[]\s*(?:feat\.?|ft\.?|featuring|official\s+(?:video|audio|music\s+video|lyric\s+video)|audio|video|lyrics?|lyric\s+video)\b[^\)\]]*[\)\]]|\s*-\s*(?:official\s+(?:video|audio|music\s+video|lyric\s+video)|audio|video|lyric\s+video)\s*$""",
  )
  private val latinAccent = Regex("""(?<=\p{IsLatin})\p{M}+""")
  private val separators = Regex("""[^\p{L}\p{M}\p{N}]+""")

  /** Ignore Latin accents, while preserving meaningful Tamil/Indic vowel signs and virama. */
  fun comparable(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
      .replace(latinAccent, "")
      .lowercase()
      .replace(separators, " ")
      .trim()

  fun bestFirst(query: String, items: List<YTItem>): List<YTItem> {
    val wanted = comparable(query)
    if (wanted.isEmpty()) return items
    val nearby = items.take(LOOK_AT)
    val wantedWords = wanted.split(' ').toSet()
    val best = nearby.indexOfFirst { comparable(it.title) == wanted }.takeIf { it >= 0 }
      ?: nearby.indexOfFirst { comparable(strip(it.title)) == wanted }.takeIf { it >= 0 }
      ?: nearby.indexOfFirst { matchesWithArtist(wantedWords, it, false) }.takeIf { it >= 0 }
      ?: nearby.indexOfFirst { matchesWithArtist(wantedWords, it, true) }.takeIf { it >= 0 }
      ?: return items
    if (best == 0) return items
    return listOf(items[best]) + items.take(best) + items.drop(best + 1)
  }

  private fun strip(title: String) = title.replace(decorations, "").trim()

  private fun matchesWithArtist(wanted: Set<String>, item: YTItem, stripped: Boolean): Boolean {
    val title = comparable(if (stripped) strip(item.title) else item.title)
    if (title.isEmpty()) return false
    val titleWords = title.split(' ').toSet()
    if (!wanted.containsAll(titleWords)) return false
    val artists = when (item) {
      is SongItem -> item.artists.map { it.name }
      is AlbumItem -> item.artists.orEmpty().map { it.name }
      is PlaylistItem -> listOfNotNull(item.author?.name)
      is ArtistItem -> emptyList()
    }
    val remainder = wanted - titleWords
    // A title-plus-artist match requires an actual artist, not merely shared title words.
    return remainder.isNotEmpty() &&
      artists.flatMap { comparable(it).split(' ') }.toSet().containsAll(remainder)
  }
}
