package com.asmo.browser.ui

import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmo.browser.downloads.DownloadRecord
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.engine.AsmoWebView
import com.asmo.browser.engine.BookmarkEntry
import com.asmo.browser.engine.BottomBarViewportMode
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.engine.ClearDataSummary
import com.asmo.browser.engine.FluidMotionStyle
import com.asmo.browser.engine.HomeGradientPreset
import com.asmo.browser.engine.LucentGlassIntensity
import com.asmo.browser.engine.PendingSslWarning
import com.asmo.browser.engine.PendingWebContextMenu
import com.asmo.browser.engine.ProfileIconKey
import com.asmo.browser.engine.SearchEngine
import com.asmo.browser.engine.SmartAntiTrackingMode
import com.asmo.browser.engine.WebScrollDirection
import com.asmo.browser.history.HistoryEntry
import com.asmo.browser.ui.components.BottomBarMode
import com.asmo.browser.ui.components.BottomGestureBridge
import com.asmo.browser.ui.components.CompactBottomBar
import com.asmo.browser.ui.components.FindInPageBar
import com.asmo.browser.ui.components.MoreActionsMenu
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentBackdropState
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.lucentBackdropSource
import com.asmo.browser.ui.theme.rememberLucentBackdropState
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState
import com.asmo.browser.video.FloatingVideoAssistantPill
import com.asmo.browser.video.VideoFullscreenGestureOverlay
import com.asmo.browser.video.WebVideoState
import kotlinx.coroutines.delay
import kotlin.math.abs

private class WebHostContainer(context: Context) : FrameLayout(context) {
    var allowWebInteraction: Boolean = true

