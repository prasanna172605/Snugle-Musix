package snuggle.musix.shared.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinearScale
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import snuggle.musix.shared.model.SnuggleIconVariant
import snuggle.musix.shared.ui.components.LocalSharedIsNothingTheme
import snuggle.musix.shared.ui.components.LocalSharedNothingTokens
import snuggle.musix.shared.ui.components.SharedAppFont
import snuggle.musix.shared.ui.components.SharedAppearanceSection
import snuggle.musix.shared.ui.components.SharedDarkMode
import snuggle.musix.shared.ui.components.SharedDefaultDialog
import snuggle.musix.shared.ui.components.SharedDefaultThemeColor
import snuggle.musix.shared.ui.components.SharedDensityScale
import snuggle.musix.shared.ui.components.SharedEnumDialog
import snuggle.musix.shared.ui.components.SharedGridItemSize
import snuggle.musix.shared.ui.components.SharedHsvColorPicker
import snuggle.musix.shared.ui.components.SharedLyricsAnimationStyle
import snuggle.musix.shared.ui.components.SharedLyricsPosition
import snuggle.musix.shared.ui.components.SharedMaterial3SettingsGroup
import snuggle.musix.shared.ui.components.SharedNavigationTab
import snuggle.musix.shared.ui.components.SharedNothingDottedDivider
import snuggle.musix.shared.ui.components.SharedNothingRed
import snuggle.musix.shared.ui.components.SharedNothingSectionHeader
import snuggle.musix.shared.ui.components.SharedNothingSwitch
import snuggle.musix.shared.ui.components.SharedNothingThemeModeCard
import snuggle.musix.shared.ui.components.SharedPlayerBgStyle
import snuggle.musix.shared.ui.components.SharedPlayerButtonsStyle
import snuggle.musix.shared.ui.components.SharedSettingsItem
import snuggle.musix.shared.ui.components.SharedSliderStyle
import snuggle.musix.shared.ui.components.SharedThemeModeCard

private enum class SharedLandingCategory(val label: String) {
  ALL("All"),
  AUDIO("Audio & DSP"),
  ACCOUNT("Account & Sync"),
  PERSONALIZE("Personalize"),
  LIBRARY("Library"),
  SYSTEM("System"),
}

data class SharedSearchableSettingEntry(
  val title: String,
  val description: String? = null,
  val category: String,
  val routeId: String,
)

data class SharedSettingsLandingCallbacks(
  val onOpenPlayer: () -> Unit,
  val onOpenEqualizer: () -> Unit,
  val onOpenAudioLab: () -> Unit,
  val onOpenExtensions: () -> Unit,
  val onOpenAccount: () -> Unit,
  val onOpenSnuggleConnect: () -> Unit,
  val onOpenListenTogether: () -> Unit,
  val onOpenListeningSummary: () -> Unit,
  val onOpenWrapped: () -> Unit,
  val onOpenAppearance: () -> Unit,
  val onOpenAiHub: () -> Unit,
  val onOpenContent: () -> Unit,
  val onOpenStorage: () -> Unit,
  val onOpenBackupRestore: () -> Unit,
  val onOpenPrivacy: () -> Unit,
  val onOpenUpdate: () -> Unit,
  val onOpenSupportedLinks: (() -> Unit)? = null,
  val onOpenAbout: () -> Unit,
  val onOpenSearchResult: (SharedSearchableSettingEntry) -> Unit = {},
)

/**
 * Shared Settings landing screen extracted directly from Android `app/.../ui/settings/SettingsScreen.kt`.
 * Preserves exact group order, labels, search bar, category chips, and rounded grouped card stack.
 */
