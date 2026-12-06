package racra.compose.smooth_corner_rect_library

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun AbsoluteSmoothCornerShape(
    cornerRadiusTL: Dp = 0.dp,
    smoothnessAsPercentTL: Int = 60,
    cornerRadiusTR: Dp = 0.dp,
    smoothnessAsPercentTR: Int = 60,
    cornerRadiusBL: Dp = 0.dp,
    smoothnessAsPercentBL: Int = 60,
    cornerRadiusBR: Dp = 0.dp,
    smoothnessAsPercentBR: Int = 60,
): RoundedCornerShape = RoundedCornerShape(
    topStart = cornerRadiusTL,
    topEnd = cornerRadiusTR,
    bottomStart = cornerRadiusBL,
    bottomEnd = cornerRadiusBR,
)

fun AbsoluteSmoothCornerShape(
    cornerRadius: Dp,
    smoothnessAsPercent: Int = 60,
): RoundedCornerShape = RoundedCornerShape(cornerRadius)
