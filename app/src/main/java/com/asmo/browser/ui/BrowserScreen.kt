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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.viewinterop.AndroidView
import com.asmo.browser.engine.AsmoWebView
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.engine.ProfileIconKey
import com.asmo.browser.ui.components.CompactBottomBar
import com.asmo.browser.ui.components.MoreActionsMenu
import com.asmo.browser.ui.theme.GlassMotion
import com.asmo.browser.ui.theme.LocalAsmoGlassPalette
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState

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
    val palette = LocalAsmoGlassPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isEditingAddress by remember { mutableStateOf(false) }
    var isTabOverviewOpen by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }
    var isProfileSwitcherOpen by remember { mutableStateOf(false) }
    var isCreateProfileDialogOpen by remember { mutableStateOf(false) }
    var isManageProfilesDialogOpen by remember { mutableStateOf(false) }

    val activeTab = workspaceState.activeTab
    val activeTabId = workspaceState.activeTabId
    val isOverlayBlockingWeb = isTabOverviewOpen ||
        isMoreMenuOpen ||
        isEditingAddress ||
        isProfileSwitcherOpen ||
        isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        (updateState !is UpdateUiState.Idle && updateState !is UpdateUiState.Checking)

    fun dismissOverlaysAndKeyboard() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun openTabOverview() {
        isEditingAddress = false
        isMoreMenuOpen = false
        dismissOverlaysAndKeyboard()
        onCapturePreview()
        isTabOverviewOpen = true
    }

    fun closeTabOverview() {
        dismissOverlaysAndKeyboard()
        isProfileSwitcherOpen = false
        onLeaveOverview()
        isTabOverviewOpen = false
    }

    val canHandleBack = isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        isProfileSwitcherOpen ||
        isMoreMenuOpen ||
        isEditingAddress ||
        isTabOverviewOpen ||
        (activeTab?.canGoBack == true)

    BackHandler(enabled = canHandleBack) {
        when {
            isCreateProfileDialogOpen -> isCreateProfileDialogOpen = false
            isManageProfilesDialogOpen -> isManageProfilesDialogOpen = false
            isProfileSwitcherOpen -> isProfileSwitcherOpen = false
            isMoreMenuOpen -> isMoreMenuOpen = false
            isEditingAddress -> {
                dismissOverlaysAndKeyboard()
                isEditingAddress = false
            }
            isTabOverviewOpen -> closeTabOverview()
            else -> onBack()
        }
    }

    val profileTabCounts = remember(workspaceState.profiles, workspaceState.profileTabs) {
        workspaceState.profiles.associate { profile ->
            profile.id to workspaceState.profileTabs[profile.id].orEmpty().size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (palette.isDark) palette.backdropTop else palette.glassElevatedFill),
    ) {
        // Persistent native WPEWebView host supporting instant multi-tab switching without teardown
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

                // Ensure the active tab's retained WPEView is instantiated and attached
                if (activeTabId != null) {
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

                // Synchronize visibility & remove closed/destroyed tab views
                val retainedById = getRetainedWebViews().toMap()
                val retainedViews = retainedById.values.toSet()
                val activeView = activeTabId?.let { retainedById[it] }

                for (i in host.childCount - 1 downTo 0) {
                    val child = host.getChildAt(i)
                    if (child !in retainedViews) {
                        host.removeViewAt(i)
                    } else {
                        child.visibility = if (child === activeView) View.VISIBLE else View.GONE
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
        )

        // Floating Safari-style 3-capsule bottom bar (and active URL editor overlay)
        AnimatedVisibility(
            visible = !isTabOverviewOpen,
            enter = fadeIn(GlassMotion.snappySpring()) +
                slideInVertically(GlassMotion.snappySpring()) { it / 2 },
            exit = fadeOut(GlassMotion.snappySpring()) +
                slideOutVertically(GlassMotion.snappySpring()) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            CompactBottomBar(
                activeTab = activeTab,
                tabIndex = workspaceState.activeTabIndex,
                tabCount = workspaceState.currentSpaceTabs.size,
                isPrivateMode = workspaceState.isPrivateMode,
                isEditingAddress = isEditingAddress,
                onBeginEditAddress = {
                    isEditingAddress = true
                },
                onCancelEditAddress = {
                    dismissOverlaysAndKeyboard()
                    isEditingAddress = false
                },
                onSubmitAddress = { query ->
                    onSubmitAddress(query)
                    isEditingAddress = false
                },
                onBack = { onBack() },
                onForward = onForward,
                onReloadOrStop = onReloadOrStop,
                onSwitchAdjacentTab = onSwitchAdjacentTab,
                onOpenTabOverview = { openTabOverview() },
                onOpenMoreMenu = {
                    dismissOverlaysAndKeyboard()
                    isMoreMenuOpen = true
                },
            )
        }

        // Full-Screen Safari 2-Column Tab Overview Overlay
        AnimatedVisibility(
            visible = isTabOverviewOpen,
            enter = fadeIn(GlassMotion.snappySpring()) +
                scaleIn(GlassMotion.snappySpring(), initialScale = 0.92f),
            exit = fadeOut(GlassMotion.snappySpring()) +
                scaleOut(GlassMotion.snappySpring(), targetScale = 0.94f),
        ) {
            TabOverviewScreen(
                workspaceState = workspaceState,
                isProfileSwitcherOpen = isProfileSwitcherOpen,
                onToggleProfileSwitcher = {
                    dismissOverlaysAndKeyboard()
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
                onDone = { closeTabOverview() },
                onOpenManageProfiles = {
                    isProfileSwitcherOpen = false
                    isManageProfilesDialogOpen = true
                },
                onCheckUpdates = onCheckUpdate,
            )
        }

        // Anchored Frosted Glass Profile Switcher Popover
        ProfileSwitcherPopover(
            visible = isTabOverviewOpen && isProfileSwitcherOpen,
            profiles = workspaceState.profiles,
            activeProfileId = workspaceState.activeProfileId,
            profileTabCounts = profileTabCounts,
            onSelectProfile = onSelectProfile,
            onCreateProfileClick = { isCreateProfileDialogOpen = true },
            onDismiss = { isProfileSwitcherOpen = false },
        )

        // Floating Glass More Actions Bottom Sheet
        if (isMoreMenuOpen) {
            MoreActionsMenu(
                activeTab = activeTab,
                totalSpaceTabs = workspaceState.currentSpaceTabs.size,
                onDismiss = { isMoreMenuOpen = false },
                onOpenAllTabs = { openTabOverview() },
                onNewTab = {
                    onCreateNewTab()
                    isEditingAddress = true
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

        // Profile Creation & Management Dialogs
        if (isCreateProfileDialogOpen) {
            CreateProfileDialog(
                onCreate = { name, iconKey, accentTint ->
                    if (onCreateProfile(name, iconKey, accentTint)) {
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
                onDeleteProfile = onDeleteProfile,
                onDismiss = { isManageProfilesDialogOpen = false },
            )
        }

        // Preserved GitHub Releases Self-Updater Dialog
        UpdateDialog(
            state = updateState,
            onConfirmUpdate = onConfirmUpdate,
            onDismiss = onDismissUpdate,
        )
    }
}
