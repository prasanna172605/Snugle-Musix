package com.snuggle.android.playback

import com.snuggle.shared.model.SongItem
import com.snuggle.shared.playback.PlaybackErrorContext
import com.snuggle.shared.youtube.playback.PlaybackResource

internal object PlaybackErrorReporter {
    fun setActivePlayback(
        song: SongItem,
        resource: PlaybackResource?,
    ) = Unit

    fun clearActivePlayback() = Unit

    fun report(
        error: Throwable,
        context: PlaybackErrorContext,
    ) = Unit
}
