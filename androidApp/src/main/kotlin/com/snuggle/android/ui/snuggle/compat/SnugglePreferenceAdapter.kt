package com.snuggle.android.ui.snuggle.compat

import android.content.Context
import android.content.SharedPreferences
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.datastore.preferences.core.Preferences
import com.snuggle.android.ui.snuggle.settings.DarkMode
import com.snuggle.shared.settings.DensityScale as SharedDensityScale
import com.snuggle.shared.settings.FontOption
import com.snuggle.shared.settings.GridItemSize as SharedGridItemSize
import com.snuggle.shared.model.LyricsProvider
import com.snuggle.shared.settings.KeepScreenOnMode
import com.snuggle.shared.settings.LibraryFilterType
import com.snuggle.shared.settings.LoudnessLevel
import com.snuggle.shared.settings.MiniPlayerType
import com.snuggle.shared.settings.PlayerBackgroundStyle as SharedPlayerBackgroundStyle
import com.snuggle.shared.settings.PlayerType
import com.snuggle.shared.settings.SliderStyle as SharedSliderStyle
import com.snuggle.shared.settings.ThemeMode
import com.snuggle.shared.settings.ThemePaletteStyle
import com.snuggle.shared.settings.Settings as SharedSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import timber.log.Timber
import java.util.Locale

private const val SNUGGLE_LOCAL_PREFS = "snuggle_settings_local"

private var globalVersion by mutableIntStateOf(0)

private fun localPrefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(SNUGGLE_LOCAL_PREFS, Context.MODE_PRIVATE)