@Composable
fun SharedSettingsLandingScreen(
  callbacks: SharedSettingsLandingCallbacks,
  searchableEntries: List<SharedSearchableSettingEntry> = defaultSharedSearchableSettings(),
  isUpdateAvailable: Boolean = false,
  showDisplayHeader: Boolean = true,
  bottomPadding: androidx.compose.ui.unit.Dp = 116.dp,
  modifier: Modifier = Modifier,
) {
  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf(SharedLandingCategory.ALL) }
  val searchLower = searchQuery.trim().lowercase()
  val isNothing = LocalSharedIsNothingTheme.current
  val tokens = LocalSharedNothingTokens.current

  fun matches(vararg terms: String): Boolean =
    searchLower.isBlank() || terms.any { it.lowercase().contains(searchLower) }

  val audioItems = buildList {
    if (matches("Player and audio", "Playback, quality, and equalizer", "crossfade", "crossmix", "automix", "quality")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.PlayArrow, title = { Text("Player and audio") }, description = { Text("Playback, quality, and equalizer") }, onClick = callbacks.onOpenPlayer))
    }
    if (matches("Equalizer", "Pro-grade acoustic tuning & effects", "eq", "autoeq")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.GraphicEq, title = { Text("Equalizer") }, description = { Text("Pro-grade acoustic tuning & effects") }, onClick = callbacks.onOpenEqualizer))
    }
    if (matches("Audio Lab & Signal Path", "Progenitor studio reverb, Spatial 8D orbit & live DSP chain", "reverb", "8d", "spatial", "dsp")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Tune, title = { Text("Audio Lab & Signal Path") }, description = { Text("Progenitor studio reverb, Spatial 8D orbit & live DSP chain") }, onClick = callbacks.onOpenAudioLab))
    }
    if (matches("Extensions & Audio Sources", "Manage custom audio addon servers", "monochrome", "jiosaavn", "flac", "lossless")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Extension, title = { Text("Extensions & Audio Sources") }, description = { Text("Manage custom audio addon servers") }, onClick = callbacks.onOpenExtensions))
    }
  }

  val accountItems = buildList {
    if (matches("Account", "Manage login and integrations")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Person, title = { Text("Account") }, description = { Text("Manage login and integrations") }, onClick = callbacks.onOpenAccount))
    }
    if (matches("Snuggle Connect", "Pair with Desktop, sync account, playlists & playback", "echo connect", "sync", "desktop", "pair")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Devices, title = { Text("Snuggle Connect") }, description = { Text("Pair with Desktop, sync account, playlists & playback") }, onClick = callbacks.onOpenSnuggleConnect))
    }
    if (matches("Listen Together", "Sync playback with friends")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Group, title = { Text("Listen Together") }, description = { Text("Sync playback with friends") }, onClick = callbacks.onOpenListenTogether))
    }
    if (matches("Listening Summary", "View your music listening stats", "history", "stats")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.History, title = { Text("Listening Summary") }, description = { Text("View your music listening stats") }, onClick = callbacks.onOpenListeningSummary))
    }
    if (matches("Snuggle Wrapped", "Your year in sound & personal music recap", "wrapped", "replay")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.AutoAwesome, title = { Text("Snuggle Wrapped") }, description = { Text("Your year in sound & personal music recap") }, onClick = callbacks.onOpenWrapped))
    }
  }

  val personalizeItems = buildList {
    if (matches("Appearance", "Themes, colors, and UI layout", "theme", "liquid glass", "font", "icon")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Palette, title = { Text("Appearance") }, description = { Text("Themes, colors, and UI layout") }, onClick = callbacks.onOpenAppearance))
    }
    if (matches("AI Hub", "AI-powered lyrics and translations", "ai", "translation")) {
      add(
        SharedSettingsItem(
          customIcon = {
            Text(
              text = "Ai",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          title = { Text("AI Hub") },
          description = { Text("AI-powered lyrics and translations") },
          onClick = callbacks.onOpenAiHub,
        ),
      )
    }
  }

  val libraryItems = buildList {
    if (matches("Content", "Language, region, and providers", "lyrics")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Language, title = { Text("Content") }, description = { Text("Language, region, and providers") }, onClick = callbacks.onOpenContent))
    }
    if (matches("Storage", "Cache and downloads")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Storage, title = { Text("Storage") }, description = { Text("Cache and downloads") }, onClick = callbacks.onOpenStorage))
    }
    if (matches("Backup and restore", "Export and import data")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Restore, title = { Text("Backup and restore") }, description = { Text("Export and import data") }, onClick = callbacks.onOpenBackupRestore))
    }
    if (matches("Privacy", "History and tracking")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Security, title = { Text("Privacy") }, description = { Text("History and tracking") }, onClick = callbacks.onOpenPrivacy))
    }
  }

  val systemItems = buildList {
    if (matches("System update", "Check for new versions")) {
      add(
        SharedSettingsItem(
          iconVector = Icons.Rounded.SystemUpdate,
          title = { Text("System update") },
          description = {
            if (isUpdateAvailable) {
              Text("Update available", color = MaterialTheme.colorScheme.error)
            } else {
              Text("Check for new versions")
            }
          },
          showBadge = isUpdateAvailable,
          onClick = callbacks.onOpenUpdate,
        ),
      )
    }
    if (callbacks.onOpenSupportedLinks != null && matches("Supported Links", "App linking settings")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Link, title = { Text("Supported Links") }, description = { Text("App linking settings") }, onClick = callbacks.onOpenSupportedLinks))
    }
    if (matches("About", "App info and licenses")) {
      add(SharedSettingsItem(iconVector = Icons.Rounded.Info, title = { Text("About") }, description = { Text("App info and licenses") }, onClick = callbacks.onOpenAbout))
    }
  }

  val allTopLevelItems = accountItems + audioItems + personalizeItems + libraryItems + systemItems

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp),
  ) {
    if (showDisplayHeader) {
      if (isNothing) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 16.dp),
        ) {
          Box(Modifier.size(8.dp).clip(CircleShape).background(SharedNothingRed))
          Text(
            text = "SETTINGS",
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp),
            color = tokens.textPrimary,
          )
        }
      } else {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 16.dp),
        )
      }
    }

    TextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = {
        Text(
          text = if (isNothing) "SEARCH" else "Search",
          style = if (isNothing) TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp) else MaterialTheme.typography.bodyLarge,
          color = if (isNothing) tokens.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(onClick = { searchQuery = "" }) {
            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
          }
        }
      },
      singleLine = true,
      shape = if (isNothing) CircleShape else RoundedCornerShape(28.dp),
      colors = TextFieldDefaults.colors(
        focusedContainerColor = if (isNothing) tokens.surface2 else TextFieldDefaults.colors().focusedContainerColor,
        unfocusedContainerColor = if (isNothing) tokens.surface1 else TextFieldDefaults.colors().unfocusedContainerColor,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 4.dp, end = 4.dp, bottom = 12.dp)
        .then(if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape) else Modifier),
    )

    if (searchQuery.isEmpty()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SharedLandingCategory.entries.forEach { category ->
          val isSelected = selectedCategory == category
          FilterChip(
            selected = isSelected,
            onClick = { selectedCategory = category },
            shape = if (isNothing) CircleShape else FilterChipDefaults.shape,
            border = if (isNothing) {
              BorderStroke(1.dp, if (isSelected) tokens.textPrimary else tokens.border)
            } else {
              FilterChipDefaults.filterChipBorder(enabled = true, selected = isSelected)
            },
            colors = if (isNothing) {
              FilterChipDefaults.filterChipColors(
                containerColor = tokens.surface1,
                labelColor = tokens.textSecondary,
                selectedContainerColor = tokens.textPrimary,
                selectedLabelColor = tokens.canvas,
              )
            } else {
              FilterChipDefaults.filterChipColors()
            },
            label = {
              Text(
                text = if (isNothing) category.label.uppercase() else category.label,
                style = if (isNothing) TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp) else MaterialTheme.typography.labelLarge,
              )
            },
          )
        }
      }
      Spacer(Modifier.height(12.dp))
    }

    if (searchQuery.isNotEmpty()) {
      val matchedSubSettings = searchableEntries
        .filter {
          it.title.lowercase().contains(searchLower) ||
            (it.description?.lowercase()?.contains(searchLower) == true)
        }
        .map { entry ->
          SharedSettingsItem(
            iconVector = Icons.Rounded.Search,
            title = { Text(entry.title) },
            description = {
              Text(if (entry.description != null) "${entry.category} • ${entry.description}" else entry.category)
            },
            onClick = { callbacks.onOpenSearchResult(entry) },
          )
        }
      val results = allTopLevelItems + matchedSubSettings
      if (results.isEmpty()) {
        Spacer(Modifier.height(32.dp))
        Text(
          text = "No settings found for \"$searchQuery\"",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
      } else {
        Spacer(Modifier.height(8.dp))
        SharedMaterial3SettingsGroup(
          title = "Search Results (${results.size})",
          items = results,
        )
      }
    } else {
      if ((selectedCategory == SharedLandingCategory.ALL || selectedCategory == SharedLandingCategory.AUDIO) && audioItems.isNotEmpty()) {
        SharedMaterial3SettingsGroup(title = "Audio & Playback", items = audioItems)
        Spacer(Modifier.height(16.dp))
      }
      if ((selectedCategory == SharedLandingCategory.ALL || selectedCategory == SharedLandingCategory.ACCOUNT) && accountItems.isNotEmpty()) {
        SharedMaterial3SettingsGroup(title = "Account & Sync", items = accountItems)
        Spacer(Modifier.height(16.dp))
      }
      if ((selectedCategory == SharedLandingCategory.ALL || selectedCategory == SharedLandingCategory.PERSONALIZE) && personalizeItems.isNotEmpty()) {
        SharedMaterial3SettingsGroup(title = "Personalization & AI", items = personalizeItems)
        Spacer(Modifier.height(16.dp))
      }
      if ((selectedCategory == SharedLandingCategory.ALL || selectedCategory == SharedLandingCategory.LIBRARY) && libraryItems.isNotEmpty()) {
        SharedMaterial3SettingsGroup(title = "Library & Data", items = libraryItems)
        Spacer(Modifier.height(16.dp))
      }
      if ((selectedCategory == SharedLandingCategory.ALL || selectedCategory == SharedLandingCategory.SYSTEM) && systemItems.isNotEmpty()) {
        SharedMaterial3SettingsGroup(title = "System & About", items = systemItems)
      }
    }

    Spacer(Modifier.height(bottomPadding))
  }
}

fun defaultSharedSearchableSettings(): List<SharedSearchableSettingEntry> = listOf(
  SharedSearchableSettingEntry("App Icon", "Choose your launcher icon", "Appearance", "appearance/app_icon"),
  SharedSearchableSettingEntry("App Font", "Choose typography for the app", "Appearance", "appearance/font"),
  SharedSearchableSettingEntry("Theme", "Theme mode & color palette", "Appearance", "appearance/theme"),
  SharedSearchableSettingEntry("Album art theme recoloring", "Recolor the app theme from album artwork", "Appearance", "appearance"),
  SharedSearchableSettingEntry("Liquid Glass (Beta)", "Frosted glass look for mini player and nav bar", "Appearance", "appearance/liquidglass"),
  SharedSearchableSettingEntry("Enable high refresh rate", "Run display at highest supported refresh rate", "Appearance", "appearance"),
  SharedSearchableSettingEntry("Player style", "Mini player, full player, album art", "Appearance", "appearance/section/player"),
  SharedSearchableSettingEntry("Lyrics style", "Text, animation, blur and lyrics gestures", "Appearance", "appearance/section/lyrics"),
  SharedSearchableSettingEntry("Home & library", "Start tab, library chips, grid size, auto playlists", "Appearance", "appearance/section/library"),
  SharedSearchableSettingEntry("Gestures & haptics", "Swipe actions and vibration feedback", "Appearance", "appearance/section/gestures"),
  SharedSearchableSettingEntry("Crossfade", "Smooth transition between songs", "Player and audio", "player"),
  SharedSearchableSettingEntry("Audio normalization", "Balance perceived loudness", "Player and audio", "player"),
  SharedSearchableSettingEntry("Gapless playback", "Minimize silence between tracks", "Player and audio", "player"),
  SharedSearchableSettingEntry("Spatial 8D Orbit", "Rotating stereo soundstage", "Audio Lab & Signal Path", "audio_lab"),
  SharedSearchableSettingEntry("Studio Reverb", "Progenitor-style room ambience", "Audio Lab & Signal Path", "audio_lab"),
  SharedSearchableSettingEntry("Bass Boost", "Low-shelf punch enhancement", "Audio Lab & Signal Path", "audio_lab"),
  SharedSearchableSettingEntry("Blocked Artists", "Manage artists hidden from Home & autoplay", "Content", "blocked_artists"),
  SharedSearchableSettingEntry("Disliked Songs", "Manage songs skipped automatically", "Content", "disliked_songs"),
  SharedSearchableSettingEntry("Content region", "Regional recommendations & feed country", "Content", "content"),
  SharedSearchableSettingEntry("Pause listening history", "Stop recording played songs", "Privacy", "privacy"),
  SharedSearchableSettingEntry("Clear cache", "Free temporary audio & image storage", "Storage", "storage"),
  SharedSearchableSettingEntry("Export backup", "Save playlists, likes & settings to JSON", "Backup and restore", "backup"),
)

