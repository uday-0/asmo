package com.asmo.browser.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class BottomBarMode {
    EXPANDED_BAR,
    COLLAPSED_PILL,
    EDITING_URL,
}

@Stable
class BottomGestureBridge {
    var horizontalSwipeFraction by mutableFloatStateOf(0f)
    var overviewPullProgress by mutableFloatStateOf(0f)
}

private enum class CapsuleDragAxis {
    NONE,
    HORIZONTAL,
    VERTICAL_UP,
}

@Composable
fun CompactBottomBar(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    isPrivateMode: Boolean,
    mode: BottomBarMode,
    gestureBridge: BottomGestureBridge,
    onExpandFromCollapsed: () -> Unit,
    onBeginEditAddress: () -> Unit,
    onCancelEditAddress: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onPrepareOverviewPreview: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditing = mode == BottomBarMode.EDITING_URL

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .then(if (isEditing) Modifier.imePadding() else Modifier)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedContent(
            targetState = isEditing,
            transitionSpec = {
                (fadeIn(LucentMotion.snappySpring()) +
                    slideInVertically(LucentMotion.snappySpring()) { it / 3 } +
                    scaleIn(LucentMotion.snappySpring(), initialScale = 0.96f)) togetherWith
                    (fadeOut(LucentMotion.snappySpring()) +
                        slideOutVertically(LucentMotion.snappySpring()) { it / 4 } +
                        scaleOut(LucentMotion.snappySpring(), targetScale = 0.97f))
            },
            label = "lucentBottomBarMode",
        ) { editing ->
            if (editing) {
                ActiveAddressEditBar(
                    initialUrl = activeTab?.url.orEmpty(),
                    onSubmit = onSubmitAddress,
                    onCancel = onCancelEditAddress,
                )
            } else {
                LucentThreeStateBar(
                    tabs = tabs,
                    activeTab = activeTab,
                    tabIndex = tabIndex,
                    isPrivateMode = isPrivateMode,
                    isCollapsed = mode == BottomBarMode.COLLAPSED_PILL,
                    gestureBridge = gestureBridge,
                    onExpandFromCollapsed = onExpandFromCollapsed,
                    onTapCenterExpanded = onBeginEditAddress,
                    onBack = onBack,
                    onForward = onForward,
                    onReloadOrStop = onReloadOrStop,
                    onSwitchAdjacentTab = onSwitchAdjacentTab,
                    onPrepareOverviewPreview = onPrepareOverviewPreview,
                    onOpenTabOverview = onOpenTabOverview,
                    onOpenMoreMenu = onOpenMoreMenu,
                )
            }
        }
    }
}

