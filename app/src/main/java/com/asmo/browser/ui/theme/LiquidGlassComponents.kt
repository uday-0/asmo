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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassMotion {
    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> pressSpring() = spring<T>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> playfulSpring() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMediumLow,
    )
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    borderWidth: Dp = 0.9.dp,
    elevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalAsmoGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && onClick != null) 0.94f else 1f,
        animationSpec = GlassMotion.pressSpring(),
        label = "glassPressScale",
    )

    val fillColor = fillColorOverride
        ?: if (elevated) palette.glassElevatedFill else palette.glassFill

    val topGloss = Brush.verticalGradient(
        colors = if (palette.isDark) {
            listOf(Color(0x16FFFFFF), Color.Transparent)
        } else {
            listOf(Color(0x66FFFFFF), Color(0x0DFFFFFF))
        },
    )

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
            .background(topGloss, shape)
            .border(
                border = BorderStroke(borderWidth, palette.specularBorderBrush()),
                shape = shape,
            )
            .then(clickableModifier),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun GlassCapsule(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    elevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        elevation = elevation,
        onClick = onClick,
        enabled = enabled,
        content = content,
    )
}

@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    enabled: Boolean = true,
    elevated: Boolean = false,
    fillColorOverride: Color? = null,
    elevation: Dp = 12.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        elevated = elevated,
        fillColorOverride = fillColorOverride,
        elevation = elevation,
        onClick = onClick,
        enabled = enabled,
        content = content,
    )
}
