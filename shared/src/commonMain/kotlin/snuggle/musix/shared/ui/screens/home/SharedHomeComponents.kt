package snuggle.musix.shared.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.lerp
import snuggle.musix.shared.ui.SnuggleBackdropState
import snuggle.musix.shared.ui.snuggleLiquidGlass
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import snuggle.musix.shared.ui.components.LocalSharedIsNothingTheme
import snuggle.musix.shared.ui.components.LocalSharedNothingTokens

/**
 * Shared Home building blocks extracted directly from Android `app/.../ui/screens/HomeScreen.kt`.
 * Both Android (`HomeScreen.kt`) and Windows (`SnuggleSharedApp.kt`) render these exact composables.
 */
@Composable
fun SharedSimpHomeSectionHeader(
  title: String,
  modifier: Modifier = Modifier,
  label: String? = null,
  thumbnail: (@Composable () -> Unit)? = null,
  onClick: (() -> Unit)? = null,
  onPlayAllClick: (() -> Unit)? = null,
  playAllLabel: String = "Play all",
  isNothing: Boolean = LocalSharedIsNothingTheme.current,
) {
  val tokens = LocalSharedNothingTokens.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier
      .fillMaxWidth()
      .clickable(enabled = onClick != null) { onClick?.invoke() }
      .padding(horizontal = 15.dp, vertical = 6.dp),
  ) {
    thumbnail?.invoke()
    Column(modifier = Modifier.weight(1f)) {
      label?.let {
        Text(
          text = if (isNothing) it.uppercase() else it,
          style = if (isNothing) TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
          ) else MaterialTheme.typography.bodySmall,
          color = if (isNothing) tokens.textSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = if (isNothing) title.uppercase() else title,
        style = if (isNothing) TextStyle(
          fontFamily = FontFamily.Monospace,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.8.sp,
        ) else MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = if (isNothing) tokens.textPrimary else MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    onPlayAllClick?.let { playAll ->
      OutlinedButton(
        onClick = playAll,
        shape = CircleShape,
        border = BorderStroke(
          1.dp,
          if (isNothing) tokens.border else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        modifier = Modifier.height(32.dp),
      ) {
        Text(
          text = if (isNothing) playAllLabel.uppercase() else playAllLabel,
          style = if (isNothing) TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
          ) else MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = if (isNothing) tokens.textPrimary else MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
fun SharedSimpMoodCard(
  title: String,
  stripeColor: Long,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    modifier = modifier.width(172.dp).height(62.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxSize(),
    ) {
      Box(
        modifier = Modifier
          .width(7.dp)
          .height(62.dp)
          .background(Color(stripeColor)),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 12.dp),
      )
    }
  }
}

/**
 * Ported directly from SimpMusic Reference's `ExpandableChip`
 * (`composeApp/.../ui/component/ChipGroup.kt`).
 *
 * - Closed: single compact `Mood` capsule.
 * - Expanded: smoothly widens horizontally inside one glass pill revealing all moods side-by-side
 *   (horizontally scrollable so it never overlaps right-side header buttons).
 * - Selected & folded: collapses smoothly back to `[Mood | Romance]` with a darker primary tint.
 * - Clicking `All` clears selection and folds back cleanly.
 */
@Composable
fun SharedExpandableMoodChip(
  text: String = "Mood",
  options: List<String>,
  selectedOption: String?,
  expanded: Boolean,
  onExpandedChange: (Boolean) -> Unit,
  onSelect: (String) -> Unit,
  backdrop: SnuggleBackdropState,
  glassEnabled: Boolean,
  blurRadiusDp: Float = 14f,
  refractionAmountDp: Float = 22f,
  chromaticAberration: Float = 0.09f,
  modifier: Modifier = Modifier,
) {
  var lastPicked by remember { mutableStateOf(selectedOption) }
  SideEffect { if (selectedOption != null) lastPicked = selectedOption }
  val pickedLabel = selectedOption ?: lastPicked.orEmpty()

  val folded = !expanded && selectedOption != null
  val active = expanded || selectedOption != null
  val colorScheme = MaterialTheme.colorScheme

  // Darker shade of primary for folded pill body (matches SimpMusic's folded mood pill).
  val foldedFill = lerp(colorScheme.primary, Color.Black, 0.28f)
  val containerFill by animateColorAsState(
    targetValue = if (folded) foldedFill else if (glassEnabled) Color.Transparent else colorScheme.surfaceContainerHigh,
    label = "moodFill",
  )
  val outlineColor by animateColorAsState(
    targetValue = if (glassEnabled || folded) Color.Transparent else colorScheme.outlineVariant.copy(alpha = 0.65f),
    label = "moodOutline",
  )
  val headFill by animateColorAsState(
    targetValue = if (active) colorScheme.primary else Color.Transparent,
    label = "moodHeadFill",
  )
  val headLabel by animateColorAsState(
    targetValue = if (active) colorScheme.onPrimary else colorScheme.onSurface,
    label = "moodHeadLabel",
  )

  val pillShape = RoundedCornerShape(18.dp)
  Row(
    modifier = modifier
      .height(36.dp)
      .snuggleLiquidGlass(
        backdrop = backdrop,
        shape = pillShape,
        enabled = glassEnabled && !folded,
        blurRadiusDp = blurRadiusDp,
        tintColor = if (glassEnabled) Color(0x2812141C) else colorScheme.surfaceContainerHigh,
        refractionHeightDp = 12f,
        refractionAmountDp = refractionAmountDp,
        chromaticAberration = chromaticAberration,
        interactive = !active,
        pressedScale = 1.06f,
      )
      .background(containerFill, pillShape)
      .border(0.75.dp, outlineColor, pillShape),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .height(36.dp)
        .clip(CircleShape)
        .background(headFill)
        .clickable { onExpandedChange(!expanded) }
        .padding(horizontal = 15.dp),
    ) {
      Text(
        text = text,
        color = headLabel,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
      )
    }

    AnimatedVisibility(
      visible = expanded,
      enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
      exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
    ) {
      Row(
        modifier = Modifier
          .horizontalScroll(rememberScrollState())
          .padding(start = 2.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        options.forEach { option ->
          val isPicked = option.equals(selectedOption, ignoreCase = true)
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .height(30.dp)
              .clip(CircleShape)
              .background(if (isPicked) colorScheme.onSurface.copy(alpha = 0.16f) else Color.Transparent)
              .clickable {
                onSelect(option)
                onExpandedChange(false)
              }
              .padding(horizontal = 12.dp),
          ) {
            Text(
              text = option,
              color = if (isPicked) colorScheme.onSurface else colorScheme.onSurfaceVariant,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = if (isPicked) FontWeight.SemiBold else FontWeight.Normal,
              maxLines = 1,
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = folded,
      enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
      exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .height(36.dp)
          .clip(CircleShape)
          .clickable { onExpandedChange(true) }
          .padding(start = 10.dp, end = 14.dp),
      ) {
        Text(
          text = pickedLabel,
          color = colorScheme.onPrimary,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
        )
      }
    }
  }
}

data class SharedHomeChipItem(
  val id: String,
  val title: String,
)

@Composable
fun SharedHomeChipsRow(
  chips: List<SharedHomeChipItem>,
  selectedChipId: String?,
  isRandomizing: Boolean,
  onSurpriseMe: () -> Unit,
  onSelectChip: (String?) -> Unit,
  trailingContent: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier,
  isNothing: Boolean = LocalSharedIsNothingTheme.current,
) {
  val tokens = LocalSharedNothingTokens.current
  val badgeStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp)
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState())
      .padding(horizontal = 15.dp, vertical = 6.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .background(if (isNothing) tokens.surface1 else MaterialTheme.colorScheme.surfaceContainerHigh)
        .then(if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape) else Modifier)
        .clickable(enabled = !isRandomizing, onClick = onSurpriseMe),
    ) {
      if (isRandomizing) {
        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
      } else {
        Icon(
          imageVector = Icons.Rounded.Shuffle,
          contentDescription = "Surprise me",
          tint = if (isNothing) tokens.textPrimary else MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(17.dp),
        )
      }
    }

    if (chips.isNotEmpty()) {
      val isAllSelected = selectedChipId == null
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .height(34.dp)
          .clip(CircleShape)
          .background(
            when {
              isNothing && isAllSelected -> tokens.textPrimary
              isNothing -> tokens.surface1
              isAllSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
          )
          .then(if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape) else Modifier)
          .clickable { onSelectChip(null) }
          .padding(horizontal = 15.dp),
      ) {
        Text(
          text = if (isNothing) "ALL" else "All",
          style = if (isNothing) badgeStyle else MaterialTheme.typography.labelLarge,
          fontWeight = if (isAllSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = when {
            isNothing && isAllSelected -> tokens.canvas
            isNothing -> tokens.textPrimary
            isAllSelected -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
        )
      }
    }

    chips.forEach { chip ->
      val isSelected = selectedChipId == chip.id
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .height(34.dp)
          .clip(CircleShape)
          .background(
            when {
              isNothing && isSelected -> tokens.textPrimary
              isNothing -> tokens.surface1
              isSelected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.surfaceContainerHigh
            },
          )
          .then(if (isNothing) Modifier.border(1.dp, tokens.border, CircleShape) else Modifier)
          .clickable { onSelectChip(if (isSelected) null else chip.id) }
          .padding(horizontal = 15.dp),
      ) {
        Text(
          text = if (isNothing) chip.title.uppercase() else chip.title,
          style = if (isNothing) badgeStyle else MaterialTheme.typography.labelLarge,
          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = when {
            isNothing && isSelected -> tokens.canvas
            isNothing -> tokens.textPrimary
            isSelected -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurface
          },
          maxLines = 1,
        )
      }
    }

    trailingContent?.invoke()
  }
}
