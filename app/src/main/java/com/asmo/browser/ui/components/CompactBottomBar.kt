package com.asmo.browser.ui.components

import android.content.ClipboardManager
import android.view.Gravity
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.AutocompleteRanker
import com.asmo.browser.engine.AutocompleteSource
import com.asmo.browser.engine.AutocompleteSuggestion
import com.asmo.browser.engine.BookmarkEntry
import com.asmo.browser.engine.BottomBarState
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.FluidMotionStyle
import com.asmo.browser.engine.SearchEngine
import com.asmo.browser.engine.SearchSuggestionFetcher
import com.asmo.browser.history.HistoryEntry
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentHardwareBlurEnabled
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentBlurFloatingWindow
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentPressTarget
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

typealias BottomBarMode = BottomBarState

@Stable
class BottomGestureBridge {
    var horizontalDragFraction by mutableFloatStateOf(0f)
    var overviewPullProgress by mutableFloatStateOf(0f)
    var isCarouselAnimating by mutableStateOf(false)
}

private enum class UnifiedDragAxis {
    NONE,
    HORIZONTAL,
    VERTICAL_UP,
}

@Composable
fun CompactBottomBar(
    visible: Boolean,
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    tabCount: Int,
    isPrivateMode: Boolean,
    searchEngine: SearchEngine,
    bookmarks: List<BookmarkEntry>,
    historyEntries: List<HistoryEntry>,
    mode: BottomBarMode,
    gestureBridge: BottomGestureBridge,
    onExpandFromCollapsed: () -> Unit,
    onBeginEditAddress: () -> Unit,
    onCancelEditAddress: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onQuickNewTab: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onPrepareOverviewPreview: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val useFloatingBlurWindow = hwBlurActive &&
        visualConfig.floatingBarLiveBlur &&
        !visualConfig.rawEngineMode
    val isEditing = mode == BottomBarMode.EDITING_URL
    val bottomMarginDp by animateDpAsState(
        targetValue = if (mode == BottomBarMode.COLLAPSED_PILL) 5.dp else 16.dp,
        animationSpec = LucentMotion.collapseSpring(visualConfig.motionStyle),
        label = "bottomBarMarginDp",
    )

    // Floating capsule hosts inside SurfaceFlinger blur window only when Floating Bar Live Blur is enabled
    val showCapsule = visible && !isEditing
    UnifiedMergedBottomCapsule(
        visible = showCapsule,
        useFloatingBlurWindow = useFloatingBlurWindow,
        bottomMarginDp = bottomMarginDp,
        tabs = tabs,
        activeTab = activeTab,
        tabIndex = tabIndex,
        tabCount = tabCount,
        isPrivateMode = isPrivateMode,
        isCollapsed = mode == BottomBarMode.COLLAPSED_PILL,
        gestureBridge = gestureBridge,
        onExpandFromCollapsed = onExpandFromCollapsed,
        onBeginEditAddress = onBeginEditAddress,
        onBack = onBack,
        onForward = onForward,
        onReloadOrStop = onReloadOrStop,
        onQuickNewTab = onQuickNewTab,
        onSwitchAdjacentTab = onSwitchAdjacentTab,
        onPrepareOverviewPreview = onPrepareOverviewPreview,
        onOpenTabOverview = onOpenTabOverview,
        onOpenMoreMenu = onOpenMoreMenu,
        modifier = modifier,
    )

    if (visible && isEditing) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ActiveAddressEditBar(
                initialUrl = activeTab?.url.orEmpty(),
                searchEngine = searchEngine,
                isPrivateMode = isPrivateMode,
                bookmarks = bookmarks,
                historyEntries = historyEntries,
                onSubmit = onSubmitAddress,
                onCancel = onCancelEditAddress,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnifiedMergedBottomCapsule(
    visible: Boolean,
    useFloatingBlurWindow: Boolean,
    bottomMarginDp: Dp,
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    tabCount: Int,
    isPrivateMode: Boolean,
    isCollapsed: Boolean,
    gestureBridge: BottomGestureBridge,
    onExpandFromCollapsed: () -> Unit,
    onBeginEditAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onQuickNewTab: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onPrepareOverviewPreview: () -> Unit,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val haptics = rememberLucentHapticTrigger()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp

    val latestTabs by rememberUpdatedState(tabs)
    val latestTabIndex by rememberUpdatedState(tabIndex)
    val latestCollapsed by rememberUpdatedState(isCollapsed)
    val latestOnSwitchTab by rememberUpdatedState(onSwitchAdjacentTab)
    val latestOnPreparePreview by rememberUpdatedState(onPrepareOverviewPreview)
    val latestOnOpenOverview by rememberUpdatedState(onOpenTabOverview)

    val collapseProgress by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = LucentMotion.collapseSpring(visualConfig.motionStyle),
        label = "mergedCollapseProgress",
    )

    val carouselFractionAnim = remember { Animatable(0f) }
    val boundaryNudgeAnim = remember { Animatable(0f) }
    val clampedLiftYAnim = remember { Animatable(0f) }
    val holdScaleAnim = remember { Animatable(1f) }
    val holdGlowAnim = remember { Animatable(0f) }

    var pressedBack by remember { mutableStateOf(false) }
    var pressedForward by remember { mutableStateOf(false) }
    var pressedReload by remember { mutableStateOf(false) }
    var pressedTabCounter by remember { mutableStateOf(false) }
    var pressedMore by remember { mutableStateOf(false) }
    val anyChildPressed = pressedBack || pressedForward || pressedReload || pressedTabCounter || pressedMore

    var isDragging by remember { mutableStateOf(false) }
    var isHoldActivated by remember { mutableStateOf(false) }

    val isHome = activeTab?.isHomeScreen != false
    val url = activeTab?.url.orEmpty()
    val isHttps = url.startsWith("https://", ignoreCase = true)
    val isLoading = activeTab != null && activeTab.isLoading && !isHome
    val domainText = if (isHome) "Search or enter URL" else activeTab?.displayDomain ?: "Search or enter URL"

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

    val touchSlop = viewConfig.touchSlop
    val maxBoundaryNudgePx = with(density) { 2.5.dp.toPx() }
    val maxVerticalLiftPx = with(density) { 42.dp.toPx() }
    val commitVerticalDragPx = with(density) { 36.dp.toPx() }
    val boundaryGlowRangePx = with(density) { 64.dp.toPx() }
    val boundaryHapticPx = with(density) { 16.dp.toPx() }
    val horizontalVelocityThreshold = with(density) { 460.dp.toPx() }
    val verticalVelocityThreshold = with(density) { 420.dp.toPx() }

    val childPressScale by animateFloatAsState(
        targetValue = if (anyChildPressed && !visualConfig.batterySaverMode) 0.985f else 1f,
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "capsuleSquishScale",
    )

    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading && activeTab != null) activeTab.loadingProgress.coerceIn(0.06f, 1f) else 0f,
        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
        label = "mergedProgress",
    )

    val tabBadgeColor = if (isPrivateMode) palette.privateAccent else palette.urlBarPrimaryInk

    val fullWidth = (screenWidthDp - 32.dp).coerceAtLeast(160.dp)
    val viewportWidthPx = with(density) { screenWidthDp.toPx() }.coerceAtLeast(1f)
    val maxCollapsedWidth = (fullWidth * 0.68f).coerceAtLeast(112.dp)
    val collapsedPillWidth = (measuredTextWidthDp + 44.dp).coerceIn(112.dp, maxCollapsedWidth)

    val currentWidth = lerp(fullWidth, collapsedPillWidth, collapseProgress)
    val currentHeight = lerp(58.dp, 39.dp, collapseProgress)

    val accessoryAlpha = (1f - collapseProgress * 2.35f).coerceIn(0f, 1f)
    val leftGroupTargetWidth = 76.dp
    val rightGroupTargetWidth = 78.dp
    val currentLeftGroupWidth = lerp(leftGroupTargetWidth, 0.dp, collapseProgress)
    val currentRightGroupWidth = lerp(rightGroupTargetWidth, 0.dp, collapseProgress)
    val showAccessories = accessoryAlpha > 0.04f && !isCollapsed

    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val baseBottomMarginPx = with(density) { bottomMarginDp.toPx().roundToInt() }
    val liftUpPx = (-clampedLiftYAnim.value).roundToInt().coerceAtLeast(0)
    val windowWidthPx = with(density) { currentWidth.toPx().roundToInt() }.coerceAtLeast(1)
    val windowHeightPx = with(density) { currentHeight.toPx().roundToInt() }.coerceAtLeast(1)
    val windowCornerPx = windowHeightPx * 0.5f

    val capsuleBody: @Composable (Modifier) -> Unit = { capsuleMod ->
        LucentCapsule(
            fillColorOverride = palette.adaptiveUrlCapsuleFill(
                isPrivate = isPrivateMode,
                elevated = false,
                hardwareBlurActive = hwBlurActive,
            ),
            borderColorOverride = palette.urlCapsuleBorder(isPrivateMode),
            borderWidth = 1.dp,
            elevation = if (useFloatingBlurWindow) 0.dp else 10.dp,
            modifier = capsuleMod,
            scaleMultiplier = if (useFloatingBlurWindow) childPressScale else holdScaleAnim.value * childPressScale,
            glowIntensity = (holdGlowAnim.value + if (anyChildPressed) 0.16f else 0f).coerceIn(0f, 1f),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = lerp(8.dp, 14.dp, collapseProgress)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 1. Far-left Back (<) & Forward (>) chevrons
                    if (showAccessories && currentLeftGroupWidth > 2.dp) {
                        Row(
                            modifier = Modifier
                                .width(currentLeftGroupWidth)
                                .fillMaxHeight()
                                .graphicsLayer { alpha = accessoryAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.requiredWidth(leftGroupTargetWidth),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LucentPressTarget(
                                    enabled = activeTab?.canGoBack == true && !isDragging,
                                    onClick = onBack,
                                    onPressedChange = { pressedBack = it },
                                    modifier = Modifier.size(width = 34.dp, height = 44.dp),
                                ) {
                                    val canBack = activeTab?.canGoBack == true
                                    Icon(
                                        imageVector = AsmoIcons.ChevronLeft,
                                        contentDescription = "Back",
                                        tint = palette.urlBarPrimaryInk.copy(alpha = if (canBack) 1f else 0.30f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                LucentPressTarget(
                                    enabled = activeTab?.canGoForward == true && !isDragging,
                                    onClick = onForward,
                                    onPressedChange = { pressedForward = it },
                                    modifier = Modifier.size(width = 34.dp, height = 44.dp),
                                ) {
                                    val canFwd = activeTab?.canGoForward == true
                                    Icon(
                                        imageVector = AsmoIcons.ChevronRight,
                                        contentDescription = "Forward",
                                        tint = palette.urlBarPrimaryInk.copy(alpha = if (canFwd) 1f else 0.30f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .width(0.75.dp)
                                        .height(22.dp)
                                        .background(palette.urlBarDivider),
                                )
                            }
                        }
                    }

                    // 2. Center URL Interactive Zone: site icon + domain carousel + reload/stop
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val pointerId = down.id
                                    var axis = UnifiedDragAxis.NONE
                                    var totalDx = 0f
                                    var totalDy = 0f
                                    var firedBoundaryHaptic = false
                                    var committedVerticalOverview = false
                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                                    isHoldActivated = false
                                    val holdTimerJob = scope.launch {
                                        delay(180L)
                                        if (axis == UnifiedDragAxis.NONE) {
                                            isHoldActivated = true
                                            haptics(HapticFeedbackType.LongPress)
                                            latestOnPreparePreview()
                                            gestureBridge.overviewPullProgress = 0.10f
                                            launch { holdScaleAnim.animateTo(1.045f, LucentMotion.bubblySpring()) }
                                            launch { holdGlowAnim.animateTo(1f, LucentMotion.bubblySpring()) }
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

                                        if (axis == UnifiedDragAxis.NONE) {
                                            if (isHoldActivated && totalDy < -4f) {
                                                axis = UnifiedDragAxis.VERTICAL_UP
                                                isDragging = true
                                            } else if (!isHoldActivated && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                                                holdTimerJob.cancel()
                                                if (!latestCollapsed && abs(totalDx) >= abs(totalDy)) {
                                                    axis = UnifiedDragAxis.HORIZONTAL
                                                    isDragging = true
                                                    latestOnPreparePreview()
                                                } else if (totalDy < -touchSlop && abs(totalDy) > abs(totalDx)) {
                                                    axis = UnifiedDragAxis.VERTICAL_UP
                                                    isDragging = true
                                                    isHoldActivated = true
                                                    latestOnPreparePreview()
                                                    scope.launch {
                                                        holdScaleAnim.animateTo(1.045f, LucentMotion.bubblySpring())
                                                        holdGlowAnim.animateTo(1f, LucentMotion.bubblySpring())
                                                    }
                                                }
                                            }
                                        }

                                        when (axis) {
                                            UnifiedDragAxis.HORIZONTAL -> {
                                                change.consume()
                                                val count = latestTabs.size
                                                val idx = latestTabIndex
                                                val hasValidTarget = if (totalDx > 0f) {
                                                    idx > 0
                                                } else {
                                                    idx >= 0 && idx < count - 1
                                                }

                                                if (hasValidTarget) {
                                                    gestureBridge.isCarouselAnimating = true
                                                    val fraction = (totalDx / viewportWidthPx).coerceIn(-1f, 1f)
                                                    gestureBridge.horizontalDragFraction = fraction
                                                    scope.launch {
                                                        carouselFractionAnim.snapTo(fraction)
                                                        boundaryNudgeAnim.snapTo(0f)
                                                        holdGlowAnim.snapTo((abs(fraction) * 0.35f).coerceIn(0f, 0.35f))
                                                    }
                                                } else {
                                                    gestureBridge.horizontalDragFraction = 0f
                                                    val microNudge = (totalDx * 0.035f).coerceIn(-maxBoundaryNudgePx, maxBoundaryNudgePx)
                                                    val glow = (abs(totalDx) / boundaryGlowRangePx).coerceIn(0f, 1f)
                                                    if (!firedBoundaryHaptic && abs(totalDx) >= boundaryHapticPx) {
                                                        firedBoundaryHaptic = true
                                                        haptics(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    scope.launch {
                                                        boundaryNudgeAnim.snapTo(microNudge)
                                                        holdGlowAnim.snapTo(glow)
                                                    }
                                                }
                                            }

                                            UnifiedDragAxis.VERTICAL_UP -> {
                                                change.consume()
                                                val rawUp = (-totalDy).coerceAtLeast(0f)
                                                // Asymptotic rubber-band clamp so capsule never flies infinitely up
                                                val dampedLift = -maxVerticalLiftPx * (1f - exp(-rawUp / (maxVerticalLiftPx * 1.4f)))
                                                val progress = (rawUp / commitVerticalDragPx).coerceIn(0.10f, 1f)
                                                gestureBridge.overviewPullProgress = progress
                                                scope.launch {
                                                    clampedLiftYAnim.snapTo(dampedLift)
                                                }
                                                if (!committedVerticalOverview && rawUp >= commitVerticalDragPx) {
                                                    committedVerticalOverview = true
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    latestOnOpenOverview()
                                                }
                                            }

                                            UnifiedDragAxis.NONE -> Unit
                                        }
                                    }

                                    holdTimerJob.cancel()

                                    when {
                                        axis == UnifiedDragAxis.HORIZONTAL -> {
                                            val vx = velocityTracker.calculateVelocity().x
                                            val count = latestTabs.size
                                            val idx = latestTabIndex
                                            val frac = gestureBridge.horizontalDragFraction

                                            val switchDelta = when {
                                                idx < count - 1 && frac < 0f &&
                                                    (frac <= -0.25f || vx <= -horizontalVelocityThreshold) -> 1
                                                idx > 0 && frac > 0f &&
                                                    (frac >= 0.25f || vx >= horizontalVelocityThreshold) -> -1
                                                else -> 0
                                            }

                                            scope.launch {
                                                if (switchDelta != 0) {
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    val targetFrac = if (switchDelta > 0) -1f else 1f
                                                    carouselFractionAnim.animateTo(
                                                        targetValue = targetFrac,
                                                        animationSpec = LucentMotion.tabSlideSpring(),
                                                        initialVelocity = (vx / viewportWidthPx),
                                                    ) {
                                                        gestureBridge.horizontalDragFraction = value
                                                    }
                                                    latestOnSwitchTab(switchDelta)
                                                    gestureBridge.horizontalDragFraction = 0f
                                                    carouselFractionAnim.snapTo(0f)
                                                } else {
                                                    carouselFractionAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = LucentMotion.tabSlideSpring(),
                                                    ) {
                                                        gestureBridge.horizontalDragFraction = value
                                                    }
                                                    gestureBridge.horizontalDragFraction = 0f
                                                }
                                                launch { boundaryNudgeAnim.animateTo(0f, LucentMotion.bubblySpring()) }
                                                launch { holdGlowAnim.animateTo(0f, LucentMotion.bubblySpring()) }
                                                gestureBridge.isCarouselAnimating = false
                                                isDragging = false
                                                isHoldActivated = false
                                            }
                                        }

                                        axis == UnifiedDragAxis.VERTICAL_UP || isHoldActivated -> {
                                            val vy = velocityTracker.calculateVelocity().y
                                            scope.launch {
                                                if (!committedVerticalOverview &&
                                                    axis == UnifiedDragAxis.VERTICAL_UP &&
                                                    vy <= -verticalVelocityThreshold &&
                                                    totalDy < -14f
                                                ) {
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    latestOnOpenOverview()
                                                }
                                                gestureBridge.overviewPullProgress = 0f
                                                launch { clampedLiftYAnim.animateTo(0f, LucentMotion.snappySpring()) }
                                                launch { holdScaleAnim.animateTo(1f, LucentMotion.bubblySpring()) }
                                                launch { holdGlowAnim.animateTo(0f, LucentMotion.bubblySpring()) }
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
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showAccessories) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .graphicsLayer { alpha = accessoryAlpha },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isPrivateMode -> AsmoIcons.PrivateMask
                                            isHome -> AsmoIcons.Search
                                            isHttps -> AsmoIcons.Lock
                                            else -> AsmoIcons.Globe
                                        },
                                        contentDescription = null,
                                        tint = if (isPrivateMode) palette.privateAccent else palette.urlBarSecondaryInk,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            // Center Domain Text (interpolates cleanly inside clipped slot!)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds()
                                    .clip(CircleShape)
                                    .clickable(
                                        enabled = !isDragging && !isHoldActivated,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (isCollapsed) {
                                                onExpandFromCollapsed()
                                            } else {
                                                onBeginEditAddress()
                                            }
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val swipeFrac = gestureBridge.horizontalDragFraction
                                val neighborTab = when {
                                    swipeFrac < -0.01f && tabIndex in 0 until tabs.lastIndex -> tabs[tabIndex + 1]
                                    swipeFrac > 0.01f && tabIndex > 0 -> tabs[tabIndex - 1]
                                    else -> null
                                }

                                if (neighborTab != null && !isCollapsed) {
                                    val absFrac = abs(swipeFrac).coerceIn(0f, 1f)
                                    val neighborLabel = if (neighborTab.isHomeScreen) {
                                        "Search or enter URL"
                                    } else {
                                        neighborTab.displayDomain
                                    }
                                    val slotShiftPx = with(density) { 80.dp.toPx() }
                                    val dirSign = if (swipeFrac < 0f) -1f else 1f

                                    Text(
                                        text = domainText,
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (isHome) palette.urlBarSecondaryInk else palette.urlBarPrimaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = swipeFrac * slotShiftPx
                                            alpha = (1f - absFrac * 1.6f).coerceIn(0f, 1f)
                                        },
                                    )
                                    Text(
                                        text = neighborLabel,
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = if (neighborTab.isHomeScreen) palette.urlBarSecondaryInk else palette.urlBarPrimaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = (swipeFrac - dirSign) * slotShiftPx
                                            alpha = (absFrac * 1.4f).coerceIn(0f, 1f)
                                        },
                                    )
                                } else {
                                    Text(
                                        text = domainText,
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = if (collapseProgress > 0.5f) 13.sp else 14.sp,
                                        color = if (isHome && !isCollapsed) palette.urlBarSecondaryInk else palette.urlBarPrimaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }

                            // Right edge of URL zone: Reload / Stop
                            if (showAccessories && !isHome) {
                                LucentPressTarget(
                                    enabled = !isDragging,
                                    onClick = onReloadOrStop,
                                    onPressedChange = { pressedReload = it },
                                    modifier = Modifier
                                        .size(width = 30.dp, height = 42.dp)
                                        .graphicsLayer { alpha = accessoryAlpha },
                                ) {
                                    Icon(
                                        imageVector = if (isLoading) AsmoIcons.Close else AsmoIcons.Reload,
                                        contentDescription = if (isLoading) "Stop" else "Reload",
                                        tint = palette.urlBarPrimaryInk,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 3 & 4. Divider + [N] Tab Counter + More (•••)
                    if (showAccessories && currentRightGroupWidth > 2.dp) {
                        Row(
                            modifier = Modifier
                                .width(currentRightGroupWidth)
                                .fillMaxHeight()
                                .graphicsLayer { alpha = accessoryAlpha },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.requiredWidth(rightGroupTargetWidth),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .width(0.75.dp)
                                        .height(22.dp)
                                        .background(palette.urlBarDivider),
                                )
                                val tabCounterInteraction = remember { MutableInteractionSource() }
                                val tabCounterPressed by tabCounterInteraction.collectIsPressedAsState()
                                LaunchedEffect(tabCounterPressed) {
                                    pressedTabCounter = tabCounterPressed
                                }
                                val tabCounterScale by animateFloatAsState(
                                    targetValue = if (tabCounterPressed && !isDragging) 0.90f else 1f,
                                    animationSpec = LucentMotion.bubblySpring(),
                                    label = "tabCounterScale",
                                )
                                val countLabel = when {
                                    tabCount <= 0 -> "0"
                                    tabCount > 99 -> "99+"
                                    else -> tabCount.toString()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = 35.dp, height = 44.dp)
                                        .graphicsLayer {
                                            scaleX = tabCounterScale
                                            scaleY = tabCounterScale
                                        }
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            enabled = !isDragging,
                                            interactionSource = tabCounterInteraction,
                                            indication = null,
                                            onClick = {
                                                haptics(HapticFeedbackType.TextHandleMove)
                                                onOpenTabOverview()
                                            },
                                            onLongClick = {
                                                haptics(HapticFeedbackType.LongPress)
                                                onQuickNewTab()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .border(
                                                width = 1.9.dp,
                                                color = tabBadgeColor,
                                                shape = RoundedCornerShape(6.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = countLabel,
                                            style = TextStyle(
                                                fontFamily = GeistFontFamily,
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = if (countLabel.length >= 3) 9.sp else 11.sp,
                                                color = tabBadgeColor,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                LucentPressTarget(
                                    enabled = !isDragging,
                                    onClick = onOpenMoreMenu,
                                    onPressedChange = { pressedMore = it },
                                    modifier = Modifier.size(width = 35.dp, height = 44.dp),
                                ) {
                                    Icon(
                                        imageVector = AsmoIcons.MoreHoriz,
                                        contentDescription = "More actions",
                                        tint = palette.urlBarPrimaryInk,
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Lucent loading bar along bottom curve of URL capsule (shimmer pauses in Battery Saver / Reduced Motion)
                if (isLoading && animatedProgress > 0f && !isCollapsed) {
                    val accentColor = if (isPrivateMode) palette.privateAccent else Color.White
                    val useStaticBar = visualConfig.batterySaverMode || visualConfig.motionStyle == FluidMotionStyle.REDUCED
                    val shimmerBrush = if (useStaticBar) {
                        Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.86f), accentColor))
                    } else {
                        val shimmerTransition = rememberInfiniteTransition(label = "urlBarShimmer")
                        val shimmerOffset by shimmerTransition.animateFloat(
                            initialValue = -0.35f,
                            targetValue = 1.35f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1250, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart,
                            ),
                            label = "shimmerOffset",
                        )
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to accentColor.copy(alpha = 0.78f),
                                shimmerOffset.coerceIn(0.05f, 0.90f) to Color.White.copy(alpha = 0.92f),
                                1f to accentColor,
                            ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .padding(horizontal = 26.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(shimmerBrush),
                        )
                    }
                }
            }
        }
    }

    if (useFloatingBlurWindow) {
        LucentBlurFloatingWindow(
            visible = visible,
            widthPx = windowWidthPx,
            heightPx = windowHeightPx,
            cornerRadiusPx = windowCornerPx,
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            xOffsetPx = boundaryNudgeAnim.value.roundToInt(),
            yOffsetPx = navBottomPx + baseBottomMarginPx + liftUpPx,
            decorFitsSystemWindows = false,
        ) {
            capsuleBody(Modifier.fillMaxSize())
        }
    } else if (visible) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = bottomMarginDp, top = 8.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            capsuleBody(
                Modifier
                    .width(currentWidth)
                    .height(currentHeight)
                    .graphicsLayer {
                        translationX = boundaryNudgeAnim.value
                        translationY = clampedLiftYAnim.value
                    },
            )
        }
    }
}

@Composable
private fun ActiveAddressEditBar(
    initialUrl: String,
    searchEngine: SearchEngine,
    isPrivateMode: Boolean,
    bookmarks: List<BookmarkEntry>,
    historyEntries: List<HistoryEntry>,
    onSubmit: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val rootView = LocalView.current.rootView
    val haptics = rememberLucentHapticTrigger()
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val activeAccent = if (isPrivateMode) palette.privateAccent else palette.urlBarPrimaryInk
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    var anchorBottomGapPx by remember { mutableIntStateOf(0) }

    var fieldValue by remember(initialUrl) {
        mutableStateOf(
            TextFieldValue(
                text = initialUrl,
                selection = TextRange(0, initialUrl.length),
            ),
        )
    }

    val clipboardAction = remember(initialUrl) {
        val rawClip = runCatching {
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull()
        AutocompleteRanker.buildClipboardAction(rawClip, initialUrl)
    }

    var remoteSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(fieldValue.text, searchEngine, isPrivateMode) {
        val query = fieldValue.text.trim()
        if (isPrivateMode || query.length < 2) {
            remoteSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(180L)
        remoteSuggestions = SearchSuggestionFetcher.fetchSuggestions(
            query = query,
            searchEngine = searchEngine,
            isPrivateMode = isPrivateMode,
        )
    }

    val mergedSuggestions = remember(
        fieldValue.text,
        remoteSuggestions,
        searchEngine,
        isPrivateMode,
        bookmarks,
        historyEntries,
    ) {
        AutocompleteRanker.mergeSuggestions(
            rawQuery = fieldValue.text,
            searchEngine = searchEngine,
            isPrivateMode = isPrivateMode,
            bookmarks = bookmarks,
            history = historyEntries,
            remoteSuggestions = remoteSuggestions,
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    fun submitTarget(target: String) {
        val query = target.trim()
        keyboardController?.hide()
        focusManager.clearFocus()
        if (query.isNotEmpty()) {
            onSubmit(query)
        } else {
            onCancel()
        }
    }

    fun submitInput() {
        submitTarget(fieldValue.text)
    }

    fun dismissEdit() {
        keyboardController?.hide()
        focusManager.clearFocus()
        onCancel()
    }

    val sheetWidthPx = with(density) { (screenWidthDp - 32.dp).coerceAtLeast(220.dp).toPx().roundToInt() }
    val sheetCornerPx = with(density) { 28.dp.toPx() }
    val gapAboveEditPx = with(density) { 8.dp.toPx().roundToInt() }

    if (hwBlurActive && anchorBottomGapPx > 0) {
        LucentBlurFloatingWindow(
            visible = mergedSuggestions.isNotEmpty(),
            widthPx = sheetWidthPx,
            heightPx = ViewGroup.LayoutParams.WRAP_CONTENT,
            cornerRadiusPx = sheetCornerPx,
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
            xOffsetPx = 0,
            yOffsetPx = anchorBottomGapPx + gapAboveEditPx,
            decorFitsSystemWindows = false,
        ) {
            AutocompleteSuggestionsCard(
                suggestions = mergedSuggestions,
                isPrivateMode = isPrivateMode,
                onSelectSuggestion = { suggestion ->
                    haptics(HapticFeedbackType.TextHandleMove)
                    submitTarget(suggestion.urlOrQuery)
                },
                onFillInput = { fill ->
                    haptics(HapticFeedbackType.TextHandleMove)
                    fieldValue = TextFieldValue(
                        text = fill,
                        selection = TextRange(fill.length),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Fallback in-tree suggestions when SurfaceFlinger cross-window blur is disabled
        if (!hwBlurActive) {
            AnimatedVisibility(
                visible = mergedSuggestions.isNotEmpty(),
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 5 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
            ) {
                AutocompleteSuggestionsCard(
                    suggestions = mergedSuggestions,
                    isPrivateMode = isPrivateMode,
                    onSelectSuggestion = { suggestion ->
                        haptics(HapticFeedbackType.TextHandleMove)
                        submitTarget(suggestion.urlOrQuery)
                    },
                    onFillInput = { fill ->
                        haptics(HapticFeedbackType.TextHandleMove)
                        fieldValue = TextFieldValue(
                            text = fill,
                            selection = TextRange(fill.length),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    val rootH = rootView.height
                    if (rootH > 0) {
                        val topY = coords.positionInWindow().y.roundToInt()
                        val gap = (rootH - topY).coerceAtLeast(0)
                        if (gap != anchorBottomGapPx) {
                            anchorBottomGapPx = gap
                        }
                    }
                },
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Paste & Go / Paste & Search Quick Chip
            if (clipboardAction != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    LucentCapsule(
                        fillColorOverride = palette.adaptiveUrlCapsuleFill(
                            isPrivate = isPrivateMode,
                            elevated = true,
                            hardwareBlurActive = false,
                        ),
                        borderColorOverride = palette.urlCapsuleBorder(isPrivateMode),
                        borderWidth = 1.dp,
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            submitTarget(clipboardAction.rawText)
                        },
                        modifier = Modifier.height(36.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.CopyLink,
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = clipboardAction.label,
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = palette.urlBarPrimaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LucentCapsule(
                    elevated = true,
                    fillColorOverride = palette.adaptiveUrlCapsuleFill(
                        isPrivate = isPrivateMode,
                        elevated = true,
                        hardwareBlurActive = false,
                    ),
                    borderColorOverride = palette.urlCapsuleBorder(isPrivateMode),
                    borderWidth = 1.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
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
                        tint = palette.urlBarSecondaryInk,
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
                                color = palette.urlBarSecondaryInk.copy(alpha = 0.72f),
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
                                color = palette.urlBarPrimaryInk,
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
                                .background(Color.White.copy(alpha = 0.16f))
                                .clickable { fieldValue = TextFieldValue("") },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Close,
                                contentDescription = "Clear URL",
                                tint = palette.urlBarPrimaryInk,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
            }

                LucentCapsule(
                    elevated = true,
                    fillColorOverride = palette.adaptiveUrlCapsuleFill(
                        isPrivate = isPrivateMode,
                        elevated = true,
                        hardwareBlurActive = false,
                    ),
                    borderColorOverride = palette.urlCapsuleBorder(isPrivateMode),
                    borderWidth = 1.dp,
                    onClick = { dismissEdit() },
                    modifier = Modifier.height(58.dp),
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.urlBarPrimaryInk,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AutocompleteSuggestionsCard(
    suggestions: List<AutocompleteSuggestion>,
    isPrivateMode: Boolean,
    onSelectSuggestion: (AutocompleteSuggestion) -> Unit,
    onFillInput: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    LucentDialogSurface(
        fillColorOverride = palette.adaptiveUrlCapsuleFill(
            isPrivate = isPrivateMode,
            elevated = true,
            hardwareBlurActive = hwBlurActive,
        ),
        borderColorOverride = palette.urlCapsuleBorder(isPrivateMode),
        modifier = modifier.heightIn(max = 260.dp),
    ) {
        LazyColumn(
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(
                items = suggestions,
                key = { idx, item -> "${item.source.name}_${item.urlOrQuery}_$idx" },
            ) { idx, item ->
                val iconVec = when (item.source) {
                    AutocompleteSource.BOOKMARK -> AsmoIcons.StarOutline
                    AutocompleteSource.HISTORY -> AsmoIcons.History
                    AutocompleteSource.SEARCH_SUGGESTION -> AsmoIcons.Search
                    AutocompleteSource.DIRECT_INPUT -> AsmoIcons.Globe
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectSuggestion(item) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = iconVec,
                        contentDescription = null,
                        tint = if (isPrivateMode) palette.privateAccent else palette.urlBarSecondaryInk,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(11.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.urlBarPrimaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.subtitle,
                            fontFamily = GeistFontFamily,
                            fontSize = 11.5.sp,
                            color = palette.urlBarSecondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.canFillInput) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { onFillInput(item.urlOrQuery) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.ChevronLeft,
                                contentDescription = "Fill address bar",
                                tint = palette.urlBarSecondaryInk,
                                modifier = Modifier
                                    .size(16.dp)
                                    .rotate(45f),
                            )
                        }
                    }
                }
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 43.dp, end = 14.dp)
                            .height(0.6.dp)
                            .background(palette.urlBarDivider),
                    )
                }
            }
        }
    }
}