@Suppress("UNCHECKED_CAST")
private fun <T> readFromSharedSettings(keyName: String): T? {
    val s = SharedSettings.shared
    val value: Any? = when (keyName) {
        DarkModeKey.name -> when (s.themeMode) {
            ThemeMode.AUTO -> DarkMode.AUTO.name
            ThemeMode.LIGHT -> DarkMode.OFF.name
            ThemeMode.DARK, ThemeMode.PURE_BLACK -> DarkMode.ON.name
        }
        PureBlackKey.name -> s.themeMode == ThemeMode.PURE_BLACK || s.autoPureBlack
        PureBlackMiniPlayerKey.name -> s.themeMode == ThemeMode.PURE_BLACK
        AlbumArtThemeRecoloringKey.name -> s.dynamicTheme
        SelectedThemeColorKey.name -> {
            val v = s.selectedThemeColor
            if (v != 0L) v.toInt() else Color(0xFFED5564).toArgb()
        }
        IsMonochromeThemeKey.name -> s.themePaletteStyle == ThemePaletteStyle.MONOCHROME
        SelectedFontKey.name -> when (s.appFont) {
            FontOption.SYSTEM -> AppFont.SYSTEM.name
            FontOption.GOOGLE_SANS -> AppFont.GOOGLE_SANS.name
            FontOption.CUSTOM -> AppFont.CUSTOM.name
            FontOption.INTER, FontOption.MAPLE_MONO -> AppFont.SANS_FLEX.name
        }
        CustomFontPathKey.name -> s.androidCustomFontFile
        DensityScaleKey.name -> s.densityScaleFactor
        SlimNavBarKey.name -> s.slimNavBar
        GridItemsSizeKey.name -> s.gridItemSize.name
        SliderStyleKey.name -> when (s.sliderStyle) {
            SharedSliderStyle.DEFAULT, SharedSliderStyle.DEFAULT_BUFFERED -> SliderStyle.DEFAULT.name
            SharedSliderStyle.SLIM -> SliderStyle.SLIM.name
            SharedSliderStyle.WAVY, SharedSliderStyle.SQUIGGLY, SharedSliderStyle.LINEAR, SharedSliderStyle.LINEAR_WAVY -> SliderStyle.WAVY.name
        }
        SquigglySliderKey.name -> s.sliderStyle == SharedSliderStyle.SQUIGGLY
        SwipeThumbnailKey.name -> s.swipeThumbnail
        SwipeSensitivityKey.name -> (s.swipeSensitivity / 100f).coerceIn(0f, 1f)
        ThumbnailCornerRadiusKey.name -> s.thumbnailCornerRadius
        CropAlbumArtKey.name -> s.cropAlbumArt
        SwipeToSongKey.name -> s.swipeToSong
        SwipeToRemoveSongKey.name -> s.swipeToRemoveSong
        ShowCodecOnPlayerKey.name -> s.showCodecOnPlayer
        ShowLikedPlaylistKey.name -> s.showLikedPlaylist
        ShowDownloadedPlaylistKey.name -> s.showDownloadedPlaylist
        ShowTopPlaylistKey.name -> s.showTopPlaylist
        ShowCachedPlaylistKey.name -> s.showCachedPlaylist
        ShowHomeHeroCarouselKey.name -> s.showHomeHeroCarousel
        ShowHomeMoodAndGenresKey.name -> s.showHomeMoodAndGenres
        ShowHomeCommunityKey.name -> s.showHomeCommunity
        RandomizeHomeOrderKey.name -> s.randomizeHomeOrder
        PlayerBackgroundStyleKey.name -> when (s.playerBackgroundStyle) {
            SharedPlayerBackgroundStyle.SOLID -> PlayerBackgroundStyle.DEFAULT.name
            SharedPlayerBackgroundStyle.GRADIENT -> PlayerBackgroundStyle.GRADIENT.name
            SharedPlayerBackgroundStyle.BLURRED_ARTWORK -> PlayerBackgroundStyle.BLUR.name
            SharedPlayerBackgroundStyle.APPLE_MUSIC -> PlayerBackgroundStyle.APPLE_MUSIC.name
            SharedPlayerBackgroundStyle.ANIMATED_GRADIENT -> PlayerBackgroundStyle.GLOW_ANIMATED.name
            SharedPlayerBackgroundStyle.LIQUID -> PlayerBackgroundStyle.LIQUID_GLASS.name
        }

        AudioQualityKey.name -> s.audioQuality
        AudioNormalizationKey.name -> s.audioNormalization
        AudioOffload.name -> s.audioOffload
        SkipSilenceKey.name -> s.skipSilence
        SkipSilenceInstantKey.name -> s.skipSilenceInstant
        PersistentQueueKey.name -> s.persistentQueue
        PersistentShuffleAcrossQueuesKey.name -> s.persistentShuffleAcrossQueues
        RememberShuffleAndRepeatKey.name -> s.rememberShuffleAndRepeat
        AutoLoadMoreKey.name -> s.autoLoadMore
        DisableLoadMoreWhenRepeatAllKey.name -> s.disableLoadMoreWhenRepeatAll
        AutoDownloadOnLikeKey.name -> s.autoDownloadOnLike
        AutoSkipNextOnErrorKey.name -> s.autoSkipNextOnError
        StopMusicOnTaskClearKey.name -> s.stopMusicOnTaskClear
        ResumeOnBluetoothConnectKey.name -> s.resumeOnBluetoothConnect
        VarispeedKey.name -> s.varispeed
        CrossfadeEnabledKey.name -> s.crossfadeEnabled
        CrossfadeDurationKey.name -> s.crossfadeDuration
        CrossfadeGaplessKey.name -> s.crossfadeGapless

        AppLanguageKey.name -> s.appLanguage
        ContentLanguageKey.name -> s.contentLanguage
        ContentCountryKey.name -> s.contentCountry
        ForceOpusKey.name -> s.forceOpus
        EnableCronetKey.name -> s.enableCronet
        HideExplicitKey.name -> s.hideExplicit
        HideVideoSongsKey.name -> s.hideVideoSongs
        SponsorBlockEnabledKey.name -> s.sponsorBlockEnabled
        DataSaverEnabledKey.name -> s.dataSaverEnabled
        ShowLyricsKey.name -> s.showLyricsOnPlayer
        LyricsProviderOrderKey.name -> s.lyricsProviderOrder
        PauseListenHistoryKey.name -> s.pauseListenHistory
        PauseSearchHistoryKey.name -> s.pauseSearchHistory
        DisableScreenshotKey.name -> s.blockScreenshots
        MaxSongCacheSizeKey.name -> s.maxSongCacheSize
        MaxImageCacheSizeKey.name -> s.maxImageCacheSize
        InnerTubeCookieKey.name -> s.innerTubeCookie
        VisitorDataKey.name -> s.visitorData
        DataSyncIdKey.name -> s.dataSyncId
        AccountNameKey.name -> s.accountName
        AccountEmailKey.name -> s.accountEmail
        AccountChannelHandleKey.name -> s.accountChannelHandle
        UseLoginForBrowse.name -> s.useLoginForBrowse
        YtmSyncKey.name -> s.ytmSync
        TokenEditorUnlockedKey.name -> s.devtoolsUnlocked

        AutoTranslateKey.name -> s.lyricsAiTranslationEnabled
        AiProviderKey.name -> s.lyricsAiProvider
        OpenRouterApiKey.name -> s.lyricsAiApiKey
        OpenRouterBaseUrlKey.name -> s.lyricsAiBaseUrl
        OpenRouterModelKey.name -> s.lyricsAiModel
        DeeplApiKey.name -> s.lyricsDeepLApiKey
        DeeplFormalityKey.name -> s.lyricsDeepLFormality
        TranslateLanguageKey.name -> s.lyricsAiTargetLanguage
        TranslateModeKey.name -> s.lyricsAiTranslationMode

        PreferExtensionAudioKey.name -> s.preferExtensionAudio
        PreferredAudioAddonIdKey.name -> s.preferredAudioAddonId
        EnableDiscordRPCKey.name -> s.enableDiscordIntegration
        DiscordTokenKey.name -> s.discordAccessToken
        EnableLastFMScrobblingKey.name -> s.lastFmEnabled
        LastFMUseSendKey.name -> s.lastFmUseNowPlaying
        ScrobbleMinSongDurationKey.name -> s.lastFmMinDuration
        ScrobbleDelayPercentKey.name -> s.lastFmDelayPercent
        ScrobbleDelaySecondsKey.name -> s.lastFmMaxDelay
        EnableHapticsKey.name -> s.enableHapticFeedback

        // Liquid Glass
        LiquidGlassGlobalEnabledKey.name -> s.liquidGlassEnabled
        LiquidGlassVibrancyKey.name -> s.liquidGlassVibrancy
        LiquidGlassBlurRadiusKey.name -> s.liquidGlassBlurRadius
        LiquidGlassLensHeightKey.name -> s.liquidGlassLensHeight
        LiquidGlassLensAmountKey.name -> s.liquidGlassLensAmount
        LiquidGlassChromaticAberrationKey.name -> s.liquidGlassChromaticAberration
        LiquidGlassDepthEffectKey.name -> s.liquidGlassDepthEffect
        LiquidGlassSurfaceTintColorKey.name -> s.liquidGlassSurfaceTintColor
        LiquidGlassSurfaceOpacityKey.name -> s.liquidGlassSurfaceOpacity
        LiquidGlassTextColorKey.name -> s.liquidGlassTextColor
        LiquidGlassPlayerEnabledKey.name -> s.liquidGlassPlayerEnabled
        LiquidGlassMiniPlayerEnabledKey.name -> s.liquidGlassMiniPlayerEnabled
        LiquidGlassNavBarEnabledKey.name -> s.liquidGlassNavBarEnabled
        UseFloatingNavBarKey.name -> s.floatingNavBar

        // Player & MiniPlayer design (including Apple Music Inspired)
        UseNewPlayerDesignKey.name -> s.playerType != PlayerType.VINTAGE
        UseNewMiniPlayerDesignKey.name -> s.miniPlayerType != MiniPlayerType.VINTAGE
        MiniPlayerBackgroundStyleKey.name -> s.miniPlayerBackgroundStyle
        RotatingThumbnailKey.name -> s.rotatingThumbnail

        // Listen Together
        EnableListenTogetherKey.name -> s.listenTogetherEnabled
        ListenTogetherServerUrlKey.name -> s.listenTogetherServerUrl
        ListenTogetherUsernameKey.name -> s.listenTogetherUsername
        ListenTogetherAutoApprovalKey.name -> s.listenTogetherAutoApproveJoinRequests
        ListenTogetherSyncVolumeKey.name -> s.listenTogetherSyncHostVolume
        ListenTogetherBlockedUsersKey.name -> s.listenTogetherBlockedUsers

        // Scrobbling (ListenBrainz)
        ListenBrainzEnabledKey.name -> s.listenBrainzEnabled
        ListenBrainzTokenKey.name -> s.listenBrainzToken

        // Lyrics & Display
        ShowLyricsOnPlayerKey.name -> s.showLyricsOnPlayer
        LyricsAnimationStyleKey.name -> s.lyricsAnimationStyle
        LyricsTextSizeKey.name -> s.lyricsTextSize
        LyricsLineSpacingKey.name -> s.lyricsLineSpacing
        LyricsClickKey.name -> s.lyricsClickToSeek
        LyricsScrollKey.name -> s.lyricsAutoScroll
        LyricsTextPositionKey.name -> s.lyricsTextPosition
        AppleMusicLyricsBlurKey.name -> s.lyricsProgressiveBlur
        TranslateLyricsKey.name -> s.lyricsShowTranslations
        LyricsRomanizeAsMainKey.name -> s.lyricsRomanizeAsMain
        LyricsRomanizeCyrillicByLineKey.name -> s.lyricsRomanizeCyrillicByLine
        KeepScreenOn.name -> s.keepScreenOnMode != KeepScreenOnMode.NEVER

        // Additional Phase 1 Settings.shared mappings
        DefaultOpenTabKey.name -> s.defaultOpenTab
        PreventDuplicateTracksInQueueKey.name -> s.preventDuplicateTracksInQueue
        RegionalPreferenceProfileKey.name -> s.regionalPreferenceProfile
        LastFMSessionKey.name -> s.lastFmSession
        LastFMUsernameKey.name -> s.lastFmUsername
        HideStatusBarOnFullscreenKey.name -> s.lyricsHideStatusBarInFullscreen
        EnableGoogleCastKey.name -> s.castEnabled
        AudioLoudnessPresetKey.name -> when (s.loudnessLevel) {
            LoudnessLevel.BALANCED -> AudioLoudnessPreset.NORMAL.name
            else -> s.loudnessLevel.name
        }
        HideYoutubeShortsKey.name -> s.hideShortSongs
        ShowArtistBackgroundVideoKey.name -> s.enableAppleMusicArtistVideos
        AlbumCanvasEnabledKey.name -> s.playerCanvasEnabled
        SpotifySpDcKey.name -> s.spotifySession
        LanSyncEnabledKey.name -> s.deviceConnectEnabled

        // Discord Rich Presence
        DiscordActivityTypeKey.name -> s.discordActivityType
        DiscordActivityNameKey.name -> s.discordActivityName
        DiscordActivityStateKey.name -> s.discordStateTemplate
        DiscordActivityDetailsKey.name -> s.discordDetailsTemplate
        DiscordActivityButton1EnabledKey.name -> s.discordButton1Enabled
        DiscordActivityButton1LabelKey.name -> s.discordButton1Text
        DiscordActivityButton1CustomUrlKey.name -> s.discordButton1Url
        DiscordActivityButton2EnabledKey.name -> s.discordButton2Enabled
        DiscordActivityButton2LabelKey.name -> s.discordButton2Text
        DiscordActivityButton2CustomUrlKey.name -> s.discordButton2Url
        DiscordUsernameKey.name -> s.discordUsername
        DiscordNameKey.name -> s.discordName
        DiscordAvatarUrlKey.name -> s.discordAvatar
        DiscordTokenExpiresAtKey.name -> s.discordExpiresAt

        // Lyrics Romanization Languages
        LyricsRomanizeJapaneseKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Japanese")
        LyricsRomanizeKoreanKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Korean")
        LyricsRomanizeChineseKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Chinese")
        LyricsRomanizeHindiKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Hindi")
        LyricsRomanizePunjabiKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Punjabi")
        LyricsRomanizeRussianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Russian")
        LyricsRomanizeUkrainianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Ukrainian")
        LyricsRomanizeSerbianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Serbian")
        LyricsRomanizeBulgarianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Bulgarian")
        LyricsRomanizeBelarusianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Belarusian")
        LyricsRomanizeKyrgyzKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Kyrgyz")
        LyricsRomanizeMacedonianKey.name -> readRomanizeLang(s.lyricsRomanizeLanguages, "Macedonian")

        // Lyrics Provider Toggles
        EnableBetterLyricsKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.BETTERLYRICS)
        EnableSimpMusicKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.SIMPMUSIC)
        EnableLrcLibKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.LRCLIB)
        EnableKugouKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.KUGOU)
        EnablePaxsenixKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.PAXSENIX)
        EnableYouLyPlusKey.name -> readLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.UNISON)

        // Blocked / Disliked / Library Chip & Uploaded Playlist
        BlockedArtistsKey.name -> s.blockedArtistIds.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        DislikedSongsKey.name -> s.dislikedSongIds.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        ShowBottomPlaylistKey.name -> s.showUploadedPlaylist
        ChipSortTypeKey.name -> when (s.libraryFilter) {
            LibraryFilterType.TRACKS -> LibraryFilter.SONGS.name
            LibraryFilterType.PLAYLISTS -> LibraryFilter.PLAYLISTS.name
            LibraryFilterType.ARTISTS -> LibraryFilter.ARTISTS.name
            LibraryFilterType.ALBUMS -> LibraryFilter.ALBUMS.name
            LibraryFilterType.PODCASTS -> LibraryFilter.PODCASTS.name
            else -> LibraryFilter.LIBRARY.name
        }

        else -> null
    }
    return value as? T
}

