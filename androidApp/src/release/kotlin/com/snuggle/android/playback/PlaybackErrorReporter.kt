package com.snuggle.android.playback

import com.snuggle.shared.model.SongItem
import com.snuggle.shared.playback.PlaybackErrorContext
import com.snuggle.shared.playback.SentryPlaybackErrorReporter
import com.snuggle.shared.utils.isCrashReportingAvailable
import com.snuggle.shared.youtube.playback.PlaybackResource

internal object PlaybackErrorReporter {
    private var lastPlaybackBreadcrumbKey: String? = null

    fun setActivePlayback(
        song: SongItem,
        resource: PlaybackResource,
    ) {
        if (!isCrashReportingAvailable()) return
        val breadcrumbKey = "${song.id}:${resource.clientName}:${resource.profileId}:${resource.itag}"
        val recordBreadcrumb = lastPlaybackBreadcrumbKey != breadcrumbKey
        lastPlaybackBreadcrumbKey = breadcrumbKey
        SentryPlaybackErrorReporter.setActivePlayback(song, resource, recordBreadcrumb)
    }

    fun clearActivePlayback() {
        lastPlaybackBreadcrumbKey = null
        if (!isCrashReportingAvailable()) return
        SentryPlaybackErrorReporter.clearActivePlayback()
    }

    fun report(
        error: Throwable,
        context: PlaybackErrorContext,
    ) {
        if (!isCrashReportingAvailable()) return
        SentryPlaybackErrorReporter.report(
            error,
            context,
            tags =
                buildMap {
                    context.sourceName?.let { put("playback.source", it) }
                    context.retryCount?.let { put("playback.retry_count", it.toString()) }
                },
        )
    }
}
