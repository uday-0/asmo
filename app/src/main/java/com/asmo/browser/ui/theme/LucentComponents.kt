package com.asmo.browser.ui.theme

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
        dampingRatio = 0.80f,
        stiffness = 360f,
    )

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.70f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> playfulSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 340f,
    )
}

@Composable
fun LucentSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    borderColorOverride: Color? = null,
    borderWidth: Dp = 0.75.dp,
    elevation: Dp = 10.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalLucentPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && onClick != null) 0.94f else 1f,
        animationSpec = LucentMotion.pressSpring(),
        label = "lucentPressScale",
    )

    val fillColor = fillColorOverride
        ?: if (elevated) palette.elevatedFill else palette.surfaceFill
    val borderColor = borderColorOverride ?: palette.hairlineBorder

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

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor,
            )
            .clip(shape)
            .background(fillColor, shape)
            .border(
                border = BorderStroke(borderWidth, borderColor),
                shape = shape,
            )
            .then(clickableModifier),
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
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    LucentSurface(
        modifier = modifier,
        shape = CircleShape,
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        borderColorOverride = borderColorOverride,
        elevation = elevation,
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
    content: @Composable BoxScope.() -> Unit,
) {
    LucentSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        borderColorOverride = borderColorOverride,
        elevation = elevation,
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
        elevated = true,
        fillColorOverride = fillColorOverride,
        elevation = elevation,
        content = content,
    )
}
