package com.asmo.browser.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object LucentMotion {
    fun <T> collapseSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = 380f,
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.76f,
        stiffness = 400f,
    )

    fun <T> bubblySpring() = spring<T>(
        dampingRatio = 0.55f,
        stiffness = 420f,
    )

    fun <T> tabSlideSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 420f,
    )

    fun <T> playfulSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = 380f,
    )

    fun <T> gridReflowSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 460f,
    )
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

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled && onClick != null) 0.945f else 1f,
        animationSpec = LucentMotion.bubblySpring(),
        label = "lucentBubblyPressScale",
    )

    val combinedGlowTarget = (if (isPressed && enabled && onClick != null) 0.55f else 0f)
        .coerceAtLeast(glowIntensity.coerceIn(0f, 1f))
    val animatedGlow by animateFloatAsState(
        targetValue = combinedGlowTarget,
        animationSpec = LucentMotion.bubblySpring(),
        label = "lucentLuminescenceGlow",
    )

    val targetFill = fillColorOverride ?: palette.surfaceFill(
        isPrivate = isPrivateMode,
        elevated = elevated,
    )
    val animatedFill by animateColorAsState(
        targetValue = targetFill,
        animationSpec = LucentMotion.snappySpring(),
        label = "lucentSurfaceFill",
    )

    val targetBorder = borderColorOverride ?: palette.hairlineBorder(isPrivateMode)
    val animatedBorder by animateColorAsState(
        targetValue = targetBorder.copy(
            alpha = (targetBorder.alpha + animatedGlow * 0.24f).coerceIn(0f, 0.65f),
        ),
        animationSpec = LucentMotion.snappySpring(),
        label = "lucentSurfaceBorder",
    )

    val opticalStyle = remember(blurRadius, cornerRadiusDp, isCapsule, refractionStrengthDp) {
        LucentOpticalStyle(
            blurRadius = blurRadius,
            cornerRadius = cornerRadiusDp,
            isCapsule = isCapsule,
            refractionStrengthDp = refractionStrengthDp,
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

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = finalScale
                scaleY = finalScale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor,
            )
            .clip(shape)
            .then(
                if (backdropState != null) {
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
                val frostAlpha = palette.innerFrostLuminance.alpha + animatedGlow * palette.activeGlowColor.alpha
                if (frostAlpha > 0.005f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (frostAlpha * 0.85f).coerceIn(0f, 0.55f)),
                                Color.White.copy(alpha = (frostAlpha * 0.35f).coerceIn(0f, 0.28f)),
                            ),
                            center = center,
                            radius = size.maxDimension.coerceAtLeast(minDim) * 0.72f,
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed, enabled) {
        onPressedChange?.invoke(isPressed && enabled)
    }
    DisposableEffect(Unit) {
        onDispose { onPressedChange?.invoke(false) }
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.93f else 1f,
        animationSpec = LucentMotion.bubblySpring(),
        label = "lucentTargetScale",
    )
    val pillGlowAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) {
            if (palette.isDark) 0.16f else 0.30f
        } else {
            0f
        },
        animationSpec = LucentMotion.bubblySpring(),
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
        elevation = elevation,
        blurRadius = 26.dp,
        content = content,
    )
}
