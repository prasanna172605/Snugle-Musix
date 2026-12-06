package com.snuggle.shared.playlistimport

import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.import_error_empty_input
import com.snuggle.shared.generated.resources.import_error_empty_playlist
import com.snuggle.shared.generated.resources.import_error_file_read_failed
import com.snuggle.shared.generated.resources.import_error_generic
import com.snuggle.shared.generated.resources.import_error_incomplete_source
import com.snuggle.shared.generated.resources.import_error_local_files_require_local_playlist
import com.snuggle.shared.generated.resources.import_error_no_library_matches
import com.snuggle.shared.generated.resources.import_error_no_tracks_recognized
import com.snuggle.shared.generated.resources.import_error_no_tracks_to_import
import com.snuggle.shared.generated.resources.import_error_resolution_failed
import com.snuggle.shared.generated.resources.import_error_track_limit
import com.snuggle.shared.generated.resources.import_error_unsupported_link
import com.snuggle.shared.generated.resources.import_error_unsupported_playlist_entries
import com.snuggle.shared.generated.resources.import_error_youtube_dedicated_flow
import org.jetbrains.compose.resources.getString

/** Message for a failed import in the Android and desktop backup settings. */
suspend fun importErrorMessage(throwable: Throwable?): String {
    val key = (throwable as? ImportException)?.errorKey ?: (throwable?.cause as? ImportException)?.errorKey
    return when (key) {
        ImportErrorKey.EmptyInput -> getString(Res.string.import_error_empty_input)
        ImportErrorKey.YouTubeDedicatedFlow -> getString(Res.string.import_error_youtube_dedicated_flow)
        ImportErrorKey.InvalidYouTubeUrl -> getString(Res.string.import_error_empty_playlist)
        ImportErrorKey.NoTracksRecognized -> getString(Res.string.import_error_no_tracks_recognized)
        ImportErrorKey.NoTracksToImport -> getString(Res.string.import_error_no_tracks_to_import)
        ImportErrorKey.ResolutionFailed -> getString(Res.string.import_error_resolution_failed)
        ImportErrorKey.IncompleteSource -> getString(Res.string.import_error_incomplete_source)
        ImportErrorKey.NoLibraryMatches -> getString(Res.string.import_error_no_library_matches)
        ImportErrorKey.UnsupportedPlaylistEntries -> getString(Res.string.import_error_unsupported_playlist_entries)
        ImportErrorKey.LocalFilesRequireLocalPlaylist -> getString(Res.string.import_error_local_files_require_local_playlist)
        ImportErrorKey.FileReadFailed -> getString(Res.string.import_error_file_read_failed)
        ImportErrorKey.TooManyTracks -> getString(Res.string.import_error_track_limit, PlaylistImportManager.MAX_PLAYLIST_TRACKS)
        ImportErrorKey.Generic -> getString(Res.string.import_error_generic)
        null -> throwable?.message ?: getString(Res.string.import_error_unsupported_link)
    }
}
