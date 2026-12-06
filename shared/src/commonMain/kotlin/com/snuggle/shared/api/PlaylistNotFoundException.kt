package com.snuggle.shared.api

class PlaylistNotFoundException(
    val playlistId: String,
) : Exception()
