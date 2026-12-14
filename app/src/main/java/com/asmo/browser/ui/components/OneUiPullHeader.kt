package com.asmo.browser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LucentMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class OneUiHeaderController(
    val maxExpandPx: Float,
    private val scope: CoroutineScope,
) {
    val expandOffsetPx = Animatable(0f)

    val expandFraction: Float
        get() = (expandOffsetPx.value / maxExpandPx.coerceAtLeast(1f)).coerceIn(0f, 1f)

    val nestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < 0f && expandOffsetPx.value > 0f) {
                val delta = available.y.coerceAtLeast(-expandOffsetPx.value)
                scope.launch {
                    expandOffsetPx.snapTo((expandOffsetPx.value + delta).coerceIn(0f, maxExpandPx))
                }
                return Offset(0f, delta)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (available.y > 0f && source == NestedScrollSource.UserInput) {
                val room = (maxExpandPx - expandOffsetPx.value).coerceAtLeast(0f)
                if (room > 0f) {
                    val pull = (available.y * 0.72f).coerceAtMost(room)
                    scope.launch {
                        expandOffsetPx.snapTo((expandOffsetPx.value + pull).coerceIn(0f, maxExpandPx))
                    }
                    return Offset(0f, available.y)
                }
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val current = expandOffsetPx.value
            if (current > 0f && current < maxExpandPx) {
                val shouldExpand = current >= maxExpandPx * 0.40f ||
                    (available.y > 380f && current >= maxExpandPx * 0.14f)
                expandOffsetPx.animateTo(
                    targetValue = if (shouldExpand) maxExpandPx else 0f,
                    animationSpec = LucentMotion.snappySpring(),
                )
            }
            return Velocity.Zero
        }
    }

    fun collapse() {
        scope.launch {
            expandOffsetPx.animateTo(0f, LucentMotion.snappySpring())
        }
    }
}

@Composable
fun rememberOneUiHeaderController(expandFractionOfScreen: Float = 0.28f): OneUiHeaderController {
    val windowHeightPx = LocalWindowInfo.current.containerSize.height.toFloat()
    val maxExpandPx = (windowHeightPx * expandFractionOfScreen).coerceAtLeast(160f)
    val scope = rememberCoroutineScope()
    return remember(maxExpandPx, scope) {
        OneUiHeaderController(maxExpandPx = maxExpandPx, scope = scope)
    }
}

@Composable
fun OneUiPullTitleSpacer(
    title: String,
    controller: OneUiHeaderController,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val density = LocalDensity.current
    val heightDp: Dp = with(density) { controller.expandOffsetPx.value.toDp() }
    val fraction = controller.expandFraction

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp),
        contentAlignment = Alignment.Center,
    ) {
        if (fraction > 0.04f) {
            Text(
                text = title,
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 36.sp,
                letterSpacing = (-0.8).sp,
                color = palette.primaryText,
                modifier = Modifier.graphicsLayer {
                    val normalized = ((fraction - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    alpha = normalized
                    val scale = 0.80f + 0.20f * normalized
                    scaleX = scale
                    scaleY = scale
                },
            )
        }
    }
}
