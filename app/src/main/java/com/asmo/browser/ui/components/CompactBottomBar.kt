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
import androidx.compose.ui.draw.clipToBounds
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
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class BottomBarMode {
    EXPANDED_BAR,
    COLLAPSED_PILL,
    EDITING_URL,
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
    onExpandFromCollapsed: () -> Unit,
    onBeginEditAddress: () -> Unit,
    onCancelEditAddress: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEditing = mode == BottomBarMode.EDITING_URL

    // Symmetrical 16.dp outer spacing on left, right, and bottom above navigation bar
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
                    onExpandFromCollapsed = onExpandFromCollapsed,
                    onTapCenterExpanded = onBeginEditAddress,
                    onBack = onBack,
                    onForward = onForward,
                    onReloadOrStop = onReloadOrStop,
                    onSwitchAdjacentTab = onSwitchAdjacentTab,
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
    onExpandFromCollapsed: () -> Unit,
    onTapCenterExpanded: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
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

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val expandedLeftWidth = 92.dp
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
        val sideAlpha = (1f - collapseProgress * 2.1f).coerceIn(0f, 1f)
        val sideScale = 1f - collapseProgress * 0.24f

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            // Left stadium Lucent pill (< >)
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
                                .height(20.dp)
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

            // Center URL / Carousel Pill
            SwipeableUrlCarousel(
                tabs = tabs,
                activeTab = activeTab,
                tabIndex = tabIndex,
                isPrivateMode = isPrivateMode,
                isCollapsed = isCollapsed,
                collapseProgress = collapseProgress,
                onExpandFromCollapsed = onExpandFromCollapsed,
                onTapCenterExpanded = onTapCenterExpanded,
                onTapSecurityBadge = onOpenMoreMenu,
                onReloadOrStop = onReloadOrStop,
                onSwitchAdjacentTab = onSwitchAdjacentTab,
                onOpenTabOverview = onOpenTabOverview,
                modifier = Modifier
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
                        modifier = Modifier.size(22.dp),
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
            .size(width = 38.dp, height = 44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.primaryText.copy(alpha = iconAlpha),
            modifier = Modifier.size(19.dp),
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
    onExpandFromCollapsed: () -> Unit,
    onTapCenterExpanded: () -> Unit,
    onTapSecurityBadge: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onOpenTabOverview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val latestTabs by rememberUpdatedState(tabs)
    val latestTabIndex by rememberUpdatedState(tabIndex)
    val latestCollapsed by rememberUpdatedState(isCollapsed)
    val latestOnSwitchTab by rememberUpdatedState(onSwitchAdjacentTab)
    val latestOnOpenOverview by rememberUpdatedState(onOpenTabOverview)

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var slotWidthPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val gapPx = with(density) { 12.dp.toPx() }
    val velocityThresholdPxPerSec = with(density) { 520.dp.toPx() }
    val verticalCommitPx = with(density) { 52.dp.toPx() }
    val touchSlop = viewConfig.touchSlop

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { slotWidthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    var axis = CapsuleDragAxis.NONE
                    var totalDx = 0f
                    var totalDy = 0f
                    var crossedVertical = false
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break

                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (axis == CapsuleDragAxis.NONE) {
                            if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                axis = when {
                                    !latestCollapsed && abs(totalDx) >= abs(totalDy) -> CapsuleDragAxis.HORIZONTAL
                                    totalDy < 0f -> CapsuleDragAxis.VERTICAL_UP
                                    else -> CapsuleDragAxis.NONE
                                }
                                if (axis != CapsuleDragAxis.NONE) {
                                    isDragging = true
                                }
                            }
                        }

                        when (axis) {
                            CapsuleDragAxis.HORIZONTAL -> {
                                change.consume()
                                val cannotGoLeft = totalDx > 0f && latestTabIndex <= 0
                                val offset = if (cannotGoLeft) {
                                    totalDx * 0.24f
                                } else {
                                    totalDx.coerceIn(
                                        -(slotWidthPx + gapPx).coerceAtLeast(1f),
                                        (slotWidthPx + gapPx).coerceAtLeast(1f),
                                    )
                                }
                                scope.launch { dragX.snapTo(offset) }
                            }

                            CapsuleDragAxis.VERTICAL_UP -> {
                                change.consume()
                                val offsetY = totalDy.coerceAtMost(0f) * 0.65f
                                if (!crossedVertical && abs(offsetY) >= verticalCommitPx) {
                                    crossedVertical = true
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { dragY.snapTo(offsetY) }
                            }

                            CapsuleDragAxis.NONE -> Unit
                        }
                    }

                    if (axis == CapsuleDragAxis.HORIZONTAL) {
                        val velocityX = velocityTracker.calculateVelocity().x
                        val stride = (slotWidthPx + gapPx).coerceAtLeast(1f)
                        val threshold = slotWidthPx * 0.28f
                        val currentOffset = dragX.value

                        val switchDelta = when {
                            (currentOffset <= -threshold || velocityX <= -velocityThresholdPxPerSec) &&
                                currentOffset < 0f -> 1
                            latestTabIndex > 0 &&
                                (currentOffset >= threshold || velocityX >= velocityThresholdPxPerSec) &&
                                currentOffset > 0f -> -1
                            else -> 0
                        }

                        scope.launch {
                            val settleSpec = spring<Float>(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = 520f,
                            )
                            if (switchDelta > 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dragX.animateTo(
                                    targetValue = -stride,
                                    animationSpec = settleSpec,
                                    initialVelocity = velocityX,
                                )
                                latestOnSwitchTab(1)
                                dragX.snapTo(0f)
                            } else if (switchDelta < 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dragX.animateTo(
                                    targetValue = stride,
                                    animationSpec = settleSpec,
                                    initialVelocity = velocityX,
                                )
                                latestOnSwitchTab(-1)
                                dragX.snapTo(0f)
                            } else {
                                dragX.animateTo(0f, LucentMotion.snappySpring())
                            }
                            isDragging = false
                        }
                    } else if (axis == CapsuleDragAxis.VERTICAL_UP) {
                        val finalY = dragY.value
                        scope.launch {
                            if (finalY <= -verticalCommitPx) {
                                latestOnOpenOverview()
                            }
                            dragY.animateTo(0f, LucentMotion.snappySpring())
                            isDragging = false
                        }
                    } else {
                        isDragging = false
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val currentOffset = dragX.value
        val stride = slotWidthPx + gapPx

        // Adjacent incoming capsule for synchronized horizontal carousel
        if (currentOffset > 1f && tabIndex > 0 && slotWidthPx > 0f) {
            val prevTab = tabs.getOrNull(tabIndex - 1)
            if (prevTab != null) {
                CarouselUrlCapsuleItem(
                    tab = prevTab,
                    isPrivateMode = isPrivateMode,
                    isNewTabPreview = false,
                    collapseProgress = 0f,
                    isCollapsed = false,
                    isInteractive = false,
                    onTapCenter = {},
                    onTapSecurityBadge = {},
                    onReloadOrStop = {},
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = currentOffset - stride
                        },
                )
            }
        } else if (currentOffset < -1f && slotWidthPx > 0f) {
            val nextTab = if (tabIndex in 0 until tabs.lastIndex) tabs[tabIndex + 1] else null
            CarouselUrlCapsuleItem(
                tab = nextTab,
                isPrivateMode = isPrivateMode,
                isNewTabPreview = nextTab == null,
                collapseProgress = 0f,
                isCollapsed = false,
                isInteractive = false,
                onTapCenter = {},
                onTapSecurityBadge = {},
                onReloadOrStop = {},
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = currentOffset + stride
                    },
            )
        }

        // Active tab's capsule
        CarouselUrlCapsuleItem(
            tab = activeTab,
            isPrivateMode = isPrivateMode,
            isNewTabPreview = false,
            collapseProgress = collapseProgress,
            isCollapsed = isCollapsed,
            isInteractive = !isDragging,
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
                },
        )
    }
}

