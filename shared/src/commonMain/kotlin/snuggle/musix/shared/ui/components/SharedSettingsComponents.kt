package snuggle.musix.shared.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.abs
import kotlin.math.floor
import kotlinx.serialization.Serializable

/**
 * Shared design tokens matching Android `app/.../ui/theme/Theme.kt` and `NothingTokens.kt`.
 * Both `:app` (Android) and `:desktopApp` (Windows) render these exact components.
 */
val SharedDefaultThemeColor = Color(0xFF8ECAE6)
val SharedNothingRed = Color(0xFFD71921)

@Immutable
data class SharedNothingTokens(
  val isDark: Boolean = true,
  val canvas: Color = Color(0xFF000000),
  val surface1: Color = Color(0xFF111111),
  val surface2: Color = Color(0xFF1C1C1E),
  val border: Color = Color(0xFF2A2A2D),
  val textPrimary: Color = Color(0xFFFFFFFF),
  val textSecondary: Color = Color(0xFF8E8E93),
  val textMuted: Color = Color(0xFF48484A),
  val accentRed: Color = SharedNothingRed,
  val cardRadius: Dp = 22.dp,
  val sheetRadius: Dp = 26.dp,
  val pillRadius: Dp = 999.dp,
  val borderWidth: Dp = 1.dp,
)

val SharedNothingDarkTokens = SharedNothingTokens()

val SharedNothingLightTokens = SharedNothingTokens(
  isDark = false,
  canvas = Color(0xFFF4F4F4),
  surface1 = Color(0xFFFFFFFF),
  surface2 = Color(0xFFE8E8EA),
  border = Color(0xFFD4D4D8),
  textPrimary = Color(0xFF000000),
  textSecondary = Color(0xFF636366),
  textMuted = Color(0xFFAEAEB2),
)

val LocalSharedIsNothingTheme = staticCompositionLocalOf { false }
val LocalSharedNothingTokens = staticCompositionLocalOf { SharedNothingDarkTokens }

@Serializable
enum class SharedAppearanceSection(val id: String, val title: String) {
  HUB("", "Appearance"),
  PLAYER("player", "Player style"),
  LYRICS("lyrics", "Lyrics style"),
  LIBRARY("library", "Home & library"),
  GESTURES("gestures", "Gestures & haptics");

  val route: String
    get() = if (id.isEmpty()) "appearance" else "appearance/section/$id"

  companion object {
    fun fromId(id: String?): SharedAppearanceSection =
      entries.firstOrNull { it.id.isNotEmpty() && it.id == id } ?: HUB
  }
}

@Serializable
enum class SharedDarkMode {
  ON,
  OFF,
  AUTO,
}

@Serializable
enum class SharedAppFont(val value: String, val label: String) {
  SYSTEM("system", "System Default"),
  GOOGLE_SANS("google_sans", "Google Sans"),
  SANS_FLEX("sans_flex", "Sans Flex"),
  OUTFIT("outfit", "Outfit"),
  PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans"),
  CUSTOM("custom", "Custom");

  companion object {
    fun fromValue(v: String?): SharedAppFont =
      entries.firstOrNull { it.value == v } ?: SYSTEM
  }
}

@Serializable
enum class SharedPlayerBgStyle(val label: String) {
  DEFAULT("Follow theme"),
  GRADIENT("Gradient"),
  BLUR("Blur"),
  GLOW_ANIMATED("Glow animated"),
  APPLE_MUSIC("Apple Music"),
  LIVE_MESH("Live Mesh"),
  LIQUID_GLASS("Liquid Glass"),
}

@Serializable
enum class SharedPlayerButtonsStyle(val label: String) {
  DEFAULT("Default"),
  PRIMARY("Primary color"),
  TERTIARY("Tertiary color"),
}

@Serializable
enum class SharedSliderStyle(val label: String) {
  DEFAULT("Default"),
  SQUIGGLY("Squiggly"),
  SLIM("Slim"),
  WAVY("Wavy"),
}

@Serializable
enum class SharedLyricsPosition(val label: String) {
  LEFT("Left"),
  CENTER("Center"),
  RIGHT("Right"),
}

@Serializable
enum class SharedLyricsAnimationStyle(val label: String) {
  NONE("None"),
  FADE("Fade"),
  GLOW("Glow"),
  SLIDE("Slide"),
  KARAOKE("Karaoke"),
}

@Serializable
enum class SharedNavigationTab(val label: String) {
  HOME("Home"),
  SEARCH("Search"),
  LIBRARY("Library"),
}

@Serializable
enum class SharedGridItemSize(val label: String) {
  BIG("Big"),
  SMALL("Small"),
}

@Serializable
enum class SharedDensityScale(val value: Float, val label: String) {
  NORMAL(1.0f, "Normal (100%)"),
  SMALL(0.85f, "Small (85%)"),
  SMALLER(0.75f, "Smaller (75%)"),
  SMALLEST(0.65f, "Smallest (65%)");