private fun <T> writeToSharedSettings(keyName: String, value: T): Boolean {
    val s = SharedSettings.shared
    when (keyName) {
        DarkModeKey.name -> {
            s.themeMode = when (value as? String) {
                DarkMode.OFF.name -> ThemeMode.LIGHT
                DarkMode.ON.name -> if (s.autoPureBlack) ThemeMode.PURE_BLACK else ThemeMode.DARK
                else -> ThemeMode.AUTO
            }
        }
        PureBlackKey.name -> {
            val enabled = value as Boolean
            s.autoPureBlack = enabled
            if (enabled && s.themeMode == ThemeMode.DARK) s.themeMode = ThemeMode.PURE_BLACK
            else if (!enabled && s.themeMode == ThemeMode.PURE_BLACK) s.themeMode = ThemeMode.DARK
        }
        AlbumArtThemeRecoloringKey.name -> s.dynamicTheme = value as Boolean
        SelectedThemeColorKey.name -> s.selectedThemeColor = (value as Int).toLong()
        IsMonochromeThemeKey.name -> {
            s.themePaletteStyle = if (value as Boolean) ThemePaletteStyle.MONOCHROME else ThemePaletteStyle.DYNAMIC
        }
        SelectedFontKey.name -> {
            s.appFont = when (value as? String) {
                AppFont.GOOGLE_SANS.name -> FontOption.GOOGLE_SANS
                AppFont.CUSTOM.name -> FontOption.CUSTOM
                AppFont.SANS_FLEX.name, AppFont.OUTFIT.name, AppFont.PLUS_JAKARTA_SANS.name -> FontOption.INTER
                else -> FontOption.SYSTEM
            }
        }
        CustomFontPathKey.name -> s.androidCustomFontFile = value as String
        DensityScaleKey.name -> s.densityScaleFactor = value as Float
        SlimNavBarKey.name -> s.slimNavBar = value as Boolean
        GridItemsSizeKey.name -> {
            SharedGridItemSize.entries.firstOrNull { it.name == value }?.let { s.gridItemSize = it }
        }
        SliderStyleKey.name -> {
            s.sliderStyle = when (value as? String) {
                SliderStyle.SLIM.name -> SharedSliderStyle.SLIM
                SliderStyle.WAVY.name -> SharedSliderStyle.WAVY
                else -> SharedSliderStyle.DEFAULT
            }
        }
        SquigglySliderKey.name -> s.sliderStyle = if (value as Boolean) SharedSliderStyle.SQUIGGLY else SharedSliderStyle.DEFAULT
        SwipeThumbnailKey.name -> s.swipeThumbnail = value as Boolean
        SwipeSensitivityKey.name -> s.swipeSensitivity = ((value as Float) * 100f).coerceIn(0f, 100f)
        ThumbnailCornerRadiusKey.name -> s.thumbnailCornerRadius = value as Float
        CropAlbumArtKey.name -> s.cropAlbumArt = value as Boolean
        SwipeToSongKey.name -> s.swipeToSong = value as Boolean
        SwipeToRemoveSongKey.name -> s.swipeToRemoveSong = value as Boolean
        ShowCodecOnPlayerKey.name -> s.showCodecOnPlayer = value as Boolean
        ShowLikedPlaylistKey.name -> s.showLikedPlaylist = value as Boolean
        ShowDownloadedPlaylistKey.name -> s.showDownloadedPlaylist = value as Boolean
        ShowTopPlaylistKey.name -> s.showTopPlaylist = value as Boolean
        ShowCachedPlaylistKey.name -> s.showCachedPlaylist = value as Boolean
        ShowHomeHeroCarouselKey.name -> s.showHomeHeroCarousel = value as Boolean
        ShowHomeMoodAndGenresKey.name -> s.showHomeMoodAndGenres = value as Boolean
        ShowHomeCommunityKey.name -> s.showHomeCommunity = value as Boolean
        RandomizeHomeOrderKey.name -> s.randomizeHomeOrder = value as Boolean
        PlayerBackgroundStyleKey.name -> {
            s.playerBackgroundStyle = when (value as? String) {
                PlayerBackgroundStyle.DEFAULT.name -> SharedPlayerBackgroundStyle.SOLID
                PlayerBackgroundStyle.GRADIENT.name -> SharedPlayerBackgroundStyle.GRADIENT
                PlayerBackgroundStyle.APPLE_MUSIC.name -> SharedPlayerBackgroundStyle.APPLE_MUSIC
                PlayerBackgroundStyle.GLOW_ANIMATED.name -> SharedPlayerBackgroundStyle.ANIMATED_GRADIENT
                PlayerBackgroundStyle.LIQUID_GLASS.name -> SharedPlayerBackgroundStyle.LIQUID
                else -> SharedPlayerBackgroundStyle.BLURRED_ARTWORK
            }
        }

        AudioQualityKey.name -> s.audioQuality = value as String
        AudioNormalizationKey.name -> s.audioNormalization = value as Boolean
        AudioOffload.name -> s.audioOffload = value as Boolean
        SkipSilenceKey.name -> s.skipSilence = value as Boolean
        SkipSilenceInstantKey.name -> s.skipSilenceInstant = value as Boolean
        PersistentQueueKey.name -> s.persistentQueue = value as Boolean
        PersistentShuffleAcrossQueuesKey.name -> s.persistentShuffleAcrossQueues = value as Boolean
        RememberShuffleAndRepeatKey.name -> s.rememberShuffleAndRepeat = value as Boolean
        AutoLoadMoreKey.name -> s.autoLoadMore = value as Boolean
        DisableLoadMoreWhenRepeatAllKey.name -> s.disableLoadMoreWhenRepeatAll = value as Boolean
        AutoDownloadOnLikeKey.name -> s.autoDownloadOnLike = value as Boolean
        AutoSkipNextOnErrorKey.name -> s.autoSkipNextOnError = value as Boolean
        StopMusicOnTaskClearKey.name -> s.stopMusicOnTaskClear = value as Boolean
        ResumeOnBluetoothConnectKey.name -> s.resumeOnBluetoothConnect = value as Boolean
        VarispeedKey.name -> s.varispeed = value as Boolean
        CrossfadeEnabledKey.name -> s.crossfadeEnabled = value as Boolean
        CrossfadeDurationKey.name -> s.crossfadeDuration = value as Float
        CrossfadeGaplessKey.name -> s.crossfadeGapless = value as Boolean

        AppLanguageKey.name -> s.appLanguage = value as String
        ContentLanguageKey.name -> s.contentLanguage = value as String
        ContentCountryKey.name -> s.contentCountry = value as String
        ForceOpusKey.name -> s.forceOpus = value as Boolean
        EnableCronetKey.name -> s.enableCronet = value as Boolean
        HideExplicitKey.name -> s.hideExplicit = value as Boolean
        HideVideoSongsKey.name -> s.hideVideoSongs = value as Boolean
        SponsorBlockEnabledKey.name -> s.sponsorBlockEnabled = value as Boolean
        DataSaverEnabledKey.name -> s.dataSaverEnabled = value as Boolean
        ShowLyricsKey.name -> s.showLyricsOnPlayer = value as Boolean
        LyricsProviderOrderKey.name -> s.lyricsProviderOrder = value as String
        PauseListenHistoryKey.name -> s.pauseListenHistory = value as Boolean
        PauseSearchHistoryKey.name -> s.pauseSearchHistory = value as Boolean
        DisableScreenshotKey.name -> s.blockScreenshots = value as Boolean
        MaxSongCacheSizeKey.name -> s.maxSongCacheSize = value as Int
        MaxImageCacheSizeKey.name -> s.maxImageCacheSize = value as Int
        InnerTubeCookieKey.name -> s.innerTubeCookie = value as String
        VisitorDataKey.name -> s.visitorData = value as String
        DataSyncIdKey.name -> s.dataSyncId = value as String
        AccountNameKey.name -> s.accountName = value as String
        AccountEmailKey.name -> s.accountEmail = value as String
        AccountChannelHandleKey.name -> s.accountChannelHandle = value as String
        UseLoginForBrowse.name -> s.useLoginForBrowse = value as Boolean
        YtmSyncKey.name -> s.ytmSync = value as Boolean
        TokenEditorUnlockedKey.name -> s.devtoolsUnlocked = value as Boolean

        AutoTranslateKey.name -> s.lyricsAiTranslationEnabled = value as Boolean
        AiProviderKey.name -> s.lyricsAiProvider = value as String
        OpenRouterApiKey.name -> s.lyricsAiApiKey = value as String
        OpenRouterBaseUrlKey.name -> s.lyricsAiBaseUrl = value as String
        OpenRouterModelKey.name -> s.lyricsAiModel = value as String
        DeeplApiKey.name -> s.lyricsDeepLApiKey = value as String
        DeeplFormalityKey.name -> s.lyricsDeepLFormality = value as String
        TranslateLanguageKey.name -> s.lyricsAiTargetLanguage = value as String
        TranslateModeKey.name -> s.lyricsAiTranslationMode = value as String

        PreferExtensionAudioKey.name -> s.preferExtensionAudio = value as Boolean
        PreferredAudioAddonIdKey.name -> s.preferredAudioAddonId = value as String
        EnableDiscordRPCKey.name -> s.enableDiscordIntegration = value as Boolean
        DiscordTokenKey.name -> s.discordAccessToken = value as String
        EnableLastFMScrobblingKey.name -> s.lastFmEnabled = value as Boolean
        LastFMUseSendKey.name -> s.lastFmUseNowPlaying = value as Boolean
        ScrobbleMinSongDurationKey.name -> s.lastFmMinDuration = value as Int
        ScrobbleDelayPercentKey.name -> s.lastFmDelayPercent = value as Float
        ScrobbleDelaySecondsKey.name -> s.lastFmMaxDelay = value as Int
        EnableHapticsKey.name -> s.enableHapticFeedback = value as Boolean

        // Liquid Glass
        LiquidGlassGlobalEnabledKey.name -> s.liquidGlassEnabled = value as Boolean
        LiquidGlassVibrancyKey.name -> s.liquidGlassVibrancy = value as Float
        LiquidGlassBlurRadiusKey.name -> s.liquidGlassBlurRadius = value as Float
        LiquidGlassLensHeightKey.name -> s.liquidGlassLensHeight = value as Float
        LiquidGlassLensAmountKey.name -> s.liquidGlassLensAmount = value as Float
        LiquidGlassChromaticAberrationKey.name -> s.liquidGlassChromaticAberration = value as Boolean
        LiquidGlassDepthEffectKey.name -> s.liquidGlassDepthEffect = value as Boolean
        LiquidGlassSurfaceTintColorKey.name -> s.liquidGlassSurfaceTintColor = value as Int
        LiquidGlassSurfaceOpacityKey.name -> s.liquidGlassSurfaceOpacity = value as Float
        LiquidGlassTextColorKey.name -> s.liquidGlassTextColor = value as Int
        LiquidGlassPlayerEnabledKey.name -> s.liquidGlassPlayerEnabled = value as Boolean
        LiquidGlassMiniPlayerEnabledKey.name -> s.liquidGlassMiniPlayerEnabled = value as Boolean
        LiquidGlassNavBarEnabledKey.name -> s.liquidGlassNavBarEnabled = value as Boolean
        UseFloatingNavBarKey.name -> s.floatingNavBar = value as Boolean

        // Player & MiniPlayer design (including Apple Music Inspired)
        UseNewPlayerDesignKey.name -> {
            s.playerType = if (value as Boolean) PlayerType.MODERN else PlayerType.VINTAGE
        }
        UseNewMiniPlayerDesignKey.name -> {
            s.miniPlayerType = if (value as Boolean) MiniPlayerType.MODERN else MiniPlayerType.VINTAGE
        }
        MiniPlayerBackgroundStyleKey.name -> s.miniPlayerBackgroundStyle = value as String
        RotatingThumbnailKey.name -> s.rotatingThumbnail = value as Boolean

        // Listen Together
        EnableListenTogetherKey.name -> s.listenTogetherEnabled = value as Boolean
        ListenTogetherServerUrlKey.name -> s.listenTogetherServerUrl = value as String
        ListenTogetherUsernameKey.name -> s.listenTogetherUsername = value as String
        ListenTogetherAutoApprovalKey.name -> s.listenTogetherAutoApproveJoinRequests = value as Boolean
        ListenTogetherSyncVolumeKey.name -> s.listenTogetherSyncHostVolume = value as Boolean
        ListenTogetherBlockedUsersKey.name -> s.listenTogetherBlockedUsers = value as String

        // Scrobbling (ListenBrainz)
        ListenBrainzEnabledKey.name -> s.listenBrainzEnabled = value as Boolean
        ListenBrainzTokenKey.name -> s.listenBrainzToken = value as String

        // Lyrics & Display
        ShowLyricsOnPlayerKey.name -> s.showLyricsOnPlayer = value as Boolean
        LyricsAnimationStyleKey.name -> s.lyricsAnimationStyle = value as String
        LyricsTextSizeKey.name -> s.lyricsTextSize = value as Float
        LyricsLineSpacingKey.name -> s.lyricsLineSpacing = value as Float
        LyricsClickKey.name -> s.lyricsClickToSeek = value as Boolean
        LyricsScrollKey.name -> s.lyricsAutoScroll = value as Boolean
        LyricsTextPositionKey.name -> s.lyricsTextPosition = value as String
        AppleMusicLyricsBlurKey.name -> s.lyricsProgressiveBlur = value as Boolean
        TranslateLyricsKey.name -> s.lyricsShowTranslations = value as Boolean
        LyricsRomanizeAsMainKey.name -> s.lyricsRomanizeAsMain = value as Boolean
        LyricsRomanizeCyrillicByLineKey.name -> s.lyricsRomanizeCyrillicByLine = value as Boolean
        KeepScreenOn.name -> {
            s.keepScreenOnMode = if (value as Boolean) KeepScreenOnMode.PLAYER_AND_LYRICS else KeepScreenOnMode.NEVER
        }

        // Additional Phase 1 Settings.shared mappings
        DefaultOpenTabKey.name -> s.defaultOpenTab = value as String
        PreventDuplicateTracksInQueueKey.name -> s.preventDuplicateTracksInQueue = value as Boolean
        RegionalPreferenceProfileKey.name -> s.regionalPreferenceProfile = value as String
        LastFMSessionKey.name -> s.lastFmSession = value as String
        LastFMUsernameKey.name -> s.lastFmUsername = value as String
        HideStatusBarOnFullscreenKey.name -> s.lyricsHideStatusBarInFullscreen = value as Boolean
        EnableGoogleCastKey.name -> s.castEnabled = value as Boolean
        AudioQualityWifiKey.name -> s.audioQuality = value as String
        AudioLoudnessPresetKey.name -> {
            val mapped = if (value == AudioLoudnessPreset.NORMAL.name) LoudnessLevel.BALANCED else LoudnessLevel.entries.firstOrNull { it.name == value }
            if (mapped != null) s.loudnessLevel = mapped
        }
        HideYoutubeShortsKey.name -> s.hideShortSongs = value as Boolean
        ShowArtistBackgroundVideoKey.name -> s.enableAppleMusicArtistVideos = value as Boolean
        AlbumCanvasEnabledKey.name -> s.playerCanvasEnabled = value as Boolean
        SpotifySpDcKey.name -> s.spotifySession = value as String
        LanSyncEnabledKey.name -> s.deviceConnectEnabled = value as Boolean

        // Discord Rich Presence
        DiscordActivityTypeKey.name -> s.discordActivityType = value as String
        DiscordActivityNameKey.name -> s.discordActivityName = value as String
        DiscordActivityStateKey.name -> s.discordStateTemplate = value as String
        DiscordActivityDetailsKey.name -> s.discordDetailsTemplate = value as String
        DiscordActivityButton1EnabledKey.name -> s.discordButton1Enabled = value as Boolean
        DiscordActivityButton1LabelKey.name -> s.discordButton1Text = value as String
        DiscordActivityButton1CustomUrlKey.name -> s.discordButton1Url = value as String
        DiscordActivityButton2EnabledKey.name -> s.discordButton2Enabled = value as Boolean
        DiscordActivityButton2LabelKey.name -> s.discordButton2Text = value as String
        DiscordActivityButton2CustomUrlKey.name -> s.discordButton2Url = value as String
        DiscordUsernameKey.name -> s.discordUsername = value as String
        DiscordNameKey.name -> s.discordName = value as String
        DiscordAvatarUrlKey.name -> s.discordAvatar = value as String
        DiscordTokenExpiresAtKey.name -> s.discordExpiresAt = value as Long

        // Lyrics Romanization Languages
        LyricsRomanizeJapaneseKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Japanese", value as Boolean)
        LyricsRomanizeKoreanKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Korean", value as Boolean)
        LyricsRomanizeChineseKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Chinese", value as Boolean)
        LyricsRomanizeHindiKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Hindi", value as Boolean)
        LyricsRomanizePunjabiKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Punjabi", value as Boolean)
        LyricsRomanizeRussianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Russian", value as Boolean)
        LyricsRomanizeUkrainianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Ukrainian", value as Boolean)
        LyricsRomanizeSerbianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Serbian", value as Boolean)
        LyricsRomanizeBulgarianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Bulgarian", value as Boolean)
        LyricsRomanizeBelarusianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Belarusian", value as Boolean)
        LyricsRomanizeKyrgyzKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Kyrgyz", value as Boolean)
        LyricsRomanizeMacedonianKey.name -> s.lyricsRomanizeLanguages = writeRomanizeLang(s.lyricsRomanizeLanguages, "Macedonian", value as Boolean)

        // Lyrics Provider Toggles
        EnableBetterLyricsKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.BETTERLYRICS, value as Boolean)
        EnableSimpMusicKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.SIMPMUSIC, value as Boolean)
        EnableLrcLibKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.LRCLIB, value as Boolean)
        EnableKugouKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.KUGOU, value as Boolean)
        EnablePaxsenixKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.PAXSENIX, value as Boolean)
        EnableYouLyPlusKey.name -> s.lyricsEnabledProviders = writeLyricsProviderEnabled(s.lyricsEnabledProviders, LyricsProvider.UNISON, value as Boolean)

        // Blocked / Disliked / Library Chip & Uploaded Playlist
        BlockedArtistsKey.name -> {
            @Suppress("UNCHECKED_CAST")
            s.blockedArtistIds = (value as? Set<String>).orEmpty().joinToString(",")
        }
        DislikedSongsKey.name -> {
            @Suppress("UNCHECKED_CAST")
            s.dislikedSongIds = (value as? Set<String>).orEmpty().joinToString(",")
        }
        ShowBottomPlaylistKey.name -> s.showUploadedPlaylist = value as Boolean
        ChipSortTypeKey.name -> {
            s.libraryFilter = when (value as? String) {
                LibraryFilter.SONGS.name -> LibraryFilterType.TRACKS
                LibraryFilter.PLAYLISTS.name -> LibraryFilterType.PLAYLISTS
                LibraryFilter.ARTISTS.name -> LibraryFilterType.ARTISTS
                LibraryFilter.ALBUMS.name -> LibraryFilterType.ALBUMS
                LibraryFilter.PODCASTS.name -> LibraryFilterType.PODCASTS
                else -> LibraryFilterType.ALL
            }
        }

        else -> return false
    }
    SharedSettings.shared.flush()
    return true
}

