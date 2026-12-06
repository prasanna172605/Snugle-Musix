/*
 * Snuggle Musix
 * Developed by Abberant
 *
 * Based on Metrolist Project (C) 2026 — Licensed under GPL-3.0 | See git history for contributors
 */

package com.snuggle.desktop.utils

import com.snuggle.desktop.auth.DesktopDiscordLogin
import com.snuggle.desktop.auth.parseDiscordLoginCallback
import com.snuggle.desktop.state.app.DesktopNavigation
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.state.content.ArtistState
import com.snuggle.desktop.state.content.PlaylistAlbumState
import com.snuggle.desktop.state.content.PodcastState
import com.snuggle.desktop.state.content.SearchState
import com.snuggle.desktop.state.playback.ListenTogetherState
import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.desktop.window.runOnDesktopUiThread
import com.snuggle.shared.ui.settings.SettingsPageId
import com.metrolist.innertubex.utils.YouTubeUrlParser
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.utils.extractListenTogetherRoomCode
import com.snuggle.shared.utils.isListenTogetherUrl
import com.snuggle.shared.utils.parseYouTubePodcastId
import com.snuggle.shared.utils.parseYouTubeUrl
import java.awt.Desktop
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object DesktopUrlHandler {
    @Volatile
    private var pendingUrl: String? = null

    @Volatile
    private var isUiReady: Boolean = false

    fun install() {
        runCatching {
            if (Desktop.isDesktopSupported()) {
                val desktop = Desktop.getDesktop()
                if (desktop.isSupported(Desktop.Action.APP_OPEN_URI)) {
                    desktop.setOpenURIHandler { event ->
                        event.uri?.let { uri ->
                            handleUrl(uri.toString())
                        }
                    }
                }
            }
        }
    }

    fun onUiReady() {
        isUiReady = true
        val pending = pendingUrl
        if (pending != null) {
            pendingUrl = null
            handleUrl(pending)
        }
    }

    fun canHandle(rawInput: String?): Boolean {
        if (rawInput.isNullOrBlank()) return false
        val normalized = normalizeUrl(rawInput) ?: return false
        if (parseSettingsUrl(normalized) != null) return true
        if (parseDiscordLoginCallback(normalized) != null) return true
        if (isListenTogetherUrl(normalized)) return true
        return parseYouTubePodcastId(normalized) != null || parseYouTubeUrl(normalized) != null
    }

    private fun parseSettingsUrl(url: String): Pair<Boolean, SettingsPageId?>? {
        val lower = url.trim().lowercase()
        if (!lower.startsWith("snuggle://settings")) return null
        val sub = lower.removePrefix("snuggle://settings").trimStart('/')
        val page =
            when (sub) {
                "" -> null
                "connect" -> SettingsPageId.DEVICE_CONNECT
                "appearance" -> SettingsPageId.APPEARANCE
                "playback", "sound" -> SettingsPageId.PLAYER
                "ai" -> SettingsPageId.LYRICS_AI_TRANSLATION
                "desktop", "shortcuts" -> SettingsPageId.DISCORD
                "storage", "privacy" -> SettingsPageId.STORAGE
                "about" -> SettingsPageId.ABOUT
                "equalizer" -> SettingsPageId.EQUALIZER
                else -> null
            }
        return true to page
    }

    fun handleUrl(rawInput: String?): Boolean {
        if (rawInput.isNullOrBlank()) return false
        val normalized = normalizeUrl(rawInput) ?: return false

        if (!canHandle(normalized)) return false

        if (!isUiReady) {
            pendingUrl = normalized
            return true
        }

        runOnDesktopUiThread {
            executeOpenUrl(normalized)
        }
        return true
    }

    fun normalizeUrl(raw: String): String? {
        val trimmed =
            raw
                .trim()
                .removeSurrounding("\"")
                .removeSurrounding("'")
                .trim()
        if (trimmed.isEmpty()) return null

        if (trimmed.startsWith("metrolist://", ignoreCase = true)) {
            val afterScheme = trimmed.substring("metrolist://".length)
            if (afterScheme.startsWith("open?url=", ignoreCase = true)) {
                val encoded = afterScheme.substring("open?url=".length)
                val decoded = runCatching { URLDecoder.decode(encoded, StandardCharsets.UTF_8) }.getOrDefault(encoded)
                return normalizeUrl(decoded)
            }
            if (afterScheme.startsWith("http://", ignoreCase = true) || afterScheme.startsWith("https://", ignoreCase = true)) {
                return afterScheme
            }
            if (afterScheme.startsWith("music.youtube.com", ignoreCase = true) ||
                afterScheme.startsWith("youtube.com", ignoreCase = true) ||
                afterScheme.startsWith("www.youtube.com", ignoreCase = true) ||
                afterScheme.startsWith("youtu.be", ignoreCase = true)
            ) {
                return "https://$afterScheme"
            }
            return trimmed
        }

        return trimmed
    }

    private fun executeOpenUrl(url: String) {
        ComposeTrayManager.showWindow()
        parseSettingsUrl(url)?.let { (_, page) ->
            DesktopNavigation.openSettings(page)
            return
        }
        if (parseDiscordLoginCallback(url) != null && DesktopDiscordLogin.flow.handleCallback(url)) return

        val roomCode = extractListenTogetherRoomCode(url)
        if (roomCode != null) {
            if (!Settings.shared.listenTogetherEnabled) return
            DesktopNavigation.openListenTogetherInvitation(roomCode) { ListenTogetherState.listenTogetherManager.joinRoom(it) }
            return
        }

        val podcastId = parseYouTubePodcastId(url)
        val parsed = parseYouTubeUrl(url)
        if (podcastId == null && parsed == null) return

        UiState.showSettings = false
        UiState.showSignIn = false
        UiState.showSwitchChannel = false
        PlaylistAlbumState.selectedLocalPlaylist = null
        SearchState.reset()

        if (podcastId != null) {
            PodcastState.fetch(podcastId)
            return
        }
        when (parsed) {
            is YouTubeUrlParser.ParsedUrl.Video -> {
                PlayerState.playFromId(parsed.id)
            }

            is YouTubeUrlParser.ParsedUrl.Playlist -> {
                PlaylistAlbumState.fetchPlaylistData(parsed.id)
            }

            is YouTubeUrlParser.ParsedUrl.Album -> {
                PlaylistAlbumState.fetchAlbumData(parsed.id)
            }

            is YouTubeUrlParser.ParsedUrl.Artist -> {
                ArtistState.fetchArtistData(parsed.id)
            }

            null -> {}
        }
    }
}
