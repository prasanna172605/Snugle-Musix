package com.snuggle.desktop.state.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.shared.ui.navigation.Navigator
import com.snuggle.shared.ui.navigation.Screen
import com.snuggle.shared.ui.settings.SettingsPageId

object DesktopNavigation {
    var listenTogetherRoomCode by mutableStateOf<String?>(null)

    // shortcut: Bridge legacy desktop state until shared screens accept Navigator directly.
    private var boundNavigator: Navigator? = null

    val navigator: Navigator
        get() = checkNotNull(boundNavigator) { "Desktop navigation is not bound" }

    fun bind(navigator: Navigator) {
        boundNavigator = navigator
    }

    fun unbind(navigator: Navigator) {
        if (boundNavigator === navigator) boundNavigator = null
    }

    fun navigate(route: Screen) {
        navigator.navigate(route)
    }

    fun openSettings(
        page: SettingsPageId? = null,
        openDevtools: Boolean = false,
        openAbout: Boolean = false,
        openPlaylistImport: Boolean = false,
    ) {
        UiState.openDevtoolsSettingsRequested = openDevtools
        UiState.showAboutSettings = openAbout
        UiState.openPlaylistImportRequested = openPlaylistImport
        UiState.selectedSettingsPage = page
        UiState.showSettings = false
        UiState.showSignIn = false
        UiState.showSwitchChannel = false
        PlayerState.exitExpanded()
        if (page != null) {
            navigate(Screen.SettingsPage(page))
        } else {
            navigate(Screen.Settings)
        }
    }

    fun openListenTogetherInvitation(
        roomCode: String,
        joinRoom: (String) -> Boolean,
    ) {
        listenTogetherRoomCode = roomCode
        navigate(Screen.ListenTogether)
        if (joinRoom(roomCode)) listenTogetherRoomCode = null
    }

    fun goBack(): Boolean {
        val navigator = boundNavigator ?: return false
        return performNavigationBack(navigator.canGoBack, navigator::goBack)
    }
}

internal fun performNavigationBack(
    canGoBack: Boolean,
    onBack: () -> Unit,
): Boolean {
    if (!canGoBack) return false
    onBack()
    return true
}
