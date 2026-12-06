package com.snuggle.shared.ui.ambient

import androidx.compose.runtime.Composable

expect val isMobilePlatform: Boolean

@Composable
expect fun AmbientModePlatformEffect()
