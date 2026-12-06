package com.snuggle.shared.artwork

import com.snuggle.shared.settings.Settings
import com.snuggle.shared.state.GlobalInnerTube
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Resolves high-resolution artist covers via JioSaavn (`500x500` by default, `150x150` when Data Saver is ON).
 */
object JioSaavnArtistCoverCache {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val cache = mutableMapOf<String, String>()

    suspend fun fetch(
        artistName: String,
        dataSaver: Boolean = Settings.shared.dataSaverEnabled,
    ): String? {
        val trimmed = artistName.trim()
        if (trimmed.isBlank()) return null
        val key = "${trimmed.lowercase()}|$dataSaver"
        mutex.withLock { cache[key] }?.let { return it }

        return withContext(Dispatchers.Default) {
            runCatching {
                val body =
                    GlobalInnerTube.client.get("https://www.jiosaavn.com/api.php") {
                        parameter("__call", "search.getArtistResults")
                        parameter("_format", "json")
                        parameter("_marker", "0")
                        parameter("api_version", "4")
                        parameter("ctx", "web6dot0")
                        parameter("p", "1")
                        parameter("n", "3")
                        parameter("q", trimmed)
                        header("User-Agent", "Mozilla/5.0")
                    }.bodyAsText()

                val results = json.parseToJsonElement(body).jsonObject["results"]?.jsonArray
                val rawImage = results?.firstOrNull()?.jsonObject?.get("image")?.jsonPrimitive?.content
                val targetSize = if (dataSaver) "150x150" else "500x500"
                val resolved =
                    rawImage
                        ?.takeIf { it.isNotBlank() && !it.contains("artist-default") }
                        ?.replace("50x50", targetSize)
                        ?.replace("150x150", targetSize)
                        ?.replace("http://", "https://")
                if (resolved != null) {
                    mutex.withLock { cache[key] = resolved }
                }
                resolved
            }.getOrNull()
        }
    }
}