/**
 * Shared state for Android's `AppearanceSettings` hub and all 4 nested sections.
 */
data class SharedAppearanceState(
  val appFont: SharedAppFont = SharedAppFont.SYSTEM,
  val albumArtThemeRecoloring: Boolean = false,
  val enableHighRefreshRate: Boolean = true,
  val miniPlayerBackground: SharedPlayerBgStyle = SharedPlayerBgStyle.DEFAULT,
  val appleMusicInspired: Boolean = true,
  val hideVolumeSlider: Boolean = false,
  val playerBackground: SharedPlayerBgStyle = SharedPlayerBgStyle.APPLE_MUSIC,
  val playerButtonsStyle: SharedPlayerButtonsStyle = SharedPlayerButtonsStyle.DEFAULT,
  val sliderStyle: SharedSliderStyle = SharedSliderStyle.DEFAULT,
  val squigglySlider: Boolean = false,
  val wavyPlayPause: Boolean = false,
  val thumbnailCornerRadiusDp: Float = 12f,
  val cropAlbumArt: Boolean = false,
  val hidePlayerThumbnail: Boolean = false,
  val rotatingThumbnail: Boolean = false,
  val canvasAnimation: Boolean = false,
  val showSeekButtons: Boolean = false,
  val showCommentButton: Boolean = false,
  val hideStatusBarOnFullscreen: Boolean = false,
  val lyricsPosition: SharedLyricsPosition = SharedLyricsPosition.LEFT,
  val lyricsAnimationStyle: SharedLyricsAnimationStyle = SharedLyricsAnimationStyle.GLOW,
  val lyricsGlowEffect: Boolean = true,
  val lyricsStandardBlur: Boolean = false,
  val appleMusicLyricsBlur: Boolean = true,
  val lyricsTextSizeSp: Float = 22f,
  val lyricsLineSpacing: Float = 1.3f,
  val lyricsClick: Boolean = true,
  val lyricsScroll: Boolean = true,
  val swipeLyrics: Boolean = true,
  val enableLyricsThumbnailPlayPause: Boolean = true,
  val defaultOpenTab: SharedNavigationTab = SharedNavigationTab.HOME,
  val defaultLibraryChip: String = "LIBRARY",
  val listenTogetherInTopBar: Boolean = true,
  val gridItemSize: SharedGridItemSize = SharedGridItemSize.BIG,
  val densityScale: Float = 1.0f,
  val showLikedPlaylist: Boolean = true,
  val showDownloadedPlaylist: Boolean = true,
  val showExportedPlaylist: Boolean = false,
  val showTopPlaylist: Boolean = true,
  val showBottomPlaylist: Boolean = false,
  val showCachedPlaylist: Boolean = true,
  val swipeThumbnail: Boolean = true,
  val swipeSensitivity: Float = 0.73f,
  val swipeToSong: Boolean = false,
  val swipeToRemoveSong: Boolean = false,
  val currentTrackTitle: String = "Snuggle Musix",
  val currentTrackArtist: String = "Live preview",
)

/**
 * Shared `AppearanceSettings` hub + sections (`PLAYER`, `LYRICS`, `LIBRARY`, `GESTURES`),
 * matching Android `app/.../ui/settings/AppearanceSettings.kt`.
 */