    init {
        clipChildren = true
        clipToPadding = true
    }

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
    historyEntries: List<HistoryEntry>,
    downloadRecords: List<DownloadRecord>,
    activeVideoState: WebVideoState,
    pendingSslWarning: PendingSslWarning?,
    pendingExternalAppUri: String?,
    pendingContextMenu: PendingWebContextMenu?,
    customVideoView: Pair<View, () -> Unit>?,
    isInPipMode: Boolean,
    secretLockFeedbackMessage: String?,
    getOrCreateWebView: (tabId: String, activityContext: Context) -> AsmoWebView?,
    getRetainedWebViews: () -> List<Pair<String, AsmoWebView>>,
    onCapturePreview: () -> Unit,
    onBack: () -> Boolean,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onReturnHome: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onToggleBookmark: () -> Boolean,
    onOpenBookmark: (BookmarkEntry) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onOpenHistoryEntry: (HistoryEntry) -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
    onClearAllHistory: () -> Unit,
    onRefreshDownloads: () -> Unit,
    onOpenDownload: (DownloadRecord) -> Unit,
    onDeleteDownload: (DownloadRecord) -> Unit,
    onFindInPage: (String, Int, (Int, Int) -> Unit) -> Unit,
    onClearFindInPage: () -> Unit,
    onDismissContextMenu: () -> Unit,
    onOpenNewForegroundTab: (String) -> Unit,
    onOpenBackgroundTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onCreateNewTab: () -> Unit,
    onSwitchAdjacentTab: (Int) -> Boolean,
    onSetPrivateMode: (Boolean) -> Unit,
    onLeaveOverview: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onChangePageScale: (Int) -> Unit,
    onUpdateFooterLift: (barLiftCssPx: Int, scrollPadCssPx: Int) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onToggleDarkModeForWebsites: (Boolean) -> Unit,
    onToggleUseWebsiteDarkTheme: (Boolean) -> Unit,
    onChangeWebDarkIntensity: (Int) -> Unit,
    onChangeWebDarkBrightness: (Int) -> Unit,
    onSelectHomeGradientPreset: (HomeGradientPreset) -> Unit,
    onSelectGlassIntensity: (LucentGlassIntensity) -> Unit,
    onSelectMotionStyle: (FluidMotionStyle) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleVideoAssistant: (Boolean) -> Unit,
    onSelectSmartAntiTracking: (SmartAntiTrackingMode) -> Unit,
    onToggleHttpsFirst: (Boolean) -> Unit,
    onToggleGpcAndDnt: (Boolean) -> Unit,
    onToggleBlockAutoRedirects: (Boolean) -> Unit,
    onToggleAskExternalApps: (Boolean) -> Unit,
    onToggleClearDataOnExit: (Boolean) -> Unit,
    onResetPrivacyStats: () -> Unit,
    onToggleLockSecretMode: (Boolean) -> Unit,
    onToggleAutoLockSecretOnLeave: (Boolean) -> Unit,
    onToggleBlockSecretScreenshots: (Boolean) -> Unit,
    onToggleAutoClearSecretOnClose: (Boolean) -> Unit,
    onResetSecretMode: () -> Unit,
    onRequestUnlockSecret: () -> Unit,
    onResolveSslWarning: (Boolean) -> Unit,
    onContinueOverHttpFromSsl: (String) -> Unit,
    onConfirmExternalApp: (String) -> Unit,
    onDismissExternalApp: () -> Unit,
    onVideoTogglePlay: () -> Unit,
    onVideoSeekBy: (Float) -> Unit,
    onVideoSeekTo: (Float) -> Unit,
    onVideoCycleSpeed: () -> Unit,
    onVideoToggleMute: () -> Unit,
    onVideoToggleAspectFill: () -> Unit,
    onVideoSetFullscreen: (Boolean) -> Unit,
    onDismissCustomVideoView: () -> Unit,
    onEnterPipMode: () -> Unit,
    onToggleShieldEnabled: (Boolean) -> Unit,
    onToggleSiteShield: () -> Unit,
    onRemovePausedShieldDomain: (String) -> Unit,
    onClearPausedShieldDomains: () -> Unit,
    onSelectViewportMode: (BottomBarViewportMode) -> Unit,
    onChangePageTextSize: (Int) -> Unit,
    onChangeDesktopDefaultScale: (Int) -> Unit,
    onToggleBlockPopups: (Boolean) -> Unit,
    onToggleEnableJavaScript: (Boolean) -> Unit,
    onInspectClearData: () -> ClearDataSummary,
    onClearSelectedBrowsingData: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, closeOpenNormalTabs: Boolean) -> Unit,
    onSharePage: (url: String, title: String) -> Unit,
    onSelectProfile: (String) -> Unit,
    onCreateProfile: (name: String, iconKey: ProfileIconKey, accentTint: Long) -> Boolean,
    onDeleteProfile: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onConfirmUpdate: (ReleaseInfo) -> Unit,
    onDismissUpdate: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptics = rememberLucentHapticTrigger()
    val density = LocalDensity.current

    val rootBackdropState = rememberLucentBackdropState()
    val gestureBridge = remember { BottomGestureBridge() }

    var bottomBarMode by remember { mutableStateOf(BottomBarMode.EXPANDED_BAR) }
    var isTabOverviewOpen by remember { mutableStateOf(false) }
    var isOverviewHeaderMenuOpen by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }
    var isProfileSwitcherOpen by remember { mutableStateOf(false) }
    var isBookmarksOpen by remember { mutableStateOf(false) }
    var isHistoryOpen by remember { mutableStateOf(false) }
    var isDownloadsOpen by remember { mutableStateOf(false) }
    var isSettingsOpen by remember { mutableStateOf(false) }
    var isSecurityPrivacyOpen by remember { mutableStateOf(false) }
    var isCreateProfileDialogOpen by remember { mutableStateOf(false) }
    var isManageProfilesDialogOpen by remember { mutableStateOf(false) }

    var isFindInPageOpen by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveIndex by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }

    val activeTab = workspaceState.activeTab
    val activeTabId = workspaceState.activeTabId
    val isHomeScreen = activeTab?.isHomeScreen != false
    val viewportMode = workspaceState.preferences.viewportMode
    val isVideoFullscreen = (activeVideoState.isFullscreen || customVideoView != null) && !isHomeScreen
    val isSecretViewLocked = workspaceState.isPrivateMode && workspaceState.isSecretLocked

    // Zero-blackout thumbnail bridge when switching tabs or closing Tab Overview
    var previousRenderedTabId by remember { mutableStateOf(activeTabId) }
    var wasOverviewOpen by remember { mutableStateOf(false) }
    var settleTargetTabId by remember { mutableStateOf<String?>(null) }
    var showSettleOverlay by remember { mutableStateOf(false) }
    val settleAlpha by animateFloatAsState(
        targetValue = if (showSettleOverlay) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "tabSettleCrossfadeAlpha",
    )

    LaunchedEffect(activeTabId, isTabOverviewOpen, isHomeScreen) {
        if (bottomBarMode != BottomBarMode.EDITING_URL) {
            bottomBarMode = BottomBarMode.EXPANDED_BAR
        }
        val tabSwitchedOrExitedOverview = !isTabOverviewOpen &&
            (activeTabId != previousRenderedTabId || wasOverviewOpen)
        previousRenderedTabId = activeTabId
        wasOverviewOpen = isTabOverviewOpen

        if (isFindInPageOpen && (activeTabId != settleTargetTabId || isHomeScreen)) {
            onClearFindInPage()
            isFindInPageOpen = false
            findQuery = ""
            findActiveIndex = 0
            findTotalMatches = 0
        }

        if (tabSwitchedOrExitedOverview && activeTab != null && !isHomeScreen &&
            activeTab.previewBitmap?.isRecycled == false
        ) {
            settleTargetTabId = activeTab.id
            showSettleOverlay = true
            delay(190L)
            showSettleOverlay = false
        } else {
            showSettleOverlay = false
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

    val isFullScreenOverlayOpen = isTabOverviewOpen ||
        isSettingsOpen ||
        isSecurityPrivacyOpen ||
        isBookmarksOpen ||
        isHistoryOpen ||
        isDownloadsOpen
    val isOverlayBlockingWeb = isHomeScreen ||
        isInPipMode ||
        isVideoFullscreen ||
        isSecretViewLocked ||
        isFullScreenOverlayOpen ||
        isMoreMenuOpen ||
        isOverviewHeaderMenuOpen ||
        bottomBarMode == BottomBarMode.EDITING_URL ||
        isFindInPageOpen ||
        gestureBridge.isCarouselAnimating ||
        isProfileSwitcherOpen ||
        isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        pendingContextMenu != null ||
        pendingSslWarning != null ||
        pendingExternalAppUri != null ||
        activeTab?.loadError != null ||
        (updateState !is UpdateUiState.Idle && updateState !is UpdateUiState.Checking)

    fun dismissFocusAndKeyboard() {
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun closeFindInPage() {
        onClearFindInPage()
        dismissFocusAndKeyboard()
        isFindInPageOpen = false
        findQuery = ""
        findActiveIndex = 0
        findTotalMatches = 0
    }

    fun openTabOverview() {
        if (bottomBarMode == BottomBarMode.EDITING_URL) {
            bottomBarMode = BottomBarMode.EXPANDED_BAR
        }
        if (isFindInPageOpen) closeFindInPage()
        isMoreMenuOpen = false
        isOverviewHeaderMenuOpen = false
        dismissFocusAndKeyboard()
        onCapturePreview()
        isTabOverviewOpen = true
    }

    fun closeTabOverview() {
        dismissFocusAndKeyboard()
        isProfileSwitcherOpen = false
        isOverviewHeaderMenuOpen = false
        onLeaveOverview()
        bottomBarMode = BottomBarMode.EXPANDED_BAR
        isTabOverviewOpen = false
    }

    // Prioritized system Back navigation
    val canHandleBack = pendingContextMenu != null ||
        pendingExternalAppUri != null ||
        pendingSslWarning != null ||
        isVideoFullscreen ||
        isCreateProfileDialogOpen ||
        isManageProfilesDialogOpen ||
        isProfileSwitcherOpen ||
        isMoreMenuOpen ||
        isOverviewHeaderMenuOpen ||
        isFindInPageOpen ||
        isBookmarksOpen ||
        isHistoryOpen ||
        isDownloadsOpen ||
        isSecurityPrivacyOpen ||
        isSettingsOpen ||
        bottomBarMode == BottomBarMode.EDITING_URL ||
        isTabOverviewOpen ||
        !isHomeScreen

    BackHandler(enabled = canHandleBack) {
        when {
            pendingContextMenu != null -> onDismissContextMenu()
            pendingExternalAppUri != null -> onDismissExternalApp()
            pendingSslWarning != null -> onResolveSslWarning(false)
            isVideoFullscreen -> {
                if (customVideoView != null) {
                    onDismissCustomVideoView()
                }
                onVideoSetFullscreen(false)
            }
            isCreateProfileDialogOpen -> isCreateProfileDialogOpen = false
            isManageProfilesDialogOpen -> isManageProfilesDialogOpen = false
            isProfileSwitcherOpen -> isProfileSwitcherOpen = false
            isOverviewHeaderMenuOpen -> isOverviewHeaderMenuOpen = false
            isMoreMenuOpen -> isMoreMenuOpen = false
            isFindInPageOpen -> closeFindInPage()
            isBookmarksOpen -> isBookmarksOpen = false
            isHistoryOpen -> isHistoryOpen = false
            isDownloadsOpen -> isDownloadsOpen = false
            isSecurityPrivacyOpen -> isSecurityPrivacyOpen = false
            isSettingsOpen -> isSettingsOpen = false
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

    // Cropped Viewport dynamic padding (optional mode); Smart Floating stays edge-to-edge behind bar.
    val expandedCroppedInset = 82.dp
    val collapsedCroppedInset = 49.dp
    val croppedBottomInsetDp by animateDpAsState(
        targetValue = when {
            viewportMode != BottomBarViewportMode.CROPPED_VIEWPORT || isHomeScreen -> 0.dp
            bottomBarMode == BottomBarMode.COLLAPSED_PILL -> collapsedCroppedInset
            else -> expandedCroppedInset
        },
        animationSpec = LucentMotion.collapseSpring(),
        label = "croppedViewportBottomInset",
    )

    val navBarHeightDp = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val pullProgress = gestureBridge.overviewPullProgress.coerceIn(0f, 1f)
    val showCarouselStage = abs(gestureBridge.horizontalDragFraction) > 0.002f && !isFullScreenOverlayOpen

    LaunchedEffect(bottomBarMode, viewportMode, isHomeScreen, activeTabId, navBarHeightDp) {
        val barLiftCssPx = if (bottomBarMode == BottomBarMode.COLLAPSED_PILL) {
            (navBarHeightDp.value + 50f).toInt().coerceAtLeast(48)
        } else {
            (navBarHeightDp.value + 82f).toInt().coerceAtLeast(78)
        }
        onUpdateFooterLift(barLiftCssPx, barLiftCssPx + 14)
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
            // Persistent WPEView host (idle on Home Screen; edge-to-edge in Smart Floating & Fullscreen/PiP)
            val webHostModifier = Modifier
                .fillMaxSize()
                .then(if (isVideoFullscreen || isInPipMode) Modifier else Modifier.statusBarsPadding())
                .then(
                    if (viewportMode == BottomBarViewportMode.CROPPED_VIEWPORT && !isVideoFullscreen && !isInPipMode) {
                        Modifier
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(bottom = croppedBottomInsetDp)
                    } else if (!isVideoFullscreen && !isInPipMode) {
                        Modifier.imePadding()
                    } else {
                        Modifier
                    },
                )
                .graphicsLayer {
                    val zoomScale = 1f - pullProgress * 0.11f
                    scaleX = zoomScale
                    scaleY = zoomScale
                    val cornerPx = (pullProgress * 24.dp.toPx()).coerceAtLeast(0f)
                    if (cornerPx > 0.5f) {
                        clip = true
                        shape = RoundedCornerShape(cornerPx)
                    }
                    alpha = when {
                        showCarouselStage -> 0f
                        else -> (1f - pullProgress * 0.25f).coerceIn(0.6f, 1f)
                    }
                }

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

                    // Defer WPEView creation while Home Screen active or while 1:1 carousel is mid-drag
                    if (activeTabId != null && !isHomeScreen && !showCarouselStage) {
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
                    val visibleTargetView = if (!isHomeScreen && !isFullScreenOverlayOpen && !isSecretViewLocked) {
                        activeTabId?.let { retainedById[it] }
                    } else {
                        null
                    }

                    for (i in host.childCount - 1 downTo 0) {
                        val child = host.getChildAt(i)
                        if (child !in retainedViews) {
                            host.removeViewAt(i)
                        } else {
                            child.visibility = if (child === visibleTargetView) View.VISIBLE else View.GONE
                        }
                    }
                },
                modifier = webHostModifier,
            )

            // Zero-Blackout Settle Thumbnail Overlay while WPEView attaches/composites after swipe or Overview
            val validSettleBitmap = activeTab?.takeIf { it.id == settleTargetTabId && !isHomeScreen }
                ?.previewBitmap?.takeUnless { it.isRecycled }
            if (validSettleBitmap != null && settleAlpha > 0.01f && !isFullScreenOverlayOpen && !showCarouselStage && !isVideoFullscreen && !isInPipMode) {
                val settleImg = remember(validSettleBitmap) { validSettleBitmap.asImageBitmap() }
                Image(
                    bitmap = settleImg,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = webHostModifier.graphicsLayer {
                        alpha = settleAlpha
                    },
                )
            }

            // Custom Offline / HTTP Error Recovery Screen
            val activeLoadError = activeTab?.loadError
            if (activeLoadError != null && !isHomeScreen && !isFullScreenOverlayOpen && !showCarouselStage && !isSecretViewLocked) {
                WebErrorOverlay(
                    error = activeLoadError,
                    onReload = onReloadOrStop,
                    onGoHome = onReturnHome,
                    modifier = webHostModifier,
                )
            }

            // Home Screen Light-Blue & Pink Organic Gradient Canvas
            AnimatedVisibility(
                visible = isHomeScreen && !isFullScreenOverlayOpen && !showCarouselStage,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    scaleIn(LucentMotion.snappySpring(), initialScale = 0.96f),
                exit = fadeOut(LucentMotion.snappySpring()),
                modifier = Modifier.fillMaxSize(),
            ) {
                HomeScreenCanvas(
                    isPrivateMode = workspaceState.isPrivateMode,
                    activeProfile = workspaceState.activeProfile,
                    gradientPreset = workspaceState.preferences.homeGradientPreset,
                    modifier = Modifier
                        .fillMaxSize()
                        .lucentBackdropSource(rootBackdropState, zIndex = 0f)
                        .graphicsLayer {
                            val zoomScale = 1f - pullProgress * 0.11f
                            scaleX = zoomScale
                            scaleY = zoomScale
                            val cornerPx = (pullProgress * 24.dp.toPx()).coerceAtLeast(0f)
                            if (cornerPx > 0.5f) {
                                clip = true
                                shape = RoundedCornerShape(cornerPx)
                            }
                            alpha = (1f - pullProgress * 0.25f).coerceIn(0.6f, 1f)
                        },
                )
            }

            // Full-Screen 1:1 Finger-Tracked Horizontal Tab Carousel Stage (zero post-swipe freeze!)
            if (showCarouselStage && !isInPipMode && !isVideoFullscreen) {
                TabCarouselStage(
                    tabs = workspaceState.currentSpaceTabs,
                    activeTab = activeTab,
                    tabIndex = workspaceState.activeTabIndex,
                    activeProfile = workspaceState.activeProfile,
                    gradientPreset = workspaceState.preferences.homeGradientPreset,
                    isPrivateMode = workspaceState.isPrivateMode,
                    dragFraction = gestureBridge.horizontalDragFraction,
                )
            }

            // Native HTML5 Custom View Host (when a webpage enters native fullscreen view)
            if (customVideoView != null && !isFullScreenOverlayOpen) {
                AndroidView(
                    factory = {
                        customVideoView.first.also { v ->
                            (v.parent as? ViewGroup)?.removeView(v)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                )
            }

            // Floating Asmo Video Assistant Pill (bottom-right above bottom capsule)
            AnimatedVisibility(
                visible = workspaceState.preferences.videoAssistantEnabled &&
                    activeVideoState.hasVideo &&
                    !isVideoFullscreen &&
                    !isInPipMode &&
                    !isHomeScreen &&
                    !isFullScreenOverlayOpen &&
                    !showCarouselStage &&
                    !isSecretViewLocked &&
                    bottomBarMode != BottomBarMode.EDITING_URL,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleIn(LucentMotion.bubblySpring(visualConfig.motionStyle), initialScale = 0.85f),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                val floatingPillOffsetDp by animateDpAsState(
                    targetValue = if (bottomBarMode == BottomBarMode.COLLAPSED_PILL) 56.dp else 84.dp,
                    animationSpec = LucentMotion.collapseSpring(visualConfig.motionStyle),
                    label = "videoPillBottomOffset",
                )
                FloatingVideoAssistantPill(
                    videoState = activeVideoState,
                    bottomInsetDp = floatingPillOffsetDp,
                    onEnterFullscreen = { onVideoSetFullscreen(true) },
                    onTogglePlay = onVideoTogglePlay,
                    onCycleSpeed = onVideoCycleSpeed,
                    onToggleMute = onVideoToggleMute,
                    onEnterPip = onEnterPipMode,
                )
            }

            // Fullscreen Video Assistant Transparent Gesture Player Overlay
            AnimatedVisibility(
                visible = isVideoFullscreen && !isInPipMode && !isFullScreenOverlayOpen && !isSecretViewLocked,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
                modifier = Modifier.fillMaxSize(),
            ) {
                VideoFullscreenGestureOverlay(
                    videoState = activeVideoState,
                    onTogglePlay = onVideoTogglePlay,
                    onSeekBy = onVideoSeekBy,
                    onSeekTo = onVideoSeekTo,
                    onCycleSpeed = onVideoCycleSpeed,
                    onToggleMute = onVideoToggleMute,
                    onToggleAspectFill = onVideoToggleAspectFill,
                    onEnterPip = onEnterPipMode,
                    onExitFullscreen = {
                        if (customVideoView != null) {
                            onDismissCustomVideoView()
                        }
                        onVideoSetFullscreen(false)
                    },
                )
            }

            // Interactive Blurred Backdrop behind Hold-and-Lift OR Open Overlays
            if (!isInPipMode && (isFullScreenOverlayOpen || pullProgress > 0.01f)) {
                OverviewAmbientBackdrop(
                    activeTab = activeTab,
                    activeProfile = workspaceState.activeProfile,
                    gradientPreset = workspaceState.preferences.homeGradientPreset,
                    isPrivateMode = workspaceState.isPrivateMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = if (isFullScreenOverlayOpen) 1f else pullProgress
                        }
                        .lucentBackdropSource(rootBackdropState, zIndex = 0.5f),
                )
            }

            // Unified Merged Bottom Capsule & EDITING_URL Overlay (or Find in Page Bar)
            AnimatedVisibility(
                visible = !isFullScreenOverlayOpen && !isVideoFullscreen && !isInPipMode && !isSecretViewLocked && !isFindInPageOpen,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 2 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                CompactBottomBar(
                    tabs = workspaceState.currentSpaceTabs,
                    activeTab = activeTab,
                    tabIndex = workspaceState.activeTabIndex,
                    tabCount = workspaceState.currentSpaceTabs.size,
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
                    onQuickNewTab = {
                        onCreateNewTab()
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onSwitchAdjacentTab = onSwitchAdjacentTab,
                    onPrepareOverviewPreview = onCapturePreview,
                    onOpenTabOverview = { openTabOverview() },
                    onOpenMoreMenu = {
                        dismissFocusAndKeyboard()
                        isMoreMenuOpen = true
                    },
                )
            }

            // Floating Find in Page Bar above keyboard
            AnimatedVisibility(
                visible = isFindInPageOpen && !isFullScreenOverlayOpen && !isVideoFullscreen && !isInPipMode && !isSecretViewLocked,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 2 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                FindInPageBar(
                    query = findQuery,
                    activeIndexZeroBased = findActiveIndex,
                    totalMatches = findTotalMatches,
                    onQueryChange = { next ->
                        findQuery = next
                        onFindInPage(next, 0) { resolvedIdx, total ->
                            findActiveIndex = resolvedIdx
                            findTotalMatches = total
                        }
                    },
                    onFindPrev = {
                        if (findTotalMatches > 0) {
                            val prevIdx = (findActiveIndex - 1 + findTotalMatches) % findTotalMatches
                            onFindInPage(findQuery, prevIdx) { resolvedIdx, total ->
                                findActiveIndex = resolvedIdx
                                findTotalMatches = total
                            }
                        }
                    },
                    onFindNext = {
                        if (findTotalMatches > 0) {
                            val nextIdx = (findActiveIndex + 1) % findTotalMatches
                            onFindInPage(findQuery, nextIdx) { resolvedIdx, total ->
                                findActiveIndex = resolvedIdx
                                findTotalMatches = total
                            }
                        }
                    },
                    onClose = { closeFindInPage() },
                )
            }

            // Lock Overlay when resuming a Secret tab directly outside Tab Overview
            AnimatedVisibility(
                visible = isSecretViewLocked && !isFullScreenOverlayOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
            ) {
                SecretModeLockedOverlay(
                    onUnlockClick = onRequestUnlockSecret,
                    onSwitchToPersonal = { onSetPrivateMode(false) },
                )
            }

            // 2-Column Lucent Tab Overview with Top-Right Search & One UI Pull Header
            AnimatedVisibility(
                visible = isTabOverviewOpen && !isSettingsOpen && !isSecurityPrivacyOpen && !isBookmarksOpen && !isHistoryOpen && !isDownloadsOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleIn(LucentMotion.snappySpring(visualConfig.motionStyle), initialScale = 0.90f),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleOut(LucentMotion.snappySpring(visualConfig.motionStyle), targetScale = 1.04f),
            ) {
                TabOverviewScreen(
                    workspaceState = workspaceState,
                    isProfileSwitcherOpen = isProfileSwitcherOpen,
                    isHeaderMenuOpen = isOverviewHeaderMenuOpen,
                    onSetHeaderMenuOpen = { isOverviewHeaderMenuOpen = it },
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
                    onOpenBookmarks = { isBookmarksOpen = true },
                    onOpenSettings = { isSettingsOpen = true },
                    onRequestUnlockSecret = onRequestUnlockSecret,
                )
            }

            // One UI Pull-Down Collapsible Settings Screen
            AnimatedVisibility(
                visible = isSettingsOpen && !isSecurityPrivacyOpen && !isHistoryOpen && !isDownloadsOpen && !isBookmarksOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInHorizontally(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 4 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutHorizontally(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 4 },
            ) {
                SettingsScreen(
                    preferences = workspaceState.preferences,
                    shieldState = workspaceState.shieldState,
                    profileCount = workspaceState.profiles.size,
                    historyCount = historyEntries.size,
                    downloadsCount = downloadRecords.size,
                    onSelectSearchEngine = onSelectSearchEngine,
                    onSelectAppThemeMode = onSelectAppThemeMode,
                    onToggleDarkModeForWebsites = onToggleDarkModeForWebsites,
                    onToggleUseWebsiteDarkTheme = onToggleUseWebsiteDarkTheme,
                    onChangeWebDarkIntensity = onChangeWebDarkIntensity,
                    onChangeWebDarkBrightness = onChangeWebDarkBrightness,
                    onSelectHomeGradientPreset = onSelectHomeGradientPreset,
                    onSelectGlassIntensity = onSelectGlassIntensity,
                    onSelectMotionStyle = onSelectMotionStyle,
                    onToggleHaptics = onToggleHaptics,
                    onToggleVideoAssistant = onToggleVideoAssistant,
                    onOpenSecurityPrivacy = { isSecurityPrivacyOpen = true },
                    onToggleShieldEnabled = onToggleShieldEnabled,
                    onRemovePausedShieldDomain = onRemovePausedShieldDomain,
                    onClearPausedShieldDomains = onClearPausedShieldDomains,
                    onSelectViewportMode = onSelectViewportMode,
                    onChangePageTextSize = onChangePageTextSize,
                    onChangeDesktopDefaultScale = onChangeDesktopDefaultScale,
                    onToggleBlockPopups = onToggleBlockPopups,
                    onToggleEnableJavaScript = onToggleEnableJavaScript,
                    onInspectClearData = onInspectClearData,
                    onClearSelectedBrowsingData = onClearSelectedBrowsingData,
                    onOpenManageProfiles = { isManageProfilesDialogOpen = true },
                    onOpenBookmarks = { isBookmarksOpen = true },
                    onOpenHistory = { isHistoryOpen = true },
                    onOpenDownloads = { isDownloadsOpen = true },
                    onCheckForUpdates = onCheckUpdate,
                    onClose = { isSettingsOpen = false },
                )
            }

            // Samsung-Inspired Security & Privacy Hub
            AnimatedVisibility(
                visible = isSecurityPrivacyOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInHorizontally(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 4 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutHorizontally(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 4 },
            ) {
                SecurityPrivacyScreen(
                    preferences = workspaceState.preferences,
                    shieldState = workspaceState.shieldState,
                    secretLockFeedbackMessage = secretLockFeedbackMessage,
                    onSelectSmartAntiTracking = onSelectSmartAntiTracking,
                    onToggleHttpsFirst = onToggleHttpsFirst,
                    onToggleGpcAndDnt = onToggleGpcAndDnt,
                    onToggleBlockAutoRedirects = onToggleBlockAutoRedirects,
                    onToggleAskExternalApps = onToggleAskExternalApps,
                    onToggleClearDataOnExit = onToggleClearDataOnExit,
                    onResetPrivacyStats = onResetPrivacyStats,
                    onToggleLockSecretMode = onToggleLockSecretMode,
                    onToggleAutoLockSecretOnLeave = onToggleAutoLockSecretOnLeave,
                    onToggleBlockSecretScreenshots = onToggleBlockSecretScreenshots,
                    onToggleAutoClearSecretOnClose = onToggleAutoClearSecretOnClose,
                    onResetSecretMode = onResetSecretMode,
                    onClose = { isSecurityPrivacyOpen = false },
                )
            }

            // Bookmarks Overlay
            AnimatedVisibility(
                visible = isBookmarksOpen,
                enter = fadeIn(LucentMotion.snappySpring()) +
                    slideInVertically(LucentMotion.snappySpring()) { it / 6 },
                exit = fadeOut(LucentMotion.snappySpring()) +
                    slideOutVertically(LucentMotion.snappySpring()) { it / 6 },
            ) {
                BookmarksOverlay(
                    bookmarks = workspaceState.preferences.bookmarks,
                    onOpenBookmark = { entry ->
                        isBookmarksOpen = false
                        isSettingsOpen = false
                        isTabOverviewOpen = false
                        onOpenBookmark(entry)
                    },
                    onDeleteBookmark = onDeleteBookmark,
                    onClose = { isBookmarksOpen = false },
                )
            }

            // History Overlay
            AnimatedVisibility(
                visible = isHistoryOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 6 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 6 },
            ) {
                HistoryScreen(
                    entries = historyEntries,
                    onOpenEntry = { entry ->
                        isHistoryOpen = false
                        isSettingsOpen = false
                        isTabOverviewOpen = false
                        onOpenHistoryEntry(entry)
                    },
                    onDeleteEntry = onDeleteHistoryEntry,
                    onClearAll = onClearAllHistory,
                    onClose = { isHistoryOpen = false },
                )
            }

            // Downloads Overlay
            AnimatedVisibility(
                visible = isDownloadsOpen && !isInPipMode,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 6 },
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 6 },
            ) {
                DownloadsScreen(
                    records = downloadRecords,
                    onRefreshStatuses = onRefreshDownloads,
                    onOpenDownload = onOpenDownload,
                    onDeleteDownload = onDeleteDownload,
                    onClose = { isDownloadsOpen = false },
                )
            }

            // Anchored Profile Switcher Popover
            ProfileSwitcherPopover(
                visible = isTabOverviewOpen && !isSettingsOpen && !isSecurityPrivacyOpen && !isBookmarksOpen && !isHistoryOpen && !isDownloadsOpen && isProfileSwitcherOpen && !isInPipMode,
                profiles = workspaceState.profiles,
                activeProfileId = workspaceState.activeProfileId,
                profileTabCounts = profileTabCounts,
                onSelectProfile = { profileId ->
                    haptics(HapticFeedbackType.TextHandleMove)
                    onSelectProfile(profileId)
                },
                onCreateProfileClick = { isCreateProfileDialogOpen = true },
                onDismiss = { isProfileSwitcherOpen = false },
            )

            // Morphing Bottom-Right ••• Menu
            MoreActionsMenu(
                visible = isMoreMenuOpen && !isInPipMode,
                activeTab = activeTab,
                isBookmarked = workspaceState.isActiveTabBookmarked,
                totalSpaceTabs = workspaceState.currentSpaceTabs.size,
                shieldState = workspaceState.shieldState,
                onDismiss = { isMoreMenuOpen = false },
                onToggleBookmark = { onToggleBookmark() },
                onToggleSiteShield = onToggleSiteShield,
                onOpenBookmarks = { isBookmarksOpen = true },
                onOpenHistory = { isHistoryOpen = true },
                onOpenDownloads = { isDownloadsOpen = true },
                onOpenFindInPage = {
                    if (activeTab != null && !activeTab.isHomeScreen) {
                        isFindInPageOpen = true
                    }
                },
                onOpenAllTabs = { openTabOverview() },
                onNewTab = {
                    onCreateNewTab()
                    bottomBarMode = BottomBarMode.EXPANDED_BAR
                },
                onToggleDesktopMode = onToggleDesktopMode,
                onChangePageScale = onChangePageScale,
                onSharePage = {
                    if (activeTab != null) {
                        onSharePage(activeTab.url, activeTab.title)
                    }
                },
                onOpenSecurityHub = { isSecurityPrivacyOpen = true },
                onOpenSettings = { isSettingsOpen = true },
            )

            // Long-press Link / Image Context Sheet
            if (pendingContextMenu != null && !isInPipMode) {
                LinkContextMenuSheet(
                    menu = pendingContextMenu,
                    onOpenNewTab = { targetUrl ->
                        onOpenNewForegroundTab(targetUrl)
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onOpenBackgroundTab = onOpenBackgroundTab,
                    onCopyUrl = onCopyUrl,
                    onDownloadUrl = onDownloadUrl,
                    onShareUrl = onSharePage,
                    onDismiss = onDismissContextMenu,
                )
            }

            if (isCreateProfileDialogOpen) {
                CreateProfileDialog(
                    onCreate = { name, iconKey, accentTint ->
                        if (onCreateProfile(name, iconKey, accentTint)) {
                            haptics(HapticFeedbackType.TextHandleMove)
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
                        haptics(HapticFeedbackType.TextHandleMove)
                        onDeleteProfile(id)
                    },
                    onDismiss = { isManageProfilesDialogOpen = false },
                )
            }

            // Connection Not Private SSL Warning Dialog
            if (pendingSslWarning != null && !isInPipMode) {
                SslConnectionWarningDialog(
                    warning = pendingSslWarning,
                    onGoBackSafely = { onResolveSslWarning(false) },
                    onProceedAnyway = { onResolveSslWarning(true) },
                    onContinueOverHttp = onContinueOverHttpFromSsl,
                )
            }

            // Ask Before Opening External App Dialog
            if (pendingExternalAppUri != null && !isInPipMode) {
                ExternalAppPromptDialog(
                    externalUri = pendingExternalAppUri,
                    onConfirmOpen = { onConfirmExternalApp(pendingExternalAppUri) },
                    onDismiss = onDismissExternalApp,
                )
            }

            // GitHub Releases Self-Updater Lucent Dialog
            if (!isInPipMode) {
                UpdateDialog(
                    state = updateState,
                    onConfirmUpdate = onConfirmUpdate,
                    onDismiss = onDismissUpdate,
                )
            }
        }
    }
}

@Composable
private fun TabCarouselStage(
    tabs: List<BrowserTab>,
    activeTab: BrowserTab?,
    tabIndex: Int,
    activeProfile: BrowserProfile,
    gradientPreset: HomeGradientPreset,
    isPrivateMode: Boolean,
    dragFraction: Float,
) {
    val palette = LocalLucentPalette.current
    val density = LocalDensity.current

    val neighborTab = when {
        dragFraction < 0f && tabIndex in 0 until tabs.lastIndex -> tabs[tabIndex + 1]
        dragFraction > 0f && tabIndex > 0 -> tabs[tabIndex - 1]
        else -> null
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (palette.isDark) Color(0xFF0A0B0E) else Color(0xFFE7EBF2)),
    ) {
        val gapPx = with(density) { 16.dp.toPx() }
        val widthPx = with(density) { maxWidth.toPx() }
        val stridePx = widthPx + gapPx
        val offsetPx = dragFraction * stridePx
        val cornerRadius = 22.dp

        if (activeTab != null) {
            CarouselTabCardPage(
                tab = activeTab,
                activeProfile = activeProfile,
                gradientPreset = gradientPreset,
                isPrivateMode = isPrivateMode,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offsetPx
                        clip = true
                        shape = RoundedCornerShape(cornerRadius)
                    },
            )
        }

        if (neighborTab != null) {
            val neighborStart = if (dragFraction < 0f) stridePx else -stridePx
            CarouselTabCardPage(
                tab = neighborTab,
                activeProfile = activeProfile,
                gradientPreset = gradientPreset,
                isPrivateMode = isPrivateMode,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = offsetPx + neighborStart
                        clip = true
                        shape = RoundedCornerShape(cornerRadius)
                    },
            )
        }
    }
}

@Composable
private fun CarouselTabCardPage(
    tab: BrowserTab,
    activeProfile: BrowserProfile,
    gradientPreset: HomeGradientPreset,
    isPrivateMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    Box(modifier = modifier) {
        if (tab.isHomeScreen) {
            HomeScreenCanvas(
                isPrivateMode = isPrivateMode,
                activeProfile = activeProfile,
                gradientPreset = gradientPreset,
            )
        } else {
            val validPreview = tab.previewBitmap?.takeUnless { it.isRecycled }
            if (validPreview != null) {
                val img = remember(validPreview) { validPreview.asImageBitmap() }
                Image(
                    bitmap = img,
                    contentDescription = tab.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                )
            } else {
            val accent = if (isPrivateMode) palette.privateAccent else palette.accent
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (palette.isDark) Color(0xFF14161C) else Color(0xFFF6F8FC))
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "W",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = accent,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = tab.displayDomain,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tab.title.isNotBlank() && tab.title != tab.displayDomain) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tab.title,
                        fontFamily = GeistFontFamily,
                        fontSize = 14.sp,
                        color = palette.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        }
    }
}
