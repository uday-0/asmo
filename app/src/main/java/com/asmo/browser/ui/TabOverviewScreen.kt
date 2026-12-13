package com.asmo.browser.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.GeometricProfileIcon
import com.asmo.browser.ui.components.MenuRowItem
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentBackdropState
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.lucentBackdropSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun OverviewAmbientBackdrop(
    activeTab: BrowserTab?,
    activeProfile: BrowserProfile,
    isPrivateMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val scrimColor by animateColorAsState(
        targetValue = palette.overviewBackdropScrim(isPrivateMode),
        animationSpec = LucentMotion.snappySpring(),
        label = "overviewBackdropScrim",
    )

    Box(modifier = modifier.fillMaxSize()) {
        val previewBitmap = activeTab?.previewBitmap
        if (activeTab?.isHomeScreen != false || previewBitmap == null) {
            HomeScreenCanvas(
                isPrivateMode = isPrivateMode,
                activeProfile = activeProfile,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(32.dp),
            )
        } else {
            val imageBitmap = remember(previewBitmap) { previewBitmap.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(36.dp),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor),
        )
    }
}

@Composable
fun TabOverviewScreen(
    workspaceState: BrowserWorkspaceState,
    isProfileSwitcherOpen: Boolean,
    onToggleProfileSwitcher: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onCreateNewTab: () -> Unit,
    onSetPrivateMode: (Boolean) -> Unit,
    onOpenManageProfiles: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val backdropState = LocalLucentBackdropState.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var searchQuery by remember { mutableStateOf("") }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showSyncToast by remember { mutableStateOf(false) }

    LaunchedEffect(showSyncToast) {
        if (showSyncToast) {
            delay(2000L)
            showSyncToast = false
        }
    }

    val gridState = rememberLazyGridState()
    var searchCollapseFraction by remember { mutableFloatStateOf(0f) }

    // Continuous non-boxy scroll tracking for Search Tabs pill
    LaunchedEffect(gridState, searchQuery) {
        if (searchQuery.isNotEmpty()) {
            searchCollapseFraction = 0f
            return@LaunchedEffect
        }
        var prevIndex = gridState.firstVisibleItemIndex
        var prevOffset = gridState.firstVisibleItemScrollOffset
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }.collect { (index, offset) ->
            if (index == 0 && offset <= 10) {
                searchCollapseFraction = 0f
            } else {
                val approxDelta = (index - prevIndex) * 260 + (offset - prevOffset)
                if (approxDelta > 3) {
                    searchCollapseFraction = (searchCollapseFraction + approxDelta / 120f).coerceIn(0f, 1f)
                } else if (approxDelta < -3) {
                    searchCollapseFraction = (searchCollapseFraction + approxDelta / 90f).coerceIn(0f, 1f)
                }
            }
            prevIndex = index
            prevOffset = offset
        }
    }

    val activeProfile = workspaceState.activeProfile
    val allSpaceTabs = workspaceState.currentSpaceTabs
    val filteredTabs = remember(allSpaceTabs, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            allSpaceTabs
        } else {
            allSpaceTabs.filter { tab ->
                tab.title.contains(query, ignoreCase = true) ||
                    tab.url.contains(query, ignoreCase = true) ||
                    tab.displayDomain.contains(query, ignoreCase = true)
            }
        }
    }

    val ambientTint = if (workspaceState.isPrivateMode) {
        palette.privateAccent
    } else {
        Color(activeProfile.accentTint)
    }

    val statusBarTopDp = with(density) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    val topContentPadding = statusBarTopDp + 132.dp

    Box(modifier = modifier.fillMaxSize()) {
        // Scrollable 2-Column Grid Layer inside root Haze source, feathered smoothly at top/bottom
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = Triple(
                    workspaceState.isPrivateMode,
                    workspaceState.activeProfileId,
                    filteredTabs.isEmpty(),
                ),
                transitionSpec = {
                    (fadeIn(LucentMotion.snappySpring()) +
                        scaleIn(LucentMotion.snappySpring(), initialScale = 0.96f)) togetherWith
                        (fadeOut(LucentMotion.snappySpring()) +
                            scaleOut(LucentMotion.snappySpring(), targetScale = 0.98f))
                },
                modifier = Modifier.fillMaxSize(),
                label = "lucentOverviewContent",
            ) { (isPrivate, _, isEmpty) ->
                if (isEmpty) {
                    OverviewEmptyState(
                        isPrivateMode = isPrivate,
                        hasSearchQuery = searchQuery.isNotBlank(),
                        onClearSearch = { searchQuery = "" },
                        onCreateNewTab = onCreateNewTab,
                    )
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = topContentPadding,
                            bottom = 122.dp,
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (backdropState != null) Modifier.lucentBackdropSource(backdropState, zIndex = 1f) else Modifier)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                val h = size.height.coerceAtLeast(1f)
                                val topFadeStart = (statusBarTopDp.toPx() + 44.dp.toPx()).coerceAtLeast(16f)
                                val topFadeEnd = topFadeStart + 64.dp.toPx()
                                val bottomFadeStart = (h - 114.dp.toPx()).coerceAtLeast(topFadeEnd + 20f)
                                val bottomFadeEnd = (h - 24.dp.toPx()).coerceAtLeast(bottomFadeStart + 10f)

                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        (topFadeStart / h).coerceIn(0f, 0.35f) to Color.Transparent,
                                        (topFadeEnd / h).coerceIn(0.05f, 0.45f) to Color.Black,
                                        (bottomFadeStart / h).coerceIn(0.55f, 0.95f) to Color.Black,
                                        (bottomFadeEnd / h).coerceIn(0.65f, 1f) to Color.Transparent,
                                        1.0f to Color.Transparent,
                                        startY = 0f,
                                        endY = h,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    ) {
                        items(
                            items = filteredTabs,
                            key = { it.id },
                        ) { tab ->
                            val isActive = tab.id == workspaceState.activeTabId
                            TabPreviewCard(
                                tab = tab,
                                isActive = isActive,
                                accentColor = ambientTint,
                                onSelect = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab.id)
                                },
                                onClose = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCloseTab(tab.id)
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = LucentMotion.snappySpring(),
                                    placementSpec = LucentMotion.gridReflowSpring(),
                                    fadeOutSpec = tween(durationMillis = 110, easing = FastOutLinearInEasing),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Floating Header & Search Pill above feathered grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    LucentCircleButton(
                        onClick = { showHeaderMenu = true },
                        size = 46.dp,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.MoreHoriz,
                            contentDescription = "Overview menu",
                            tint = palette.primaryText,
                            modifier = Modifier.size(23.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = showHeaderMenu,
                        onDismissRequest = { showHeaderMenu = false },
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        LucentDialogSurface(
                            modifier = Modifier.widthIn(min = 224.dp),
                            elevation = 16.dp,
                        ) {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                MenuRowItem(
                                    icon = AsmoIcons.ProfilesGrid,
                                    label = "Manage Profiles",
                                    onClick = {
                                        showHeaderMenu = false
                                        onOpenManageProfiles()
                                    },
                                )
                                MenuRowItem(
                                    icon = AsmoIcons.Update,
                                    label = "Check for Updates",
                                    onClick = {
                                        showHeaderMenu = false
                                        onCheckUpdates()
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )
                                MenuRowItem(
                                    icon = AsmoIcons.Trash,
                                    label = if (workspaceState.isPrivateMode) {
                                        "Close All Private Tabs"
                                    } else {
                                        "Close All Tabs"
                                    },
                                    tint = palette.destructiveRed,
                                    enabled = allSpaceTabs.isNotEmpty(),
                                    onClick = {
                                        showHeaderMenu = false
                                        onCloseAllTabs()
                                    },
                                )
                            }
                        }
                    }
                }

                ProfileSelectorPill(
                    profile = activeProfile,
                    expanded = isProfileSwitcherOpen,
                    onClick = onToggleProfileSwitcher,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smooth non-boxy scroll collapse via scale, alpha, and vertical melt
            if (searchCollapseFraction < 0.99f) {
                SearchTabsPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = searchCollapseFraction
                            alpha = (1f - p * 1.18f).coerceIn(0f, 1f)
                            val s = 1f - p * 0.08f
                            scaleX = s
                            scaleY = s
                            translationY = -20.dp.toPx() * p
                        },
                )
            }
        }

        // Translucent Lucent toast pill for Sync Devices placeholder
        AnimatedVisibility(
            visible = showSyncToast,
            enter = fadeIn(LucentMotion.bubblySpring()) +
                slideInVertically(LucentMotion.bubblySpring()) { it / 2 } +
                scaleIn(LucentMotion.bubblySpring(), initialScale = 0.92f),
            exit = fadeOut(LucentMotion.snappySpring()) +
                slideOutVertically(LucentMotion.snappySpring()) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp),
        ) {
            LucentCapsule(
                elevated = true,
                modifier = Modifier.height(42.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = AsmoIcons.LinkedDevices,
                        contentDescription = null,
                        tint = palette.activeAccent(workspaceState.isPrivateMode),
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = "PC Sync coming soon",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = palette.primaryText,
                    )
                }
            }
        }

        // Symmetrical 56.dp Floating Bottom Dock: (Devices)  [ Private | N Tabs ]  (+)
        OverviewBottomDock(
            isPrivateMode = workspaceState.isPrivateMode,
            normalTabCount = workspaceState.activeProfileTabCount,
            onSyncDevicesClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showSyncToast = true
            },
            onSetPrivateMode = { enabled ->
                if (workspaceState.isPrivateMode != enabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onSetPrivateMode(enabled)
            },
            onCreateNewTab = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCreateNewTab()
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ProfileSelectorPill(
    profile: BrowserProfile,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val tint = Color(profile.accentTint)

    LucentCapsule(
        onClick = onClick,
        elevated = expanded,
        glowIntensity = if (expanded) 0.45f else 0f,
        modifier = modifier.height(46.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                GeometricProfileIcon(
                    iconKey = profile.iconKey,
                    tint = tint,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = profile.name,
                fontFamily = GeistFontFamily,
                color = palette.primaryText,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = AsmoIcons.ChevronDown,
                contentDescription = "Switch profile",
                tint = palette.secondaryText,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer {
                        rotationX = if (expanded) 180f else 0f
                    },
            )
        }
    }
}

@Composable
private fun SearchTabsPill(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    LucentCapsule(
        modifier = modifier.height(48.dp),
        elevation = 8.dp,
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
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search Tabs",
                        fontFamily = GeistFontFamily,
                        color = palette.secondaryText.copy(alpha = 0.80f),
                        fontSize = 15.sp,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    maxLines = 1,
                    textStyle = TextStyle(
                        fontFamily = GeistFontFamily,
                        color = palette.primaryText,
                        fontSize = 15.sp,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AsmoIcons.Close,
                        contentDescription = "Clear search",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    isActive: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 86.dp.toPx() }
    val flingVelocityPxPerSec = with(density) { 460.dp.toPx() }
    val swipeOffsetX = remember(tab.id) { Animatable(0f) }

    val cardShape = RoundedCornerShape(24.dp)
    val imageBitmap = remember(tab.previewBitmap) {
        tab.previewBitmap?.asImageBitmap()
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                translationX = swipeOffsetX.value
                alpha = (1f - abs(swipeOffsetX.value) / (dismissThresholdPx * 1.45f)).coerceIn(0.25f, 1f)
            }
            .pointerInput(tab.id) {
                val tracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragEnd = {
                        val vx = tracker.calculateVelocity().x
                        val fastFling = abs(vx) >= flingVelocityPxPerSec && abs(swipeOffsetX.value) > 24f
                        val pastThreshold = abs(swipeOffsetX.value) >= dismissThresholdPx
                        scope.launch {
                            if (pastThreshold || fastFling) {
                                val sign = when {
                                    swipeOffsetX.value != 0f -> if (swipeOffsetX.value > 0f) 1f else -1f
                                    vx > 0f -> 1f
                                    else -> -1f
                                }
                                swipeOffsetX.animateTo(
                                    targetValue = sign * dismissThresholdPx * 2.5f,
                                    animationSpec = tween(durationMillis = 120, easing = FastOutLinearInEasing),
                                )
                                onClose()
                            } else {
                                swipeOffsetX.animateTo(0f, LucentMotion.bubblySpring())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeOffsetX.animateTo(0f, LucentMotion.bubblySpring()) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            swipeOffsetX.snapTo(swipeOffsetX.value + dragAmount)
                        }
                    },
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .shadow(
                    elevation = if (isActive) 14.dp else 8.dp,
                    shape = cardShape,
                    ambientColor = palette.shadowColor,
                    spotColor = palette.shadowColor,
                )
                .clip(cardShape)
                .background(palette.surfaceFill(tab.isPrivate, elevated = true))
                .then(
                    if (isActive) {
                        Modifier.border(BorderStroke(2.dp, accentColor), cardShape)
                    } else {
                        Modifier.border(BorderStroke(0.75.dp, palette.hairlineBorder(tab.isPrivate)), cardShape)
                    },
                )
                .clickable(onClick = onSelect),
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = tab.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                FallbackTabPreview(
                    tab = tab,
                    accentColor = accentColor,
                )
            }

            // Close pill pinned top-right (30.dp with crisp 15.dp X)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceFill(tab.isPrivate, elevated = true))
                    .border(0.75.dp, palette.hairlineBorder(tab.isPrivate), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AsmoIcons.Close,
                    contentDescription = "Close tab",
                    tint = palette.primaryText,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            val badgeText = if (tab.isHomeScreen) {
                "A"
            } else {
                tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            }
            Box(
                modifier = Modifier
                    .size(17.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    fontFamily = GeistFontFamily,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = tab.title.ifBlank { tab.displayDomain },
                fontFamily = GeistFontFamily,
                color = palette.primaryText,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FallbackTabPreview(
    tab: BrowserTab,
    accentColor: Color,
) {
    val palette = LocalLucentPalette.current

    if (tab.isHomeScreen) {
        val colors = when {
            tab.isPrivate && palette.isDark -> listOf(Color(0xFF282447), Color(0xFF3E2647), Color(0xFF1A2238))
            tab.isPrivate -> listOf(Color(0xFF8AB4F8), Color(0xFFB4A7F5), Color(0xFFE6A6D6))
            palette.isDark -> listOf(Color(0xFF254D7D), Color(0xFF3B5A8E), Color(0xFF6B4B77))
            else -> listOf(Color(0xFF7CC6FE), Color(0xFFA2D2FF), Color(0xFFFFC8DD))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = colors,
                        start = Offset.Zero,
                        end = Offset(400f, 600f),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "asmo",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF151924).copy(alpha = 0.78f),
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val monogram = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                fontFamily = GeistFontFamily,
                color = accentColor,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tab.displayDomain,
            fontFamily = GeistFontFamily,
            color = palette.primaryText,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (tab.title.isNotBlank() && tab.title != tab.displayDomain) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tab.title,
                fontFamily = GeistFontFamily,
                color = palette.secondaryText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OverviewEmptyState(
    isPrivateMode: Boolean,
    hasSearchQuery: Boolean,
    onClearSearch: () -> Unit,
    onCreateNewTab: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 104.dp),
        contentAlignment = Alignment.Center,
    ) {
        LucentDialogSurface(
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (hasSearchQuery) AsmoIcons.Search else if (isPrivateMode) AsmoIcons.PrivateMask else AsmoIcons.Tabs,
                    contentDescription = null,
                    tint = palette.activeAccent(isPrivateMode),
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = when {
                        hasSearchQuery -> "No Matching Tabs"
                        isPrivateMode -> "Private Browsing"
                        else -> "No Open Tabs"
                    },
                    fontFamily = GeistFontFamily,
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        hasSearchQuery -> "Try another search phrase or clear your filter."
                        isPrivateMode -> "Private tabs stay separate from your profile tabs and clear when closed."
                        else -> "Tap + below to open a fresh Home tab."
                    },
                    fontFamily = GeistFontFamily,
                    color = palette.secondaryText,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(2.dp))
                LucentCapsule(
                    onClick = if (hasSearchQuery) onClearSearch else onCreateNewTab,
                    elevated = true,
                    modifier = Modifier.height(42.dp),
                ) {
                    Text(
                        text = if (hasSearchQuery) "Clear Search" else "New Tab",
                        fontFamily = GeistFontFamily,
                        color = palette.activeAccent(isPrivateMode),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewBottomDock(
    isPrivateMode: Boolean,
    normalTabCount: Int,
    onSyncDevicesClick: () -> Unit,
    onSetPrivateMode: (Boolean) -> Unit,
    onCreateNewTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val tabsLabel = "$normalTabCount ${if (normalTabCount == 1) "Tab" else "Tabs"}"

    val trackFill by animateColorAsState(
        targetValue = palette.segmentedTrack(isPrivateMode),
        animationSpec = LucentMotion.snappySpring(),
        label = "dockTrackFill",
    )
    val thumbFill by animateColorAsState(
        targetValue = palette.segmentedThumb(isPrivateMode),
        animationSpec = LucentMotion.snappySpring(),
        label = "dockThumbFill",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: Linked Devices (PC Sync placeholder) 56.dp circle
        LucentCircleButton(
            onClick = onSyncDevicesClick,
            size = 56.dp,
        ) {
            Icon(
                imageVector = AsmoIcons.LinkedDevices,
                contentDescription = "Linked devices",
                tint = palette.primaryText,
                modifier = Modifier.size(24.dp),
            )
        }

        // Center: Tall 56.dp Segmented [ Private | N Tabs ] Lucent Capsule
        LucentCapsule(
            modifier = Modifier
                .width(226.dp)
                .height(56.dp),
            fillColorOverride = trackFill,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / 2f
                val thumbOffset by animateDpAsState(
                    targetValue = if (isPrivateMode) 0.dp else segmentWidth,
                    animationSpec = LucentMotion.playfulSpring(),
                    label = "lucentPrivateTabsThumb",
                )

                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .shadow(4.dp, CircleShape, ambientColor = palette.shadowColor)
                        .clip(CircleShape)
                        .background(thumbFill),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(true) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.PrivateMask,
                                contentDescription = null,
                                tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Private",
                                fontFamily = GeistFontFamily,
                                color = if (isPrivateMode) palette.primaryText else palette.secondaryText,
                                fontSize = 15.sp,
                                fontWeight = if (isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(false) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tabsLabel,
                            fontFamily = GeistFontFamily,
                            color = if (!isPrivateMode) palette.primaryText else palette.secondaryText,
                            fontSize = 15.sp,
                            fontWeight = if (!isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Right: + New Tab 56.dp circle
        LucentCircleButton(
            onClick = onCreateNewTab,
            size = 56.dp,
        ) {
            Icon(
                imageVector = AsmoIcons.Plus,
                contentDescription = "New tab",
                tint = palette.primaryText,
                modifier = Modifier.size(27.dp),
            )
        }
    }
}
