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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.engine.HomeGradientPreset
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.MenuRowItem
import com.asmo.browser.ui.components.OneUiHeaderController
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.ProfileBadgeIcon
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentBackdropState
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun OverviewAmbientBackdrop(
    activeTab: BrowserTab?,
    activeProfile: BrowserProfile,
    gradientPreset: HomeGradientPreset = HomeGradientPreset.LUMINOUS_PASTEL,
    isPrivateMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val scrimColor by animateColorAsState(
        targetValue = palette.overviewBackdropScrim(isPrivateMode),
        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
        label = "overviewBackdropScrim",
    )

    Box(modifier = modifier.fillMaxSize()) {
        val previewBitmap = activeTab?.previewBitmap?.takeUnless { it.isRecycled }
        if (activeTab?.isHomeScreen != false || previewBitmap == null) {
            HomeScreenCanvas(
                isPrivateMode = isPrivateMode,
                activeProfile = activeProfile,
                gradientPreset = gradientPreset,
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
    isHeaderMenuOpen: Boolean,
    onSetHeaderMenuOpen: (Boolean) -> Unit,
    onToggleProfileSwitcher: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onCreateNewTab: () -> Unit,
    onSetPrivateMode: (Boolean) -> Unit,
    onOpenManageProfiles: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestUnlockSecret: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val haptics = rememberLucentHapticTrigger()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSyncToast by remember { mutableStateOf(false) }

    LaunchedEffect(showSyncToast) {
        if (showSyncToast) {
            delay(2000L)
            showSyncToast = false
        }
    }

    val headerController = rememberOneUiHeaderController(expandFractionOfScreen = 0.27f)
    val gridState = rememberLazyGridState()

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

    val ambientTint = when {
        workspaceState.isPrivateMode -> palette.privateAccent
        visualConfig.colorfulTabAccents -> Color(activeProfile.accentTint)
        else -> palette.accent
    }

    val statusBarTopDp = with(density) {
        WindowInsets.statusBars.getTop(this).toDp()
    }
    val expandPushDp = with(density) { headerController.expandOffsetPx.value.toDp() }
    val topContentPadding = statusBarTopDp + 74.dp + expandPushDp

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(headerController.nestedScrollConnection),
    ) {
        // Full-bleed feathered 2-column grid (pulls smoothly down with One UI expand header!)
        Box(modifier = Modifier.fillMaxSize()) {
            val isLockedSecretSpace = workspaceState.isPrivateMode && workspaceState.isSecretLocked
            AnimatedContent(
                targetState = Triple(
                    workspaceState.isPrivateMode,
                    workspaceState.activeProfileId,
                    if (isLockedSecretSpace) "locked" else if (filteredTabs.isEmpty()) "empty" else "grid",
                ),
                transitionSpec = {
                    (fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                        scaleIn(LucentMotion.snappySpring(visualConfig.motionStyle), initialScale = 0.96f)) togetherWith
                        (fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                            scaleOut(LucentMotion.snappySpring(visualConfig.motionStyle), targetScale = 0.98f))
                },
                modifier = Modifier.fillMaxSize(),
                label = "lucentOverviewContent",
            ) { (isPrivate, _, modeTag) ->
                if (modeTag == "locked") {
                    SecretModeLockedOverlay(
                        onUnlockClick = onRequestUnlockSecret,
                        onSwitchToPersonal = { onSetPrivateMode(false) },
                        modifier = Modifier.padding(bottom = 86.dp),
                    )
                } else if (modeTag == "empty") {
                    OverviewEmptyState(
                        isPrivateMode = isPrivate,
                        hasSearchQuery = searchQuery.isNotBlank(),
                        onClearSearch = { searchQuery = "" },
                        onCreateNewTab = onCreateNewTab,
                        modifier = Modifier
                            .padding(top = topContentPadding)
                            .pointerInput(headerController) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            val target = if (headerController.expandFraction >= 0.36f) {
                                                headerController.maxExpandPx
                                            } else {
                                                0f
                                            }
                                            headerController.expandOffsetPx.animateTo(target, LucentMotion.snappySpring())
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val next = (headerController.expandOffsetPx.value + dragAmount)
                                                .coerceIn(0f, headerController.maxExpandPx)
                                            headerController.expandOffsetPx.snapTo(next)
                                        }
                                    },
                                )
                            },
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
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                val h = size.height.coerceAtLeast(1f)
                                val topFadeStart = (statusBarTopDp.toPx() + 42.dp.toPx()).coerceAtLeast(16f)
                                val topFadeEnd = topFadeStart + 54.dp.toPx()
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
                                gradientPreset = workspaceState.preferences.homeGradientPreset,
                                onSelect = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab.id)
                                },
                                onClose = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onCloseTab(tab.id)
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
                                    placementSpec = LucentMotion.gridReflowSpring(visualConfig.motionStyle),
                                    fadeOutSpec = tween(durationMillis = 110, easing = FastOutLinearInEasing),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Top 3-Element Header (•••  [Profile ⌄]  🔍) + Morphing Expand Search + One UI Title Void
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = isSearchExpanded,
                transitionSpec = {
                    (fadeIn(LucentMotion.snappySpring()) +
                        scaleIn(LucentMotion.bubblySpring(), initialScale = 0.94f, transformOrigin = TransformOrigin(0.92f, 0.5f))) togetherWith
                        (fadeOut(LucentMotion.snappySpring()) +
                            scaleOut(LucentMotion.snappySpring(), targetScale = 0.94f, transformOrigin = TransformOrigin(0.92f, 0.5f)))
                },
                label = "overviewTopHeaderMorph",
            ) { searching ->
                if (searching) {
                    ExpandedSearchHeaderPill(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onCloseSearch = {
                            searchQuery = ""
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            isSearchExpanded = false
                        },
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(headerController) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            val target = if (headerController.expandFraction >= 0.36f) {
                                                headerController.maxExpandPx
                                            } else {
                                                0f
                                            }
                                            headerController.expandOffsetPx.animateTo(target, LucentMotion.snappySpring())
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            val next = (headerController.expandOffsetPx.value + dragAmount)
                                                .coerceIn(0f, headerController.maxExpandPx)
                                            headerController.expandOffsetPx.snapTo(next)
                                        }
                                    },
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        LucentCircleButton(
                            onClick = { onSetHeaderMenuOpen(true) },
                            size = 46.dp,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.MoreHoriz,
                                contentDescription = "Overview menu",
                                tint = palette.primaryText,
                                modifier = Modifier.size(23.dp),
                            )
                        }

                        ProfileSelectorPill(
                            profile = activeProfile,
                            expanded = isProfileSwitcherOpen,
                            onClick = onToggleProfileSwitcher,
                        )

                        LucentCircleButton(
                            onClick = {
                                headerController.collapse()
                                isSearchExpanded = true
                            },
                            size = 46.dp,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Search,
                                contentDescription = "Search tabs",
                                tint = palette.primaryText,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
            }

            // One UI Pull-Down Expandable Large Centered Title ("Tabs")
            OneUiPullTitleSpacer(
                title = "Tabs",
                controller = headerController,
            )
        }

        // Morphing Overview Top-Left ••• Menu
        OverviewHeaderMorphMenu(
            visible = isHeaderMenuOpen,
            isPrivateMode = workspaceState.isPrivateMode,
            hasTabsToClose = allSpaceTabs.isNotEmpty(),
            onDismiss = { onSetHeaderMenuOpen(false) },
            onOpenBookmarks = onOpenBookmarks,
            onOpenManageProfiles = onOpenManageProfiles,
            onOpenSettings = onOpenSettings,
            onCloseAllTabs = onCloseAllTabs,
        )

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
                haptics(HapticFeedbackType.TextHandleMove)
                showSyncToast = true
            },
            onSetPrivateMode = { enabled ->
                if (workspaceState.isPrivateMode != enabled) {
                    haptics(HapticFeedbackType.TextHandleMove)
                }
                onSetPrivateMode(enabled)
            },
            onCreateNewTab = {
                haptics(HapticFeedbackType.TextHandleMove)
                onCreateNewTab()
            },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun OverviewHeaderMorphMenu(
    visible: Boolean,
    isPrivateMode: Boolean,
    hasTabsToClose: Boolean,
    onDismiss: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenManageProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseAllTabs: () -> Unit,
) {
    val palette = LocalLucentPalette.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(LucentMotion.snappySpring()),
        exit = fadeOut(LucentMotion.snappySpring()),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.popoverScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.TopStart,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    scaleIn(
                        animationSpec = LucentMotion.bubblySpring(),
                        initialScale = 0.80f,
                        transformOrigin = TransformOrigin(0.08f, 0.04f),
                    ),
                exit = fadeOut(LucentMotion.snappySpring()) +
                    scaleOut(
                        animationSpec = LucentMotion.snappySpring(),
                        targetScale = 0.84f,
                        transformOrigin = TransformOrigin(0.08f, 0.04f),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(start = 16.dp, top = 62.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    LucentDialogSurface(
                        modifier = Modifier.widthIn(min = 232.dp, max = 276.dp),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            MenuRowItem(
                                icon = AsmoIcons.BookmarksList,
                                label = "Bookmarks",
                                onClick = {
                                    onDismiss()
                                    onOpenBookmarks()
                                },
                            )
                            MenuRowItem(
                                icon = AsmoIcons.ProfilesGrid,
                                label = "Manage Profiles",
                                onClick = {
                                    onDismiss()
                                    onOpenManageProfiles()
                                },
                            )
                            MenuRowItem(
                                icon = AsmoIcons.SettingsGear,
                                label = "Settings",
                                onClick = {
                                    onDismiss()
                                    onOpenSettings()
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .height(0.75.dp)
                                    .background(palette.hairlineDivider),
                            )
                            MenuRowItem(
                                icon = AsmoIcons.Trash,
                                label = if (isPrivateMode) "Close All Secret Tabs" else "Close All Tabs",
                                tint = palette.destructiveRed,
                                enabled = hasTabsToClose,
                                onClick = {
                                    onDismiss()
                                    onCloseAllTabs()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedSearchHeaderPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    LucentCapsule(
        elevated = true,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.subtleControlFill)
                    .clickable(onClick = onCloseSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AsmoIcons.Close,
                    contentDescription = "Close search",
                    tint = palette.primaryText,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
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
    val visualConfig = LocalLucentVisualConfig.current
    val tint = Color(profile.accentTint)

    LucentCapsule(
        onClick = onClick,
        elevated = expanded,
        borderColorOverride = if (expanded || visualConfig.colorfulTabAccents) {
            tint.copy(alpha = if (expanded) 0.55f else 0.28f)
        } else {
            null
        },
        glowIntensity = if (expanded) 0.55f else 0.14f,
        modifier = modifier.height(46.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            ProfileBadgeIcon(
                iconKey = profile.iconKey,
                accentTint = profile.accentTint,
                badgeSize = 27.dp,
                iconSize = 15.dp,
            )
            Text(
                text = profile.name,
                fontFamily = GeistFontFamily,
                color = palette.primaryText,
                fontSize = 15.5.sp,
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
private fun TabPreviewCard(
    tab: BrowserTab,
    isActive: Boolean,
    accentColor: Color,
    gradientPreset: HomeGradientPreset,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 84.dp.toPx() }
    val flingVelocityPxPerSec = with(density) { 440.dp.toPx() }
    val swipeOffsetX = remember(tab.id) { Animatable(0f) }

    val cardShape = RoundedCornerShape(24.dp)
    val imageBitmap = remember(tab.previewBitmap) {
        tab.previewBitmap?.takeUnless { it.isRecycled }?.asImageBitmap()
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
                    gradientPreset = gradientPreset,
                )
            }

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

        // Clean non-iPhone label below card (no boxed "A" or "Home" badge)
        if (tab.isHomeScreen) {
            Text(
                text = "New Tab",
                fontFamily = GeistFontFamily,
                color = palette.secondaryText,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Icon(
                    imageVector = AsmoIcons.Globe,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(13.dp),
                )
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
}

@Composable
private fun FallbackTabPreview(
    tab: BrowserTab,
    accentColor: Color,
    gradientPreset: HomeGradientPreset,
) {
    val palette = LocalLucentPalette.current

    if (tab.isHomeScreen) {
        val spec = homeGradientSpecFor(
            preset = gradientPreset,
            isPrivateMode = tab.isPrivate,
            isDark = palette.isDark,
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = spec.baseColors,
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.topBloom, Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.22f),
                    radius = size.maxDimension * 0.72f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.middleBloom, Color.Transparent),
                    center = Offset(size.width * 0.80f, size.height * 0.65f),
                    radius = size.maxDimension * 0.72f,
                ),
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
        val monogram = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "W"
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                fontFamily = GeistFontFamily,
                color = accentColor,
                fontSize = 20.sp,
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
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    Box(
        modifier = modifier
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
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(palette.activeAccent(isPrivateMode).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            hasSearchQuery -> AsmoIcons.Search
                            isPrivateMode -> AsmoIcons.LockClosed
                            else -> AsmoIcons.Tabs
                        },
                        contentDescription = null,
                        tint = palette.activeAccent(isPrivateMode),
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = when {
                        hasSearchQuery -> "No Matching Tabs"
                        isPrivateMode -> "Secret Mode"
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
                        isPrivateMode -> "Secret tabs stay separate, block screenshots by default, and can lock with biometrics or PIN."
                        else -> "Tap + below to open a fresh tab."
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
                                imageVector = AsmoIcons.LockClosed,
                                contentDescription = null,
                                tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Secret",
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
                            style = TextStyle(
                                fontFamily = GeistFontFamily,
                                fontFeatureSettings = "tnum",
                                color = if (!isPrivateMode) palette.primaryText else palette.secondaryText,
                                fontSize = 15.sp,
                                fontWeight = if (!isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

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
