package com.snuggle.shared.ai

import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.entities.PlaylistEntity
import com.snuggle.shared.db.entities.PlaylistSongMap
import com.snuggle.shared.db.entities.Song
import com.snuggle.shared.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private val aiJson = Json { ignoreUnknownKeys = true }

class SharedAiPlaylistGenerator(
    private val database: MusicDatabase?,
    private val httpClient: HttpClient = HttpClient(),
) {
    @OptIn(ExperimentalUuidApi::class)
    suspend fun generateFromPrompt(
        prompt: String,
        onLog: (String) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrompt = prompt.trim()
            require(cleanPrompt.isNotEmpty()) { "Prompt cannot be empty" }
            val db = database ?: error("Database unavailable")
            val apiKey = Settings.shared.lyricsAiApiKey.ifBlank { Settings.shared.lyricsOpenRouterOAuthKey }
            val candidates = db.dao().allSongs().first()

            val matchedSongs: List<Song> = if (apiKey.isNotBlank()) {
                onLog("Querying AI model for \"$cleanPrompt\"...")
                val suggestedTitles = requestAiTrackSuggestions(cleanPrompt, apiKey)
                val byMatch = suggestedTitles.mapNotNull { title ->
                    candidates.firstOrNull { s ->
                        s.song.title.contains(title, ignoreCase = true) ||
                            title.contains(s.song.title, ignoreCase = true)
                    }
                }
                if (byMatch.isNotEmpty()) byMatch else filterByKeywords(candidates, cleanPrompt)
            } else {
                onLog("Matching local library for \"$cleanPrompt\"...")
                filterByKeywords(candidates, cleanPrompt)
            }

            val finalSongs = matchedSongs.distinctBy { it.song.id }.take(25)
            require(finalSongs.isNotEmpty()) { "No matching tracks found in your library" }

            val playlistId = "ai_${Uuid.random()}"
            val title = "AI: ${cleanPrompt.take(36)}"
            db.dao().insert(PlaylistEntity(id = playlistId, name = title, isEditable = true))
            finalSongs.forEachIndexed { idx, song ->
                db.dao().insert(PlaylistSongMap(playlistId = playlistId, songId = song.song.id, position = idx))
            }
            onLog("Created \"$title\" with ${finalSongs.size} songs")
            playlistId
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun generateFromTaste(
        onLog: (String) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val db = database ?: error("Database unavailable")
            onLog("Analyzing your liked & most-played tracks...")
            val liked = db.dao().likedSongsByCreateDateAsc().first()
            val played = db.dao().songsByPlayTimeAsc().first().reversed()
            val all = db.dao().allSongs().first()

            val combined = (liked.take(15) + played.take(15) + all.take(10))
                .distinctBy { it.song.id }
                .take(25)
            require(combined.isNotEmpty()) { "Play or like some songs first to generate a taste mix" }

            val playlistId = "taste_${Uuid.random()}"
            db.dao().insert(PlaylistEntity(id = playlistId, name = "Snuggle Taste Mix", isEditable = true))
            combined.forEachIndexed { idx, song ->
                db.dao().insert(PlaylistSongMap(playlistId = playlistId, songId = song.song.id, position = idx))
            }
            onLog("Created Snuggle Taste Mix with ${combined.size} songs")
            playlistId
        }
    }

    private fun filterByKeywords(songs: List<Song>, prompt: String): List<Song> {
        val terms = prompt.lowercase().split(' ', ',', ';').map { it.trim() }.filter { it.length >= 2 }
        val scored = songs.filter { s ->
            val hay = "${s.song.title} ${s.artists.joinToString(" ") { it.name }} ${s.song.albumName.orEmpty()}".lowercase()
            terms.any { hay.contains(it) }
        }
        return if (scored.isNotEmpty()) scored else songs.shuffled().take(20)
    }

    private suspend fun requestAiTrackSuggestions(prompt: String, apiKey: String): List<String> {
        val endpoint = Settings.shared.lyricsAiBaseUrl.ifBlank { "https://openrouter.ai/api/v1/chat/completions" }
        val model = Settings.shared.lyricsAiModel.ifBlank { "openai/gpt-4o-mini" }
        val body = buildJsonObject {
            put("model", model)
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "system")
                            put("content", "Return ONLY a JSON array of 15 song title strings matching the user's vibe.")
                        },
                    )
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("content", prompt)
                        },
                    )
                },
            )
        }
        val response = httpClient.post(endpoint) {
            header("Authorization", "Bearer $apiKey")
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }
        if (!response.status.isSuccess()) return emptyList()
        val json = aiJson.parseToJsonElement(response.bodyAsText()).jsonObject
        val content = json["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull
            ?: return emptyList()
        val start = content.indexOf('[')
        val end = content.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val arr = aiJson.parseToJsonElement(content.substring(start, end + 1)) as? JsonArray ?: return emptyList()
        return arr.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }.filter { it.isNotEmpty() }
    }
}
