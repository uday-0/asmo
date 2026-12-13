package com.asmo.browser.ui

import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmo.browser.engine.AsmoWebView
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.engine.ProfileIconKey
import com.asmo.browser.engine.WebScrollDirection
import com.asmo.browser.ui.components.BottomBarMode
import com.asmo.browser.ui.components.BottomGestureBridge
import com.asmo.browser.ui.components.CompactBottomBar
import com.asmo.browser.ui.components.MoreActionsMenu
import com.asmo.browser.ui.theme.LocalLucentBackdropState
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.lucentBackdropSource
import com.asmo.browser.ui.theme.rememberLucentBackdropState
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState
import kotlin.math.abs

private class WebHostContainer(context: Context) : FrameLayout(context) {
    var allowWebInteraction: Boolean = true

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!allowWebInteraction) return false
        return super.dispatchTouchEvent(ev)
    }

    override fun requestFocus(direction: Int, previouslyFocusedRect: Rect?): Boolean {
        if (!allowWebInteraction) return false
        return super.requestFocus(direction, previouslyFocusedRect)
    }
}

@Composable
fun BrowserScreen(
    workspaceState: BrowserWorkspaceState,
    updateState: UpdateUiState,
    getOrCreateWebView: (tabId: String, activityContext: Context) -> AsmoWebView?,
    getRetainedWebViews: () -> List<Pair<String, AsmoWebView>>,
    onCapturePreview: () -> Unit,
    onBack: () -> Boolean,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onCreateNewTab: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onSetPrivateMode: (Boolean) -> Unit,
    onLeaveOverview: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onSharePage: (url: String, title: String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (name: String, iconKey: ProfileIconKey, accentTint: Long) -> Boolean,
    onDeleteProfile: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onConfirmUpdate: (ReleaseInfo) -> Unit,
    onDismissUpdate: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current

    val rootBackdropState = rememberLucentBackdropState()
    val gestureBridge = remember { BottomGestureBridge() }

    var bottomBarMode by remember { mutableStateOf(BottomBarMode.EXPANDED_BAR) }
    var isTabOverviewOpen by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }
    var isProfileSwitcherOpen by remember { mutableStateOf(false) }
    var isCreateProfileDialogOpen by remember { mutableStateOf(false) }
    var isManageProfilesDialogOpen by remember { mutableStateOf(false) }

    val activeTab = workspaceState.activeTab
    val activeTabId = workspaceState.activeTabId
    val isHomeScreen = activeTab?.isHomeScreen != false

    // Keep Home Screen expanded and sync passive DOM scroll direction
    LaunchedEffect(activeTabId, isHomeScreen) {
        if (bottomBarMode != BottomBarMode.EDITING_URL) {
            bottomBarMode = BottomBarMode.EXPANDED_BAR
        }
    }

    LaunchedEffect(activeTab?.id, activeTab?.scrollEventSeq, isHomeScreen) {
        if (bottomBarMode == BottomBarMode.EDITING_URL) return@LaunchedEffect
        if (isHomeScreen) {
            bottomBarMode = BottomBarMode.EXPANDED_BAR
            return@LaunchedEffect
        }
        when (activeTab?.scrollDirection) {
            WebScrollDirection.DOWN -> bottomBarMode = BottomBarMode.COLLAPSED_PILL
            WebScrollDirection.UP -> bottomBarMode = BottomBarMode.EXPANDED_BAR
            WebScrollDirection.NONE,
            null,
            -> Unit
        }
    }

    val isOverlayBlockingWeb = isHomeScreen ||
        isTabOverviewOpen ||
        isMoreMenuOpen ||
        bottomBarMode == BottomBarMode.EDITING_URL ||
        isProfileSwitcherOpen ||
        isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        (updateState !is UpdateUiState.Idle && updateState !is UpdateUiState.Checking)

    fun dismissFocusAndKeyboard() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun openTabOverview() {
        if (bottomBarMode == BottomBarMode.EDITING_URL) {
            bottomBarMode = BottomBarMode.EXPANDED_BAR
        }
        isMoreMenuOpen = false
        dismissFocusAndKeyboard()
        onCapturePreview()
        isTabOverviewOpen = true
    }

    fun closeTabOverview() {
        dismissFocusAndKeyboard()
        isProfileSwitcherOpen = false
        onLeaveOverview()
        bottomBarMode = BottomBarMode.EXPANDED_BAR
        isTabOverviewOpen = false
    }

    // Smart Android Back priority:
    // 1. Popovers / menus / dialogs -> 2. EDITING_URL -> 3. Tab Overview -> 4. WPEView back or Home -> 5. Exit app
    val canHandleBack = isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        isProfileSwitcherOpen ||
        isMoreMenuOpen ||
        bottomBarMode == BottomBarMode.EDITING_URL ||
        isTabOverviewOpen ||
        !isHomeScreen

    BackHandler(enabled = canHandleBack) {
        when {
            isCreateProfileDialogOpen -> isCreateProfileDialogOpen = false
            isManageProfilesDialogOpen -> isManageProfilesDialogOpen = false
            isProfileSwitcherOpen -> isProfileSwitcherOpen = false
            isMoreMenuOpen -> isMoreMenuOpen = false
            bottomBarMode == BottomBarMode.EDITING_URL -> {
                dismissFocusAndKeyboard()
                bottomBarMode = BottomBarMode.EXPANDED_BAR
            }
            isTabOverviewOpen -> closeTabOverview()
            !isHomeScreen -> {
                bottomBarMode = BottomBarMode.EXPANDED_BAR
                onBack()
            }
        }
    }

    val profileTabCounts = remember(workspaceState.profiles, workspaceState.profileTabs) {
        workspaceState.profiles.associate { profile ->
            profile.id to workspaceState.profileTabs[profile.id].orEmpty().size
        }
    }

    CompositionLocalProvider(
        LocalLucentPrivateMode provides workspaceState.isPrivateMode,
        LocalLucentBackdropState provides rootBackdropState,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color(0xFF0E1014) else Color(0xFFF3F5F9)),
        ) {
            // Persistent WPEView host (hidden/idle while active tab is on Home Screen)
            AndroidView(
                factory = { context ->
                    WebHostContainer(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                    }
                },
                update = { host ->
                    host.allowWebInteraction = !isOverlayBlockingWeb
                    host.descendantFocusability = if (isOverlayBlockingWeb) {
                        ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    } else {
                        ViewGroup.FOCUS_AFTER_DESCENDANTS
                    }

                    if (activeTabId != null && !isHomeScreen) {
                        val activeView = getOrCreateWebView(activeTabId, host.context)
                        if (activeView != null && activeView.parent !== host) {
                            (activeView.parent as? ViewGroup)?.removeView(activeView)
                            host.addView(
                                activeView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                ),
                            )
                        }
                    }

                    val retainedById = getRetainedWebViews().toMap()
                    val retainedViews = retainedById.values.toSet()
                    val visibleTargetView = if (!isHomeScreen) activeTabId?.let { retainedById[it] } else null

                    for (i in host.childCount - 1 downTo 0) {
                        val child = host.getChildAt(i)
                        if (child !in retainedViews) {
                            host.removeViewAt(i)
                        } else {
                            child.visibility = if (child === visibleTargetView) View.VISIBLE else View.GONE
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
                    .graphicsLayer {
                        val swipeFrac = gestureBridge.horizontalSwipeFraction
                        val pullFrac = gestureBridge.overviewPullProgress.coerceIn(0f, 1f)
                        translationX = swipeFrac * 36.dp.toPx()
                        val zoomScale = 1f - pullFrac * 0.08f
                        scaleX = zoomScale
                        scaleY = zoomScale
                        alpha = (1f - abs(swipeFrac) * 0.14f - pullFrac * 0.35f).coerceIn(0.45f, 1f)
                    },
            )

            // Default Light-Blue & Pink Organic Gradient Home Screen captured by Haze
            AnimatedVisibility(
                visible = isHomeScreen && !isTabOverviewOpen,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    scaleIn(LucentMotion.snappySpring(), initialScale = 0.96f),
                exit = fadeOut(LucentMotion.snappySpring()),
                modifier = Modifier.fillMaxSize(),
            ) {
                HomeScreenCanvas(
                    isPrivateMode = workspaceState.isPrivateMode,
                    activeProfile = workspaceState.activeProfile,
                    modifier = Modifier
                        .fillMaxSize()
                        .lucentBackdropSource(rootBackdropState, zIndex = 0f)
                        .graphicsLayer {
                            val swipeFrac = gestureBridge.horizontalSwipeFraction
                            val pullFrac = gestureBridge.overviewPullProgress.coerceIn(0f, 1f)
                            translationX = swipeFrac * 42.dp.toPx()
                            val zoomScale = 1f - pullFrac * 0.08f
                            scaleX = zoomScale
                            scaleY = zoomScale
                            alpha = (1f - abs(swipeFrac) * 0.18f - pullFrac * 0.32f).coerceIn(0.40f, 1f)
                        },
                )
            }

            // Interactive Blurred Tab Overview Backdrop ramping smoothly during hold-and-slide-up or while open
            val pullBackdropAlpha = gestureBridge.overviewPullProgress.coerceIn(0f, 1f)
            if (isTabOverviewOpen || pullBackdropAlpha > 0.01f) {
                OverviewAmbientBackdrop(
                    activeTab = activeTab,
                    activeProfile = workspaceState.activeProfile,
                    isPrivateMode = workspaceState.isPrivateMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (isTabOverviewOpen) 1f else pullBackdropAlpha
                        }
                        .lucentBackdropSource(rootBackdropState, zIndex = 0.5f),
                )
            }

            // Floating Three-State Lucent Bottom Bar & Horizontal Carousel (no parent clipping!)
            AnimatedVisibility(
                visible = !isTabOverviewOpen,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    slideInVertically(LucentMotion.snappySpring()) { it / 2 },
                exit = fadeOut(LucentMotion.snappySpring()) +
                    slideOutVertically(LucentMotion.snappySpring()) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                CompactBottomBar(
                    tabs = workspaceState.currentSpaceTabs,
                    activeTab = activeTab,
                    tabIndex = workspaceState.activeTabIndex,
                    isPrivateMode = workspaceState.isPrivateMode,
                    mode = bottomBarMode,
                    gestureBridge = gestureBridge,
                    onExpandFromCollapsed = {
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onBeginEditAddress = {
                        bottomBarMode = BottomBarMode.EDITING_URL
                    },
                    onCancelEditAddress = {
                        dismissFocusAndKeyboard()
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onSubmitAddress = { query ->
                        onSubmitAddress(query)
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onBack = {
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                        onBack()
                    },
                    onForward = onForward,
                    onReloadOrStop = onReloadOrStop,
                    onSwitchAdjacentTab = onSwitchAdjacentTab,
                    onPrepareOverviewPreview = onCapturePreview,
                    onOpenTabOverview = { openTabOverview() },
                    onOpenMoreMenu = {
                        dismissFocusAndKeyboard()
                        isMoreMenuOpen = true
                    },
                )
            }

            // Full-Screen 2-Column Lucent Tab Overview with zoom-out / zoom-in transitions
            AnimatedVisibility(
                visible = isTabOverviewOpen,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    scaleIn(LucentMotion.snappySpring(), initialScale = 0.90f),
                exit = fadeOut(LucentMotion.snappySpring()) +
                    scaleOut(LucentMotion.snappySpring(), targetScale = 1.04f),
            ) {
                TabOverviewScreen(
                    workspaceState = workspaceState,
                    isProfileSwitcherOpen = isProfileSwitcherOpen,
                    onToggleProfileSwitcher = {
                        dismissFocusAndKeyboard()
                        isProfileSwitcherOpen = !isProfileSwitcherOpen
                    },
                    onSelectTab = { tabId ->
                        onSelectTab(tabId)
                        closeTabOverview()
                    },
                    onCloseTab = onCloseTab,
                    onCloseAllTabs = onCloseAllTabs,
                    onCreateNewTab = {
                        onCreateNewTab()
                        closeTabOverview()
                    },
                    onSetPrivateMode = onSetPrivateMode,
                    onOpenManageProfiles = {
                        isProfileSwitcherOpen = false
                        isManageProfilesDialogOpen = true
                    },
                    onCheckUpdates = onCheckUpdate,
                )
            }

            // Anchored Profile Switcher Popover
            ProfileSwitcherPopover(
                visible = isTabOverviewOpen && isProfileSwitcherOpen,
                profiles = workspaceState.profiles,
                activeProfileId = workspaceState.activeProfileId,
                profileTabCounts = profileTabCounts,
                onSelectProfile = { profileId ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectProfile(profileId)
                },
                onCreateProfileClick = { isCreateProfileDialogOpen = true },
                onDismiss = { isProfileSwitcherOpen = false },
            )

            // Lucent More Actions Menu
            if (isMoreMenuOpen) {
                MoreActionsMenu(
                    activeTab = activeTab,
                    totalSpaceTabs = workspaceState.currentSpaceTabs.size,
                    onDismiss = { isMoreMenuOpen = false },
                    onOpenAllTabs = { openTabOverview() },
                    onNewTab = {
                        onCreateNewTab()
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onToggleDesktopMode = onToggleDesktopMode,
                    onSharePage = {
                        val tab = activeTab
                        if (tab != null) {
                            onSharePage(tab.url, tab.title)
                        }
                    },
                    onCheckUpdates = onCheckUpdate,
                )
            }

            if (isCreateProfileDialogOpen) {
                CreateProfileDialog(
                    onCreate = { name, iconKey, accentTint ->
                        if (onCreateProfile(name, iconKey, accentTint)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            isCreateProfileDialogOpen = false
                        }
                    },
                    onDismiss = { isCreateProfileDialogOpen = false },
                )
            }

            if (isManageProfilesDialogOpen) {
                ManageProfilesDialog(
                    profiles = workspaceState.profiles,
                    activeProfileId = workspaceState.activeProfileId,
                    profileTabCounts = profileTabCounts,
                    onCreateProfileClick = { isCreateProfileDialogOpen = true },
                    onDeleteProfile = { id ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDeleteProfile(id)
                    },
                    onDismiss = { isManageProfilesDialogOpen = false },
                )
            }

            // Self-updater Lucent Dialog
            UpdateDialog(
                state = updateState,
                onConfirmUpdate = onConfirmUpdate,
                onDismiss = onDismissUpdate,
            )
        }
    }
}
