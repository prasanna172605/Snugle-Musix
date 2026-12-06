package com.snuggle.shared.ui.ambient

import androidx.compose.runtime.Composable

actual val isMobilePlatform: Boolean = false

@Composable
actual fun AmbientModePlatformEffect() {
    // Ambient Mode is mobile-only (Android & iOS).
}