@Composable
fun SharedAppearanceSettingsScreen(
  section: SharedAppearanceSection,
  state: SharedAppearanceState,
  onNavigateAppIcon: () -> Unit,
  onNavigateFont: () -> Unit,
  onNavigateTheme: () -> Unit,
  onNavigateLiquidGlass: () -> Unit,
  onNavigateSection: (SharedAppearanceSection) -> Unit,
  onNavigateHaptics: () -> Unit,
  onUpdate: (SharedAppearanceState.() -> SharedAppearanceState) -> Unit,
  bottomPadding: androidx.compose.ui.unit.Dp = 116.dp,
  modifier: Modifier = Modifier,
) {
  var showMiniPlayerBgDialog by rememberSaveable { mutableStateOf(false) }
  var showPlayerBgDialog by rememberSaveable { mutableStateOf(false) }
  var showButtonsStyleDialog by rememberSaveable { mutableStateOf(false) }
  var showSliderStyleDialog by rememberSaveable { mutableStateOf(false) }
  var showCornerRadiusDialog by rememberSaveable { mutableStateOf(false) }
  var showLyricsPosDialog by rememberSaveable { mutableStateOf(false) }
  var showLyricsAnimDialog by rememberSaveable { mutableStateOf(false) }
  var showDefaultTabDialog by rememberSaveable { mutableStateOf(false) }
  var showDefaultChipDialog by rememberSaveable { mutableStateOf(false) }
  var showGridSizeDialog by rememberSaveable { mutableStateOf(false) }
  var showDensityDialog by rememberSaveable { mutableStateOf(false) }
  var showSensitivityDialog by rememberSaveable { mutableStateOf(false) }

  if (showMiniPlayerBgDialog) {
    SharedEnumDialog(
      title = "Mini-player background style",
      onDismiss = { showMiniPlayerBgDialog = false },
      selected = state.miniPlayerBackground,
      values = SharedPlayerBgStyle.entries.filter { it != SharedPlayerBgStyle.APPLE_MUSIC },
      valueText = { it.label },
      onSelect = { style ->
        onUpdate { copy(miniPlayerBackground = style) }
        showMiniPlayerBgDialog = false
      },
    )
  }
  if (showPlayerBgDialog) {
    SharedEnumDialog(
      title = "Player background style",
      onDismiss = { showPlayerBgDialog = false },
      selected = state.playerBackground,
      values = SharedPlayerBgStyle.entries,
      valueText = { it.label },
      onSelect = { style ->
        onUpdate { copy(playerBackground = style) }
        showPlayerBgDialog = false
      },
    )
  }
  if (showButtonsStyleDialog) {
    SharedEnumDialog(
      title = "Player button colors",
      onDismiss = { showButtonsStyleDialog = false },
      selected = state.playerButtonsStyle,
      values = SharedPlayerButtonsStyle.entries,
      valueText = { it.label },
      onSelect = { style ->
        onUpdate { copy(playerButtonsStyle = style) }
        showButtonsStyleDialog = false
      },
    )
  }
  if (showSliderStyleDialog) {
    SharedEnumDialog(
      title = "Slider style",
      onDismiss = { showSliderStyleDialog = false },
      selected = state.sliderStyle,
      values = SharedSliderStyle.entries,
      valueText = { it.label },
      onSelect = { style ->
        onUpdate { copy(sliderStyle = style) }
        showSliderStyleDialog = false
      },
    )
  }
  if (showCornerRadiusDialog) {
    var draft by remember { mutableFloatStateOf(state.thumbnailCornerRadiusDp) }
    SharedDefaultDialog(
      onDismiss = { showCornerRadiusDialog = false },
      buttons = {
        TextButton(onClick = { draft = 12f }) { Text("Reset") }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { showCornerRadiusDialog = false }) { Text("Cancel") }
        TextButton(onClick = {
          onUpdate { copy(thumbnailCornerRadiusDp = draft) }
          showCornerRadiusDialog = false
        }) { Text("OK") }
      },
    ) {
      Text("Thumbnail corner radius", style = MaterialTheme.typography.headlineSmall)
      Spacer(Modifier.height(12.dp))
      Text("${draft.roundToInt()} dp", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Slider(value = draft, onValueChange = { draft = it }, valueRange = 0f..32f)
    }
  }
  if (showLyricsPosDialog) {
    SharedEnumDialog(
      title = "Lyrics text position",
      onDismiss = { showLyricsPosDialog = false },
      selected = state.lyricsPosition,
      values = SharedLyricsPosition.entries,
      valueText = { it.label },
      onSelect = {
        onUpdate { copy(lyricsPosition = it) }
        showLyricsPosDialog = false
      },
    )
  }
  if (showLyricsAnimDialog) {
    SharedEnumDialog(
      title = "Word-by-word animation style",
      onDismiss = { showLyricsAnimDialog = false },
      selected = state.lyricsAnimationStyle,
      values = SharedLyricsAnimationStyle.entries,
      valueText = { it.label },
      onSelect = {
        onUpdate { copy(lyricsAnimationStyle = it) }
        showLyricsAnimDialog = false
      },
    )
  }
  if (showDefaultTabDialog) {
    SharedEnumDialog(
      title = "Default open tab",
      onDismiss = { showDefaultTabDialog = false },
      selected = state.defaultOpenTab,
      values = SharedNavigationTab.entries,
      valueText = { it.label },
      onSelect = {
        onUpdate { copy(defaultOpenTab = it) }
        showDefaultTabDialog = false
      },
    )
  }
  if (showDefaultChipDialog) {
    val chips = listOf("LIBRARY", "PLAYLISTS", "SONGS", "ALBUMS", "ARTISTS", "LOCAL", "SPOTIFY")
    SharedEnumDialog(
      title = "Change default library chip",
      onDismiss = { showDefaultChipDialog = false },
      selected = state.defaultLibraryChip,
      values = chips,
      valueText = { it.lowercase().replaceFirstChar(Char::uppercase) },
      onSelect = {
        onUpdate { copy(defaultLibraryChip = it) }
        showDefaultChipDialog = false
      },
    )
  }
  if (showGridSizeDialog) {
    SharedEnumDialog(
      title = "Grid cell size",
      onDismiss = { showGridSizeDialog = false },
      selected = state.gridItemSize,
      values = SharedGridItemSize.entries,
      valueText = { it.label },
      onSelect = {
        onUpdate { copy(gridItemSize = it) }
        showGridSizeDialog = false
      },
    )
  }
  if (showDensityDialog) {
    SharedEnumDialog(
      title = "Display density",
      onDismiss = { showDensityDialog = false },
      selected = SharedDensityScale.fromValue(state.densityScale),
      values = SharedDensityScale.entries,
      valueText = { it.label },
      onSelect = {
        onUpdate { copy(densityScale = it.value) }
        showDensityDialog = false
      },
    )
  }
  if (showSensitivityDialog) {
    var tempSensitivity by remember { mutableFloatStateOf(state.swipeSensitivity) }
    SharedDefaultDialog(
      onDismiss = { showSensitivityDialog = false },
      buttons = {
        TextButton(onClick = { tempSensitivity = 0.73f }) { Text("Reset") }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { showSensitivityDialog = false }) { Text("Cancel") }
        TextButton(onClick = {
          onUpdate { copy(swipeSensitivity = tempSensitivity) }
          showSensitivityDialog = false
        }) { Text("OK") }
      },
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Swipe sensitivity", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 12.dp))
        Text("${(tempSensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
        Slider(value = tempSensitivity, onValueChange = { tempSensitivity = it }, valueRange = 0f..1f, modifier = Modifier.fillMaxWidth())
      }
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp),
  ) {
    Spacer(Modifier.height(12.dp))

    when (section) {
      SharedAppearanceSection.HUB -> {
        SharedMaterial3SettingsGroup(
          title = "Theme",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.GridView,
              title = { Text("App Icon") },
              description = { Text("Choose your launcher icon") },
              onClick = onNavigateAppIcon,
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.FontDownload,
              title = { Text("App Font") },
              trailingContent = { Text(state.appFont.label, color = MaterialTheme.colorScheme.onSurfaceVariant) },
              onClick = onNavigateFont,
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Palette,
              title = { Text("Theme") },
              description = { Text("Customize your app theme") },
              onClick = onNavigateTheme,
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Palette,
              title = { Text("Album art theme recoloring") },
              description = { Text("Recolor the app theme from album artwork during active playback") },
              trailingContent = {
                SharedM3Switch(state.albumArtThemeRecoloring) { v -> onUpdate { copy(albumArtThemeRecoloring = v) } }
              },
              onClick = { onUpdate { copy(albumArtThemeRecoloring = !albumArtThemeRecoloring) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.WaterDrop,
              title = { Text("Liquid Glass (Beta)") },
              description = { Text("Frosted glass look for the mini player and navigation bar") },
              onClick = onNavigateLiquidGlass,
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Speed,
              title = { Text("Enable high refresh rate") },
              description = { Text("Force the display to run at the highest supported refresh rate") },
              trailingContent = {
                SharedM3Switch(state.enableHighRefreshRate) { v -> onUpdate { copy(enableHighRefreshRate = v) } }
              },
              onClick = { onUpdate { copy(enableHighRefreshRate = !enableHighRefreshRate) } },
            ),
          ),
        )

        Spacer(Modifier.height(16.dp))

        SharedMaterial3SettingsGroup(
          title = "Customize",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.PlayArrow,
              title = { Text("Player style") },
              description = { Text("Mini player, full player, album art") },
              onClick = { onNavigateSection(SharedAppearanceSection.PLAYER) },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Lyrics,
              title = { Text("Lyrics style") },
              description = { Text("Text, animation, blur and lyrics gestures") },
              onClick = { onNavigateSection(SharedAppearanceSection.LYRICS) },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Tab,
              title = { Text("Home & library") },
              description = { Text("Start tab, library chips, grid size, auto playlists") },
              onClick = { onNavigateSection(SharedAppearanceSection.LIBRARY) },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Vibration,
              title = { Text("Gestures & haptics") },
              description = { Text("Swipe actions and vibration feedback") },
              onClick = { onNavigateSection(SharedAppearanceSection.GESTURES) },
            ),
          ),
        )
      }

      SharedAppearanceSection.PLAYER -> {
        SharedPlayerLivePreviewBanner(state = state)
        Spacer(Modifier.height(16.dp))

        SharedMaterial3SettingsGroup(
          title = "Mini-player",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Dock,
              title = { Text("Mini-player background style") },
              description = { Text(state.miniPlayerBackground.label) },
              onClick = { showMiniPlayerBgDialog = true },
            ),
          ),
        )
        Spacer(Modifier.height(16.dp))

        SharedMaterial3SettingsGroup(
          title = "Full player",
          items = buildList {
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.MusicNote,
                title = { Text("Apple Music Inspired") },
                trailingContent = {
                  SharedM3Switch(state.appleMusicInspired) { checked ->
                    onUpdate {
                      copy(
                        appleMusicInspired = checked,
                        playerBackground = if (checked) SharedPlayerBgStyle.APPLE_MUSIC else playerBackground,
                      )
                    }
                  }
                },
                onClick = {
                  val next = !state.appleMusicInspired
                  onUpdate {
                    copy(
                      appleMusicInspired = next,
                      playerBackground = if (next) SharedPlayerBgStyle.APPLE_MUSIC else playerBackground,
                    )
                  }
                },
              ),
            )
            if (state.appleMusicInspired) {
              add(
                SharedSettingsItem(
                  iconVector = Icons.Rounded.LinearScale,
                  title = { Text("Hide volume slider") },
                  description = { Text("Hide the volume slider on the Apple Music player") },
                  trailingContent = {
                    SharedM3Switch(state.hideVolumeSlider) { v -> onUpdate { copy(hideVolumeSlider = v) } }
                  },
                  onClick = { onUpdate { copy(hideVolumeSlider = !hideVolumeSlider) } },
                ),
              )
            }
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Gradient,
                title = { Text("Player background style") },
                description = { Text(state.playerBackground.label) },
                onClick = { showPlayerBgDialog = true },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Palette,
                title = { Text("Player button colors") },
                description = { Text(state.playerButtonsStyle.label) },
                onClick = { showButtonsStyleDialog = true },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.LinearScale,
                title = { Text("Slider style") },
                description = { Text(state.sliderStyle.label) },
                onClick = { showSliderStyleDialog = true },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Waves,
                title = { Text("Squiggly slider") },
                trailingContent = { SharedM3Switch(state.squigglySlider) { v -> onUpdate { copy(squigglySlider = v) } } },
                onClick = { onUpdate { copy(squigglySlider = !squigglySlider) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.RadioButtonChecked,
                title = { Text("Wavy play/pause") },
                trailingContent = { SharedM3Switch(state.wavyPlayPause) { v -> onUpdate { copy(wavyPlayPause = v) } } },
                onClick = { onUpdate { copy(wavyPlayPause = !wavyPlayPause) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.RoundedCorner,
                title = { Text("Thumbnail corner radius") },
                description = { Text("${state.thumbnailCornerRadiusDp.roundToInt()} dp") },
                onClick = { showCornerRadiusDialog = true },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Crop,
                title = { Text("Crop album art") },
                trailingContent = { SharedM3Switch(state.cropAlbumArt) { v -> onUpdate { copy(cropAlbumArt = v) } } },
                onClick = { onUpdate { copy(cropAlbumArt = !cropAlbumArt) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.VisibilityOff,
                title = { Text("Hide player thumbnail") },
                trailingContent = { SharedM3Switch(state.hidePlayerThumbnail) { v -> onUpdate { copy(hidePlayerThumbnail = v) } } },
                onClick = { onUpdate { copy(hidePlayerThumbnail = !hidePlayerThumbnail) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Image,
                title = { Text("Rotating thumbnail") },
                trailingContent = { SharedM3Switch(state.rotatingThumbnail) { v -> onUpdate { copy(rotatingThumbnail = v) } } },
                onClick = { onUpdate { copy(rotatingThumbnail = !rotatingThumbnail) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.PlayArrow,
                title = { Text("Show seek buttons") },
                trailingContent = { SharedM3Switch(state.showSeekButtons) { v -> onUpdate { copy(showSeekButtons = v) } } },
                onClick = { onUpdate { copy(showSeekButtons = !showSeekButtons) } },
              ),
            )
          },
        )
      }

      SharedAppearanceSection.LYRICS -> {
        SharedMaterial3SettingsGroup(
          title = "Appearance",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Lyrics,
              title = { Text("Lyrics text position") },
              description = { Text(state.lyricsPosition.label) },
              onClick = { showLyricsPosDialog = true },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.AutoAwesome,
              title = { Text("Word-by-word animation style") },
              description = { Text(state.lyricsAnimationStyle.label) },
              onClick = { showLyricsAnimDialog = true },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Gradient,
              title = { Text("Lyrics glow effect") },
              trailingContent = { SharedM3Switch(state.lyricsGlowEffect) { v -> onUpdate { copy(lyricsGlowEffect = v) } } },
              onClick = { onUpdate { copy(lyricsGlowEffect = !lyricsGlowEffect) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.WaterDrop,
              title = { Text("Apple Music lyrics blur") },
              trailingContent = { SharedM3Switch(state.appleMusicLyricsBlur) { v -> onUpdate { copy(appleMusicLyricsBlur = v) } } },
              onClick = { onUpdate { copy(appleMusicLyricsBlur = !appleMusicLyricsBlur) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.FontDownload,
              title = { Text("Lyrics text size") },
              description = {
                Column {
                  Text("${state.lyricsTextSizeSp.roundToInt()} sp")
                  Slider(
                    value = state.lyricsTextSizeSp,
                    onValueChange = { v -> onUpdate { copy(lyricsTextSizeSp = v) } },
                    valueRange = 16f..34f,
                  )
                }
              },
            ),
          ),
        )
        Spacer(Modifier.height(16.dp))
        SharedMaterial3SettingsGroup(
          title = "Behavior",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Lyrics,
              title = { Text("Click lyrics to seek") },
              description = { Text("Tap any synced line to jump to that timestamp") },
              trailingContent = { SharedM3Switch(state.lyricsClick) { v -> onUpdate { copy(lyricsClick = v) } } },
              onClick = { onUpdate { copy(lyricsClick = !lyricsClick) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Lyrics,
              title = { Text("Auto-scroll lyrics") },
              description = { Text("Keep the active line centered during playback") },
              trailingContent = { SharedM3Switch(state.lyricsScroll) { v -> onUpdate { copy(lyricsScroll = v) } } },
              onClick = { onUpdate { copy(lyricsScroll = !lyricsScroll) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Swipe,
              title = { Text("Swipe lyrics to change song") },
              trailingContent = { SharedM3Switch(state.swipeLyrics) { v -> onUpdate { copy(swipeLyrics = v) } } },
              onClick = { onUpdate { copy(swipeLyrics = !swipeLyrics) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.PlayArrow,
              title = { Text("Thumbnail play/pause") },
              trailingContent = { SharedM3Switch(state.enableLyricsThumbnailPlayPause) { v -> onUpdate { copy(enableLyricsThumbnailPlayPause = v) } } },
              onClick = { onUpdate { copy(enableLyricsThumbnailPlayPause = !enableLyricsThumbnailPlayPause) } },
            ),
          ),
        )
      }

      SharedAppearanceSection.LIBRARY -> {
        SharedMaterial3SettingsGroup(
          title = "Navigation",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Tab,
              title = { Text("Default open tab") },
              description = { Text(state.defaultOpenTab.label) },
              onClick = { showDefaultTabDialog = true },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Tab,
              title = { Text("Change default library chip") },
              description = { Text(state.defaultLibraryChip.lowercase().replaceFirstChar(Char::uppercase)) },
              onClick = { showDefaultChipDialog = true },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Group,
              title = { Text("Listen Together in top bar") },
              description = { Text("Show Listen Together quick access in navigation") },
              trailingContent = { SharedM3Switch(state.listenTogetherInTopBar) { v -> onUpdate { copy(listenTogetherInTopBar = v) } } },
              onClick = { onUpdate { copy(listenTogetherInTopBar = !listenTogetherInTopBar) } },
            ),
          ),
        )
        Spacer(Modifier.height(16.dp))
        SharedMaterial3SettingsGroup(
          title = "Layout",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.GridView,
              title = { Text("Grid cell size") },
              description = { Text(state.gridItemSize.label) },
              onClick = { showGridSizeDialog = true },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.GridView,
              title = { Text("Display density") },
              description = { Text(SharedDensityScale.fromValue(state.densityScale).label) },
              onClick = { showDensityDialog = true },
            ),
          ),
        )
        Spacer(Modifier.height(16.dp))
        SharedMaterial3SettingsGroup(
          title = "Auto playlists",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Favorite,
              title = { Text("Show liked playlist") },
              trailingContent = { SharedM3Switch(state.showLikedPlaylist) { v -> onUpdate { copy(showLikedPlaylist = v) } } },
              onClick = { onUpdate { copy(showLikedPlaylist = !showLikedPlaylist) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.OfflinePin,
              title = { Text("Show downloaded playlist") },
              trailingContent = { SharedM3Switch(state.showDownloadedPlaylist) { v -> onUpdate { copy(showDownloadedPlaylist = v) } } },
              onClick = { onUpdate { copy(showDownloadedPlaylist = !showDownloadedPlaylist) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Download,
              title = { Text("Exported") },
              trailingContent = { SharedM3Switch(state.showExportedPlaylist) { v -> onUpdate { copy(showExportedPlaylist = v) } } },
              onClick = { onUpdate { copy(showExportedPlaylist = !showExportedPlaylist) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.TrendingUp,
              title = { Text("Show top playlist") },
              trailingContent = { SharedM3Switch(state.showTopPlaylist) { v -> onUpdate { copy(showTopPlaylist = v) } } },
              onClick = { onUpdate { copy(showTopPlaylist = !showTopPlaylist) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.TrendingDown,
              title = { Text("Show bottom playlist") },
              trailingContent = { SharedM3Switch(state.showBottomPlaylist) { v -> onUpdate { copy(showBottomPlaylist = v) } } },
              onClick = { onUpdate { copy(showBottomPlaylist = !showBottomPlaylist) } },
            ),
            SharedSettingsItem(
              iconVector = Icons.Rounded.Cached,
              title = { Text("Show cached playlist") },
              trailingContent = { SharedM3Switch(state.showCachedPlaylist) { v -> onUpdate { copy(showCachedPlaylist = v) } } },
              onClick = { onUpdate { copy(showCachedPlaylist = !showCachedPlaylist) } },
            ),
          ),
        )
      }

      SharedAppearanceSection.GESTURES -> {
        SharedMaterial3SettingsGroup(
          title = "Swipes",
          items = buildList {
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Swipe,
                title = { Text("Enable swipe thumbnail") },
                trailingContent = { SharedM3Switch(state.swipeThumbnail) { v -> onUpdate { copy(swipeThumbnail = v) } } },
                onClick = { onUpdate { copy(swipeThumbnail = !swipeThumbnail) } },
              ),
            )
            if (state.swipeThumbnail) {
              add(
                SharedSettingsItem(
                  iconVector = Icons.Rounded.Tune,
                  title = { Text("Swipe sensitivity") },
                  description = { Text("${(state.swipeSensitivity * 100).roundToInt()}%") },
                  onClick = { showSensitivityDialog = true },
                ),
              )
            }
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Swipe,
                title = { Text("Swipe song to add to queue") },
                trailingContent = { SharedM3Switch(state.swipeToSong) { v -> onUpdate { copy(swipeToSong = v) } } },
                onClick = { onUpdate { copy(swipeToSong = !swipeToSong) } },
              ),
            )
            add(
              SharedSettingsItem(
                iconVector = Icons.Rounded.Swipe,
                title = { Text("Swipe song to remove") },
                trailingContent = { SharedM3Switch(state.swipeToRemoveSong) { v -> onUpdate { copy(swipeToRemoveSong = v) } } },
                onClick = { onUpdate { copy(swipeToRemoveSong = !swipeToRemoveSong) } },
              ),
            )
          },
        )
        Spacer(Modifier.height(16.dp))
        SharedMaterial3SettingsGroup(
          title = "Feedback",
          items = listOf(
            SharedSettingsItem(
              iconVector = Icons.Rounded.Vibration,
              title = { Text("Haptics") },
              description = { Text("Configure vibration and tactile feedback") },
              onClick = onNavigateHaptics,
            ),
          ),
        )
      }
    }

    Spacer(Modifier.height(bottomPadding))
  }
}

@Composable
private fun SharedPlayerLivePreviewBanner(state: SharedAppearanceState) {
  val cs = MaterialTheme.colorScheme
  val bgBrush = when (state.playerBackground) {
    SharedPlayerBgStyle.APPLE_MUSIC -> Brush.verticalGradient(listOf(cs.primary.copy(alpha = 0.52f), Color(0xFF101018)))
    SharedPlayerBgStyle.GRADIENT -> Brush.linearGradient(listOf(cs.primaryContainer, cs.surfaceContainerHigh))
    SharedPlayerBgStyle.BLUR, SharedPlayerBgStyle.LIVE_MESH -> Brush.verticalGradient(listOf(cs.secondaryContainer, cs.surfaceContainerLowest))
    SharedPlayerBgStyle.GLOW_ANIMATED -> Brush.radialGradient(listOf(cs.primary.copy(alpha = 0.4f), cs.surfaceContainerLowest))
    SharedPlayerBgStyle.LIQUID_GLASS -> Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0xFF16161E)))
    SharedPlayerBgStyle.DEFAULT -> Brush.verticalGradient(listOf(cs.surfaceContainerHigh, cs.surfaceContainer))
  }
  val tokens = LocalSharedNothingTokens.current
  val lightNothingPreview =
    LocalSharedIsNothingTheme.current &&
      !tokens.isDark &&
      state.playerBackground != SharedPlayerBgStyle.APPLE_MUSIC &&
      state.playerBackground != SharedPlayerBgStyle.LIQUID_GLASS
  val previewForeground = if (lightNothingPreview) tokens.textPrimary else Color.White
  val previewSecondary =
    if (lightNothingPreview) tokens.textSecondary else Color.White.copy(alpha = 0.78f)
  val buttonColor = when (state.playerButtonsStyle) {
    SharedPlayerButtonsStyle.DEFAULT -> cs.onSurface
    SharedPlayerButtonsStyle.PRIMARY -> cs.primary
    SharedPlayerButtonsStyle.TERTIARY -> cs.secondary
  }
  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(bgBrush)
        .padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (!state.hidePlayerThumbnail) {
        Box(
          modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(state.thumbnailCornerRadiusDp.dp))
            .background(cs.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(30.dp))
        }
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(state.currentTrackTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = previewForeground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${state.playerBackground.label} · ${if (state.appleMusicInspired) "Apple Music Inspired" else "Classic"}", style = MaterialTheme.typography.bodySmall, color = previewSecondary, maxLines = 1)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(if (state.sliderStyle == SharedSliderStyle.SLIM) 3.dp else 5.dp)
            .clip(CircleShape)
            .background(previewForeground.copy(alpha = 0.25f)),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(0.45f)
              .height(if (state.sliderStyle == SharedSliderStyle.SLIM) 3.dp else 5.dp)
              .clip(CircleShape)
              .background(buttonColor),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = buttonColor, modifier = Modifier.size(18.dp))
          Icon(Icons.Rounded.Pause, contentDescription = null, tint = buttonColor, modifier = Modifier.size(22.dp))
          Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = buttonColor, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

/**
 * Shared `ThemeScreen` extracted directly from Android `app/.../ui/settings/ThemeScreen.kt`.
 * Exact 4x2 mode grid (Nothing, Nothing Light, Follow system, Light, Dark, AMOLED, Monochrome, Monochrome OLED)
 * plus Color Palette card with Dynamic switch & `SharedHsvColorPicker`.
 */
@Composable
fun SharedThemeScreen(
  darkMode: SharedDarkMode,
  pureBlack: Boolean,
  isMonochrome: Boolean,
  isNothingTheme: Boolean,
  selectedThemeColorArgb: Int,
  onDarkModeChange: (SharedDarkMode) -> Unit,
  onPureBlackChange: (Boolean) -> Unit,
  onMonochromeChange: (Boolean) -> Unit,
  onNothingThemeChange: (Boolean) -> Unit,
  onSelectedThemeColorChange: (Int) -> Unit,
  bottomPadding: androidx.compose.ui.unit.Dp = 120.dp,
  modifier: Modifier = Modifier,
) {
  val selectedThemeColor = Color(selectedThemeColorArgb)
  val isNothing = LocalSharedIsNothingTheme.current
  val tokens = LocalSharedNothingTokens.current

  val handleColorSelection: (Color) -> Unit = { color ->
    onNothingThemeChange(false)
    onMonochromeChange(false)
    onSelectedThemeColorChange(color.toArgb())
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .then(
        if (isNothing) Modifier.background(tokens.canvas)
        else Modifier.background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f),
              MaterialTheme.colorScheme.surface,
            ),
          ),
        ),
      ),
    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    item {
      if (isNothing) {
        SharedNothingSectionHeader(
          title = "Theme Mode",
          showLiveDot = true,
          modifier = Modifier.padding(bottom = 14.dp),
        )
      } else {
        Text(
          text = "Theme Mode",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          SharedNothingThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Nothing",
            darkPreview = true,
            isSelected = isNothingTheme && darkMode != SharedDarkMode.OFF,
            onClick = {
              onNothingThemeChange(true)
              onDarkModeChange(SharedDarkMode.ON)
              onPureBlackChange(true)
              onMonochromeChange(false)
            },
          )
          SharedNothingThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Nothing Light",
            darkPreview = false,
            isSelected = isNothingTheme && darkMode == SharedDarkMode.OFF,
            onClick = {
              onNothingThemeChange(true)
              onDarkModeChange(SharedDarkMode.OFF)
              onPureBlackChange(false)
              onMonochromeChange(false)
            },
          )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Follow system",
            icon = Icons.Rounded.BrightnessAuto,
            isSelected = !isNothingTheme && darkMode == SharedDarkMode.AUTO && !isMonochrome,
            onClick = {
              onNothingThemeChange(false)
              onDarkModeChange(SharedDarkMode.AUTO)
              onPureBlackChange(false)
              onMonochromeChange(false)
            },
          )
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Light",
            icon = Icons.Rounded.LightMode,
            isSelected = !isNothingTheme && darkMode == SharedDarkMode.OFF && !isMonochrome,
            onClick = {
              onNothingThemeChange(false)
              onDarkModeChange(SharedDarkMode.OFF)
              onPureBlackChange(false)
              onMonochromeChange(false)
            },
          )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Dark",
            icon = Icons.Rounded.DarkMode,
            isSelected = !isNothingTheme && darkMode == SharedDarkMode.ON && !pureBlack && !isMonochrome,
            onClick = {
              onNothingThemeChange(false)
              onDarkModeChange(SharedDarkMode.ON)
              onPureBlackChange(false)
              onMonochromeChange(false)
            },
          )
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "AMOLED",
            icon = Icons.Rounded.Contrast,
            isSelected = !isNothingTheme && pureBlack && !isMonochrome,
            onClick = {
              onNothingThemeChange(false)
              onDarkModeChange(SharedDarkMode.ON)
              onPureBlackChange(true)
              onMonochromeChange(false)
            },
          )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Monochrome",
            icon = Icons.Rounded.Contrast,
            isSelected = !isNothingTheme && isMonochrome && !pureBlack,
            onClick = {
              onNothingThemeChange(false)
              onMonochromeChange(true)
              onPureBlackChange(false)
            },
          )
          SharedThemeModeCard(
            modifier = Modifier.weight(1f),
            title = "Monochrome OLED",
            icon = Icons.Rounded.Contrast,
            isSelected = !isNothingTheme && isMonochrome && pureBlack,
            onClick = {
              onNothingThemeChange(false)
              onDarkModeChange(SharedDarkMode.ON)
              onMonochromeChange(true)
              onPureBlackChange(true)
            },
          )
        }
      }
    }

    item {
      if (isNothing) {
        SharedNothingDottedDivider(color = tokens.border, modifier = Modifier.padding(vertical = 8.dp))
      } else {
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
        )
      }
    }

    item {
      if (isNothing) {
        SharedNothingSectionHeader(
          title = "Color Palette",
          subtitle = "LOCKED IN NOTHING",
          modifier = Modifier.padding(bottom = 14.dp),
        )
      } else {
        Text(
          text = "Color Palette",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 16.dp, start = 4.dp),
        )
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isNothing) tokens.cardRadius else 32.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (isNothing) tokens.surface1 else MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f),
        ),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(
          1.dp,
          if (isNothing) tokens.border else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
        ),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(24.dp),
          verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          if (isNothing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              Box(Modifier.size(8.dp).clip(CircleShape).background(SharedNothingRed))
              Text(
                text = "Industrial monochrome with dot-matrix typography and red accents",
                style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                color = tokens.textSecondary,
              )
            }
          }
          val isDefaultBlue = selectedThemeColor.toArgb() == SharedDefaultThemeColor.toArgb()
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { handleColorSelection(SharedDefaultThemeColor) }
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
              Box(
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isNothing) tokens.surface2 else SharedDefaultThemeColor),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Palette,
                  contentDescription = null,
                  tint = if (isNothing) tokens.textPrimary else Color(0xFF0A1D26),
                  modifier = Modifier.size(22.dp),
                )
              }
              Column {
                Text(
                  text = "Snuggle Blue (Default)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Medium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Cyan-blue accent · Album art recoloring runs independently",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (isDefaultBlue && !isNothingTheme && !isMonochrome) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
          }

          AnimatedVisibility(visible = !isNothingTheme) {
            SharedHsvColorPicker(
              initialColor = selectedThemeColor,
              onColorCommit = handleColorSelection,
            )
          }
        }
      }
    }
  }
}