  companion object {
    fun fromValue(v: Float): SharedDensityScale =
      entries.minByOrNull { abs(it.value - v) } ?: NORMAL
  }
}

@Composable
fun SharedNothingSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  showLiveDot: Boolean = false,
) {
  val tokens = LocalSharedNothingTokens.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    if (showLiveDot) {
      Box(Modifier.size(7.dp).clip(CircleShape).background(SharedNothingRed))
    }
    Text(
      text = title.uppercase(),
      style = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
      ),
      color = tokens.textSecondary,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(Modifier.weight(1f))
      Text(
        text = subtitle.uppercase(),
        style = TextStyle(
          fontFamily = FontFamily.Monospace,
          fontSize = 10.sp,
          letterSpacing = 1.0.sp,
        ),
        color = tokens.textMuted,
      )
    }
  }
}

@Composable
fun SharedNothingDottedDivider(
  color: Color = LocalSharedNothingTokens.current.border,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxWidth().height(1.dp)) {
    val dotSpacing = 6.dp.toPx()
    var x = 0f
    while (x < size.width) {
      drawCircle(color = color, radius = 1.dp.toPx(), center = Offset(x, size.height / 2f))
      x += dotSpacing
    }
  }
}

@Composable
fun SharedNothingSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalSharedNothingTokens.current
  val trackColor = if (checked) tokens.textPrimary else tokens.surface2
  val thumbColor = if (checked) tokens.canvas else tokens.textSecondary
  Box(
    modifier = modifier
      .width(48.dp)
      .height(28.dp)
      .clip(CircleShape)
      .background(trackColor)
      .border(1.dp, if (checked) tokens.textPrimary else tokens.border, CircleShape)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) { onCheckedChange(!checked) }
      .padding(3.dp),
    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Box(
      modifier = Modifier
        .size(20.dp)
        .clip(CircleShape)
        .background(thumbColor),
    )
  }
}

/**
 * Exact shared `Material3SettingsGroup` + `Material3SettingsItem` extracted from Android
 * `app/.../ui/component/Material3SettingsGroup.kt`.
 * Uses rounded 24.dp outer / 4.dp inner grouped card stacks (or bordered Nothing card with dotted dividers).
 */
data class SharedSettingsItem(
  val icon: Painter? = null,
  val iconVector: ImageVector? = null,
  val customIcon: (@Composable () -> Unit)? = null,
  val title: @Composable () -> Unit,
  val description: (@Composable () -> Unit)? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val showBadge: Boolean = false,
  val isHighlighted: Boolean = false,
  val tintIcon: Boolean = true,
  val iconShape: Shape? = null,
  val enabled: Boolean = true,
  val onClick: (() -> Unit)? = null,
)

@Composable
fun SharedMaterial3SettingsGroup(
  title: String? = null,
  compact: Boolean = false,
  items: List<SharedSettingsItem>,
  isNothing: Boolean = LocalSharedIsNothingTheme.current,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  val tokens = LocalSharedNothingTokens.current
  Column(modifier = modifier.fillMaxWidth()) {
    title?.let {
      if (isNothing) {
        SharedNothingSectionHeader(
          title = it,
          modifier = Modifier.padding(
            bottom = if (compact) 6.dp else 10.dp,
            top = if (compact) 4.dp else 8.dp,
            start = 4.dp,
            end = 4.dp,
          ),
        )
      } else {
        Text(
          text = it.uppercase(),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(
            bottom = if (compact) 4.dp else 8.dp,
            top = if (compact) 4.dp else 8.dp,
            start = 8.dp,
          ),
        )
      }
    }

    if (isNothing) {
      Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(tokens.cardRadius),
        colors = CardDefaults.cardColors(containerColor = tokens.surface1),
        border = BorderStroke(tokens.borderWidth, tokens.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          items.forEachIndexed { index, item ->
            SharedSettingsItemRow(item = item, compact = compact)
            if (index < items.lastIndex) {
              SharedNothingDottedDivider(
                color = tokens.border,
                modifier = Modifier.padding(horizontal = if (compact) 14.dp else 20.dp),
              )
            }
          }
        }
      }
    } else {
      Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEachIndexed { index, item ->
          val shape = when {
            items.size == 1 -> RoundedCornerShape(24.dp)
            index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
            index == items.lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
            else -> RoundedCornerShape(4.dp)
          }
          Card(
            modifier = Modifier.fillMaxWidth().animateContentSize(),
            shape = shape,
            colors = CardDefaults.cardColors(
              containerColor = if (item.isHighlighted) MaterialTheme.colorScheme.surfaceVariant
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
          ) {
            SharedSettingsItemRow(item = item, compact = compact)
          }
        }
      }
    }
  }
}

