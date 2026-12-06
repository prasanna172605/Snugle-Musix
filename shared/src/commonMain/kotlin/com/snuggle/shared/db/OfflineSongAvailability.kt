package com.snuggle.shared.db

fun interface OfflineSongAvailability {
    suspend fun songIds(): Set<String>
}
