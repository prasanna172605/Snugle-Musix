package snuggle.musix.aberrant.playback.queues

/** Only structured credits, stored release year and explicitly labelled language are evidence.
 * Search words or the scripts of names alone do not establish a recording's language or year.
 */
object SearchContextPolicy {
  data class Credit(val id: String?, val name: String)
  data class Facts(
    val id: String,
    val title: String,
    val albumTitle: String? = null,
    val albumId: String? = null,
    val credits: List<Credit> = emptyList(),
    val releaseYear: Int? = null,
    val isEpisode: Boolean = false,
  )
  data class Intent(
    val language: String?,
    val decade: Int?,
    val artist: Credit?,
    val seed: Facts,
    val explicitContext: Boolean,
  ) {
    fun accepts(candidate: Facts): Boolean {
      if (candidate.id == seed.id || candidate.isEpisode) return false
      val candidateLanguage = languageOf(candidate)
      if (language != null && candidateLanguage != language) return false
      if (decade != null && candidate.releaseYear?.div(10)?.times(10) != decade) return false
      if (artist != null && candidate.credits.none { sameCredit(artist, it) }) return false
      if (explicitContext) return true
      // Free-text/individual song search: retain reliable seed evidence and an actual
      // shared artist credit. Never substitute title similarity for artist identity.
      val sharedCredit = seed.credits.any { a -> candidate.credits.any { b -> sameCredit(a, b) } }
      if (!sharedCredit) return false
      // Missing era/language facts never license a broad artist radio. The same
      // known album plus a real shared credit is the conservative alternative.
      if (language == null || decade == null) {
        return !seed.albumId.isNullOrBlank() && seed.albumId == candidate.albumId
      }
      return true
    }
  }

  private val languages = mapOf(
    "tamil" to listOf("tamil", "தமிழ்"),
    "telugu" to listOf("telugu", "తెలుగు"),
    "malayalam" to listOf("malayalam", "മലയാളം"),
    "hindi" to listOf("hindi", "हिन्दी", "हिंदी"),
    "kannada" to listOf("kannada", "ಕನ್ನಡ"),
    "english" to listOf("english"),
    "punjabi" to listOf("punjabi", "ਪੰਜਾਬੀ"),
    "bengali" to listOf("bengali", "বাংলা"),
    "marathi" to listOf("marathi", "मराठी"),
    "gujarati" to listOf("gujarati", "ગુજરાતી"),
  )
  private val decadePattern = Regex("""(?<![\p{L}\p{N}])((?:19|20)?\d0)\s*['’]?s(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)

  private fun tokenMatch(text: String, term: String) =
    Regex("""(?<![\p{L}\p{M}\p{N}])${Regex.escape(term)}(?![\p{L}\p{M}\p{N}])""", RegexOption.IGNORE_CASE).containsMatchIn(text)

  private fun queryLanguages(text: String) = languages.filterValues { names ->
    names.any { tokenMatch(text, it) }
  }.keys

  /** A language qualifier in catalog title/album metadata, not just a name in Tamil script. */
  fun languageOf(facts: Facts): String? {
    val text = listOfNotNull(facts.title, facts.albumTitle).joinToString(" ")
    val found = languages.filterValues { names -> names.any { name ->
      val escaped = Regex.escape(name)
      Regex("""(?:[\[(]\s*$escaped\s*[\])])|(?<![\p{L}\p{M}\p{N}])$escaped\s+(?:version|song[s]?|audio|soundtrack|film|hits|music|original)(?![\p{L}\p{M}\p{N}])""", RegexOption.IGNORE_CASE).containsMatchIn(text)
    } }.keys
    return found.singleOrNull()
  }

  private fun canonical(text: String): String {
    val comparable = text.lowercase().replace(Regex("""[^\p{L}\p{M}\p{N}]+"""), " ").trim()
    return when (comparable) {
      "ilaiyaraaja", "ilayaraaja", "ilayaraja", "ilaiyaraja", "ilaya raja", "இளையராஜா" -> "ilaiyaraaja"
      else -> comparable
    }
  }

  private fun sameCredit(a: Credit, b: Credit): Boolean {
    val left = a.id?.takeIf { it.isNotBlank() }
    val right = b.id?.takeIf { it.isNotBlank() }
    if (left != null && right != null) return left == right
    val name = canonical(a.name)
    return name.isNotEmpty() && name == canonical(b.name)
  }

  fun resolve(query: String, seed: Facts, knownArtists: List<Credit>): Intent {
    val wantedLanguages = queryLanguages(query)
    val wantedDecades = decadePattern.findAll(query).mapNotNull { match ->
      val n = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
      if (n >= 1900) n else if (n <= 20) 2000 + n else 1900 + n
    }.toSet()
    // Ambiguous multi-language or multi-decade requests must not expand to arbitrary music.
    if (wantedLanguages.size > 1 || wantedDecades.size > 1) {
      return Intent("__ambiguous__", null, null, seed, true)
    }
    val requested = canonical(query
      .replace(Regex("""^\s*(?:artist|composer)\s*:?\s+""", RegexOption.IGNORE_CASE), "")
      .replace(Regex("""\s+(?:songs|hits|music)\s*$""", RegexOption.IGNORE_CASE), ""))
    val matching = (knownArtists + seed.credits).filter { canonical(it.name) == requested }
    val distinctIds = matching.mapNotNull { it.id?.takeIf(String::isNotBlank) }.distinct()
    val artist = matching.firstOrNull { !it.id.isNullOrBlank() } ?: matching.firstOrNull()
    val explicitlyNamedArtist = Regex("""^\s*(?:artist|composer)(?:\s|:)""", RegexOption.IGNORE_CASE).containsMatchIn(query)
    if (distinctIds.size > 1 || (explicitlyNamedArtist && artist == null)) {
      return Intent("__ambiguous__", null, null, seed, true)
    }
    val explicit = wantedLanguages.isNotEmpty() || wantedDecades.isNotEmpty() || artist != null
    return Intent(
      language = wantedLanguages.singleOrNull() ?: if (!explicit || artist != null) languageOf(seed) else null,
      decade = wantedDecades.singleOrNull() ?: if (!explicit) seed.releaseYear?.div(10)?.times(10) else null,
      artist = artist,
      seed = seed,
      explicitContext = explicit,
    )
  }
}