@Suppress("UNCHECKED_CAST")
private fun <T> readPrefValue(context: Context, key: Preferences.Key<T>, defaultValue: T): T {
    readFromSharedSettings<T>(key.name)?.let { return it }
    val p = localPrefs(context)
    if (!p.contains(key.name)) return defaultValue
    return when (defaultValue) {
        is Boolean -> p.getBoolean(key.name, defaultValue) as T
        is Int -> p.getInt(key.name, defaultValue) as T
        is Long -> p.getLong(key.name, defaultValue) as T
        is Float -> p.getFloat(key.name, defaultValue) as T
        is String -> (p.getString(key.name, defaultValue) ?: defaultValue) as T
        is Set<*> -> (p.getStringSet(key.name, defaultValue as? Set<String>) ?: defaultValue) as T
        else -> defaultValue
    }
}

private fun <T> writePrefValue(context: Context, key: Preferences.Key<T>, value: T) {
    writeToSharedSettings(key.name, value)
    localPrefs(context).edit {
        when (value) {
            is Boolean -> putBoolean(key.name, value)
            is Int -> putInt(key.name, value)
            is Long -> putLong(key.name, value)
            is Float -> putFloat(key.name, value)
            is String -> putString(key.name, value)
            is Set<*> -> @Suppress("UNCHECKED_CAST") putStringSet(key.name, value as Set<String>)
        }
    }
    globalVersion++
}

