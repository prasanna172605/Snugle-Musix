package com.snuggle.shared.personalization

import com.snuggle.shared.model.AlbumItem
import com.snuggle.shared.model.ArtistItem
import com.snuggle.shared.model.PlaylistItem
import com.snuggle.shared.model.SongItem
import com.snuggle.shared.model.YTItem

object RecommendationScorer {
    fun scoreItem(
        item: YTItem,
        region: RegionProfile,
        tasteProfile: TasteProfile,
        seedItem: SongItem? = null,
    ): Float {
        val lang = MusicLanguageClassifier.classify(item)
        val locationPrior = region.primaryLanguages[lang] ?: 0.05f

        // < 10 plays: 100% selected region (zero unrelated Hindi/English leaks)
        if (tasteProfile.experienceLevel == UserExperienceLevel.COLD_START) {
            val isPrimary = lang in region.primaryLanguages
            return if (isPrimary) locationPrior + 0.5f else -1.0f
        }

        val tasteWeight =
            when (tasteProfile.experienceLevel) {
                UserExperienceLevel.COLD_START -> 0.0f
                UserExperienceLevel.EARLY_EXPLORER -> 0.45f
                UserExperienceLevel.ESTABLISHED -> 0.75f
                UserExperienceLevel.MATURING -> 0.90f
            }

        val personalLanguageAffinity = tasteProfile.languageAffinities[lang] ?: 0.05f
        var score = (locationPrior * (1f - tasteWeight)) + (personalLanguageAffinity * tasteWeight)

        val itemArtists =
            when (item) {
                is SongItem -> item.artists.map { it.name.lowercase() }
                is AlbumItem -> item.artists?.map { it.name.lowercase() }.orEmpty()
                is ArtistItem -> listOf(item.title.lowercase())
                is PlaylistItem -> listOfNotNull(item.author?.lowercase())
                else -> emptyList()
            }

        if (itemArtists.any { it in tasteProfile.topArtistNames }) {
            score += 0.35f
        }

        if (seedItem != null) {
            val seedLang = MusicLanguageClassifier.classify(seedItem)
            if (seedLang != MusicLanguage.GLOBAL) {
                if (lang == seedLang) {
                    score += 0.60f
                } else if (lang != MusicLanguage.ENGLISH) {
                    score -= 0.50f
                }
            }

            val seedArtists = seedItem.artists.map { it.name.lowercase() }
            if (itemArtists.any { itemArtist -> seedArtists.any { seedArtist -> itemArtist.contains(seedArtist) || seedArtist.contains(itemArtist) } }) {
                score += 0.50f
            }
        }

        return score
    }

    fun <T : YTItem> rankAndDiversify(
        items: List<T>,
        region: RegionProfile,
        tasteProfile: TasteProfile,
        seedItem: SongItem? = null,
    ): List<T> {
        if (items.isEmpty()) return items
        return items.sortedByDescending { scoreItem(it, region, tasteProfile, seedItem) }
    }
}