data class SharedAppIconOption(
  val variant: SnuggleIconVariant,
  val title: String,
  val description: String,
)

val SharedAppIconOptions: List<SharedAppIconOption> = listOf(
  SharedAppIconOption(SnuggleIconVariant.DEFAULT, "Snuggle Light", "Default Light Liquid Glass icon"),
  SharedAppIconOption(SnuggleIconVariant.DARK_GLASS, "Snuggle Dark", "Dark Liquid Glass icon"),
  SharedAppIconOption(SnuggleIconVariant.POOKIE_PINK, "Pookie Pink", "Pink gradient S-note icon"),
  SharedAppIconOption(SnuggleIconVariant.PEARL_FROST, "Frosted Pearl", "Pearl white glass S-note icon"),
  SharedAppIconOption(SnuggleIconVariant.CYBER_TECH, "Cyber Tech", "Dark cyan neon S-note icon"),
  SharedAppIconOption(SnuggleIconVariant.SUNSET_VIBES, "Sunset", "Palm sunset S-note icon"),
  SharedAppIconOption(SnuggleIconVariant.OG_LOGO, "OG Logo", "Original orange and white Snuggle logo"),
)

/**
 * Shared `AppIconSettingsScreen` extracted directly from Android `app/.../ui/settings/AppIconSettingsScreen.kt`.
 * Preserves the exact icon shape rule:
 *   - Windows sets `circularPreview = true` (CircleShape)
 *   - Android sets `circularPreview = false` (RoundedCornerShape(12.dp))
 */
