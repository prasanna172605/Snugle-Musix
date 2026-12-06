package com.snuggle.shared.settings

import com.snuggle.shared.model.CollectionSort
import com.snuggle.shared.model.PlaylistSongSort
import com.snuggle.shared.model.SortDirection
import kotlinx.serialization.Serializable

@Serializable
data class SavedPlaylistSongSorting(
    val sort: PlaylistSongSort,
    val direction: SortDirection,
)

@Serializable
data class SavedPlaylistCollectionSorting(
    val sort: CollectionSort,
    val direction: SortDirection,
)
