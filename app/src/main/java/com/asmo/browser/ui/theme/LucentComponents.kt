package com.asmo.browser.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.asmo.browser.engine.FluidMotionStyle

object LucentMotion {
    fun <T> collapseSpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.85f, stiffness = 380f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.94f, stiffness = 520f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 120)
    }

    fun <T> snappySpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.76f, stiffness = 400f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.92f, stiffness = 560f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 110)
    }

    fun <T> bubblySpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.55f, stiffness = 420f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.86f, stiffness = 560f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 110)
    }

    fun <T> tabSlideSpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.82f, stiffness = 420f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.94f, stiffness = 560f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 120)
    }

    fun <T> playfulSpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.68f, stiffness = 380f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.90f, stiffness = 520f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 110)
    }

    fun <T> gridReflowSpring(style: FluidMotionStyle = FluidMotionStyle.BUBBLY): FiniteAnimationSpec<T> = when (style) {
        FluidMotionStyle.BUBBLY -> spring(dampingRatio = 0.78f, stiffness = 460f)
        FluidMotionStyle.CRISP -> spring(dampingRatio = 0.94f, stiffness = 600f)
        FluidMotionStyle.REDUCED -> tween(durationMillis = 110)
    }
}

@Composable
fun rememberLucentHapticTrigger(): (HapticFeedbackType) -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalLucentVisualConfig.current.hapticsEnabled
    return remember(haptics, enabled) {
        { type ->
            if (enabled) {
                haptics.performHapticFeedback(type)
            }
        }
    }
}

