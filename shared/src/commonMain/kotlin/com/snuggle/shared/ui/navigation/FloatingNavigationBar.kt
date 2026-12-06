@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.shared.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import com.snuggle.shared.ui.glass.GlassComponent
import com.snuggle.shared.ui.glass.LocalGlassEffectConfig
import com.snuggle.shared.ui.glass.rememberGlassInteraction
import com.snuggle.shared.ui.glass.snuggleGlassSurfaceDeformation
import com.snuggle.shared.ui.glass.snuggleLiquidGlass
import com.snuggle.shared.ui.navigation.floatingtabbar.FloatingTabBar
import com.snuggle.shared.ui.navigation.floatingtabbar.FloatingTabBarDefaults
import com.snuggle.shared.ui.navigation.floatingtabbar.FloatingTabBarScrollConnection
import com.snuggle.shared.ui.player.SnuggleFloatingMiniPlayer
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.ui.components.focusOutline
import com.snuggle.shared.ui.icons.SnuggleIcons

val LocalFloatingNavBar = compositionLocalOf { false }

private val FloatingBarHeight = 64.dp
private val FloatingItemHeight = 48.dp
private val FloatingBarShadow = 6.dp

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun <T> FloatingNavigation(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    navigationVisible: Boolean,
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    onBarHeightChanged: (Dp) -> Unit,
    onVoiceClick: (() -> Unit)? = null,
    scrollConnection: FloatingTabBarScrollConnection? = null,
    showPlayerAccessory: Boolean = false,
    onAccessoryClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = navigationVisible,
        modifier = modifier,
        enter =
            expandVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                expandFrom = Alignment.Bottom,
            ),
        exit =
            shrinkVertically(
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 700f),
                shrinkTowards = Alignment.Bottom,
            ),
    ) {
        val glassConfig = LocalGlassEffectConfig.current
        if (glassConfig.isEnabledFor(GlassComponent.NAV_BAR) && scrollConnection != null) {
            SnuggleLiquidFloatingNavBar(
                items = items,
                selectedKey = selectedKey,
                onSelect = onSelect,
                separateKey = separateKey,
                scrollConnection = scrollConnection,
                showPlayerAccessory = showPlayerAccessory,
                onAccessoryClick = onAccessoryClick,
                onVoiceClick = onVoiceClick,
                modifier =
                    Modifier.onSizeChanged { size ->
                        onBarHeightChanged(with(density) { size.height.toDp() })
                    },
            )
        } else {
            FloatingNavigationBar(
                items = items,
                selectedKey = selectedKey,
                onSelect = onSelect,
                separateKey = separateKey,
                itemModifier = itemModifier,
                onVoiceClick = onVoiceClick,
                modifier =
                    Modifier.onSizeChanged { size ->
                        onBarHeightChanged(with(density) { size.height.toDp() })
                    },
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun <T> SnuggleLiquidFloatingNavBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    separateKey: T?,
    scrollConnection: FloatingTabBarScrollConnection,
    showPlayerAccessory: Boolean,
    onAccessoryClick: () -> Unit,
    onVoiceClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val glassConfig = LocalGlassEffectConfig.current
    val pillItems = items.filter { it.key != separateKey }
    val separateItem = items.firstOrNull { it.key == separateKey }

    val adaptiveTextColor =
        if (glassConfig.textColor.isSpecified) {
            glassConfig.textColor
        } else if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
            Color.Black
        } else {
            Color.White
        }
    val selectedContentColor = adaptiveTextColor
    val unselectedContentColor = adaptiveTextColor.copy(alpha = 0.65f)

    val pillModifier =
        if (glassConfig.isEnabledFor(GlassComponent.NAV_BAR)) {
            Modifier.snuggleLiquidGlass(
                config = glassConfig,
                shape = RoundedCornerShape(percent = 50),
            )
        } else {
            Modifier
        }

    val miniPlayerAccessoryModifier =
        if (glassConfig.isEnabledFor(GlassComponent.MINI_PLAYER)) {
            Modifier.snuggleLiquidGlass(
                config = glassConfig,
                shape = RoundedCornerShape(percent = 50),
            )
        } else {
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(percent = 50))
        }

    val inlineAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        if (showPlayerAccessory) {
            { accessoryModifier, _ ->
                SnuggleFloatingMiniPlayer(
                    isInline = true,
                    contentColor = adaptiveTextColor,
                    onClick = onAccessoryClick,
                    modifier = accessoryModifier.then(miniPlayerAccessoryModifier),
                )
            }
        } else {
            null
        }

    val expandedAccessory: (@Composable SharedTransitionScope.(Modifier, AnimatedVisibilityScope) -> Unit)? =
        if (showPlayerAccessory) {
            { accessoryModifier, _ ->
                SnuggleFloatingMiniPlayer(
                    isInline = false,
                    contentColor = adaptiveTextColor,
                    onClick = onAccessoryClick,
                    modifier = accessoryModifier.fillMaxWidth().then(miniPlayerAccessoryModifier),
                )
            }
        } else {
            null
        }

    FloatingTabBar(
        selectedTabKey = selectedKey,
        scrollConnection = scrollConnection,
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        tabBarContentModifier = pillModifier,
        inlineAccessory = inlineAccessory,
        expandedAccessory = expandedAccessory,
        colors =
            FloatingTabBarDefaults.colors(
                backgroundColor = if (glassConfig.isEnabledFor(GlassComponent.NAV_BAR)) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
                accessoryBackgroundColor = Color.Transparent,
            ),
        elevations =
            if (glassConfig.isEnabledFor(GlassComponent.NAV_BAR)) {
                FloatingTabBarDefaults.elevations(inlineElevation = 0.dp, expandedElevation = 0.dp)
            } else {
                FloatingTabBarDefaults.elevations()
            },
        contentKey = listOf(selectedKey, items, selectedContentColor, unselectedContentColor, onVoiceClick != null),
    ) {
        pillItems.forEachIndexed { index, item ->
            if (index == pillItems.lastIndex && onVoiceClick != null) {
                tab(
                    key = "music_recognition",
                    title = {
                        Text(
                            text = "Snuggle Find",
                            color = unselectedContentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = SnuggleIcons.Rounded.Mic,
                            contentDescription = "Snuggle Find",
                            tint = unselectedContentColor,
                        )
                    },
                    onClick = onVoiceClick,
                )
            }
            val isSelected = item.key == selectedKey
            tab(
                key = item.key as Any,
                title = {
                    Text(
                        text = item.label,
                        color = if (isSelected) selectedContentColor else unselectedContentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) selectedContentColor else unselectedContentColor,
                    )
                },
                onClick = { onSelect(item.key) },
            )
        }
        separateItem?.let { item ->
            val isSelected = item.key == selectedKey
            standaloneTab(
                key = item.key as Any,
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                        contentDescription = item.label,
                        tint = if (isSelected) selectedContentColor else unselectedContentColor,
                    )
                },
                onClick = { onSelect(item.key) },
                onLongClick = { onSelect(item.key) },
            )
        }
    }
}