@Composable
fun <T> rememberPreference(
    key: Preferences.Key<T>,
    defaultValue: T,
): MutableState<T> {
    val context = LocalContext.current
    val tick = globalVersion
    return remember(key.name, defaultValue, tick) {
        mutableStateOfValue(readPrefValue(context, key, defaultValue)) { next ->
            writePrefValue(context, key, next)
        }
    }
}

@Composable
inline fun <reified T : Enum<T>> rememberEnumPreference(
    key: Preferences.Key<String>,
    defaultValue: T,
): MutableState<T> {
    val rawState = rememberPreference(key, defaultValue.name)
    return remember(key.name, rawState.value, defaultValue) {
        val current = runCatching { enumValueOf<T>(rawState.value) }.getOrDefault(defaultValue)
        object : MutableState<T> {
            override var value: T
                get() = current
                set(next) {
                    rawState.value = next.name
                }
            override fun component1(): T = value
            override fun component2(): (T) -> Unit = { value = it }
        }
    }
}

private fun <T> mutableStateOfValue(
    initial: T,
    onWrite: (T) -> Unit,
): MutableState<T> = object : MutableState<T> {
    private var backed = initial
    override var value: T
        get() = backed
        set(next) {
            backed = next
            onWrite(next)
        }
    override fun component1(): T = value
    override fun component2(): (T) -> Unit = { value = it }
}

