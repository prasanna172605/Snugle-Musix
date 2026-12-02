package com.abberant.snugglemusix.playback

import com.abberant.snugglemusix.extensions.toMediaItem
import com.abberant.snugglemusix.models.MediaMetadata
import com.abberant.snugglemusix.models.PersistQueue
import com.abberant.snugglemusix.models.QueueData
import com.abberant.snugglemusix.models.QueueType
import com.abberant.snugglemusix.playback.queues.ListQueue
import com.abberant.snugglemusix.playback.queues.LocalAlbumRadio
import com.abberant.snugglemusix.playback.queues.Queue
import com.abberant.snugglemusix.playback.queues.YouTubeAlbumRadio
import com.abberant.snugglemusix.playback.queues.YouTubeQueue

fun Queue.toPersistQueue(
  title: String?,
  items: List<MediaMetadata>,
  mediaItemIndex: Int,
  position: Long,
): PersistQueue {
  return when (this) {
    is ListQueue ->
      PersistQueue(
        title = title,
        items = items,
        mediaItemIndex = mediaItemIndex,
        position = position,
        queueType = QueueType.LIST,
      )
    is YouTubeQueue -> {

      val endpoint = "youtube_queue"
      PersistQueue(
        title = title,
        items = items,
        mediaItemIndex = mediaItemIndex,
        position = position,
        queueType = QueueType.YOUTUBE,
        queueData = QueueData.YouTubeData(endpoint = endpoint),
      )
    }
    is YouTubeAlbumRadio -> {

      PersistQueue(
        title = title,
        items = items,
        mediaItemIndex = mediaItemIndex,
        position = position,
        queueType = QueueType.YOUTUBE_ALBUM_RADIO,
        queueData = QueueData.YouTubeAlbumRadioData(playlistId = "youtube_album_radio"),
      )
    }
    is LocalAlbumRadio -> {

      PersistQueue(
        title = title,
        items = items,
        mediaItemIndex = mediaItemIndex,
        position = position,
        queueType = QueueType.LOCAL_ALBUM_RADIO,
        queueData = QueueData.LocalAlbumRadioData(albumId = "local_album_radio", startIndex = 0),
      )
    }
    else ->
      PersistQueue(
        title = title,
        items = items,
        mediaItemIndex = mediaItemIndex,
        position = position,
        queueType = QueueType.LIST,
      )
  }
}

fun PersistQueue.toQueue(): Queue {
  return when (queueType) {
    is QueueType.LIST ->
      ListQueue(
        title = title,
        items = items.map { it.toMediaItem() },
        startIndex = mediaItemIndex,
        position = position,
      )
    is QueueType.YOUTUBE -> {

      ListQueue(
        title = title,
        items = items.map { it.toMediaItem() },
        startIndex = mediaItemIndex,
        position = position,
      )
    }
    is QueueType.YOUTUBE_ALBUM_RADIO -> {

      ListQueue(
        title = title,
        items = items.map { it.toMediaItem() },
        startIndex = mediaItemIndex,
        position = position,
      )
    }
    is QueueType.LOCAL_ALBUM_RADIO -> {

      ListQueue(
        title = title,
        items = items.map { it.toMediaItem() },
        startIndex = mediaItemIndex,
        position = position,
      )
    }
  }
}