@Composable
private fun LucentThreeStateBar(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    isPrivateMode: Boolean,
    isCollapsed: Boolean,
    gestureBridge: BottomGestureBridge,
    onExpandFromCollapsed: () -> Unit,
    onTapCenterExpanded: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onPrepareOverviewPreview: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val collapseProgress by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = LucentMotion.collapseSpring(),
        label = "barCollapseProgress",
    )

    val domainText = activeTab?.displayDomain ?: "Search or enter URL"
    val measuredTextWidthDp = remember(domainText) {
        val result = textMeasurer.measure(
            text = domainText,
            style = TextStyle(
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            ),
            maxLines = 1,
        )
        with(density) { result.size.width.toDp() }
    }

    val canGoBack = activeTab?.canGoBack == true
    val canGoForward = activeTab?.canGoForward == true

    // Side capsules fade gently when lifting center capsule to Tab Overview
    val liftAlphaFade = (1f - gestureBridge.overviewPullProgress * 1.6f).coerceIn(0f, 1f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val expandedLeftWidth = 96.dp
        val expandedRightSize = 56.dp
        val expandedGap = 10.dp
        val expandedCenterWidth = (maxWidth - expandedLeftWidth - expandedRightSize - expandedGap * 2)
            .coerceAtLeast(120.dp)

        val collapsedPillWidth = (measuredTextWidthDp + 44.dp).coerceIn(112.dp, maxWidth * 0.72f)
        val currentCenterWidth = lerp(expandedCenterWidth, collapsedPillWidth, collapseProgress)
        val currentCenterHeight = lerp(56.dp, 40.dp, collapseProgress)

        val currentLeftWidth = lerp(expandedLeftWidth, 0.dp, collapseProgress)
        val currentRightWidth = lerp(expandedRightSize, 0.dp, collapseProgress)
        val currentGap = lerp(expandedGap, 0.dp, collapseProgress)
        val sideAlpha = ((1f - collapseProgress * 2.1f).coerceIn(0f, 1f)) * liftAlphaFade
        val sideScale = 1f - collapseProgress * 0.24f

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            // Left stadium Lucent pill (< >) with larger 25.dp chevrons
            if (currentLeftWidth > 1.dp) {
                LucentCapsule(
                    modifier = Modifier
                        .width(currentLeftWidth)
                        .height(56.dp)
                        .graphicsLayer {
                            alpha = sideAlpha
                            scaleX = sideScale
                            scaleY = sideScale
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .requiredWidth(expandedLeftWidth)
                            .padding(horizontal = 4.dp),
                    ) {
                        NavIconButton(
                            icon = AsmoIcons.ChevronLeft,
                            contentDescription = "Back",
                            enabled = canGoBack && !isCollapsed,
                            onClick = onBack,
                        )
                        Box(
                            modifier = Modifier
                                .width(0.75.dp)
                                .height(22.dp)
                                .background(palette.hairlineDivider),
                        )
                        NavIconButton(
                            icon = AsmoIcons.ChevronRight,
                            contentDescription = "Forward",
                            enabled = canGoForward && !isCollapsed,
                            onClick = onForward,
                        )
                    }
                }
            }

            if (currentGap > 0.5.dp) {
                Spacer(modifier = Modifier.width(currentGap))
            }

            // Center URL Carousel Pill rendered above side pills so hold/lift/glide never clip
            SwipeableUrlCarousel(
                tabs = tabs,
                activeTab = activeTab,
                tabIndex = tabIndex,
                isPrivateMode = isPrivateMode,
                isCollapsed = isCollapsed,
                collapseProgress = collapseProgress,
                gestureBridge = gestureBridge,
                onExpandFromCollapsed = onExpandFromCollapsed,
                onTapCenterExpanded = onTapCenterExpanded,
                onTapSecurityBadge = onOpenMoreMenu,
                onReloadOrStop = onReloadOrStop,
                onSwitchAdjacentTab = onSwitchAdjacentTab,
                onPrepareOverviewPreview = onPrepareOverviewPreview,
                onOpenTabOverview = onOpenTabOverview,
                modifier = Modifier
                    .zIndex(2f)
                    .width(currentCenterWidth)
                    .height(currentCenterHeight),
            )

            if (currentGap > 0.5.dp) {
                Spacer(modifier = Modifier.width(currentGap))
            }

            // Right circular Lucent button (•••)
            if (currentRightWidth > 1.dp) {
                LucentCircleButton(
                    onClick = onOpenMoreMenu,
                    enabled = !isCollapsed,
                    size = currentRightWidth,
                    modifier = Modifier.graphicsLayer {
                        alpha = sideAlpha
                        scaleX = sideScale
                        scaleY = sideScale
                    },
                ) {
                    Icon(
                        imageVector = AsmoIcons.MoreHoriz,
                        contentDescription = "More actions",
                        tint = palette.primaryText,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val iconAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.28f,
        animationSpec = LucentMotion.snappySpring(),
        label = "navButtonAlpha",
    )

    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 46.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.primaryText.copy(alpha = iconAlpha),
            modifier = Modifier.size(25.dp),
        )
    }
}

