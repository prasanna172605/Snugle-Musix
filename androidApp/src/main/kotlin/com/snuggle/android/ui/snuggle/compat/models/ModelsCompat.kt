package com.snuggle.android.ui.snuggle.compat.models

import com.snuggle.shared.model.SongItem as SharedSongItem

enum class IpVersion {
    AUTO,
    IPV4,
    IPV6,
}

typealias SongItem = SharedSongItem
