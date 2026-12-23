package snuggle.musix.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
actual fun Modifier.snuggleLiquidGlass(
  backdrop: SnuggleBackdropState,
  shape: RoundedCornerShape,
  enabled: Boolean,
  blurRadiusDp: Float,
  tintColor: Color,
  refractionHeightDp: Float,
  refractionAmountDp: Float,
  chromaticAberration: Float,
  interactive: Boolean,
  pressedScale: Float,
): Modifier = this
  .clip(shape)
  .background(if (enabled) tintColor else tintColor.copy(alpha = 0.96f), shape)
  .border(0.75.dp, Color(if (enabled) 0x42FFFFFF else 0x1EFFFFFF), shape)
