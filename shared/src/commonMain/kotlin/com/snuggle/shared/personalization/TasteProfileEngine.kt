package com.snuggle.shared.personalization

import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.entities.Song
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.math.exp
import kotlin.math.ln
import kotlin.time.Clock

enum class UserExperienceLevel {
    COLD_START, // < 10 plays: 100% selected region
    EARLY_EXPLORER, // 10 - 25 plays
    ESTABLISHED, // 26 - 100 plays
    MATURING, // > 100 plays
}

data class TasteProfile(
    val experienceLevel: UserExperienceLevel,
    val totalPlays: Int,
    val languageAffinities: Map<MusicLanguage, Float>,
    val topArtistIds: Set<String>,
    val topArtistNames: Set<String>,
    val recentSeedSongs: List<Song>,
)

class TasteProfileEngine(
    private val database: MusicDatabase,
) {
    suspend fun computeTasteProfile(): TasteProfile {
        val dao = database.dao()
        val allEvents = dao.events().first()
        val totalPlays = allEvents.size

        val experienceLevel =
            when {
                totalPlays < 10 -> UserExperienceLevel.COLD_START
                totalPlays <= 25 -> UserExperienceLevel.EARLY_EXPLORER
                totalPlays <= 100 -> UserExperienceLevel.ESTABLISHED
                else -> UserExperienceLevel.MATURING
            }

        val now = Clock.System.now().toEpochMilliseconds()
        val recentSongs =
            dao.mostPlayedSongs(
                fromTimeStamp = now - 86_400_000L * 30,
                limit = 20,
            ).first()
        val topArtists =
            allEvents
                .take(150)
                .flatMap { it.song.artists }
                .groupingBy { it.id to it.name }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(15)
                .map { it.key }
        val topArtistIds = topArtists.map { it.first }.toSet()
        val topArtistNames = topArtists.map { it.second.lowercase() }.toSet()

        val rawLanguageScores = mutableMapOf<MusicLanguage, Float>()
        var totalWeight = 0f

        val halfLifeDays = 14.0
        val lambda = ln(2.0) / (halfLifeDays * 86_400_000.0)
        val tz = TimeZone.currentSystemDefault()

        for (event in allEvents.take(150)) {
            val song = event.song
            val lang = MusicLanguageClassifier.classify(song)

            val eventTime = event.event.timestamp.toInstant(tz).toEpochMilliseconds()
            val ageMs = (now - eventTime).coerceAtLeast(0L)
            val decayWeight = exp(-lambda * ageMs).toFloat()

            val playTimeFactor = (event.event.playTime / 60_000f).coerceIn(0.5f, 3.0f)
            val score = decayWeight * playTimeFactor

            rawLanguageScores[lang] = (rawLanguageScores[lang] ?: 0f) + score
            totalWeight += score
        }

        val likedSongs = dao.likedSongsByNameAsc().first()
        for (song in likedSongs) {
            val lang = MusicLanguageClassifier.classify(song)
            val likeBonus = 2.5f
            rawLanguageScores[lang] = (rawLanguageScores[lang] ?: 0f) + likeBonus
            totalWeight += likeBonus
        }

        val normalizedAffinities =
            if (totalWeight > 0f) {
                rawLanguageScores.mapValues { (_, score) -> (score / totalWeight).coerceIn(0f, 1f) }
            } else {
                emptyMap()
            }

        return TasteProfile(
            experienceLevel = experienceLevel,
            totalPlays = totalPlays,
            languageAffinities = normalizedAffinities,
            topArtistIds = topArtistIds,
            topArtistNames = topArtistNames,
            recentSeedSongs = recentSongs,
        )
    }
}