@Composable
private fun CarouselUrlCapsuleItem(
    tab: BrowserTab?,
    isPrivateMode: Boolean,
    isNewTabPreview: Boolean,
    collapseProgress: Float,
    isCollapsed: Boolean,
    isInteractive: Boolean,
    onTapCenter: () -> Unit,
    onTapSecurityBadge: () -> Unit,
    onReloadOrStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current

    val capsuleFillOverride = if (isPrivateMode) {
        if (palette.isDark) Color(0xCC282534) else Color(0xDEE6E3F5)
    } else {
        null
    }

    val url = tab?.url.orEmpty()
    val isHome = tab?.isHomeScreen != false
    val isHttps = url.startsWith("https://", ignoreCase = true)
    val isLoading = tab?.isLoading == true && !isHome
    val labelText = when {
        isNewTabPreview -> "New Tab"
        isHome -> "Search or enter URL"
        else -> tab?.displayDomain ?: "Search or enter URL"
    }

    val accessoryAlpha = (1f - collapseProgress * 2.4f).coerceIn(0f, 1f)
    val showAccessories = accessoryAlpha > 0.05f && !isCollapsed
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading && tab != null) tab.loadingProgress.coerceIn(0.06f, 1f) else 0f,
        animationSpec = LucentMotion.snappySpring(),
        label = "lucentCapsuleProgress",
    )

    LucentCapsule(
        modifier = modifier,
        fillColorOverride = capsuleFillOverride,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = lerp(10.dp, 14.dp, collapseProgress)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left security / search / new-tab badge (fades & collapses smoothly on scroll down)
                if (showAccessories) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { alpha = accessoryAlpha }
                            .clip(CircleShape)
                            .clickable(
                                enabled = isInteractive && !isNewTabPreview,
                                onClick = onTapSecurityBadge,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                isNewTabPreview -> AsmoIcons.Plus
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
                            tint = when {
                                isNewTabPreview -> palette.accent
                                isPrivateMode -> palette.privateAccent
                                else -> palette.secondaryText
                            },
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Center domain / prompt label (Two-Tap: 1st tap expands pill, 2nd tap edits URL)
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
                        color = when {
                            isNewTabPreview -> palette.accent
                            isHome && !isCollapsed -> palette.secondaryText
                            else -> palette.primaryText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }

                // Right reload / stop action (hidden when collapsed or on clean Home Screen)
                if (showAccessories) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { alpha = accessoryAlpha }
                            .clip(CircleShape)
                            .clickable(
                                enabled = isInteractive && !isHome && !isNewTabPreview,
                                onClick = onReloadOrStop,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!isHome && !isNewTabPreview) {
                            Icon(
                                imageVector = if (isLoading) AsmoIcons.Close else AsmoIcons.Reload,
                                contentDescription = if (isLoading) "Stop loading" else "Reload page",
                                tint = palette.primaryText,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            // Subtle integrated bottom loading line inside URL capsule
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
                            .background(if (isPrivateMode) palette.privateAccent else palette.accent),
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
                        cursorBrush = SolidColor(palette.accent),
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
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
        }
    }
}