@Composable
private fun SharedSettingsItemRow(
  item: SharedSettingsItem,
  compact: Boolean = false,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(
        enabled = item.enabled && item.onClick != null,
        onClick = { item.onClick?.invoke() },
      )
      .padding(
        horizontal = if (compact) 14.dp else 20.dp,
        vertical = if (compact) 10.dp else 16.dp,
      ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (item.customIcon != null) {
      Box(
        modifier = Modifier
          .size(if (compact) 34.dp else 40.dp)
          .clip(item.iconShape ?: RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        item.customIcon.invoke()
      }
      Spacer(modifier = Modifier.width(if (compact) 14.dp else 20.dp))
    } else if (item.icon != null || item.iconVector != null) {
      val tint = when {
        !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        item.isHighlighted -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
      }
      val iconNode: @Composable () -> Unit = {
        when {
          item.icon != null && item.tintIcon -> Icon(
            painter = item.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
          )
          item.icon != null -> Image(
            painter = item.icon,
            contentDescription = null,
            modifier = Modifier.size(if (compact) 34.dp else 40.dp),
            contentScale = ContentScale.Crop,
          )
          item.iconVector != null -> Icon(
            imageVector = item.iconVector,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(if (compact) 20.dp else 24.dp),
          )
        }
      }
      Box(
        modifier = Modifier
          .size(if (compact) 34.dp else 40.dp)
          .clip(item.iconShape ?: RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        if (item.showBadge) {
          BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }) {
            iconNode()
          }
        } else {
          iconNode()
        }
      }
      Spacer(modifier = Modifier.width(if (compact) 12.dp else 16.dp))
    }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(
        MaterialTheme.typography.titleMedium.copy(
          color = if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
          else MaterialTheme.colorScheme.onSurface,
        ),
      ) {
        item.title()
      }
      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(2.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodyMedium.copy(
            color = if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        ) {
          desc()
        }
      }
    }

    item.trailingContent?.let { trailing ->
      Spacer(modifier = Modifier.width(8.dp))
      trailing()
    }
  }
}

@Composable
fun SharedDefaultDialog(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  buttons: (@Composable RowScope.() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = modifier,
      shape = AlertDialogDefaults.shape,
      color = AlertDialogDefaults.containerColor,
      tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
      Column(modifier = Modifier.padding(24.dp)) {
        content()
        if (buttons != null) {
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            buttons()
          }
        }
      }
    }
  }
}

@Composable
fun <T> SharedEnumDialog(
  title: String,
  onDismiss: () -> Unit,
  onSelect: (T) -> Unit,
  selected: T,
  values: List<T>,
  valueText: @Composable (T) -> String,
  valueDescription: (@Composable (T) -> String)? = null,
) {
  SharedDefaultDialog(
    onDismiss = onDismiss,
    buttons = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.headlineSmall,
      modifier = Modifier.padding(bottom = 12.dp),
    )
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      values.forEach { value ->
        val isSelected = value == selected
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect(value) }
            .padding(horizontal = 8.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          RadioButton(selected = isSelected, onClick = { onSelect(value) })
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(valueText(value), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            valueDescription?.let { desc ->
              Text(desc(value), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

/**
 * Exact shared `NothingThemeModeCard` & `ThemeModeCard` extracted from Android `ThemeScreen.kt`.
 */
@Composable
fun SharedNothingThemeModeCard(
  modifier: Modifier = Modifier,
  title: String,
  darkPreview: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val previewTokens = if (darkPreview) SharedNothingDarkTokens else SharedNothingLightTokens
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 1.02f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "nothingCardScale",
  )

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(22.dp))
      .background(previewTokens.surface1)
      .border(
        width = if (isSelected) 2.dp else 1.dp,
        color = if (isSelected) SharedNothingRed else previewTokens.border,
        shape = RoundedCornerShape(22.dp),
      )
      .clickable(onClick = onClick)
      .padding(vertical = 22.dp, horizontal = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .clip(CircleShape)
          .background(previewTokens.canvas)
          .border(1.dp, previewTokens.border, CircleShape)
          .padding(horizontal = 12.dp, vertical = 6.dp),
      ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(SharedNothingRed))
        Text(
          text = "OS",
          fontFamily = FontFamily.Monospace,
          fontSize = 13.sp,
          letterSpacing = 1.4.sp,
          color = previewTokens.textPrimary,
        )
      }
      Text(
        text = title.uppercase(),
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
        letterSpacing = 1.2.sp,
        color = previewTokens.textPrimary,
      )
    }
  }
}

