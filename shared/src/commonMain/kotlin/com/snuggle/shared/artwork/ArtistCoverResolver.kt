package com.snuggle.shared.artwork

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.snuggle.shared.settings.Settings

@Composable
fun rememberJioSaavnArtistCover(
    artistName: String?,
    fallbackUrl: String?,
): String? {
    val dataSaver = Settings.shared.dataSaverEnabled
    var resolved by remember(artistName, dataSaver) { mutableStateOf<String?>(null) }

    LaunchedEffect(artistName, dataSaver) {
        if (!artistName.isNullOrBlank()) {
            resolved = JioSaavnArtistCoverCache.fetch(artistName, dataSaver)
        }
    }

    return resolved ?: fallbackUrl
}
