package snuggle.musix.aberrant.playback

import snuggle.musix.aberrant.extensions.toMediaItem
import snuggle.musix.aberrant.models.MediaMetadata
import snuggle.musix.aberrant.models.PersistQueue
import snuggle.musix.aberrant.models.QueueData
import snuggle.musix.aberrant.models.QueueType
import snuggle.musix.aberrant.playback.queues.ListQueue
import snuggle.musix.aberrant.playback.queues.LocalAlbumRadio
import snuggle.musix.aberrant.playback.queues.Queue
import snuggle.musix.aberrant.playback.queues.YouTubeAlbumRadio
import snuggle.musix.aberrant.playback.queues.YouTubeQueue
import snuggle.musix.aberrant.playback.queues.SearchContextQueue
import snuggle.musix.aberrant.playback.queues.keepsSearchContext

fun Queue.toPersistQueue(
  title: String?,
  items: List<MediaMetadata>,
  mediaItemIndex: Int,
  position: Long,
): PersistQueue {
  if (keepsSearchContext()) {
    return PersistQueue(
      title = title,
      items = items,
      mediaItemIndex = mediaItemIndex,
      position = position,
      queueType = QueueType.LIST,
      queueData = QueueData.SearchContextData,
    )
  }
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
  if (queueData is QueueData.SearchContextData) {
    return ListQueue(
      title = title,
      items = items.map { it.toMediaItem() },
      startIndex = mediaItemIndex,
      position = position,
      sourceKey = SearchContextQueue.SOURCE_PREFIX + "restored",
    )
  }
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
