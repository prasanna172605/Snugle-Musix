/*
 * Snuggle Musix
 * Developed by Abberant
 *
 * Based on Metrolist Project (C) 2026 — Licensed under GPL-3.0 | See git history for contributors
 */

package com.snuggle.desktop.di

import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.desktop.storage.DownloadManager
import com.snuggle.desktop.storage.SongCacheManager
import com.snuggle.desktop.storage.desktopSongOfflineAvailability
import com.snuggle.desktop.youtube.DesktopPageBoundTokenRuntime
import com.metrolist.innertubex.extraction.TokenProvider
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.db.OfflineSongAvailability
import com.snuggle.shared.db.daos.DatabaseDao
import com.snuggle.shared.db.getDatabaseBuilder
import com.snuggle.shared.youtube.playback.DesktopTokenProvider
import com.snuggle.shared.youtube.playback.LocalAudioSource
import org.koin.dsl.module

val composeStateModule =
    module {
        single<MusicDatabase> { getDatabaseBuilder().build() }
        single<LocalAudioSource> {
            LocalAudioSource { id, song ->
                DownloadManager.getLocalPlaybackResource(id, song) ?: SongCacheManager.getCachedPlaybackResource(id, song)
            }
        }
        single<DatabaseDao> { get<MusicDatabase>().dao() }
        single<OfflineSongAvailability> { desktopSongOfflineAvailability(get()) }
        single { DesktopPageBoundTokenRuntime() }
        single<TokenProvider> {
            DesktopTokenProvider(get<DesktopPageBoundTokenRuntime>()) {
                val queue = PlayerState.queue.snapshots.value
                queue.displayedItems
                    .asSequence()
                    .drop(queue.currentIndex + 1)
                    .take(2)
                    .map { it.id }
                    .toList()
            }
        }
    }
