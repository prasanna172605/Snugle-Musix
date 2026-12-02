package com.abberant.snugglemusix.playback

import com.abberant.snugglemusix.db.entities.SongEntity

interface ISyncUtils {
  fun likeSong(song: SongEntity)
}
