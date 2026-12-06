package com.snuggle.shared.ui.search

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object SearchFocusCoordinator {
    private val _focusRequestCount = MutableStateFlow(0L)
    val focusRequestCount = _focusRequestCount.asStateFlow()

    fun requestFocus() {
        _focusRequestCount.value += 1L
    }
}
