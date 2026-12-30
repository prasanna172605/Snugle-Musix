package snuggle.musix.aberrant.playback.queues

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchContextPolicyTest {
  private val raja = SearchContextPolicy.Credit("raja", "Ilaiyaraaja")
  private val other = SearchContextPolicy.Credit("other", "Other artist")
  private fun track(id: String, title: String = "Song (Tamil)", year: Int? = 1984,
    credits: List<SearchContextPolicy.Credit> = listOf(raja), albumId: String? = null) =
    SearchContextPolicy.Facts(id, title, albumId = albumId, credits = credits, releaseYear = year)

  @Test fun explicitDecadeAndLanguageNeverRelax() {
    val policy = SearchContextPolicy.resolve("80s Tamil songs", track("seed"), emptyList())
    assertTrue(policy.accepts(track("yes", year = 1989, credits = listOf(other))))
    assertFalse(policy.accepts(track("year", year = 1990)))
    assertFalse(policy.accepts(track("unknown-year", year = null)))
    assertFalse(policy.accepts(track("language", title = "Song (Hindi)")))
    assertFalse(policy.accepts(track("script-is-not-language", title = "தமிழ் பாடல்")))
    assertFalse(policy.accepts(track("unknown-language", title = "Song")))
    assertFalse(policy.accepts(track("conflicting", title = "Song (Tamil) (Hindi)")))
  }

  @Test fun exactArtistCreditAndAliasOnly() {
    val policy = SearchContextPolicy.resolve("Ilayaraja songs", track("seed"), listOf(raja))
    assertTrue(policy.accepts(track("yes", year = 2001))) // no implicit decade for an artist search
    assertFalse(policy.accepts(track("wrong-language", title = "Song (Telugu)")))
    assertFalse(policy.accepts(track("unknown-language", title = "Song", year = null)))
    assertTrue(policy.accepts(track("alias", credits = listOf(SearchContextPolicy.Credit(null, "Ilaiyaraja")))))
    assertFalse(policy.accepts(track("conflict", credits = listOf(SearchContextPolicy.Credit("different", "Ilaiyaraaja")))))
    assertFalse(policy.accepts(track("wrong", title = "Ilaiyaraaja tribute", credits = listOf(other))))
  }

  @Test fun individualSeedRetainsActualEvidenceInsteadOfLatestTrack() {
    val policy = SearchContextPolicy.resolve("first song", track("seed"), emptyList())
    assertTrue(policy.accepts(track("next", year = 1980)))
    assertFalse(policy.accepts(track("wrong-decade", year = 2001)))
    assertFalse(policy.accepts(track("wrong-artist", credits = listOf(other))))
    assertFalse(policy.accepts(track("wrong-language", title = "Song (Telugu)")))
    assertFalse(policy.accepts(track("seed")))
  }

  @Test fun unknownFactsNeverCreateFakeConfidence() {
    val seed = track("seed", title = "Song", year = null, credits = emptyList())
    val policy = SearchContextPolicy.resolve("song", seed, emptyList())
    assertFalse(policy.accepts(track("unrelated")))
    val unknownComposer = SearchContextPolicy.resolve("composer: Unknown", seed, emptyList())
    assertFalse(unknownComposer.accepts(track("unrelated")))
  }

  @Test fun missingSeedEraOrLanguageRequiresSameAlbumAndCredit() {
    val seed = track("seed", "Song", null, albumId = "original")
    val policy = SearchContextPolicy.resolve("song", seed, emptyList())
    assertTrue(policy.accepts(track("same", "Other song", null, albumId = "original")))
    assertFalse(policy.accepts(track("other-album", "Other song", null, albumId = "different")))
    assertFalse(policy.accepts(track("unknown-album", "Other song", null)))
    assertFalse(policy.accepts(track("foreign", "Other song", null, listOf(other), albumId = "original")))
  }

  @Test fun coldCatalogSearchKeepsQueryResultsWithoutOverridingKnownFacts() {
    val policy = SearchContextPolicy.resolve("80s Tamil songs", track("seed", "Song", null), emptyList())
    assertTrue(policy.acceptsContextual(track("cold", "Another song", null), true))
    assertTrue(policy.acceptsContextual(track("labelled", "Song (Tamil)", null), true))
    assertFalse(policy.acceptsContextual(track("new", "Song", 2026), true))
    assertFalse(policy.acceptsContextual(track("foreign", "Song (Telugu)", null), true))
    assertFalse(policy.acceptsContextual(track("conflict", "Song (Tamil) (Hindi)", null), true))
    assertFalse(policy.acceptsContextual(track("unrestricted-radio", "Song", null), false))
  }

  @Test fun artistSearchAllowsMissingLanguageButNeverUnrelatedCredit() {
    val policy = SearchContextPolicy.resolve("Ilaiyaraaja songs", track("seed"), listOf(raja))
    assertTrue(policy.acceptsContextual(track("same-artist", "Song", null), true))
    assertFalse(policy.acceptsContextual(track("other-artist", "Song", null, listOf(other)), true))
    assertFalse(policy.acceptsContextual(track("foreign", "Song (Hindi)", null), true))
  }

  @Test fun individualSongCanUseRelatedCreditWhenCatalogIncomplete() {
    val policy = SearchContextPolicy.resolve("Exact song title", track("seed", "Song", null), emptyList())
    assertTrue(policy.acceptsContextual(track("related", "Another title", null), false))
    assertFalse(policy.acceptsContextual(track("unrelated", "Some song", null, listOf(other)), false))
    val identified = SearchContextPolicy.resolve("Exact song title", track("seed"), emptyList())
    assertFalse(identified.acceptsContextual(track("new", "Song", 2026), false))
    assertFalse(identified.acceptsContextual(track("foreign", "Song (Hindi)", null), false))
  }
}
