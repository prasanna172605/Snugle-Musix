package com.snuggle.shared.ui.glass

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import com.snuggle.shared.ui.glass.backdrop.backdrops.LayerBackdrop
import com.snuggle.shared.ui.glass.backdrop.backdrops.layerBackdrop
import com.snuggle.shared.ui.glass.backdrop.backdrops.rememberLayerBackdrop
import com.snuggle.shared.ui.glass.backdrop.drawBackdrop
import com.snuggle.shared.ui.glass.backdrop.effects.blur
import com.snuggle.shared.ui.glass.backdrop.effects.colorControls
import com.snuggle.shared.ui.glass.backdrop.effects.lens
import com.snuggle.shared.ui.glass.backdrop.effects.vibrancy
import com.snuggle.shared.ui.glass.backdrop.highlight.Highlight
import com.snuggle.shared.ui.glass.backdrop.highlight.HighlightStyle
import com.snuggle.shared.ui.glass.backdrop.shadow.InnerShadow
import com.snuggle.shared.ui.glass.backdrop.shadow.Shadow

actual class PlatformAppBackdrop(
    val layerBackdrop: LayerBackdrop,
)

@Composable
actual fun rememberPlatformAppBackdrop(backgroundColor: Color): PlatformAppBackdrop? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PlatformAppBackdrop(
            rememberLayerBackdrop {
                drawRect(backgroundColor)
                drawContent()
            },
        )
    } else {
        null
    }

actual fun Modifier.platformBackdropSource(backdrop: PlatformAppBackdrop?): Modifier =
    if (backdrop != null) this.layerBackdrop(backdrop.layerBackdrop) else this

@Composable
actual fun Modifier.snuggleLiquidGlass(
    config: GlassEffectConfig,
    shape: CornerBasedShape,
    applyEdgeEffects: Boolean,
    blurRadiusDp: Float,
): Modifier {
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val fallbackTint =
            if (config.surfaceTintColor.isSpecified) {
                config.surfaceTintColor
            } else if (isLight) {
                Color(0xFFFAFAFA)
            } else {
                Color(0xFF1A1A20)
            }
        return this.background(fallbackTint.copy(alpha = 0.72f), shape)
    }
    val backdrop = LocalAppBackdrop.current?.layerBackdrop ?: return this
    val density = LocalDensity.current
    val resolutionScale = glassResolutionScale(blurRadiusDp)
    val blurPx = with(density) { blurRadiusDp.dp.toPx() } * resolutionScale
    val saturation = glassSaturation(config.vibrancy)
    val lensHeightPx = with(density) { (config.lensHeight * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val lensAmountPx = with(density) { (config.lensAmount * LENS_MAX_DP).dp.toPx() } * resolutionScale
    val surfaceTintColor =
        if (config.surfaceTintColor.isSpecified) {
            config.surfaceTintColor
        } else if (isLight) {
            Color(0xFFFAFAFA)
        } else {
            Color(0xFF121212)
        }

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (saturation != 1f) {
                colorControls(saturation = saturation)
            }
            if (blurPx > 0f) {
                blur(blurPx)
            }
            if (
                applyEdgeEffects &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                (lensHeightPx > 0f || lensAmountPx > 0f)
            ) {
                lens(
                    refractionHeight = lensHeightPx,
                    refractionAmount = lensAmountPx,
                    depthEffect = config.depthEffect,
                    chromaticAberration = config.chromaticAberration,
                )
            }
        },
        highlight = if (applyEdgeEffects) ({ Highlight.Default }) else null,
        shadow = if (applyEdgeEffects) ({ Shadow.Default }) else null,
        onDrawSurface = {
            if (config.surfaceOpacity > 0f) {
                drawRect(
                    color = surfaceTintColor.copy(alpha = config.surfaceOpacity),
                    size = size,
                )
            }
        },
        backdropScale = resolutionScale,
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
    val backdrop = LocalAppBackdrop.current?.layerBackdrop
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || backdrop == null) {
        return this.background(
            color =
                if (isLight) {
                    Color.White.copy(alpha = 0.65f)
                } else {
                    Color.White.copy(alpha = 0.22f)
                },
            shape = shape,
        )
    }
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            colorControls(
                brightness = if (isLight) 0.05f else 0.07f,
                contrast = 1f,
                saturation = 1.6f,
            )
            blur(6.dp.toPx())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = 12.dp.toPx() * (0.4f + 0.6f * pressProgress),
                    refractionAmount = 16.dp.toPx() * (0.4f + 0.6f * pressProgress),
                    depthEffect = config.depthEffect,
                    chromaticAberration = config.chromaticAberration,
                )
            }
        },
        highlight = {
            Highlight(
                width = 0.75.dp,
                alpha = 0.72f,
                style = HighlightStyle.Default(color = Color.White.copy(alpha = 0.6f)),
            )
        },
        shadow = { Shadow(radius = 6.dp, alpha = 0.35f) },
        innerShadow = {
            InnerShadow(radius = 8.dp * pressProgress, alpha = pressProgress * 0.6f)
        },
        layerBlock = {
            scaleX = scaleXFactor
            scaleY = scaleYFactor
            val vel = velocity / 10f
            scaleX /= 1f - (vel * 0.75f).fastCoerceIn(-0.22f, 0.22f)
            scaleY *= 1f - (vel * 0.25f).fastCoerceIn(-0.22f, 0.22f)
        },
        onDrawSurface = {
            drawRect(
                color =
                    if (isLight) {
                        Color.White.copy(alpha = 0.32f)
                    } else {
                        Color.White.copy(alpha = 0.14f)
                    },
                size = size,
            )
            drawRect(color = primaryTint.copy(alpha = 0.08f), size = size)
        },
    )
}
