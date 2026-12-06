package com.snuggle.android.listentogether

import com.snuggle.shared.listentogether.ListenTogetherTrackResolver
import com.snuggle.shared.listentogether.toSongItem
import com.snuggle.shared.model.SongItem

internal fun androidListenTogetherTrackResolver(
    metadata: suspend (String) -> SongItem?,
    fallbackArtist: suspend () -> String,
): ListenTogetherTrackResolver =
    ListenTogetherTrackResolver { track ->
        metadata(track.id) ?: track.toSongItem(
            fallbackArtist = fallbackArtist(),
            omitNonPositiveDuration = true,
        )
    }
