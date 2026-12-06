@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.snuggle.desktop.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.ui.components.rememberMetroEqProfilePicker
import com.snuggle.desktop.ui.screens.StatsScreen
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.equalizer.SnuggleEqScreen
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.playback.LocalPlaybackController
import com.snuggle.shared.ui.settings.AiTranslationSetup
import com.snuggle.shared.ui.settings.SettingsChoice
import com.snuggle.shared.ui.settings.SettingsPageId
import com.snuggle.shared.ui.settings.SnugglePlaybackLogsScreen
import com.snuggle.shared.ui.settings.SnuggleUptimeScreen
import com.snuggle.shared.ui.wrapped.WrappedScreen
import org.koin.compose.koinInject

private fun categoryIcon(cat: DesktopSettingsCategory): ImageVector =
    when (cat) {
        DesktopSettingsCategory.ACCOUNT -> SnuggleIcons.Outlined.AccountCircle
        DesktopSettingsCategory.SNUGGLE_CONNECT -> SnuggleIcons.Outlined.Devices
        DesktopSettingsCategory.APPEARANCE -> SnuggleIcons.Outlined.Palette
        DesktopSettingsCategory.PLAYBACK_SOUND -> SnuggleIcons.Outlined.MusicNote
        DesktopSettingsCategory.AI_CONTROL -> SnuggleIcons.Outlined.AutoAwesome
        DesktopSettingsCategory.DESKTOP_SHORTCUTS -> SnuggleIcons.Outlined.Computer
        DesktopSettingsCategory.STORAGE_PRIVACY -> SnuggleIcons.Outlined.Shield
        DesktopSettingsCategory.ABOUT -> SnuggleIcons.Outlined.Info
        DesktopSettingsCategory.DEVTOOLS -> SnuggleIcons.Outlined.Adb
    }

private fun mapPageIdToDesktopCategory(page: SettingsPageId?): DesktopSettingsCategory? =
    when (page) {
        SettingsPageId.APPEARANCE, SettingsPageId.APPEARANCE_NAVIGATION,
        SettingsPageId.FONTS, SettingsPageId.PLAYER_STYLE,
        SettingsPageId.PLAYER_ARTWORK, SettingsPageId.MINI_PLAYER_STYLE,
        -> DesktopSettingsCategory.APPEARANCE

        SettingsPageId.PLAYER, SettingsPageId.PLAYER_QUEUE, SettingsPageId.EQUALIZER,
        SettingsPageId.CONTENT, SettingsPageId.CONTENT_HOME, SettingsPageId.EXTENSIONS,
        -> DesktopSettingsCategory.PLAYBACK_SOUND

        SettingsPageId.DEVICE_CONNECT -> DesktopSettingsCategory.SNUGGLE_CONNECT

        SettingsPageId.LYRICS, SettingsPageId.LYRICS_SOURCES, SettingsPageId.LYRICS_AI_TRANSLATION,
        SettingsPageId.LYRICS_AI_SETUP, SettingsPageId.LYRICS_ROMANIZATION,
        -> DesktopSettingsCategory.AI_CONTROL

        SettingsPageId.DISCORD -> DesktopSettingsCategory.DESKTOP_SHORTCUTS

        SettingsPageId.STORAGE, SettingsPageId.PRIVACY, SettingsPageId.BACKUP_RESTORE,
        SettingsPageId.HIDDEN_HOME_ITEMS, SettingsPageId.HIDDEN_LIBRARY_ITEMS,
        SettingsPageId.BLOCKED_ARTISTS, SettingsPageId.BLOCKED_SONGS,
        -> DesktopSettingsCategory.STORAGE_PRIVACY

        SettingsPageId.ABOUT, SettingsPageId.UPDATES, SettingsPageId.UPDATE_DETAILS,
        SettingsPageId.PLAYBACK_LOGS, SettingsPageId.SERVICE_UPTIME,
        -> DesktopSettingsCategory.ABOUT

        SettingsPageId.DEVTOOLS, SettingsPageId.PLAYBACK_BENCHMARK -> DesktopSettingsCategory.DEVTOOLS

        SettingsPageId.LAST_FM, SettingsPageId.LISTEN_BRAINZ -> DesktopSettingsCategory.ACCOUNT

        else -> null
    }

private fun mapPageIdToSubpage(page: SettingsPageId?): DesktopSettingsSubpage =
    when (page) {
        SettingsPageId.EQUALIZER -> DesktopSettingsSubpage.EQUALIZER
        SettingsPageId.PLAYBACK_LOGS -> DesktopSettingsSubpage.PLAYBACK_LOGS
        SettingsPageId.SERVICE_UPTIME -> DesktopSettingsSubpage.UPTIME
        SettingsPageId.DEVTOOLS -> DesktopSettingsSubpage.DEVTOOLS
        SettingsPageId.LYRICS_AI_SETUP -> DesktopSettingsSubpage.AI_SETUP
        else -> DesktopSettingsSubpage.NONE
    }