@Composable
fun SharedAppIconSettingsScreen(
  selectedVariant: SnuggleIconVariant,
  onSelectVariant: (SnuggleIconVariant) -> Unit,
  onStartCustomIcon: (() -> Unit)? = null,
  customIconDesc: String = "Use a picture from your gallery as an icon on your home screen",
  iconBitmapLoader: (SnuggleIconVariant) -> ImageBitmap?,
  circularPreview: Boolean,
  bottomPadding: androidx.compose.ui.unit.Dp = 116.dp,
  modifier: Modifier = Modifier,
) {
  val iconClip = if (circularPreview) CircleShape else RoundedCornerShape(12.dp)
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp),
  ) {
    Spacer(Modifier.height(8.dp))

    if (onStartCustomIcon != null) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStartCustomIcon)
            .padding(horizontal = 20.dp, vertical = 16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Image,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(40.dp),
          )
          Spacer(Modifier.width(20.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("Custom icon", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(customIconDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
      Spacer(Modifier.height(20.dp))
    }

    Text(
      text = "Choose your launcher icon",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(bottom = 12.dp, start = 4.dp),
    )

    Column(modifier = Modifier.fillMaxWidth()) {
      SharedAppIconOptions.forEachIndexed { index, option ->
        val isSelected = selectedVariant == option.variant
        val shape = when {
          SharedAppIconOptions.size == 1 -> RoundedCornerShape(24.dp)
          index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
          index == SharedAppIconOptions.lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
          else -> RoundedCornerShape(4.dp)
        }
        val bmp = remember(option.variant) { iconBitmapLoader(option.variant) }

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = shape,
          colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surfaceContainerHigh,
          ),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectVariant(option.variant) }
              .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier.size(40.dp).clip(iconClip),
              contentAlignment = Alignment.Center,
            ) {
              if (bmp != null) {
                Image(
                  bitmap = bmp,
                  contentDescription = option.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(iconClip),
                )
              } else {
                Box(Modifier.fillMaxSize().clip(iconClip).background(MaterialTheme.colorScheme.primary))
              }
            }
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(option.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
              Spacer(Modifier.height(2.dp))
              Text(option.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            RadioButton(selected = isSelected, onClick = { onSelectVariant(option.variant) })
          }
        }
        if (index < SharedAppIconOptions.lastIndex) {
          Spacer(Modifier.height(2.dp))
        }
      }
    }

    Spacer(Modifier.height(bottomPadding))
  }
}

