package com.snuggle.shared.lansync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val LAN_SYNC_SERVICE_TYPE = "_echomusic._tcp."
const val LAN_SYNC_SERVICE_FULL = "_echomusic._tcp.local."
const val LAN_SYNC_PREFERRED_ANDROID_PORT = 45870
const val LAN_SYNC_PREFERRED_DESKTOP_PORT = 45871

val LanSyncJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

@Serializable
data class LanPeer(
    val id: String,
    val name: String,
    val platform: String,
    val host: String,
    val port: Int,
    val lastSeenMs: Long = 0L,
) {
    val baseUrl: String
        get() = "http://$host:$port"
}

@Serializable
data class LanTrackDto(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationSec: Int = 0,
    val thumbnail: String? = null,
    val isPodcast: Boolean = false,
)

@Serializable
data class LanEpisodeDto(
    val videoId: String,
    val positionMs: Long,
    val durationMs: Long = 0L,
    val finished: Boolean = false,
    val updatedAt: Long = 0L,
    val title: String? = null,
    val show: String? = null,
    val thumbnail: String? = null,
)

@Serializable
data class LanPeerState(
    val deviceId: String,
    val deviceName: String,
    val platform: String,
    val playing: Boolean = false,
    val volume: Float = 1f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val current: LanTrackDto? = null,
    val queue: List<LanTrackDto> = emptyList(),
    val index: Int = 0,
    val source: String? = null,
    val shuffle: Boolean = false,
    val repeat: String = "off",
    val episodes: List<LanEpisodeDto> = emptyList(),
    val updatedAt: Long = 0L,
)

@Serializable
data class LanPairStartRequest(
    val deviceId: String,
    val deviceName: String,
    val platform: String = "",
    val host: String = "",
    val port: Int = 0,
    val expiresAtMs: Long = 0L,
)

@Serializable
data class LanPairVerifyRequest(
    val deviceId: String,
    val deviceName: String = "",
    val code: String,
)

@Serializable
data class LanPairVerifyResponse(
    val ok: Boolean,
    val pairToken: String? = null,
    val error: String? = null,
)

@Serializable
data class LanPairUnpairRequest(
    val deviceId: String,
)

@Serializable
data class LanOkResponse(
    val ok: Boolean = true,
)

@Serializable
data class LanControlRequest(
    val action: String,
    val positionMs: Long = 0L,
    val volume: Float = 1f,
    val index: Int = 0,
    val shuffle: Boolean = false,
    val repeat: String = "off",
    val controllerPeerId: String? = null,
    val item: LanTrackDto? = null,
)

@Serializable
data class LanHandoffRequest(
    val items: List<LanTrackDto> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0L,
    val source: String? = null,
    val playImmediately: Boolean = true,
    val episodes: List<LanEpisodeDto> = emptyList(),
)

@Serializable
data class LanEpisodesSyncRequest(
    val episodes: List<LanEpisodeDto> = emptyList(),
)

@Serializable
data class LanAccountSyncDto(
    val cookie: String,
    val name: String = "",
    val email: String = "",
    val channelHandle: String = "",
    val updatedAtMs: Long = 0L,
)

@Serializable
data class LanPlaylistSyncDto(
    val syncId: String,
    val title: String,
    val thumbnail: String? = null,
    val isSpotify: Boolean = false,
    val updatedAtMs: Long = 0L,
    val tracks: List<LanTrackDto> = emptyList(),
)

@Serializable
data class LanSyncBundle(
    val senderId: String = "",
    val senderName: String = "",
    val sentAtMs: Long = 0L,
    val googleAccount: LanAccountSyncDto? = null,
    val localPlaylists: List<LanPlaylistSyncDto> = emptyList(),
    val spotifyPlaylists: List<LanPlaylistSyncDto> = emptyList(),
    val episodes: List<LanEpisodeDto> = emptyList(),
)

data class LanPairingSession(
    val peer: LanPeer,
    val code: String,
    val expiresAtMs: Long,
    val secondsLeft: Int,
)

data class LanIncomingPairRequest(
    val peer: LanPeer,
    val expiresAtMs: Long,
    val busy: Boolean = false,
    val error: String? = null,
)

data class LanSyncDetails(
    val lastSyncAtMs: Long = 0L,
    val accountStatus: String = "Not synced yet",
    val localPlaylistsStatus: String = "Not synced yet",
    val spotifyPlaylistsStatus: String = "Not synced yet",
    val episodesStatus: String = "Not synced yet",
)

private const val LAN_EPISODE_MIN_POSITION_MS = 30_000L
private const val LAN_EPISODE_END_MARGIN_MIN_MS = 60_000L
private const val LAN_EPISODE_END_MARGIN_MAX_MS = 180_000L

fun isLanEpisodeNearEnd(positionMs: Long, durationMs: Long): Boolean =
    durationMs > 0L &&
        durationMs - positionMs < (durationMs / 20L).coerceIn(
            LAN_EPISODE_END_MARGIN_MIN_MS,
            LAN_EPISODE_END_MARGIN_MAX_MS,
        )

fun mergeLanEpisodeLists(
    local: List<LanEpisodeDto>,
    remote: List<LanEpisodeDto>,
    nowMs: Long,
): List<LanEpisodeDto> {
    val byId = LinkedHashMap<String, LanEpisodeDto>(local.size + remote.size)
    for (ep in local) {
        if (ep.videoId.isNotBlank()) byId[ep.videoId] = ep
    }
    for (ep in remote) {
        val id = ep.videoId
        if (id.isBlank()) continue
        val existing = byId[id]
        val shouldReplace =
            when {
                existing == null -> ep.positionMs >= LAN_EPISODE_MIN_POSITION_MS || ep.finished
                ep.finished && !existing.finished -> true
                existing.finished && !ep.finished -> false
                ep.updatedAt > 0L && existing.updatedAt > 0L && ep.updatedAt != existing.updatedAt ->
                    ep.updatedAt > existing.updatedAt
                else -> ep.positionMs > existing.positionMs
            }
        if (!shouldReplace) continue
        val resolvedDuration = ep.durationMs.takeIf { it > 0L } ?: existing?.durationMs ?: 0L
        val isFin = ep.finished || isLanEpisodeNearEnd(ep.positionMs, resolvedDuration)
        byId[id] = LanEpisodeDto(
            videoId = id,
            positionMs = if (isFin) 0L else ep.positionMs,
            durationMs = resolvedDuration,
            finished = isFin,
            updatedAt = ep.updatedAt.takeIf { it > 0L } ?: nowMs,
            title = ep.title?.takeIf { it.isNotBlank() } ?: existing?.title,
            show = ep.show?.takeIf { it.isNotBlank() } ?: existing?.show,
            thumbnail = ep.thumbnail?.takeIf { it.isNotBlank() } ?: existing?.thumbnail,
        )
    }
    return byId.values.sortedByDescending { it.updatedAt }.take(500)
}
