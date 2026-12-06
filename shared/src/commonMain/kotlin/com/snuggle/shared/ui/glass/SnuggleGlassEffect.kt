package com.snuggle.shared.ui.glass

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.snuggle.shared.settings.Settings

@Stable
data class GlassEffectConfig(
    val globalEnabled: Boolean = false,
    val vibrancy: Float = 1f,
    val blurRadius: Float = 8f,
    val lensHeight: Float = 0.5f,
    val lensAmount: Float = 0.5f,
    val chromaticAberration: Boolean = true,
    val depthEffect: Boolean = true,
    val surfaceTintColor: Color = Color.Unspecified,
    val surfaceOpacity: Float = 0.4f,
    val textColor: Color = Color.Unspecified,
    val playerEnabled: Boolean = true,
    val miniPlayerEnabled: Boolean = true,
    val navBarEnabled: Boolean = true,
) {
    fun isEnabledFor(component: GlassComponent): Boolean =
        globalEnabled &&
            when (component) {
                GlassComponent.PLAYER -> playerEnabled
                GlassComponent.MINI_PLAYER -> miniPlayerEnabled
                GlassComponent.NAV_BAR -> navBarEnabled
            }
}

enum class GlassComponent {
    PLAYER,
    MINI_PLAYER,
    NAV_BAR,
}

internal const val LENS_MAX_DP = 48f
internal const val MIN_GLASS_RESOLUTION_SCALE = 0.33f
internal const val FULL_QUALITY_BLUR_DP = 8f

fun glassResolutionScale(blurRadiusDp: Float): Float {
    val t = (blurRadiusDp / FULL_QUALITY_BLUR_DP).coerceIn(0f, 1f)
    return 1f - t * (1f - MIN_GLASS_RESOLUTION_SCALE)
}

fun glassSaturation(vibrancy: Float): Float = 1f + 0.5f * vibrancy.coerceIn(0f, 2f)

@Composable
fun rememberGlassEffectConfig(): GlassEffectConfig {
    val settings = Settings.shared
    val globalEnabled = settings.liquidGlassEnabled
    val vibrancy = settings.liquidGlassVibrancy
    val blurRadius = settings.liquidGlassBlurRadius
    val lensHeight = settings.liquidGlassLensHeight
    val lensAmount = settings.liquidGlassLensAmount
    val chromaticAberration = settings.liquidGlassChromaticAberration
    val depthEffect = settings.liquidGlassDepthEffect
    val surfaceTintColorInt = settings.liquidGlassSurfaceTintColor
    val surfaceOpacity = settings.liquidGlassSurfaceOpacity
    val textColorInt = settings.liquidGlassTextColor
    val playerEnabled = settings.liquidGlassPlayerEnabled
    val miniPlayerEnabled = settings.liquidGlassMiniPlayerEnabled
    val navBarEnabled = settings.liquidGlassNavBarEnabled
    return remember(
        globalEnabled,
        vibrancy,
        blurRadius,
        lensHeight,
        lensAmount,
        chromaticAberration,
        depthEffect,
        surfaceTintColorInt,
        surfaceOpacity,
        textColorInt,
        playerEnabled,
        miniPlayerEnabled,
        navBarEnabled,
    ) {
        GlassEffectConfig(
            globalEnabled = globalEnabled,
            vibrancy = vibrancy,
            blurRadius = blurRadius,
            lensHeight = lensHeight,
            lensAmount = lensAmount,
            chromaticAberration = chromaticAberration,
            depthEffect = depthEffect,
            surfaceTintColor = if (surfaceTintColorInt == 0) Color.Unspecified else Color(surfaceTintColorInt),
            surfaceOpacity = surfaceOpacity,
            textColor = if (textColorInt == 0) Color.Unspecified else Color(textColorInt),
            playerEnabled = playerEnabled,
            miniPlayerEnabled = miniPlayerEnabled,
            navBarEnabled = navBarEnabled,
        )
    }
}

val LocalGlassEffectConfig = staticCompositionLocalOf { GlassEffectConfig() }

expect class PlatformAppBackdrop

val LocalAppBackdrop = staticCompositionLocalOf<PlatformAppBackdrop?> { null }

@Composable
expect fun rememberPlatformAppBackdrop(backgroundColor: Color = MaterialTheme.colorScheme.surface): PlatformAppBackdrop?

expect fun Modifier.platformBackdropSource(backdrop: PlatformAppBackdrop?): Modifier

@Composable
expect fun Modifier.snuggleLiquidGlass(
    config: GlassEffectConfig,
    shape: CornerBasedShape = RoundedCornerShape(0.dp),
    applyEdgeEffects: Boolean = true,
    blurRadiusDp: Float = config.blurRadius,
): Modifier

@Composable
expect fun Modifier.snuggleLiquidGlassTabIndicator(
    config: GlassEffectConfig,
    shape: CornerBasedShape,
    pressProgress: Float,
    scaleXFactor: Float,
    scaleYFactor: Float,
    velocity: Float,
): Modifier