class CompatPreferencesAccessor(private val context: Context) {
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: Preferences.Key<T>): T? =
        readFromSharedSettings<T>(key.name) ?: when {
            !localPrefs(context).contains(key.name) -> null
            else -> localPrefs(context).all[key.name] as? T
        }
}

class CompatPreferencesEditor(private val context: Context) {
    @Suppress("UNCHECKED_CAST")
    operator fun <T> get(key: Preferences.Key<T>): T? =
        readFromSharedSettings<T>(key.name) ?: when {
            !localPrefs(context).contains(key.name) -> null
            else -> localPrefs(context).all[key.name] as? T
        }

    operator fun <T> set(key: Preferences.Key<T>, value: T) {
        writePrefValue(context, key, value)
    }

    fun <T> remove(key: Preferences.Key<T>) {
        localPrefs(context).edit { remove(key.name) }
        globalVersion++
    }
}

class CompatDataStore(private val context: Context) {
    val data: Flow<CompatPreferencesAccessor> = flow {
        emit(CompatPreferencesAccessor(context))
    }

    suspend fun edit(transform: suspend (CompatPreferencesEditor) -> Unit) {
        transform(CompatPreferencesEditor(context))
    }
}

val Context.dataStore: CompatDataStore
    get() = CompatDataStore(applicationContext)