@Composable
fun SharedThemeModeCard(
  modifier: Modifier = Modifier,
  title: String,
  icon: ImageVector? = null,
  painter: Painter? = null,
  isSelected: Boolean,
  isNothing: Boolean = LocalSharedIsNothingTheme.current,
  onClick: () -> Unit,
) {
  val tokens = LocalSharedNothingTokens.current
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 1.02f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "scale",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (isSelected) 2.dp else 1.dp,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "borderWidth",
  )
  val borderColor = when {
    isNothing && isSelected -> SharedNothingRed
    isNothing -> tokens.border
    isSelected -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
  }
  val backgroundBrush = when {
    isNothing -> Brush.linearGradient(
      colors = listOf(
        if (isSelected) tokens.surface2 else tokens.surface1,
        if (isSelected) tokens.surface2 else tokens.surface1,
      ),
    )
    isSelected -> Brush.linearGradient(
      colors = listOf(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
      ),
    )
    else -> Brush.linearGradient(
      colors = listOf(
        MaterialTheme.colorScheme.surfaceContainerLow,
        MaterialTheme.colorScheme.surfaceContainerLow,
      ),
    )
  }
  val contentTint = when {
    isNothing && isSelected -> tokens.textPrimary
    isNothing -> tokens.textSecondary
    isSelected -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
  }

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(if (isNothing) tokens.cardRadius else 24.dp))
      .background(backgroundBrush)
      .border(borderWidth, borderColor, RoundedCornerShape(if (isNothing) tokens.cardRadius else 24.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 24.dp, horizontal = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (painter != null) {
        Icon(painter = painter, contentDescription = null, tint = contentTint, modifier = Modifier.size(32.dp))
      } else if (icon != null) {
        Icon(imageVector = icon, contentDescription = null, tint = contentTint, modifier = Modifier.size(32.dp))
      }
      Text(
        text = if (isNothing) title.uppercase() else title,
        style = if (isNothing) TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        else MaterialTheme.typography.titleMedium,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        color = when {
          isNothing && isSelected -> tokens.textPrimary
          isNothing -> tokens.textSecondary
          isSelected -> MaterialTheme.colorScheme.primary
          else -> MaterialTheme.colorScheme.onSurface
        },
      )
    }
  }
}

/**
 * Pure-Kotlin HSV ↔ Color conversion so `SharedHsvColorPicker` runs identically on Android & Desktop.
 */
fun colorToHsv(color: Color): FloatArray {
  val r = color.red
  val g = color.green
  val b = color.blue
  val max = maxOf(r, g, b)
  val min = minOf(r, g, b)
  val delta = max - min
  val h = when {
    delta < 1e-5f -> 0f
    max == r -> 60f * (((g - b) / delta) % 6f)
    max == g -> 60f * (((b - r) / delta) + 2f)
    else -> 60f * (((r - g) / delta) + 4f)
  }.let { if (it < 0f) it + 360f else it }
  val s = if (max < 1e-5f) 0f else delta / max
  return floatArrayOf(h, s, max)
}

fun hsvToColor(hue: Float, sat: Float, value: Float): Color {
  val h = ((hue % 360f) + 360f) % 360f
  val c = value * sat
  val x = c * (1f - abs((h / 60f) % 2f - 1f))
  val m = value - c
  val (r1, g1, b1) = when (floor(h / 60f).toInt()) {
    0 -> Triple(c, x, 0f)
    1 -> Triple(x, c, 0f)
    2 -> Triple(0f, c, x)
    3 -> Triple(0f, x, c)
    4 -> Triple(x, 0f, c)
    else -> Triple(c, 0f, x)
  }
  return Color(r1 + m, g1 + m, b1 + m, 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedHsvColorPicker(
  modifier: Modifier = Modifier,
  initialColor: Color,
  onColorCommit: (Color) -> Unit,
) {
  var hsv by remember { mutableStateOf(colorToHsv(initialColor)) }

  LaunchedEffect(initialColor) {
    if (hsvToColor(hsv[0], hsv[1], hsv[2]).toArgb() != initialColor.toArgb()) {
      hsv = colorToHsv(initialColor)
    }
  }

  var hue by remember { mutableFloatStateOf(hsv[0]) }
  var saturation by remember { mutableFloatStateOf(hsv[1]) }
  var value by remember { mutableFloatStateOf(hsv[2]) }

  LaunchedEffect(hsv) {
    hue = hsv[0]
    saturation = hsv[1]
    value = hsv[2]
  }

  val localColor = hsvToColor(hue, saturation, value)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(60.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(localColor),
    )
    Column(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Hue",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(32.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(
            Brush.horizontalGradient(
              colors = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
            ),
          ),
        contentAlignment = Alignment.CenterStart,
      ) {
        Slider(
          value = hue,
          onValueChange = { hue = it },
          onValueChangeFinished = {
            hsv = floatArrayOf(hue, saturation, value)
            onColorCommit(hsvToColor(hue, saturation, value))
          },
          valueRange = 0f..360f,
          colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.Transparent,
            inactiveTrackColor = Color.Transparent,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
