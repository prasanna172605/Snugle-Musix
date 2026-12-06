package com.snuggle.shared.ui.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snuggle.shared.ui.icons.SnuggleIcons
import com.snuggle.shared.ui.icons.SnuggleIconsBrand

private val topCardShape =
    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val middleCardShape = RoundedCornerShape(4.dp)
private val bottomCardShape =
    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)

private val thinHeaderStyle =
    TextStyle(
        fontSize = 36.sp,
        fontWeight = FontWeight.Light,
        lineHeight = 42.sp,
    )

@Composable
fun SnugglePermissionsPage(
    hasNotificationPermission: Boolean,
    onToggleNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "Required",
            style = thinHeaderStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Permissions",
            fontWeight = FontWeight.Bold,
            fontSize = 48.sp,
            color = MaterialTheme.colorScheme.primary,
            lineHeight = 56.sp,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Grant notifications permission so Snuggle Musix can show playback controls and download progress.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(28.dp))

        SnugglePermissionCard(
            icon = SnuggleIcons.Outlined.NotificationsNone,
            iconColor = Color(0xFFffaee4),
            iconTint = Color(0xFF8d0053),
            title = "Notifications",
            description = "Show media playback controls, download status, and Snuggle Connect alerts.",
            shape = RoundedCornerShape(20.dp),
            control = {
                Switch(
                    checked = hasNotificationPermission,
                    onCheckedChange = { onToggleNotificationPermission() },
                    thumbContent = {
                        Icon(
                            imageVector = if (hasNotificationPermission) SnuggleIcons.Default.Check else SnuggleIcons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            },
            onClick = onToggleNotificationPermission,
        )
    }
}

@Composable
fun SnuggleCommunityPage(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "Join our",
            style = thinHeaderStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Community",
            fontWeight = FontWeight.Bold,
            fontSize = 48.sp,
            color = MaterialTheme.colorScheme.primary,
            lineHeight = 56.sp,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Snuggle Musix is open-source and depends on community support to grow. Your help makes a difference!",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(28.dp))

        SnugglePermissionCard(
            icon = SnuggleIcons.Filled.Star,
            iconColor = Color(0xFFfff1a8),
            iconTint = Color(0xFF8d6e00),
            title = "Star on GitHub",
            description = "Help us reach more people by starring our repository.",
            shape = topCardShape,
            control = {
                Icon(
                    imageVector = SnuggleIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = { runCatching { uriHandler.openUri("https://github.com/prasanna172605/Snugle-Musix") } },
        )

        Spacer(modifier = Modifier.height(2.dp))

        SnugglePermissionCard(
            icon = SnuggleIconsBrand.Instagram,
            iconColor = Color(0xFFffb4ab),
            iconTint = Color(0xFF690005),
            title = "Follow on Instagram",
            description = "Stay updated with the latest news from the developer.",
            shape = middleCardShape,
            control = {
                Icon(
                    imageVector = SnuggleIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = { runCatching { uriHandler.openUri("https://www.instagram.com/__prasannaaah__/?__pwa=1") } },
        )

        Spacer(modifier = Modifier.height(2.dp))

        SnugglePermissionCard(
            icon = SnuggleIcons.Outlined.Language,
            iconColor = Color(0xFF67d4ff),
            iconTint = Color(0xFF004e5d),
            title = "Developer Website",
            description = "Visit the developer's portfolio and other projects.",
            shape = bottomCardShape,
            control = {
                Icon(
                    imageVector = SnuggleIcons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            onClick = { runCatching { uriHandler.openUri("https://prasanna0705.netlify.app/Snuggle-Musix") } },
        )
    }
}

@Composable
fun SnuggleFeaturesPage(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "Discover",
            style = thinHeaderStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = "Features",
            fontWeight = FontWeight.Bold,
            fontSize = 48.sp,
            color = MaterialTheme.colorScheme.primary,
            lineHeight = 56.sp,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Everything you need for high-fidelity music streaming, synced lyrics, and multi-device playback.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
            SnuggleFeatureCard(
                icon = SnuggleIcons.Outlined.Lyrics,
                iconColor = Color(0xFFffaee4),
                iconTint = Color(0xFF8d0053),
                title = "Synced Lyrics",
                description = "Time-synced and word-by-word lyrics with romanization and translations.",
                shape = topCardShape,
            )

            Spacer(modifier = Modifier.height(2.dp))

            SnuggleFeatureCard(
                icon = SnuggleIcons.Outlined.Download,
                iconColor = Color(0xFF80da88),
                iconTint = Color(0xFF00522c),
                title = "Offline Downloads",
                description = "Download songs, albums, and playlists for uninterrupted offline listening.",
                shape = middleCardShape,
            )

            Spacer(modifier = Modifier.height(2.dp))

            SnuggleFeatureCard(
                icon = SnuggleIcons.Outlined.Tune,
                iconColor = Color(0xFFffb683),
                iconTint = Color(0xFF753403),
                title = "High Quality Audio",
                description = "Lossless-grade Opus audio, 10-band Snuggle Equalizer, and 1080p music videos.",
                shape = middleCardShape,
            )

            Spacer(modifier = Modifier.height(2.dp))

            SnuggleFeatureCard(
                icon = SnuggleIcons.Outlined.Info,
                iconColor = Color(0xFFb6c6ed),
                iconTint = Color(0xFF001b3f),
                title = "Open-Source GPL-3.0",
                description = "Free, ad-free, and transparent open-source music experience.",
                shape = middleCardShape,
            )

            Spacer(modifier = Modifier.height(2.dp))

            SnuggleFeatureCard(
                icon = SnuggleIcons.Outlined.Devices,
                iconColor = Color(0xFFcabeff),
                iconTint = Color(0xFF1c0062),
                title = "Snuggle Connect",
                description = "Seamlessly hand off playback and queues between Android and Desktop on Wi-Fi.",
                shape = bottomCardShape,
            )
        }
    }
}

@Composable
private fun SnugglePermissionCard(
    icon: ImageVector,
    iconColor: Color,
    iconTint: Color,
    title: String,
    description: String,
    shape: Shape,
    control: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "anim_shape",
    )

    val animatedShape =
        remember(shape, pressProgress) {
            if (shape is RoundedCornerShape) {
                object : Shape {
                    override fun createOutline(
                        size: Size,
                        layoutDirection: LayoutDirection,
                        density: Density,
                    ): Outline {
                        val targetPx = with(density) { 20.dp.toPx() }
                        fun lerp(start: Float, stop: Float, fraction: Float) = (1 - fraction) * start + fraction * stop
                        val ts = lerp(shape.topStart.toPx(size, density), targetPx, pressProgress)
                        val te = lerp(shape.topEnd.toPx(size, density), targetPx, pressProgress)
                        val bs = lerp(shape.bottomStart.toPx(size, density), targetPx, pressProgress)
                        val be = lerp(shape.bottomEnd.toPx(size, density), targetPx, pressProgress)
                        return Outline.Rounded(
                            RoundRect(
                                rect = Rect(0f, 0f, size.width, size.height),
                                topLeft = CornerRadius(ts),
                                topRight = CornerRadius(te),
                                bottomRight = CornerRadius(be),
                                bottomLeft = CornerRadius(bs),
                            ),
                        )
                    }
                }
            } else {
                shape
            }
        }

    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(animatedShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        shape = animatedShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        ListItem(
            headlineContent = { Text(text = title, fontWeight = FontWeight.Bold) },
            supportingContent = {
                Text(text = description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            leadingContent = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            trailingContent = control,
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

@Composable
private fun SnuggleFeatureCard(
    icon: ImageVector,
    iconColor: Color,
    iconTint: Color,
    title: String,
    description: String,
    shape: Shape,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clip(shape),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        ListItem(
            headlineContent = { Text(text = title, fontWeight = FontWeight.Bold) },
            supportingContent = {
                Text(text = description, color = MaterialTheme.colorScheme.onSurfaceVariant)
            },
            leadingContent = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconColor,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
