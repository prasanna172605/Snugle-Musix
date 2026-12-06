package com.snuggle.shared.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn

actual class PlatformAppBackdrop

@Composable
actual fun rememberPlatformAppBackdrop(backgroundColor: Color): PlatformAppBackdrop? = null

actual fun Modifier.platformBackdropSource(backdrop: PlatformAppBackdrop?): Modifier = this

@Composable
actual fun Modifier.snuggleLiquidGlass(
    config: GlassEffectConfig,
    shape: CornerBasedShape,
    applyEdgeEffects: Boolean,
    blurRadiusDp: Float,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val primaryTint = MaterialTheme.colorScheme.primary
    val tint =
        if (config.surfaceTintColor.isSpecified) {
            config.surfaceTintColor
        } else if (isLight) {
            Color(0xFFFAFAFA)
        } else {
            Color(0xFF1A1A22)
        }
    return this
        .then(if (applyEdgeEffects) Modifier.shadow(8.dp, shape, clip = false) else Modifier)
        .clip(shape)
        .background(tint.copy(alpha = (config.surfaceOpacity + 0.18f).coerceIn(0.32f, 0.78f)), shape)
        .background(primaryTint.copy(alpha = 0.06f), shape)
        .then(
            if (applyEdgeEffects) {
                Modifier.border(
                    width = 1.dp,
                    brush =
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isLight) 0.7f else 0.42f),
                                Color.White.copy(alpha = 0.08f),
                            ),
                        ),
                    shape = shape,
                )
            } else {
                Modifier
            },
        )
}

@Composable
actual fun Modifier.snuggleLiquidGlassTabIndicator(
    config: GlassEffectConfig,
    shape: CornerBasedShape,
    pressProgress: Float,
    scaleXFactor: Float,
    scaleYFactor: Float,
    velocity: Float,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val primaryTint = MaterialTheme.colorScheme.primary
    return this
        .graphicsLayer {
            scaleX = scaleXFactor
            scaleY = scaleYFactor
            val vel = velocity / 10f
            scaleX /= 1f - (vel * 0.6f).fastCoerceIn(-0.18f, 0.18f)
            scaleY *= 1f - (vel * 0.25f).fastCoerceIn(-0.18f, 0.18f)
        }
        .clip(shape)
        .background(
            color =
                if (isLight) {
                    Color.White.copy(alpha = 0.62f)
                } else {
                    Color.White.copy(alpha = 0.20f)
                },
            shape = shape,
        )
        .background(color = primaryTint.copy(alpha = 0.08f), shape = shape)
        .border(
            width = 0.75.dp,
            brush =
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.12f),
                    ),
                ),
            shape = shape,
        )
}
