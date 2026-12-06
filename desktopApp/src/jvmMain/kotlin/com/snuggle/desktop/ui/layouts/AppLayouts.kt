/*
 * Snuggle Musix
 * Developed by Abberant
 *
 * Based on Metrolist Project (C) 2026 — Licensed under GPL-3.0 | See git history for contributors
 */

@file:OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.ui.ExperimentalComposeUiApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.snuggle.desktop.ui.layouts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.snuggle.desktop.ui.components.DesktopReferenceMiniPlayer
import com.snuggle.desktop.ui.components.LocalCaptionBarInsets
import com.snuggle.desktop.ui.screens.settings.desktopSettingsChromeColor
import com.snuggle.desktop.ui.screens.settings.desktopSettingsMiniPlayerColor
import com.snuggle.desktop.ui.screens.settings.desktopSettingsSheetSurfaceColor
import com.snuggle.desktop.utils.WindowDragHandle
import com.snuggle.shared.generated.resources.settings
import com.snuggle.shared.utils.OsUtil
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDragHandle
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.snuggle.desktop.state.app.DesktopNavigation
import com.snuggle.desktop.state.app.UiState
import com.snuggle.desktop.state.content.HomeState
import com.snuggle.desktop.state.content.LibraryContentState
import com.snuggle.desktop.state.content.LibraryState
import com.snuggle.desktop.state.content.SearchState
import com.snuggle.desktop.state.playback.PlayerState
import com.snuggle.desktop.ui.components.AddToPlaylistDialog
import com.snuggle.desktop.ui.components.CustomTitleBar
import com.snuggle.desktop.ui.components.DesktopLyricsContent
import com.snuggle.desktop.ui.components.DesktopPlayerVisibility
import com.snuggle.desktop.ui.components.DesktopQueueContent
import com.snuggle.desktop.ui.components.DeviceConnectModalSideSheet
import com.snuggle.desktop.ui.components.DeviceConnectSideSheet
import com.snuggle.desktop.ui.components.LyricsDrawer
import com.snuggle.desktop.ui.components.PersistentPlayerDrawer
import com.snuggle.desktop.ui.components.StandardBottomPlayer
import com.snuggle.desktop.ui.components.TopBarWithPlayer
import com.snuggle.desktop.ui.components.VideoMiniViewer
import com.snuggle.desktop.ui.components.deviceConnectSideSheetWidth
import com.snuggle.desktop.window.DesktopWindowScope
import com.snuggle.shared.generated.resources.Res
import com.snuggle.shared.generated.resources.close
import com.snuggle.shared.generated.resources.desktop_navigation_together
import com.snuggle.shared.generated.resources.done
import com.snuggle.shared.generated.resources.edit_sidebar
import com.snuggle.shared.generated.resources.filter_library
import com.snuggle.shared.generated.resources.home
import com.snuggle.shared.generated.resources.menu_history
import com.snuggle.shared.generated.resources.statistics
import com.snuggle.shared.settings.NavItem
import com.snuggle.shared.settings.NavigationId
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.settings.defaultOpenTabRoot
import com.snuggle.shared.settings.desktopDefaultOpenTab
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.navigation.AdaptiveFormFactor
import com.snuggle.shared.ui.navigation.AdaptiveLayout
import com.snuggle.shared.ui.navigation.AdaptiveNavigationItem
import com.snuggle.shared.ui.navigation.AdaptiveNavigationScaffold
import com.snuggle.shared.ui.navigation.AdaptiveWidthBreakpoint
import com.snuggle.shared.ui.navigation.LocalNavigator
import com.snuggle.shared.ui.navigation.Screen
import com.snuggle.shared.ui.navigation.currentAdaptiveLayout
import com.snuggle.shared.ui.navigation.isNavigationBar
import com.snuggle.shared.ui.navigation.navigationId
import com.snuggle.shared.ui.navigation.screenForNavigationId
import org.jetbrains.compose.resources.stringResource
import java.awt.Cursor