@Composable
private fun <T> FloatingNavigationBar(
    items: List<AdaptiveNavigationItem<T>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    separateKey: T?,
    itemModifier: @Composable (T) -> Modifier,
    onVoiceClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pillItems = items.filter { it.key != separateKey }
    val separateItem = items.firstOrNull { it.key == separateKey }
    val glassConfig = LocalGlassEffectConfig.current
    val useGlass = glassConfig.isEnabledFor(GlassComponent.NAV_BAR)
    val pillInteraction = rememberGlassInteraction()
    val searchInteraction = rememberGlassInteraction()
    val pillContainerColor =
        if (useGlass) {
            Color.Transparent
        } else if (Settings.shared.liquidGlassEnabled) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.62f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val glassBorder = null

    Row(
        modifier =
            modifier
                .wrapContentWidth()
                .windowInsetsPadding(ShortNavigationBarDefaults.windowInsets)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier =
                Modifier
                    .wrapContentWidth()
                    .height(FloatingBarHeight)
                    .snuggleGlassSurfaceDeformation(pillInteraction, enabled = useGlass)
                    .then(
                        if (useGlass) {
                            Modifier.snuggleLiquidGlass(
                                config = glassConfig,
                                shape = CircleShape,
                            )
                        } else {
                            Modifier
                        },
                    ),
            shape = CircleShape,
            color = pillContainerColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = glassBorder,
            shadowElevation = if (useGlass) 0.dp else FloatingBarShadow,
        ) {
            Row(
                modifier = Modifier.wrapContentWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pillItems.forEachIndexed { index, item ->
                    if (index == pillItems.lastIndex && onVoiceClick != null) {
                        FloatingNavigationItem(
                            item =
                                AdaptiveNavigationItem(
                                    key = item.key,
                                    label = "Snuggle Find",
                                    icon = SnuggleIcons.Rounded.Mic,
                                    selectedIcon = SnuggleIcons.Rounded.Mic,
                                ),
                            selected = false,
                            onClick = onVoiceClick,
                        )
                    }
                    FloatingNavigationItem(
                        item = item,
                        selected = item.key == selectedKey,
                        onClick = { onSelect(item.key) },
                        modifier = itemModifier(item.key),
                    )
                }
            }
        }

        if (separateItem != null) {
            val selected = separateItem.key == selectedKey
            val container by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else pillContainerColor,
                label = "floatingSearchContainer",
            )
            val content by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                label = "floatingSearchContent",
            )
            Surface(
                onClick = { onSelect(separateItem.key) },
                modifier =
                    Modifier
                        .size(FloatingBarHeight)
                        .snuggleGlassSurfaceDeformation(searchInteraction, enabled = useGlass)
                        .then(
                            if (useGlass) {
                                Modifier.snuggleLiquidGlass(
                                    config = glassConfig,
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .then(itemModifier(separateItem.key)),
                shape = CircleShape,
                color = if (useGlass && !selected) Color.Transparent else container,
                contentColor = content,
                border = glassBorder,
                shadowElevation = if (useGlass) 0.dp else FloatingBarShadow,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = if (selected) separateItem.selectedIcon else separateItem.icon,
                        contentDescription = separateItem.label,
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> FloatingNavigationItem(
    item: AdaptiveNavigationItem<T>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val indicator by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0f),
        label = "floatingItemIndicator",
    )
    val contentColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "floatingItemContent",
    )
    Row(
        modifier =
            modifier
                .height(FloatingItemHeight)
                .clip(CircleShape)
                .background(indicator)
                .focusOutline(CircleShape)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                ).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn() + expandHorizontally(spring(dampingRatio = 0.9f, stiffness = 700f)),
            exit = fadeOut() + shrinkHorizontally(spring(dampingRatio = 0.9f, stiffness = 700f)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = item.selectedIcon, contentDescription = null, tint = contentColor)
                Spacer(Modifier.width(8.dp))
            }
        }
        Text(
            text = item.label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