@Composable
private fun SwipeableUrlCarousel(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    isPrivateMode: Boolean,
    isCollapsed: Boolean,
    collapseProgress: Float,
    gestureBridge: BottomGestureBridge,
    onExpandFromCollapsed: () -> Unit,
    onTapCenterExpanded: () -> Unit,
    onTapSecurityBadge: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onPrepareOverviewPreview: () -> Unit,
    onOpenTabOverview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val latestTabCount by rememberUpdatedState(tabs.size)
    val latestTabIndex by rememberUpdatedState(tabIndex)
    val latestCollapsed by rememberUpdatedState(isCollapsed)
    val latestOnSwitchTab by rememberUpdatedState(onSwitchAdjacentTab)
    val latestOnPreparePreview by rememberUpdatedState(onPrepareOverviewPreview)
    val latestOnOpenOverview by rememberUpdatedState(onOpenTabOverview)

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val holdScale = remember { Animatable(1f) }
    val holdGlow = remember { Animatable(0f) }

    var slotWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isHoldActivated by remember { mutableStateOf(false) }

    val gapPx = with(density) { 14.dp.toPx() }
    val maxBoundaryNudgePx = with(density) { 2.5.dp.toPx() }
    val boundaryGlowRangePx = with(density) { 64.dp.toPx() }
    val boundaryHapticTriggerPx = with(density) { 16.dp.toPx() }
    val holdLiftCommitPx = with(density) { 72.dp.toPx() }
    val horizontalVelocityThreshold = with(density) { 520.dp.toPx() }
    val verticalVelocityThreshold = with(density) { 460.dp.toPx() }
    val touchSlop = viewConfig.touchSlop

    // NO clipToBounds() so carousel glide and upward lift move freely across the screen!
    Box(
        modifier = modifier
            .onSizeChanged { slotWidthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    var axis = CapsuleDragAxis.NONE
                    var totalDx = 0f
                    var totalDy = 0f
                    var firedBoundaryHaptic = false
                    var firedVerticalThresholdHaptic = false
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    isHoldActivated = false
                    val holdTimerJob = scope.launch {
                        delay(180L)
                        if (axis == CapsuleDragAxis.NONE) {
                            isHoldActivated = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnPreparePreview()
                            gestureBridge.overviewPullProgress = 0.08f
                            launch { holdScale.animateTo(1.055f, LucentMotion.bubblySpring()) }
                            launch { holdGlow.animateTo(1f, LucentMotion.bubblySpring()) }
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break

                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (axis == CapsuleDragAxis.NONE) {
                            if (isHoldActivated && totalDy < -4f) {
                                axis = CapsuleDragAxis.VERTICAL_UP
                                isDragging = true
                            } else if (!isHoldActivated && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                                holdTimerJob.cancel()
                                if (!latestCollapsed && abs(totalDx) >= abs(totalDy)) {
                                    axis = CapsuleDragAxis.HORIZONTAL
                                    isDragging = true
                                } else if (totalDy < -touchSlop && abs(totalDy) > abs(totalDx)) {
                                    axis = CapsuleDragAxis.VERTICAL_UP
                                    isDragging = true
                                    isHoldActivated = true
                                    latestOnPreparePreview()
                                    scope.launch {
                                        holdScale.animateTo(1.055f, LucentMotion.bubblySpring())
                                        holdGlow.animateTo(1f, LucentMotion.bubblySpring())
                                    }
                                }
                            }
                        }

                        when (axis) {
                            CapsuleDragAxis.HORIZONTAL -> {
                                change.consume()
                                val hasValidTarget = if (totalDx > 0f) {
                                    latestTabIndex > 0
                                } else {
                                    latestTabIndex >= 0 && latestTabIndex < latestTabCount - 1
                                }

                                val stride = (slotWidthPx + gapPx).coerceAtLeast(1f)
                                if (hasValidTarget) {
                                    val clamped = totalDx.coerceIn(-stride, stride)
                                    val fraction = (clamped / stride).coerceIn(-1f, 1f)
                                    gestureBridge.horizontalSwipeFraction = fraction
                                    scope.launch {
                                        dragX.snapTo(clamped)
                                        holdGlow.snapTo((abs(fraction) * 0.45f).coerceIn(0f, 0.45f))
                                    }
                                } else {
                                    // Boundary: anchor pill in place (<=2.5dp micro-nudge) and glow glass
                                    gestureBridge.horizontalSwipeFraction = 0f
                                    val nudge = (totalDx * 0.04f).coerceIn(-maxBoundaryNudgePx, maxBoundaryNudgePx)
                                    val boundaryStrength = (abs(totalDx) / boundaryGlowRangePx).coerceIn(0f, 1f)
                                    if (!firedBoundaryHaptic && abs(totalDx) >= boundaryHapticTriggerPx) {
                                        firedBoundaryHaptic = true
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    scope.launch {
                                        dragX.snapTo(nudge)
                                        holdGlow.snapTo(boundaryStrength)
                                    }
                                }
                            }

                            CapsuleDragAxis.VERTICAL_UP -> {
                                change.consume()
                                val offsetY = totalDy.coerceAtMost(0f)
                                val pullFraction = (abs(offsetY) / holdLiftCommitPx).coerceIn(0.08f, 1.25f)
                                if (!firedVerticalThresholdHaptic && abs(offsetY) >= holdLiftCommitPx) {
                                    firedVerticalThresholdHaptic = true
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                gestureBridge.overviewPullProgress = pullFraction
                                scope.launch {
                                    dragY.snapTo(offsetY)
                                }
                            }

                            CapsuleDragAxis.NONE -> Unit
                        }
                    }

                    holdTimerJob.cancel()

                    when {
                        axis == CapsuleDragAxis.HORIZONTAL -> {
                            val velocityX = velocityTracker.calculateVelocity().x
                            val stride = (slotWidthPx + gapPx).coerceAtLeast(1f)
                            val threshold = slotWidthPx * 0.28f
                            val currentOffset = dragX.value

                            val switchDelta = when {
                                latestTabIndex < latestTabCount - 1 &&
                                    currentOffset < 0f &&
                                    (currentOffset <= -threshold || velocityX <= -horizontalVelocityThreshold) -> 1
                                latestTabIndex > 0 &&
                                    currentOffset > 0f &&
                                    (currentOffset >= threshold || velocityX >= horizontalVelocityThreshold) -> -1
                                else -> 0
                            }

                            scope.launch {
                                val settleSpec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = 520f,
                                )
                                if (switchDelta > 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    gestureBridge.horizontalSwipeFraction = -1f
                                    dragX.animateTo(-stride, settleSpec, initialVelocity = velocityX)
                                    latestOnSwitchTab(1)
                                    dragX.snapTo(0f)
                                    holdGlow.snapTo(0f)
                                    gestureBridge.horizontalSwipeFraction = 0f
                                } else if (switchDelta < 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    gestureBridge.horizontalSwipeFraction = 1f
                                    dragX.animateTo(stride, settleSpec, initialVelocity = velocityX)
                                    latestOnSwitchTab(-1)
                                    dragX.snapTo(0f)
                                    holdGlow.snapTo(0f)
                                    gestureBridge.horizontalSwipeFraction = 0f
                                } else {
                                    gestureBridge.horizontalSwipeFraction = 0f
                                    launch { dragX.animateTo(0f, LucentMotion.bubblySpring()) }
                                    launch { holdGlow.animateTo(0f, LucentMotion.bubblySpring()) }
                                }
                                isDragging = false
                                isHoldActivated = false
                            }
                        }

                        axis == CapsuleDragAxis.VERTICAL_UP || isHoldActivated -> {
                            val velocityY = velocityTracker.calculateVelocity().y
                            val currentDragY = dragY.value
                            val shouldCommitOverview = axis == CapsuleDragAxis.VERTICAL_UP &&
                                (currentDragY <= -holdLiftCommitPx ||
                                    (velocityY <= -verticalVelocityThreshold && currentDragY < -holdLiftCommitPx * 0.25f))

                            scope.launch {
                                if (shouldCommitOverview) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnOpenOverview()
                                }
                                launch { dragY.animateTo(0f, LucentMotion.snappySpring()) }
                                launch { holdScale.animateTo(1f, LucentMotion.bubblySpring()) }
                                launch { holdGlow.animateTo(0f, LucentMotion.bubblySpring()) }
                                gestureBridge.overviewPullProgress = 0f
                                isDragging = false
                                isHoldActivated = false
                            }
                        }

                        else -> {
                            isDragging = false
                            isHoldActivated = false
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val currentOffset = dragX.value
        val stride = (slotWidthPx + gapPx).coerceAtLeast(1f)
        val dragProgress = (abs(currentOffset) / stride).coerceIn(0f, 1f)

        // Incoming adjacent capsule gliding smoothly into center (only for valid neighbor tabs)
        if (currentOffset > 2f && tabIndex > 0 && slotWidthPx > 0f) {
            val prevTab = tabs.getOrNull(tabIndex - 1)
            if (prevTab != null) {
                val incomingAlpha = (dragProgress * 1.18f).coerceIn(0f, 1f)
                val incomingScale = 0.88f + 0.12f * dragProgress
                CarouselUrlCapsuleItem(
                    tab = prevTab,
                    isPrivateMode = isPrivateMode,
                    collapseProgress = 0f,
                    isCollapsed = false,
                    isInteractive = false,
                    scaleMultiplier = incomingScale,
                    glowIntensity = 0.2f * dragProgress,
                    onTapCenter = {},
                    onTapSecurityBadge = {},
                    onReloadOrStop = {},
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = currentOffset - stride * 0.85f
                            alpha = incomingAlpha
                        },
                )
            }
        } else if (currentOffset < -2f && tabIndex in 0 until tabs.lastIndex && slotWidthPx > 0f) {
            val nextTab = tabs[tabIndex + 1]
            val incomingAlpha = (dragProgress * 1.18f).coerceIn(0f, 1f)
            val incomingScale = 0.88f + 0.12f * dragProgress
            CarouselUrlCapsuleItem(
                tab = nextTab,
                isPrivateMode = isPrivateMode,
                collapseProgress = 0f,
                isCollapsed = false,
                isInteractive = false,
                scaleMultiplier = incomingScale,
                glowIntensity = 0.2f * dragProgress,
                onTapCenter = {},
                onTapSecurityBadge = {},
                onReloadOrStop = {},
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = currentOffset + stride * 0.85f
                        alpha = incomingAlpha
                    },
            )
        }

        // Active tab URL capsule with soft alpha feather near side icons and upward slide freedom
        val hasValidSwipeNeighbor = (currentOffset > 0f && tabIndex > 0) ||
            (currentOffset < 0f && tabIndex in 0 until tabs.lastIndex)
        val outgoingAlpha = if (hasValidSwipeNeighbor) {
            (1f - dragProgress * 1.18f).coerceIn(0f, 1f)
        } else {
            1f
        }
        val outgoingScale = if (hasValidSwipeNeighbor) {
            1f - dragProgress * 0.08f
        } else {
            holdScale.value
        }

        CarouselUrlCapsuleItem(
            tab = activeTab,
            isPrivateMode = isPrivateMode,
            collapseProgress = collapseProgress,
            isCollapsed = isCollapsed,
            isInteractive = !isDragging && !isHoldActivated,
            scaleMultiplier = outgoingScale,
            glowIntensity = holdGlow.value,
            onTapCenter = {
                if (isCollapsed) {
                    onExpandFromCollapsed()
                } else {
                    onTapCenterExpanded()
                }
            },
            onTapSecurityBadge = onTapSecurityBadge,
            onReloadOrStop = onReloadOrStop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = currentOffset
                    translationY = dragY.value
                    alpha = outgoingAlpha
                },
        )
    }
}

@Composable
private fun CarouselUrlCapsuleItem(
    tab: BrowserTab?,
    isPrivateMode: Boolean,
    collapseProgress: Float,
    isCollapsed: Boolean,
    isInteractive: Boolean,
    scaleMultiplier: Float,
    glowIntensity: Float,
    onTapCenter: () -> Unit,
    onTapSecurityBadge: () -> Unit,
    onReloadOrStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current

    val url = tab?.url.orEmpty()
    val isHome = tab?.isHomeScreen != false
    val isHttps = url.startsWith("https://", ignoreCase = true)
    val isLoading = tab != null && tab.isLoading && !isHome
    val labelText = if (isHome) {
        "Search or enter URL"
    } else {
        tab.displayDomain
    }

    val accessoryAlpha = (1f - collapseProgress * 2.4f).coerceIn(0f, 1f)
    val showAccessories = accessoryAlpha > 0.05f && !isCollapsed
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading) tab.loadingProgress.coerceIn(0.06f, 1f) else 0f,
        animationSpec = LucentMotion.snappySpring(),
        label = "lucentCapsuleProgress",
    )

    LucentCapsule(
        modifier = modifier,
        scaleMultiplier = scaleMultiplier,
        glowIntensity = glowIntensity,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = lerp(12.dp, 14.dp, collapseProgress)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showAccessories) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { alpha = accessoryAlpha }
                            .clip(CircleShape)
                            .clickable(
                                enabled = isInteractive,
                                onClick = onTapSecurityBadge,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                isPrivateMode -> AsmoIcons.PrivateMask
                                isHome -> AsmoIcons.Search
                                isHttps -> AsmoIcons.Lock
                                else -> AsmoIcons.Globe
                            },
                            contentDescription = when {
                                isPrivateMode -> "Private mode"
                                isHome -> "Search"
                                else -> "Page info"
                            },
                            tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            enabled = isInteractive,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onTapCenter,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelText,
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (collapseProgress > 0.5f) 13.sp else 15.sp,
                        color = if (isHome && !isCollapsed) palette.secondaryText else palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                if (showAccessories) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { alpha = accessoryAlpha }
                            .clip(CircleShape)
                            .clickable(
                                enabled = isInteractive && !isHome,
                                onClick = onReloadOrStop,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!isHome) {
                            Icon(
                                imageVector = if (isLoading) AsmoIcons.Close else AsmoIcons.Reload,
                                contentDescription = if (isLoading) "Stop loading" else "Reload page",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (isLoading && animatedProgress > 0f && !isCollapsed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(2.dp)
                        .padding(horizontal = 24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(palette.activeAccent(isPrivateMode)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveAddressEditBar(
    initialUrl: String,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var fieldValue by remember(initialUrl) {
        mutableStateOf(
            TextFieldValue(
                text = initialUrl,
                selection = TextRange(0, initialUrl.length),
            ),
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun submitInput() {
        val query = fieldValue.text.trim()
        keyboardController?.hide()
        focusManager.clearFocus()
        if (query.isNotEmpty()) {
            onSubmit(query)
        } else {
            onCancel()
        }
    }

    fun dismissEdit() {
        keyboardController?.hide()
        focusManager.clearFocus()
        onCancel()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LucentCapsule(
            elevated = true,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AsmoIcons.Search,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (fieldValue.text.isEmpty()) {
                        Text(
                            text = "Search or enter URL",
                            fontFamily = GeistFontFamily,
                            fontSize = 15.sp,
                            color = palette.secondaryText.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { fieldValue = it },
                        singleLine = true,
                        maxLines = 1,
                        textStyle = TextStyle(
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Normal,
                            color = palette.primaryText,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(activeAccent),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Go,
                            keyboardType = KeyboardType.Uri,
                            autoCorrectEnabled = false,
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { submitInput() },
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown &&
                                    (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)
                                ) {
                                    submitInput()
                                    true
                                } else {
                                    false
                                }
                            },
                    )
                }

                AnimatedVisibility(
                    visible = fieldValue.text.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(palette.subtleControlFill)
                            .clickable { fieldValue = TextFieldValue("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.Close,
                            contentDescription = "Clear URL",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }

        LucentCapsule(
            elevated = true,
            onClick = { dismissEdit() },
            modifier = Modifier.height(56.dp),
        ) {
            Text(
                text = "Cancel",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = activeAccent,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}
