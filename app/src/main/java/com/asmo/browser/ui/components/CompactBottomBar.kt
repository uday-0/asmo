package com.asmo.browser.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.ui.theme.GlassCapsule
import com.asmo.browser.ui.theme.GlassCircleButton
import com.asmo.browser.ui.theme.GlassMotion
import com.asmo.browser.ui.theme.LocalAsmoGlassPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class CapsuleDragAxis {
    NONE,
    HORIZONTAL,
    VERTICAL_UP,
}

@Composable
fun CompactBottomBar(
    activeTab: BrowserTab?,
    tabIndex: Int,
    tabCount: Int,
    isPrivateMode: Boolean,
    isEditingAddress: Boolean,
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .then(if (isEditingAddress) Modifier.imePadding() else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedContent(
            targetState = isEditingAddress,
            transitionSpec = {
                (fadeIn(GlassMotion.snappySpring()) +
                    slideInVertically(GlassMotion.snappySpring()) { it / 3 } +
                    scaleIn(GlassMotion.snappySpring(), initialScale = 0.96f)) togetherWith
                    (fadeOut(GlassMotion.snappySpring()) +
                        slideOutVertically(GlassMotion.snappySpring()) { it / 4 } +
                        scaleOut(GlassMotion.snappySpring(), targetScale = 0.97f))
            },
            label = "bottomBarMode",
        ) { editing ->
            if (editing) {
                ActiveAddressEditBar(
                    initialUrl = activeTab?.url.orEmpty(),
                    onSubmit = onSubmitAddress,
                    onCancel = onCancelEditAddress,
                )
            } else {
                RestingThreeCapsuleBar(
                    activeTab = activeTab,
                    tabIndex = tabIndex,
                    tabCount = tabCount,
                    isPrivateMode = isPrivateMode,
                    onBeginEditAddress = onBeginEditAddress,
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
private fun RestingThreeCapsuleBar(
    activeTab: BrowserTab?,
    tabIndex: Int,
    tabCount: Int,
    isPrivateMode: Boolean,
    onBeginEditAddress: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onOpenTabOverview: () -> Unit,
    onOpenMoreMenu: () -> Unit,
) {
    val palette = LocalAsmoGlassPalette.current
    val canGoBack = activeTab?.canGoBack == true
    val canGoForward = activeTab?.canGoForward == true

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Left Glass Pill (< >)
        GlassCapsule(
            modifier = Modifier.height(48.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                NavIconButton(
                    icon = AsmoIcons.ChevronLeft,
                    contentDescription = "Back",
                    enabled = canGoBack,
                    onClick = onBack,
                )
                Box(
                    modifier = Modifier
                        .width(0.6.dp)
                        .height(18.dp)
                        .background(palette.hairlineDivider),
                )
                NavIconButton(
                    icon = AsmoIcons.ChevronRight,
                    contentDescription = "Forward",
                    enabled = canGoForward,
                    onClick = onForward,
                )
            }
        }

        // Center Floating URL Capsule
        SwipeableUrlCapsule(
            activeTab = activeTab,
            tabIndex = tabIndex,
            tabCount = tabCount,
            isPrivateMode = isPrivateMode,
            onTapCapsule = onBeginEditAddress,
            onTapSecurityBadge = onOpenMoreMenu,
            onReloadOrStop = onReloadOrStop,
            onSwitchAdjacentTab = onSwitchAdjacentTab,
            onOpenTabOverview = onOpenTabOverview,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        )

        // Right Circular Glass Button (More Menu)
        GlassCircleButton(
            onClick = onOpenMoreMenu,
            size = 48.dp,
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

@Composable
private fun NavIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalAsmoGlassPalette.current
    val iconAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.30f,
        animationSpec = GlassMotion.snappySpring(),
        label = "navAlpha",
    )

    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 40.dp)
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
private fun SwipeableUrlCapsule(
    activeTab: BrowserTab?,
    tabIndex: Int,
    tabCount: Int,
    isPrivateMode: Boolean,
    onTapCapsule: () -> Unit,
    onTapSecurityBadge: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onOpenTabOverview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAsmoGlassPalette.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val latestTabIndex by rememberUpdatedState(tabIndex)
    val latestTabCount by rememberUpdatedState(tabCount)
    val latestOnSwitchTab by rememberUpdatedState(onSwitchAdjacentTab)
    val latestOnOpenOverview by rememberUpdatedState(onOpenTabOverview)

    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val horizontalCommitPx = with(density) { 64.dp.toPx() }
    val verticalCommitPx = with(density) { 52.dp.toPx() }
    val touchSlop = viewConfig.touchSlop

    val dragFraction = (abs(dragX.value) / horizontalCommitPx).coerceIn(0f, 1.35f)
    val pullPastRightmost = dragX.value < -horizontalCommitPx * 0.45f &&
        (latestTabIndex >= latestTabCount - 1 || latestTabCount == 0)

    val capsuleFillOverride = if (isPrivateMode) {
        if (palette.isDark) Color(0xD8201E2E) else Color(0xE0ECEAF8)
    } else {
        null
    }

    val url = activeTab?.url.orEmpty()
    val isHttps = url.startsWith("https://", ignoreCase = true)
    val displayDomain = activeTab?.displayDomain?.ifBlank { "Search or enter website" }
        ?: "Search or enter website"
    val isLoading = activeTab?.isLoading == true
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading) activeTab?.loadingProgress?.coerceIn(0.06f, 1f) ?: 0f else 0f,
        animationSpec = GlassMotion.snappySpring(),
        label = "capsuleProgress",
    )

    GlassCapsule(
        modifier = modifier
            .graphicsLayer {
                translationX = dragX.value
                translationY = dragY.value
                val scaleDelta = (dragFraction * 0.03f).coerceAtMost(0.04f)
                scaleX = 1f - scaleDelta
                scaleY = 1f - scaleDelta
                alpha = (1f - dragFraction * 0.14f).coerceIn(0.82f, 1f)
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    var axis = CapsuleDragAxis.NONE
                    var totalDx = 0f
                    var totalDy = 0f
                    var crossedThreshold = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            break
                        }

                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (axis == CapsuleDragAxis.NONE) {
                            if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                                axis = when {
                                    abs(totalDx) >= abs(totalDy) -> CapsuleDragAxis.HORIZONTAL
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
                                val resistedX = if (cannotGoLeft) totalDx * 0.25f else totalDx * 0.72f
                                val hitCommit = !cannotGoLeft && abs(resistedX) >= horizontalCommitPx
                                if (hitCommit && !crossedThreshold) {
                                    crossedThreshold = true
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (!hitCommit) {
                                    crossedThreshold = false
                                }
                                scope.launch { dragX.snapTo(resistedX) }
                            }

                            CapsuleDragAxis.VERTICAL_UP -> {
                                change.consume()
                                val resistedY = totalDy.coerceAtMost(0f) * 0.65f
                                val hitCommit = abs(resistedY) >= verticalCommitPx
                                if (hitCommit && !crossedThreshold) {
                                    crossedThreshold = true
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                scope.launch { dragY.snapTo(resistedY) }
                            }

                            CapsuleDragAxis.NONE -> Unit
                        }
                    }

                    if (axis != CapsuleDragAxis.NONE) {
                        val finalX = dragX.value
                        val finalY = dragY.value
                        scope.launch {
                            when (axis) {
                                CapsuleDragAxis.HORIZONTAL -> {
                                    when {
                                        finalX <= -horizontalCommitPx -> {
                                            latestOnSwitchTab(1)
                                        }
                                        finalX >= horizontalCommitPx && latestTabIndex > 0 -> {
                                            latestOnSwitchTab(-1)
                                        }
                                    }
                                    dragX.animateTo(0f, GlassMotion.snappySpring())
                                }

                                CapsuleDragAxis.VERTICAL_UP -> {
                                    if (finalY <= -verticalCommitPx) {
                                        latestOnOpenOverview()
                                    }
                                    dragY.animateTo(0f, GlassMotion.snappySpring())
                                }

                                CapsuleDragAxis.NONE -> Unit
                            }
                            isDragging = false
                        }
                    } else {
                        isDragging = false
                    }
                }
            },
        fillColorOverride = capsuleFillOverride,
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left security / private badge
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isDragging, onClick = onTapSecurityBadge),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            isPrivateMode -> AsmoIcons.PrivateMask
                            isHttps -> AsmoIcons.Lock
                            else -> AsmoIcons.Globe
                        },
                        contentDescription = if (isPrivateMode) "Private mode" else "Page info",
                        tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                        modifier = Modifier.size(16.dp),
                    )
                }

                // Center domain pill tap target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            enabled = !isDragging,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onTapCapsule,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pullPastRightmost) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Plus,
                                contentDescription = null,
                                tint = palette.accentBlue,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "New Tab",
                                color = palette.accentBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = displayDomain,
                            transitionSpec = {
                                fadeIn(GlassMotion.snappySpring()) togetherWith
                                    fadeOut(GlassMotion.snappySpring())
                            },
                            label = "domainLabel",
                        ) { domain ->
                            Text(
                                text = domain,
                                color = palette.primaryText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                // Right reload / stop circular button
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !isDragging, onClick = onReloadOrStop),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isLoading) AsmoIcons.Close else AsmoIcons.Reload,
                        contentDescription = if (isLoading) "Stop loading" else "Reload page",
                        tint = palette.primaryText,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }

            // Subtle integrated bottom loading progress bar inside URL capsule
            if (isLoading && animatedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(2.2.dp)
                        .padding(horizontal = 18.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isPrivateMode) palette.privateAccent else palette.accentBlue,
                            ),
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
    val palette = LocalAsmoGlassPalette.current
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
        GlassCapsule(
            elevated = true,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = AsmoIcons.Search,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (fieldValue.text.isEmpty()) {
                        Text(
                            text = "Search or enter website",
                            color = palette.secondaryText.copy(alpha = 0.72f),
                            fontSize = 15.sp,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { fieldValue = it },
                        singleLine = true,
                        maxLines = 1,
                        textStyle = TextStyle(
                            color = palette.primaryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        cursorBrush = SolidColor(palette.accentBlue),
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
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.subtleControlFill)
                            .clickable {
                                fieldValue = TextFieldValue("")
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.Close,
                            contentDescription = "Clear address",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }

        GlassCapsule(
            elevated = true,
            onClick = { dismissEdit() },
            modifier = Modifier.height(48.dp),
        ) {
            Text(
                text = "Cancel",
                color = palette.accentBlue,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
        }
    }
}
