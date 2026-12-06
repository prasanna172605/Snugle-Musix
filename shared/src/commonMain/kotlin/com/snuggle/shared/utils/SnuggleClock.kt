package com.snuggle.shared.utils

import kotlin.time.Clock

object SnuggleClock {
    fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
}