internal fun desktopSettingsSheetSurfaceColor(colorScheme: ColorScheme): Color =
    if (colorScheme.surface == Color.Black) Color(0xFF131318) else colorScheme.surface

internal fun desktopSettingsChromeColor(colorScheme: ColorScheme): Color =
    if (colorScheme.surfaceContainerLow == Color.Black) Color(0xFF0C0C10) else colorScheme.surfaceContainerLow

internal fun desktopSettingsMiniPlayerColor(colorScheme: ColorScheme): Color =
    if (colorScheme.surfaceContainerHighest == Color.Black) Color(0xFF202028) else colorScheme.surfaceContainerHighest

/**
 * In-window full-page Snuggle Musix Desktop Settings matching `D:\Snuggle-Musix-Desktop-1.0\internal\app\settingspage.go`.
 */
@Composable
fun DesktopSnuggleSettingsPage(
    initialPage: SettingsPageId?,
    colorScheme: ColorScheme,
    onConsumeInitialPage: () -> Unit,
    onBack: () -> Unit,
) {
    val settings = Settings.shared
    val includeDevtools = settings.devtoolsUnlocked
    val categories =
        remember(includeDevtools) {
            DesktopSettingsCategory.entries.filter {
                it != DesktopSettingsCategory.DEVTOOLS || includeDevtools
            }
        }

    var selectedCategory by remember {
        mutableStateOf(
            when {
                UiState.openDevtoolsSettingsRequested -> DesktopSettingsCategory.DEVTOOLS
                UiState.showAboutSettings -> DesktopSettingsCategory.ABOUT
                UiState.openPlaylistImportRequested -> DesktopSettingsCategory.SNUGGLE_CONNECT
                else -> mapPageIdToDesktopCategory(initialPage) ?: DesktopSettingsCategory.ACCOUNT
            },
        )
    }
    var activeSubpage by remember { mutableStateOf(mapPageIdToSubpage(initialPage)) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showAppLogsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(initialPage, UiState.openDevtoolsSettingsRequested, UiState.showAboutSettings, UiState.openPlaylistImportRequested) {
        when {
            UiState.openDevtoolsSettingsRequested -> {
                UiState.openDevtoolsSettingsRequested = false
                selectedCategory = DesktopSettingsCategory.DEVTOOLS
                activeSubpage = DesktopSettingsSubpage.DEVTOOLS
            }
            UiState.showAboutSettings -> {
                UiState.showAboutSettings = false
                selectedCategory = DesktopSettingsCategory.ABOUT
                activeSubpage = DesktopSettingsSubpage.NONE
            }
            UiState.openPlaylistImportRequested -> {
                UiState.openPlaylistImportRequested = false
                selectedCategory = DesktopSettingsCategory.SNUGGLE_CONNECT
                activeSubpage = DesktopSettingsSubpage.NONE
            }
            initialPage != null -> {
                mapPageIdToDesktopCategory(initialPage)?.let { selectedCategory = it }
                activeSubpage = mapPageIdToSubpage(initialPage)
                onConsumeInitialPage()
            }
        }
    }

    if (showAppLogsDialog) {
        ApplicationLogsDialog(onDismiss = { showAppLogsDialog = false })
    }

    val sheetSurface = desktopSettingsSheetSurfaceColor(colorScheme)
    val searchCircleColor =
        if (colorScheme.secondaryContainer == Color.Black) {
            Color(0xFF252236)
        } else {
            colorScheme.secondaryContainer.copy(alpha = 0.55f)
        }

    CompositionLocalProvider(LocalSettingsSearchQuery provides searchQuery) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(sheetSurface)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                            when {
                                showAppLogsDialog -> showAppLogsDialog = false
                                activeSubpage != DesktopSettingsSubpage.NONE -> activeSubpage = DesktopSettingsSubpage.NONE
                                searchQuery.isNotBlank() || searchExpanded -> {
                                    searchQuery = ""
                                    searchExpanded = false
                                }
                                else -> onBack()
                            }
                            true
                        } else {
                            false
                        }
                    },
        ) {
            // Integrated Desktop Settings topbar matching shell.go + settingspage.go settingsSearchBar
            Row(
                modifier = Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (activeSubpage != DesktopSettingsSubpage.NONE) {
                    IconButton(
                        onClick = { activeSubpage = DesktopSettingsSubpage.NONE },
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(SnuggleIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to settings")
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    val headerTitle =
                        when (activeSubpage) {
                            DesktopSettingsSubpage.NONE -> "Settings"
                            DesktopSettingsSubpage.EQUALIZER -> "Equalizer & AutoEq"
                            DesktopSettingsSubpage.STATS -> "Listening stats"
                            DesktopSettingsSubpage.WRAPPED -> "Snuggle Wrapped"
                            DesktopSettingsSubpage.PLAYBACK_LOGS -> "Playback Logs"
                            DesktopSettingsSubpage.UPTIME -> "Service Uptime"
                            DesktopSettingsSubpage.DEVTOOLS -> "Developer Options"
                            DesktopSettingsSubpage.AI_SETUP -> "AI Translation Setup"
                        }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface,
                    )
                    if (activeSubpage != DesktopSettingsSubpage.NONE) {
                        Text(
                            text = "Settings • ${selectedCategory.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (activeSubpage == DesktopSettingsSubpage.NONE) {
                    val barWidth by animateDpAsState(
                        targetValue = if (searchExpanded) 520.dp else 40.dp,
                        label = "desktopSettingsSearchWidth",
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (searchExpanded) colorScheme.surfaceContainerHigh else searchCircleColor,
                        modifier = Modifier.width(barWidth).height(40.dp),
                    ) {
                        if (!searchExpanded) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .clickable { searchExpanded = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    SnuggleIcons.Outlined.Search,
                                    contentDescription = "Search settings",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    SnuggleIcons.Outlined.Search,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search settings",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (searchQuery.isNotEmpty()) {
                                            searchQuery = ""
                                        } else {
                                            searchExpanded = false
                                        }
                                    },
                                    modifier = Modifier.size(24.dp),
                                ) {
                                    Icon(SnuggleIcons.Outlined.Close, contentDescription = "Close search", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.2f))

            if (activeSubpage != DesktopSettingsSubpage.NONE) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (activeSubpage) {
                        DesktopSettingsSubpage.EQUALIZER -> {
                            SnuggleEqScreen(
                                rememberProfilePicker = { onPicked -> rememberMetroEqProfilePicker(onPicked) },
                                isAudioProcessingAvailable = true,
                            )
                        }
                        DesktopSettingsSubpage.STATS -> StatsScreen()
                        DesktopSettingsSubpage.WRAPPED -> {
                            WrappedScreen(
                                database = koinInject<MusicDatabase>(),
                                playbackController = LocalPlaybackController.current,
                                onBack = { activeSubpage = DesktopSettingsSubpage.NONE },
                                onExport = { false },
                                exportLabel = "Save",
                                desktopLayout = true,
                                showBackButton = false,
                            )
                        }
                        DesktopSettingsSubpage.PLAYBACK_LOGS -> {
                            SnugglePlaybackLogsScreen(modifier = Modifier.fillMaxSize().padding(16.dp))
                        }
                        DesktopSettingsSubpage.UPTIME -> {
                            SnuggleUptimeScreen(modifier = Modifier.fillMaxSize().padding(16.dp))
                        }
                        DesktopSettingsSubpage.DEVTOOLS -> DevtoolsSettingsScreen(colorScheme = colorScheme)
                        DesktopSettingsSubpage.AI_SETUP -> {
                            AiTranslationSetup(
                                languageChoices =
                                    listOf(
                                        SettingsChoice("en", "English"),
                                        SettingsChoice("es", "Spanish"),
                                        SettingsChoice("fr", "French"),
                                        SettingsChoice("de", "German"),
                                        SettingsChoice("ja", "Japanese"),
                                        SettingsChoice("ko", "Korean"),
                                        SettingsChoice("hi", "Hindi"),
                                    ),
                                onDone = { activeSubpage = DesktopSettingsSubpage.NONE },
                            )
                        }
                        DesktopSettingsSubpage.NONE -> {}
                    }
                }
            } else if (searchQuery.isNotBlank()) {
                val lower = searchQuery.trim().lowercase()
                val matches =
                    remember(lower, includeDevtools) {
                        buildDesktopSearchEntries(includeDevtools).filter { entry ->
                            entry.title.lowercase().contains(lower) ||
                                entry.subtitle.lowercase().contains(lower) ||
                                entry.category.label.lowercase().contains(lower) ||
                                entry.sectionHeading.lowercase().contains(lower) ||
                                entry.keywords.any { it.contains(lower) }
                        }
                    }
                if (matches.isEmpty()) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(SnuggleIcons.Outlined.Search, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("No settings found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                        Text("Try another search.", style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Column(
                            modifier =
                                Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            matches.groupBy { it.sectionHeading }.forEach { (heading, groupEntries) ->
                                Text(
                                    text = heading.uppercase(),
                                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                                )
                                groupEntries.forEach { entry ->
                                    Surface(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(24.dp))
                                                .clickable {
                                                    selectedCategory = entry.category
                                                    searchQuery = ""
                                                    searchExpanded = false
                                                },
                                        shape = RoundedCornerShape(24.dp),
                                        color = colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.24f)),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(30.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(categoryIcon(entry.category), contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(17.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                                Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                            }
                                            Icon(SnuggleIcons.Outlined.ChevronRight, contentDescription = null, tint = colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val wideLayout = maxWidth >= 760.dp
                    if (wideLayout) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier =
                                    Modifier
                                        .width(236.dp)
                                        .fillMaxHeight()
                                        .background(colorScheme.surfaceContainerLow)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                categories.forEach { category ->
                                    val selected = selectedCategory == category
                                    val bg = if (selected) colorScheme.secondaryContainer else Color.Transparent
                                    val fg = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
                                    Row(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(46.dp)
                                                .clip(CircleShape)
                                                .background(bg)
                                                .clickable { selectedCategory = category }
                                                .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon(category),
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.width(1.dp).fillMaxHeight().background(colorScheme.outlineVariant.copy(alpha = 0.2f)),
                            )
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                contentAlignment = Alignment.TopStart,
                            ) {
                                DesktopCategoryContent(
                                    category = selectedCategory,
                                    colorScheme = colorScheme,
                                    onOpenSubpage = { activeSubpage = it },
                                    onOpenAppLogs = { showAppLogsDialog = true },
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                categories.forEach { category ->
                                    val selected = selectedCategory == category
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) colorScheme.secondaryContainer else Color.Transparent,
                                        modifier =
                                            Modifier
                                                .height(36.dp)
                                                .clip(CircleShape)
                                                .clickable { selectedCategory = category },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                categoryIcon(category),
                                                contentDescription = null,
                                                tint = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                category.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.2f))
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                DesktopCategoryContent(
                                    category = selectedCategory,
                                    colorScheme = colorScheme,
                                    onOpenSubpage = { activeSubpage = it },
                                    onOpenAppLogs = { showAppLogsDialog = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopCategoryContent(
    category: DesktopSettingsCategory,
    colorScheme: ColorScheme,
    onOpenSubpage: (DesktopSettingsSubpage) -> Unit,
    onOpenAppLogs: () -> Unit,
) {
    val scrollState = rememberScrollState()
    AnimatedContent(targetState = category, label = "desktopSettingsCategory") { current ->
        Column(
            modifier =
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = current.label,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = current.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            when (current) {
                DesktopSettingsCategory.ACCOUNT -> DesktopAccountSection(colorScheme)
                DesktopSettingsCategory.SNUGGLE_CONNECT -> DesktopSnuggleConnectSection(colorScheme)
                DesktopSettingsCategory.APPEARANCE -> DesktopAppearanceSection(colorScheme)
                DesktopSettingsCategory.PLAYBACK_SOUND ->
                    DesktopPlaybackSoundSection(
                        colorScheme = colorScheme,
                        onOpenFullEqualizer = { onOpenSubpage(DesktopSettingsSubpage.EQUALIZER) },
                    )
                DesktopSettingsCategory.AI_CONTROL ->
                    DesktopAiSection(
                        colorScheme = colorScheme,
                        onOpenQuickSetup = { onOpenSubpage(DesktopSettingsSubpage.AI_SETUP) },
                    )
                DesktopSettingsCategory.DESKTOP_SHORTCUTS -> DesktopBehaviorAndShortcutsSection(colorScheme)
                DesktopSettingsCategory.STORAGE_PRIVACY ->
                    DesktopStoragePrivacySection(
                        colorScheme = colorScheme,
                        onOpenStats = { onOpenSubpage(DesktopSettingsSubpage.STATS) },
                        onOpenWrapped = { onOpenSubpage(DesktopSettingsSubpage.WRAPPED) },
                    )
                DesktopSettingsCategory.ABOUT ->
                    DesktopAboutSection(
                        colorScheme = colorScheme,
                        onOpenPlaybackLogs = { onOpenSubpage(DesktopSettingsSubpage.PLAYBACK_LOGS) },
                        onOpenAppLogs = onOpenAppLogs,
                        onOpenUptime = { onOpenSubpage(DesktopSettingsSubpage.UPTIME) },
                        onOpenDevtools = { onOpenSubpage(DesktopSettingsSubpage.DEVTOOLS) },
                    )
                DesktopSettingsCategory.DEVTOOLS -> DevtoolsSettingsScreen(colorScheme = colorScheme)
            }
        }
    }
}