@Composable
fun LucentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadiusDp: Dp = 28.dp,
    isCapsule: Boolean = false,
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 10.dp,
    blurRadius: Dp = 22.dp,
    refractionStrengthDp: Dp = 6.dp,
    scaleMultiplier: Float = 1f,
    glowIntensity: Float = 0f,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val backdropState = LocalLucentBackdropState.current
    val visualConfig = LocalLucentVisualConfig.current
    val isWindowHosted = LocalLucentWindowHosted.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleTarget = if (isPressed && enabled && onClick != null) {
        if (visualConfig.motionStyle == FluidMotionStyle.REDUCED || visualConfig.batterySaverMode) 0.985f else 0.945f
    } else {
        1f
    }
    val pressScale by animateFloatAsState(
        targetValue = pressScaleTarget,
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "lucentBubblyPressScale",
    )

    val combinedGlowTarget = (if (isPressed && enabled && onClick != null) 0.55f else 0f)
        .coerceAtLeast(glowIntensity.coerceIn(0f, 1f))
    val animatedGlow by animateFloatAsState(
        targetValue = combinedGlowTarget,
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "lucentLuminescenceGlow",
    )

    val targetFill = if (fillColorOverride != null) {
        fillColorOverride
    } else if (isWindowHosted) {
        palette.adaptiveSurfaceFill(
            isPrivate = isPrivateMode,
            elevated = elevated,
            hardwareBlurActive = hwBlurActive,
        )
    } else {
        val baseFill = palette.surfaceFill(isPrivate = isPrivateMode, elevated = elevated)
        baseFill.copy(alpha = (baseFill.alpha * visualConfig.fillAlphaMultiplier).coerceIn(0.18f, 0.94f))
    }
    val animatedFill by animateColorAsState(
        targetValue = targetFill,
        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
        label = "lucentSurfaceFill",
    )

    val targetBorder = borderColorOverride ?: palette.hairlineBorder(isPrivateMode)
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder.copy(
            alpha = (targetBorder.alpha + animatedGlow * 0.26f).coerceIn(0f, 0.72f),
        ),
        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
        label = "lucentSurfaceBorder",
    )

    val effectiveBlur = blurRadius * visualConfig.blurMultiplier
    val effectiveRefraction = refractionStrengthDp * visualConfig.refractionMultiplier
    val opticalStyle = remember(effectiveBlur, cornerRadiusDp, isCapsule, effectiveRefraction) {
        LucentOpticalStyle(
            blurRadius = effectiveBlur,
            cornerRadius = cornerRadiusDp,
            isCapsule = isCapsule,
            refractionStrengthDp = effectiveRefraction,
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    val finalScale = pressScale * scaleMultiplier

    val effectiveShadow = if (isWindowHosted) 0.dp else elevation
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = finalScale
                scaleY = finalScale
            }
            .then(
                if (effectiveShadow > 0.dp) {
                    Modifier.shadow(
                        elevation = effectiveShadow,
                        shape = shape,
                        ambientColor = palette.shadowColor,
                        spotColor = palette.shadowColor,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .then(
                if (backdropState != null && !isWindowHosted && !visualConfig.batterySaverMode) {
                    Modifier.lucentOpticalBackdrop(
                        state = backdropState,
                        style = opticalStyle,
                    )
                } else {
                    Modifier
                },
            )
            .background(animatedFill, shape)
            .drawBehind {
                val minDim = size.minDimension.coerceAtLeast(1f)
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val frostAlpha = (palette.innerFrostLuminance.alpha * visualConfig.luminanceBoost) +
                    animatedGlow * palette.activeGlowColor.alpha
                if (frostAlpha > 0.005f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (frostAlpha * 0.90f).coerceIn(0f, 0.62f)),
                                Color.White.copy(alpha = (frostAlpha * 0.38f).coerceIn(0f, 0.30f)),
                            ),
                            center = center,
                            radius = size.maxDimension.coerceAtLeast(minDim) * 0.74f,
                        ),
                    )
                }
            }
            .border(
                border = BorderStroke(borderWidth, animatedBorder),
                shape = shape,
            )
            .then(clickableModifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun LucentPressTarget(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    onPressedChange: ((Boolean) -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed, enabled) {
        onPressedChange?.invoke(isPressed && enabled)
    }
    DisposableEffect(Unit) {
        onDispose { onPressedChange?.invoke(false) }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) {
            if (visualConfig.motionStyle == FluidMotionStyle.REDUCED) 0.98f else 0.92f
        } else {
            1f
        },
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "lucentTargetScale",
    )
    val pillGlowAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) {
            if (palette.isDark) 0.20f else 0.34f
        } else {
            0f
        },
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "lucentTargetGlow",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .clip(shape)
            .background(Color.White.copy(alpha = pillGlowAlpha), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun LucentCapsule(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 10.dp,
    blurRadius: Dp = 22.dp,
    scaleMultiplier: Float = 1f,
    glowIntensity: Float = 0f,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    LucentSurface(
        modifier = modifier,
        shape = CircleShape,
        isCapsule = true,
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        borderColorOverride = borderColorOverride,
        borderWidth = borderWidth,
        elevation = elevation,
        blurRadius = blurRadius,
        scaleMultiplier = scaleMultiplier,
        glowIntensity = glowIntensity,
        onClick = onClick,
        enabled = enabled,
        content = content,
    )
}

@Composable
fun LucentCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    enabled: Boolean = true,
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    elevation: Dp = 10.dp,
    glowIntensity: Float = 0f,
    content: @Composable BoxScope.() -> Unit,
) {
    LucentSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        isCapsule = true,
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        borderColorOverride = borderColorOverride,
        elevation = elevation,
        glowIntensity = glowIntensity,
        onClick = onClick,
        enabled = enabled,
        content = content,
    )
}

@Composable
fun LucentDialogSurface(
    modifier: Modifier = Modifier,
    fillColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    elevation: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    LucentSurface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        cornerRadiusDp = 28.dp,
        isCapsule = false,
        elevated = true,
        fillColorOverride = fillColorOverride,
        borderColorOverride = borderColorOverride,
        elevation = elevation,
        blurRadius = 26.dp,
        content = content,
    )
}

@Composable
fun LucentSettingsCardSurface(
    modifier: Modifier = Modifier,
    elevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLucentPalette.current
    LucentSurface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        cornerRadiusDp = 28.dp,
        isCapsule = false,
        elevated = false,
        fillColorOverride = palette.settingsCardFill,
        borderColorOverride = palette.settingsBorder,
        elevation = elevation,
        blurRadius = 18.dp,
        content = content,
    )
}
