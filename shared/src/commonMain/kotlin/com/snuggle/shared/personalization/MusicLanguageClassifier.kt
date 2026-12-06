package com.snuggle.shared.personalization

import com.snuggle.shared.db.entities.Album
import com.snuggle.shared.db.entities.Artist
import com.snuggle.shared.db.entities.Song
import com.snuggle.shared.model.AlbumItem
import com.snuggle.shared.model.ArtistItem
import com.snuggle.shared.model.PlaylistItem
import com.snuggle.shared.model.SongItem
import com.snuggle.shared.model.YTItem

object MusicLanguageClassifier {
    fun classify(
        title: String?,
        artists: List<String> = emptyList(),
        extraText: String? = null,
    ): MusicLanguage {
        val combined =
            buildString {
                if (!title.isNullOrBlank()) append(title).append(' ')
                if (artists.isNotEmpty()) append(artists.joinToString(" ")).append(' ')
                if (!extraText.isNullOrBlank()) append(extraText)
            }.lowercase()

        if (combined.isBlank()) return MusicLanguage.GLOBAL

        var tamilCount = 0
        var malayalamCount = 0
        var teluguCount = 0
        var kannadaCount = 0
        var devanagariCount = 0
        var bengaliCount = 0
        var gurmukhiCount = 0
        var gujaratiCount = 0

        for (char in combined) {
            when (char.code) {
                in 0x0B80..0x0BFF -> tamilCount++
                in 0x0D00..0x0D7F -> malayalamCount++
                in 0x0C00..0x0C7F -> teluguCount++
                in 0x0C80..0x0CFF -> kannadaCount++
                in 0x0900..0x097F -> devanagariCount++
                in 0x0980..0x09FF -> bengaliCount++
                in 0x0A00..0x0A7F -> gurmukhiCount++
                in 0x0A80..0x0AFF -> gujaratiCount++
            }
        }

        if (tamilCount > 2) return MusicLanguage.TAMIL
        if (malayalamCount > 2) return MusicLanguage.MALAYALAM
        if (teluguCount > 2) return MusicLanguage.TELUGU
        if (kannadaCount > 2) return MusicLanguage.KANNADA
        if (gurmukhiCount > 2) return MusicLanguage.PUNJABI
        if (bengaliCount > 2) return MusicLanguage.BENGALI
        if (gujaratiCount > 2) return MusicLanguage.GUJARATI
        if (devanagariCount > 2) return MusicLanguage.HINDI

        val words = combined.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }.toSet()

        if ("tamil" in words || "kollywood" in words) return MusicLanguage.TAMIL
        if ("malayalam" in words || "mollywood" in words) return MusicLanguage.MALAYALAM
        if ("telugu" in words || "tollywood" in words) return MusicLanguage.TELUGU
        if ("kannada" in words || "sandalwood" in words) return MusicLanguage.KANNADA
        if ("punjabi" in words || "punjab" in words) return MusicLanguage.PUNJABI
        if ("marathi" in words) return MusicLanguage.MARATHI
        if ("bengali" in words || "bangla" in words) return MusicLanguage.BENGALI
        if ("gujarati" in words || "garba" in words) return MusicLanguage.GUJARATI
        if ("hindi" in words || "bollywood" in words) return MusicLanguage.HINDI

        for (lang in MusicLanguage.entries) {
            if (lang == MusicLanguage.GLOBAL) continue
            for (kw in lang.searchKeywords) {
                if (combined.contains(kw)) return lang
            }
        }

        return MusicLanguage.ENGLISH
    }

    fun classify(item: YTItem): MusicLanguage =
        when (item) {
            is SongItem -> classify(item.title, item.artists.map { it.name })
            is AlbumItem -> classify(item.title, item.artists?.map { it.name }.orEmpty(), item.year?.toString())
            is PlaylistItem -> classify(item.title, listOfNotNull(item.author))
            is ArtistItem -> classify(item.title, listOf(item.title))
            else -> classify(item.title)
        }

    fun classify(song: Song): MusicLanguage =
        classify(song.song.title, song.artists.map { it.name }, song.song.albumName)

    fun classify(album: Album): MusicLanguage =
        classify(album.album.title, album.artists.map { it.name })

    fun classify(artist: Artist): MusicLanguage =
        classify(artist.artist.name, listOf(artist.artist.name))
}