data class LayoutState(
    val searchText: String,
    val onSearchChange: (String) -> Unit,
    val isSearchFocused: Boolean,
    val onSearchFocusChange: (Boolean) -> Unit,
    val selectedNavIndex: Int,
)

private var searchText by mutableStateOf("")
private var isSearchFocused by mutableStateOf(false)
private var selectedNavId by
    mutableStateOf(
        if (defaultOpenTabRoot(Settings.shared.desktopDefaultOpenTab()) == "LIBRARY") NavigationId.LIBRARY else NavigationId.HOME,
    )
private var isSidebarExpanded by mutableStateOf(false)

private fun currentSelectedNavIndex(
    visibleItems: List<NavItem>,
    navigationId: String?,
): Int = visibleItems.indexOfFirst { it.id == navigationId }.coerceAtLeast(0)

private fun refreshActionFor(route: Screen): (() -> Unit)? =
    when (route) {
        Screen.Home -> {
            HomeState::refresh
        }

        Screen.Library -> {
            { LibraryContentState.fetchLibraryData(force = true) }
        }

        Screen.History,
        Screen.Statistics,
        -> {
            { LayoutUtils.refreshCurrentPage(route) }
        }

        else -> {
            null
        }
    }

private fun navIcons(navId: String): Pair<ImageVector, ImageVector> =
    when (navId) {
        NavigationId.HOME -> SnuggleIcons.Outlined.Home to SnuggleIcons.Default.Home
        NavigationId.LIBRARY -> SnuggleIcons.Outlined.LibraryMusic to SnuggleIcons.Default.LibraryMusic
        NavigationId.HISTORY -> SnuggleIcons.Outlined.MusicHistory to SnuggleIcons.Filled.MusicHistory
        NavigationId.STATISTICS -> SnuggleIcons.Outlined.SsidChart to SnuggleIcons.Filled.SsidChart
        NavigationId.LISTEN_TOGETHER -> SnuggleIcons.Outlined.Group to SnuggleIcons.Filled.Groups
        else -> SnuggleIcons.Default.QuestionMark to SnuggleIcons.Default.QuestionMark
    }

internal fun reorderSidebarNavItems(
    items: List<NavItem>,
    orderedIds: List<String>,
): List<NavItem> {
    val ids = orderedIds.toSet()
    val reordered = orderedIds.mapNotNull { id -> items.firstOrNull { it.id == id } }.iterator()
    return items.map { item ->
        if (item.id in ids && reordered.hasNext()) reordered.next() else item
    }
}

