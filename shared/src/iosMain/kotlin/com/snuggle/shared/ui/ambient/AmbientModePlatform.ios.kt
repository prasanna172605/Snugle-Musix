package com.snuggle.shared.ui.ambient

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIApplication

actual val isMobilePlatform: Boolean = true

@Composable
actual fun AmbientModePlatformEffect() {
    DisposableEffect(Unit) {
        val app = UIApplication.sharedApplication
        val prevIdle = app.idleTimerDisabled
        app.idleTimerDisabled = true
        onDispose {
            app.idleTimerDisabled = prevIdle
        }
    }
}