fun <I> ActivityResultLauncher<I>.launchSafely(
    input: I,
    context: Context? = null,
    onFailure: (() -> Unit)? = null,
) {
    try {
        launch(input)
    } catch (t: Throwable) {
        Timber.w(t, "ActivityResultLauncher failed")
        onFailure?.invoke()
    }
}

fun reportException(throwable: Throwable) {
    Timber.w(throwable, "Snuggle Settings error")
}

fun makeTimeString(durationMs: Long?): String {
    if (durationMs == null || durationMs < 0L) return "0:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}

private fun readRomanizeLang(raw: String, lang: String, default: Boolean = true): Boolean {
    val entry = raw.split(',').firstOrNull { it.startsWith("$lang:", ignoreCase = true) } ?: return default
    return entry.substringAfter(':').trim().toBooleanStrictOrNull() ?: default
}

private fun writeRomanizeLang(raw: String, lang: String, enabled: Boolean): String {
    val map = linkedMapOf<String, Boolean>()
    raw.split(',').filter { it.contains(':') }.forEach { part ->
        val k = part.substringBefore(':').trim()
        val v = part.substringAfter(':').trim().toBooleanStrictOrNull() ?: true
        if (k.isNotEmpty()) map[k] = v
    }
    map[lang] = enabled
    return map.entries.joinToString(",") { "${it.key}:${it.value}" }
}

private fun readLyricsProviderEnabled(raw: String, provider: LyricsProvider): Boolean {
    if (raw.isBlank()) return true
    return raw.split(',').map { it.trim() }.contains(provider.name)
}

private fun writeLyricsProviderEnabled(raw: String, provider: LyricsProvider, enabled: Boolean): String {
    val active = if (raw.isBlank()) {
        LyricsProvider.userConfigurable.map { it.name }.toMutableSet()
    } else {
        raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
    }
    if (enabled) active.add(provider.name) else active.remove(provider.name)
    return active.joinToString(",")
}