/**
 * Shared `GlassEffectSettings` extracted from Android `app/.../ui/settings/GlassEffectSettings.kt`.
 */
@Composable
fun SharedGlassEffectSettingsScreen(
  globalEnabled: Boolean,
  shrinkOnScroll: Boolean,
  vibrancy: Float,
  blurRadiusDp: Float,
  lensHeight: Float,
  lensAmountDp: Float,
  chromaticAberration: Boolean,
  depthEffect: Boolean,
  surfaceOpacity: Float,
  playerEnabled: Boolean,
  miniPlayerEnabled: Boolean,
  navBarEnabled: Boolean,
  onGlobalEnabledChange: (Boolean) -> Unit,
  onShrinkOnScrollChange: (Boolean) -> Unit,
  onVibrancyChange: (Float) -> Unit,
  onBlurRadiusChange: (Float) -> Unit,
  onLensHeightChange: (Float) -> Unit,
  onLensAmountChange: (Float) -> Unit,
  onChromaticAberrationChange: (Boolean) -> Unit,
  onDepthEffectChange: (Boolean) -> Unit,
  onSurfaceOpacityChange: (Float) -> Unit,
  onPlayerEnabledChange: (Boolean) -> Unit,
  onMiniPlayerEnabledChange: (Boolean) -> Unit,
  onNavBarEnabledChange: (Boolean) -> Unit,
  bottomPadding: androidx.compose.ui.unit.Dp = 116.dp,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp),
  ) {
    Spacer(Modifier.height(12.dp))

    SharedMaterial3SettingsGroup(
      title = "Liquid Glass",
      items = listOf(
        SharedSettingsItem(
          iconVector = Icons.Rounded.WaterDrop,
          title = { Text("Enable Liquid Glass") },
          description = { Text("Real live backdrop blur, lens refraction & specular rim highlights") },
          trailingContent = { SharedM3Switch(globalEnabled, onCheckedChange = onGlobalEnabledChange) },
          onClick = { onGlobalEnabledChange(!globalEnabled) },
        ),
        SharedSettingsItem(
          iconVector = Icons.Rounded.Dock,
          title = { Text("Shrink bar on scroll") },
          description = { Text("Only active when Liquid Glass is enabled") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(shrinkOnScroll && globalEnabled, enabled = globalEnabled, onCheckedChange = onShrinkOnScrollChange) },
          onClick = { if (globalEnabled) onShrinkOnScrollChange(!shrinkOnScroll) },
        ),
      ),
    )

    Spacer(Modifier.height(16.dp))

    SharedMaterial3SettingsGroup(
      title = "Surfaces",
      items = listOf(
        SharedSettingsItem(
          title = { Text("Mini-player glass") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(miniPlayerEnabled, enabled = globalEnabled, onCheckedChange = onMiniPlayerEnabledChange) },
          onClick = { if (globalEnabled) onMiniPlayerEnabledChange(!miniPlayerEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Full player glass") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(playerEnabled, enabled = globalEnabled, onCheckedChange = onPlayerEnabledChange) },
          onClick = { if (globalEnabled) onPlayerEnabledChange(!playerEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Navigation / sidebar glass") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(navBarEnabled, enabled = globalEnabled, onCheckedChange = onNavBarEnabledChange) },
          onClick = { if (globalEnabled) onNavBarEnabledChange(!navBarEnabled) },
        ),
      ),
    )

    Spacer(Modifier.height(16.dp))

    SharedMaterial3SettingsGroup(
      title = "Optics & Refraction",
      items = listOf(
        SharedSettingsItem(
          title = { Text("Blur radius: ${blurRadiusDp.roundToInt()} dp") },
          description = { Slider(value = blurRadiusDp, onValueChange = onBlurRadiusChange, valueRange = 4f..40f, enabled = globalEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Surface opacity: ${(surfaceOpacity * 100).roundToInt()}%") },
          description = { Slider(value = surfaceOpacity, onValueChange = onSurfaceOpacityChange, valueRange = 0.2f..0.9f, enabled = globalEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Lens refraction: ${lensAmountDp.roundToInt()} dp") },
          description = { Slider(value = lensAmountDp, onValueChange = onLensAmountChange, valueRange = 0f..48f, enabled = globalEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Vibrancy: ${(vibrancy * 100).roundToInt()}%") },
          description = { Slider(value = vibrancy, onValueChange = onVibrancyChange, valueRange = 0.6f..1.8f, enabled = globalEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Lens height: ${(lensHeight * 100).roundToInt()}%") },
          description = { Slider(value = lensHeight, onValueChange = onLensHeightChange, valueRange = 0.1f..1f, enabled = globalEnabled) },
        ),
        SharedSettingsItem(
          title = { Text("Chromatic aberration") },
          description = { Text("Subtle RGB prism dispersion along curved glass edges") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(chromaticAberration, enabled = globalEnabled, onCheckedChange = onChromaticAberrationChange) },
          onClick = { if (globalEnabled) onChromaticAberrationChange(!chromaticAberration) },
        ),
        SharedSettingsItem(
          title = { Text("Depth effect") },
          description = { Text("Radial edge highlight across the glass surface") },
          enabled = globalEnabled,
          trailingContent = { SharedM3Switch(depthEffect, enabled = globalEnabled, onCheckedChange = onDepthEffectChange) },
          onClick = { if (globalEnabled) onDepthEffectChange(!depthEffect) },
        ),
      ),
    )

    Spacer(Modifier.height(bottomPadding))
  }
}

@Composable
private fun SharedM3Switch(
  checked: Boolean,
  enabled: Boolean = true,
  onCheckedChange: (Boolean) -> Unit,
) {
  Switch(
    checked = checked,
    onCheckedChange = onCheckedChange,
    enabled = enabled,
    thumbContent = {
      Icon(
        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
        contentDescription = null,
        modifier = Modifier.size(SwitchDefaults.IconSize),
      )
    },
  )
}
