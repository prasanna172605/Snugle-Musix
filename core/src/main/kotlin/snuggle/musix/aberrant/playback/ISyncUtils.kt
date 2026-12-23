package snuggle.musix.aberrant.playback

import snuggle.musix.aberrant.db.entities.SongEntity

interface ISyncUtils {
  fun likeSong(song: SongEntity)
}