@Composable
private fun DesktopNavigationScaffold(
    layoutState: LayoutState,
    adaptiveLayout: AdaptiveLayout,
    colorScheme: ColorScheme,
    onLibraryReselect: () -> Unit,
    selectedKeyOverride: String? = selectedNavId,
    railContainerColor: Color = colorScheme.surfaceContainer,
    navigationFooter: (@Composable (isExpanded: Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable (isNavigationRail: Boolean) -> Unit,
) {
    val isNavigationRail = !adaptiveLayout.navigationSuiteType.isNavigationBar
    val allItems =
        LibraryState.sidebarNavItems.mapNotNull { item ->
            if (item.id == NavigationId.LISTEN_TOGETHER && !Settings.shared.listenTogetherEnabled) return@mapNotNull null
            val icons = navIcons(item.id)
            val labelResource =
                when (item.id) {
                    NavigationId.HOME -> Res.string.home
                    NavigationId.LIBRARY -> Res.string.filter_library
                    NavigationId.HISTORY -> Res.string.menu_history
                    NavigationId.STATISTICS -> Res.string.statistics
                    NavigationId.LISTEN_TOGETHER -> Res.string.desktop_navigation_together
                    else -> return@mapNotNull null
                }
            AdaptiveNavigationItem(
                key = item.id,
                label = stringResource(labelResource),
                icon = icons.first,
                selectedIcon = icons.second,
                visible = item.visible,
            )
        }

    AdaptiveNavigationScaffold(
        layout = adaptiveLayout,
        items = allItems,
        selectedKey = selectedKeyOverride,
        onSelect = { id ->
            val destination = screenForNavigationId(id) ?: return@AdaptiveNavigationScaffold
            val reselectLibrary =
                destination == Screen.Library && DesktopNavigation.navigator.state.topLevelRoute == Screen.Library
            selectedNavId = id
            searchText = ""
            DesktopNavigation.navigate(destination)
            if (reselectLibrary) onLibraryReselect()
        },
        modifier = modifier.fillMaxSize(),
        navigationSuiteColors =
            NavigationSuiteDefaults.colors(
                wideNavigationRailColors =
                    WideNavigationRailDefaults.colors(
                        containerColor = railContainerColor,
                    ),
            ),
        containerColor = colorScheme.background,
        itemModifier = {
            if (isNavigationRail) {
                Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            } else {
                Modifier
            }
        },
        isSidebarExpanded = isSidebarExpanded || LibraryState.isEditingSidebar,
        isSidebarExpandable = true,
        onToggleSidebar = {
            if (LibraryState.isEditingSidebar) {
                LibraryState.isEditingSidebar = false
            }
            isSidebarExpanded = !isSidebarExpanded
        },
        navigationHeader = { type ->
            if (type == NavigationSuiteType.WideNavigationRailExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            if (LibraryState.isEditingSidebar) {
                                LibraryState.isEditingSidebar = false
                            }
                            isSidebarExpanded = false
                        },
                        modifier = Modifier.size(48.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = SnuggleIcons.AutoMirrored.Filled.MenuOpen,
                            contentDescription = stringResource(Res.string.close),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    IconButton(
                        onClick = { LibraryState.isEditingSidebar = !LibraryState.isEditingSidebar },
                        modifier = Modifier.size(36.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = if (LibraryState.isEditingSidebar) SnuggleIcons.Default.Check else SnuggleIcons.Default.Edit,
                            contentDescription =
                                stringResource(
                                    if (LibraryState.isEditingSidebar) Res.string.done else Res.string.edit_sidebar,
                                ),
                            tint = if (LibraryState.isEditingSidebar) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = {
                            LibraryState.isEditingSidebar = !LibraryState.isEditingSidebar
                            if (LibraryState.isEditingSidebar) {
                                isSidebarExpanded = true
                            }
                        },
                        modifier = Modifier.size(36.dp),
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            imageVector = if (LibraryState.isEditingSidebar) SnuggleIcons.Default.Check else SnuggleIcons.Default.Edit,
                            contentDescription =
                                stringResource(
                                    if (LibraryState.isEditingSidebar) Res.string.done else Res.string.edit_sidebar,
                                ),
                            tint = if (LibraryState.isEditingSidebar) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
        isEditing = LibraryState.isEditingSidebar,
        onReorderFinished = { order ->
            LibraryState.saveSidebarNavItems(reorderSidebarNavItems(LibraryState.sidebarNavItems, order))
        },
        onToggleVisibility = { id ->
            val newList =
                LibraryState.sidebarNavItems.map {
                    if (it.id == id) it.copy(visible = !it.visible) else it
                }
            LibraryState.saveSidebarNavItems(newList)
        },
        navigationFooter = navigationFooter,
    ) {
        content(isNavigationRail)
    }
}

@Composable
fun DesktopWindowScope.ExpressLayout(
    onMaximized: () -> Unit,
    toggleWindowFullscreen: () -> Unit,
    requestBackgroundFocus: () -> Unit,
) {
    AdaptiveDesktopLayout(
        onMaximized = onMaximized,
        toggleWindowFullscreen = toggleWindowFullscreen,
        requestBackgroundFocus = requestBackgroundFocus,
        playerInTopBar = false,
    )
}

@Composable
fun DesktopWindowScope.FocusedLayout(
    onMaximized: () -> Unit,
    toggleWindowFullscreen: () -> Unit,
    requestBackgroundFocus: () -> Unit,
) {
    AdaptiveDesktopLayout(
        onMaximized = onMaximized,
        toggleWindowFullscreen = toggleWindowFullscreen,
        requestBackgroundFocus = requestBackgroundFocus,
        playerInTopBar = true,
    )
}

@Composable
private fun DesktopWindowScope.AdaptiveDesktopLayout(
    onMaximized: () -> Unit,
    toggleWindowFullscreen: () -> Unit,
    requestBackgroundFocus: () -> Unit,
    playerInTopBar: Boolean,
) {
    val colorScheme = MaterialTheme.colorScheme
    val visibleItems by LayoutUtils.rememberVisibleNavItems()
    val navigator = LocalNavigator.current
    val libraryGridState = rememberLazyGridState()
    var activeLibraryGridState by remember { mutableStateOf(libraryGridState) }
    val route = navigator.state.currentRoute
    val routeNavigationId = route.navigationId
    val currentNavIndex = currentSelectedNavIndex(visibleItems, routeNavigationId ?: selectedNavId)
    val currentTitle by LayoutUtils.rememberCurrentTitle(route, visibleItems, currentNavIndex)
    val adaptiveLayout = currentAdaptiveLayout(AdaptiveFormFactor.DESKTOP, Settings.shared.forceBottomNavBar)

    LaunchedEffect(route) {
        routeNavigationId?.let { selectedNavId = it }
        if ((routeNavigationId != null) && (route != Screen.Search)) searchText = ""
    }

    val isSettingsRoute = route == Screen.Settings || route is Screen.SettingsPage
    val useSettingsDesktopShell = isSettingsRoute && !adaptiveLayout.navigationSuiteType.isNavigationBar
    SideEffect {
        UiState.isSettingsScreenActive = useSettingsDesktopShell
    }
    DisposableEffect(Unit) {
        onDispose { UiState.isSettingsScreenActive = false }
    }

    val layoutState =
        LayoutState(
            searchText = searchText,
            onSearchChange = { value ->
                searchText = value
                SearchState.onQueryChange(value)
                if (value.isNotEmpty() && navigator.state.currentRoute != Screen.Search) {
                    navigator.navigate(Screen.Search)
                }
            },
            isSearchFocused = isSearchFocused,
            onSearchFocusChange = {
                isSearchFocused = it
                UiState.isSearchFocused = it
            },
            selectedNavIndex = currentNavIndex,
        )

    val settingsShellChromeColor = desktopSettingsChromeColor(colorScheme)
    val settingsSheetColor = desktopSettingsSheetSurfaceColor(colorScheme)
    val settingsMiniPlayerColor = desktopSettingsMiniPlayerColor(colorScheme)

    val railFooter: @Composable (Boolean) -> Unit = { isExpanded ->
        val settingsSelected = isSettingsRoute
        val pillBg = if (settingsSelected) colorScheme.secondaryContainer else Color.Transparent
        val iconFg = if (settingsSelected) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant
        val textFg = if (settingsSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant
        if (isExpanded) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(pillBg)
                            .clickable {
                                searchText = ""
                                DesktopNavigation.openSettings()
                            }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = if (settingsSelected) SnuggleIcons.Default.Settings else SnuggleIcons.Outlined.Settings,
                        contentDescription = stringResource(Res.string.settings),
                        tint = iconFg,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(Res.string.settings),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (settingsSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (settingsSelected) colorScheme.onSecondaryContainer else textFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            searchText = ""
                            DesktopNavigation.openSettings()
                        }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .width(56.dp)
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(pillBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (settingsSelected) SnuggleIcons.Default.Settings else SnuggleIcons.Outlined.Settings,
                        contentDescription = stringResource(Res.string.settings),
                        tint = iconFg,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = stringResource(Res.string.settings),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (settingsSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (useSettingsDesktopShell) {
        DesktopNavigationScaffold(
            layoutState = layoutState,
            adaptiveLayout = adaptiveLayout,
            colorScheme = colorScheme,
            onLibraryReselect = { activeLibraryGridState.requestScrollToItem(0) },
            selectedKeyOverride = null,
            railContainerColor = settingsShellChromeColor,
            navigationFooter = railFooter,
            modifier = Modifier.fillMaxSize().background(settingsShellChromeColor),
        ) { _ ->
            Row(modifier = Modifier.fillMaxSize().background(settingsShellChromeColor)) {
                Box(
                    modifier =
                        Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colorScheme.outlineVariant.copy(alpha = 0.28f)),
                )
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Slim top strip housing native window controls without global search/navigation chrome
                    val captionStripContent: @Composable () -> Unit = {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .background(settingsShellChromeColor)
                                    .windowInsetsPadding(LocalCaptionBarInsets.current.only(WindowInsetsSides.Right))
                                    .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    if (!OsUtil.isMac && !Settings.shared.enableSystemWindowFrame) {
                        if (OsUtil.isLinux) {
                            WindowDragHandle(
                                isMaximized = UiState.isMaximized,
                                onRestoreFromMaximized = onMaximized,
                                content = captionStripContent,
                            )
                        } else {
                            captionStripContent()
                        }
                    } else if (OsUtil.isMac && !Settings.shared.enableSystemWindowFrame) {
                        Spacer(Modifier.height(if (UiState.isNativeFullscreen) 8.dp else 28.dp))
                    } else {
                        Spacer(Modifier.height(8.dp))
                    }

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(end = 8.dp, bottom = 8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(24.dp),
                            color = settingsSheetColor,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.22f)),
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                MainLayoutContent(
                                    layoutState = layoutState,
                                    colorScheme = colorScheme,
                                    route = route,
                                    libraryGridState = libraryGridState,
                                    onLibraryScrollStateChange = { activeLibraryGridState = it },
                                    wrapContentInSurface = false,
                                    outerPadding = 0.dp,
                                    outerBackground = settingsSheetColor,
                                )

                                if (PlayerState.currentTrack != null) {
                                    DesktopPlayerVisibility(visible = !PlayerState.isExpanded) {
                                        DesktopReferenceMiniPlayer(
                                            colorScheme = colorScheme,
                                            containerColor = settingsMiniPlayerColor,
                                            toggleWindowFullscreen = toggleWindowFullscreen,
                                        )
                                    }
                                }

                                AddToPlaylistDialog()
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            if (playerInTopBar) {
                TopBarWithPlayer(
                    colorScheme = colorScheme,
                    searchText = layoutState.searchText,
                    onSearchChange = layoutState.onSearchChange,
                    onSearchFocusChange = layoutState.onSearchFocusChange,
                    onMaximized = onMaximized,
                    toggleWindowFullscreen = toggleWindowFullscreen,
                    showSearchInTopBar = true,
                    onRefresh = refreshActionFor(route),
                    canGoBack = navigator.canGoBack,
                    canGoForward = navigator.canGoForward,
                    onBack = { navigator.goBack() },
                    onForward = { navigator.goForward() },
                )
            } else {
                CustomTitleBar(
                    requestBackgroundFocus = requestBackgroundFocus,
                    title = currentTitle,
                    colorScheme = colorScheme,
                    searchText = layoutState.searchText,
                    onSearchChange = layoutState.onSearchChange,
                    onSearchFocusChange = layoutState.onSearchFocusChange,
                    onMaximize = onMaximized,
                    selectedNavIndex = layoutState.selectedNavIndex,
                    hideSearch = adaptiveLayout.widthBreakpoint < AdaptiveWidthBreakpoint.MEDIUM,
                    onRefresh = refreshActionFor(route),
                    canGoBack = navigator.canGoBack,
                    canGoForward = navigator.canGoForward,
                    onBack = { navigator.goBack() },
                    onForward = { navigator.goForward() },
                )
            }

            DesktopNavigationScaffold(
                layoutState = layoutState,
                adaptiveLayout = adaptiveLayout,
                colorScheme = colorScheme,
                onLibraryReselect = { activeLibraryGridState.requestScrollToItem(0) },
                navigationFooter = railFooter,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { _ ->
                Column(Modifier.fillMaxSize()) {
                    MainLayoutContent(
                        layoutState = layoutState,
                        colorScheme = colorScheme,
                        route = route,
                        libraryGridState = libraryGridState,
                        onLibraryScrollStateChange = { activeLibraryGridState = it },
                    )

                    AddToPlaylistDialog()
                }
            }

            if (!playerInTopBar && PlayerState.currentTrack != null) {
                DesktopPlayerVisibility(visible = !PlayerState.isExpanded) {
                    StandardBottomPlayer(colorScheme, toggleWindowFullscreen)
                }
            }
        }
    }
}

@Composable
private fun PaneResizeHandle(
    onDrag: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val resizeCursor = remember { PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)) }

    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .width(12.dp)
                .pointerHoverIcon(resizeCursor)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onDoubleClick = onReset,
                    onClick = {},
                ).draggable(
                    orientation = Orientation.Horizontal,
                    interactionSource = interactionSource,
                    state = rememberDraggableState { delta -> onDrag(delta) },
                ),
        contentAlignment = Alignment.Center,
    ) {
        VerticalDragHandle(
            interactionSource = interactionSource,
        )
    }
}

@Composable
private fun ColumnScope.MainLayoutContent(
    layoutState: LayoutState,
    colorScheme: ColorScheme,
    route: Screen,
    libraryGridState: LazyGridState,
    onLibraryScrollStateChange: (LazyGridState) -> Unit,
    wrapContentInSurface: Boolean = true,
    outerPadding: Dp = 8.dp,
    outerBackground: Color = colorScheme.surfaceContainer,
) {
    BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize()) {
        val availableSupportingWidth = (maxWidth - LayoutConstants.MinimumPrimaryPaneWidth).coerceAtLeast(0.dp)
        val playerDrawersOverlayContent = availableSupportingWidth < 280.dp
        val overlayWidth = maxWidth
        val deviceConnectWidth = deviceConnectSideSheetWidth(maxWidth)
        val deviceConnectOverlaysContent = maxWidth - deviceConnectWidth < LayoutConstants.MinimumPrimaryPaneWidth

        SideEffect {
            if (!PlayerState.isExpanded) {
                UiState.playerPanels.canShowBoth = availableSupportingWidth >= 560.dp
            }
            UiState.isDeviceConnectPanelModal = deviceConnectOverlaysContent
        }

        val isQueueOpen = UiState.showPersistentPlayerDrawer && PlayerState.currentTrack != null
        val isLyricsOpen = UiState.showLyricsDrawer && PlayerState.currentTrack != null
        val density = LocalDensity.current

        var queuePaneWidth by remember { mutableStateOf(360.dp) }
        var lyricsPaneWidth by remember { mutableStateOf(360.dp) }

        val maxQueueWidth =
            if (isQueueOpen && isLyricsOpen) {
                (availableSupportingWidth - lyricsPaneWidth).coerceAtLeast(280.dp)
            } else {
                availableSupportingWidth.coerceAtLeast(280.dp)
            }
        val maxLyricsWidth =
            if (isQueueOpen && isLyricsOpen) {
                (availableSupportingWidth - queuePaneWidth).coerceAtLeast(280.dp)
            } else {
                availableSupportingWidth.coerceAtLeast(280.dp)
            }

        Box(Modifier.fillMaxSize()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(outerBackground)
                        .padding(outerPadding),
            ) {
                if (wrapContentInSurface) {
                    StandardContentSurface(
                        route = route,
                        layoutState = layoutState,
                        colorScheme = colorScheme,
                        libraryGridState = libraryGridState,
                        onLibraryScrollStateChange = onLibraryScrollStateChange,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AppContentHost(
                            route = route,
                            onSearchChange = layoutState.onSearchChange,
                            colorScheme = colorScheme,
                            libraryGridState = libraryGridState,
                            onLibraryScrollStateChange = onLibraryScrollStateChange,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                if (!playerDrawersOverlayContent) {
                    AnimatedVisibility(
                        visible = isQueueOpen,
                        enter =
                            expandHorizontally(
                                expandFrom = Alignment.End,
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                            ) + fadeIn(animationSpec = tween(200)),
                        exit =
                            shrinkHorizontally(
                                shrinkTowards = Alignment.End,
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                            ) + fadeOut(animationSpec = tween(150)),
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            PaneResizeHandle(
                                onDrag = { deltaPx ->
                                    val deltaDp = with(density) { -deltaPx.toDp() }
                                    queuePaneWidth = (queuePaneWidth + deltaDp).coerceIn(280.dp, maxQueueWidth)
                                },
                                onReset = { queuePaneWidth = 360.dp },
                            )
                            DesktopQueueContent(
                                onDismiss = { UiState.showPersistentPlayerDrawer = false },
                                colorScheme = colorScheme,
                                modifier =
                                    Modifier
                                        .width(
                                            queuePaneWidth.coerceIn(280.dp, maxQueueWidth),
                                        ).fillMaxHeight(),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isLyricsOpen,
                        enter =
                            expandHorizontally(
                                expandFrom = Alignment.End,
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                            ) + fadeIn(animationSpec = tween(200)),
                        exit =
                            shrinkHorizontally(
                                shrinkTowards = Alignment.End,
                                animationSpec =
                                    spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                            ) + fadeOut(animationSpec = tween(150)),
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            PaneResizeHandle(
                                onDrag = { deltaPx ->
                                    val deltaDp = with(density) { -deltaPx.toDp() }
                                    lyricsPaneWidth = (lyricsPaneWidth + deltaDp).coerceIn(280.dp, maxLyricsWidth)
                                },
                                onReset = { lyricsPaneWidth = 360.dp },
                            )
                            DesktopLyricsContent(
                                onClose = { UiState.showLyricsDrawer = false },
                                colorScheme = colorScheme,
                                modifier =
                                    Modifier
                                        .width(
                                            lyricsPaneWidth.coerceIn(280.dp, maxLyricsWidth),
                                        ).fillMaxHeight(),
                                isVisible = !PlayerState.isExpanded && !UiState.videoFullscreenObscuresPlayer,
                            )
                        }
                    }
                }

                if (!deviceConnectOverlaysContent) {
                    DeviceConnectSideSheet(panelWidth = deviceConnectWidth)
                }
            }

            if (playerDrawersOverlayContent) {
                Row(Modifier.align(Alignment.CenterEnd).fillMaxHeight()) {
                    PersistentPlayerDrawer(colorScheme = colorScheme, availableWidth = overlayWidth)
                    LyricsDrawer(colorScheme = colorScheme, availableWidth = overlayWidth)
                }
            }

            if (deviceConnectOverlaysContent) {
                DeviceConnectModalSideSheet(panelWidth = deviceConnectWidth)
            }
        }
    }
}

@Composable
private fun StandardContentSurface(
    route: Screen,
    layoutState: LayoutState,
    colorScheme: ColorScheme,
    libraryGridState: LazyGridState,
    onLibraryScrollStateChange: (LazyGridState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AppContentHost(
                route = route,
                onSearchChange = layoutState.onSearchChange,
                colorScheme = colorScheme,
                libraryGridState = libraryGridState,
                onLibraryScrollStateChange = onLibraryScrollStateChange,
                modifier = Modifier.fillMaxSize(),
            )
            VideoMiniViewer(
                colorScheme = colorScheme,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp),
            )
        }
    }
}
