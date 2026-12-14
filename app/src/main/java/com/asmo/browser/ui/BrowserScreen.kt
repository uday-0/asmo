package com.asmo.browser.ui

import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmo.browser.downloads.DownloadItem
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.engine.AsmoWebView
import com.asmo.browser.engine.BookmarkEntry
import com.asmo.browser.engine.BottomBarCollapseStateMachine
import com.asmo.browser.engine.BottomBarEvent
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
import com.asmo.browser.engine.TabHibernationPolicy
import com.asmo.browser.engine.WebBarSignal
import com.asmo.browser.history.HistoryEntry
import com.asmo.browser.ui.components.AsmoIcons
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
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState
import com.asmo.browser.video.FloatingVideoAssistantPill
import com.asmo.browser.video.VideoFullscreenGestureOverlay
import com.asmo.browser.video.WebVideoState
import kotlinx.coroutines.delay
import kotlin.math.abs

@Stable
private class WebHostLiveFlags {
    var canPullToRefresh: Boolean = false
}

private class WebHostContainer(context: Context) : FrameLayout(context) {
    var allowWebInteraction: Boolean = true
    var canPullToRefreshProvider: (() -> Boolean)? = null
    var onPullFractionChanged: ((Float) -> Unit)? = null
    var onTriggerPullRefresh: (() -> Unit)? = null

    var lastVisibleTargetId: String? = null
    var lastAllowInteraction: Boolean = true
    var lastShouldBeVisible: Boolean = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val triggerPullPx = 96f * context.resources.displayMetrics.density
    private var isTrackingDownPull = false
    private var interceptingPull = false
    private var downX = 0f
    private var downY = 0f

    init {
        clipChildren = true
        clipToPadding = true
    }

    private fun activeAsmoView(): AsmoWebView? {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == View.VISIBLE && child is AsmoWebView) {
                return child
            }
        }
        return null
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!allowWebInteraction) return false
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                interceptingPull = false
                isTrackingDownPull = false
                if (canPullToRefreshProvider?.invoke() == true && ev.pointerCount == 1) {
                    val active = activeAsmoView()
                    if (active != null && active.isPageAtTop) {
                        isTrackingDownPull = true
                        downX = ev.x
                        downY = ev.y
                    }
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                isTrackingDownPull = false
                interceptingPull = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (isTrackingDownPull && ev.pointerCount == 1 && !interceptingPull) {
                    val dy = ev.y - downY
                    val dx = ev.x - downX
                    if (dy < -touchSlop || abs(dx) > dy) {
                        isTrackingDownPull = false
                    } else if (dy > touchSlop * 1.4f && dy > abs(dx) * 1.6f) {
                        val active = activeAsmoView()
                        if (active != null && active.isPageAtTop) {
                            interceptingPull = true
                            parent?.requestDisallowInterceptTouchEvent(true)
                            onPullFractionChanged?.invoke((dy / triggerPullPx).coerceIn(0f, 1.35f))
                            return true
                        } else {
                            isTrackingDownPull = false
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isTrackingDownPull = false
                interceptingPull = false
            }
        }
        return false
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!allowWebInteraction) return false
        if (!interceptingPull) return super.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val dy = (ev.y - downY).coerceAtLeast(0f)
                onPullFractionChanged?.invoke((dy / triggerPullPx).coerceIn(0f, 1.35f))
                return true
            }
            MotionEvent.ACTION_UP -> {
                val dy = (ev.y - downY).coerceAtLeast(0f)
                val frac = (dy / triggerPullPx).coerceIn(0f, 1.35f)
                interceptingPull = false
                isTrackingDownPull = false
                if (frac >= 0.88f) {
                    onTriggerPullRefresh?.invoke()
                } else {
                    onPullFractionChanged?.invoke(0f)
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                interceptingPull = false
                isTrackingDownPull = false
                onPullFractionChanged?.invoke(0f)
                return true
            }
        }
        return true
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
private fun WebViewHostLayer(
    activeTabId: String?,
    isHomeScreen: Boolean,
    showCarouselStage: Boolean,
    isFullScreenOverlayOpen: Boolean,
    isSecretViewLocked: Boolean,
    isOverlayBlockingWeb: Boolean,
    viewportMode: BottomBarViewportMode,
    croppedBottomInsetDp: Dp,
    isVideoFullscreen: Boolean,
    isInPipMode: Boolean,
    liveFlags: WebHostLiveFlags,
    gestureBridge: BottomGestureBridge,
    getOrCreateWebView: (tabId: String, activityContext: Context) -> AsmoWebView?,
    getRetainedWebViews: () -> List<Pair<String, AsmoWebView>>,
    onPullFractionChanged: (Float) -> Unit,
    onTriggerPullRefresh: () -> Unit,
) {
    val hostModifier = Modifier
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
            val pull = gestureBridge.overviewPullProgress.coerceIn(0f, 1f)
            if (pull > 0.005f) {
                val zoomScale = 1f - pull * 0.11f
                scaleX = zoomScale
                scaleY = zoomScale
                val cornerPx = (pull * 24.dp.toPx()).coerceAtLeast(0f)
                if (cornerPx > 0.5f) {
                    clip = true
                    shape = RoundedCornerShape(cornerPx)
                }
                alpha = (1f - pull * 0.25f).coerceIn(0.6f, 1f)
            } else if (showCarouselStage) {
                alpha = 0f
            } else {
                scaleX = 1f
                scaleY = 1f
                alpha = 1f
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
            host.canPullToRefreshProvider = { liveFlags.canPullToRefresh }
            host.onPullFractionChanged = onPullFractionChanged
            host.onTriggerPullRefresh = onTriggerPullRefresh

            if (host.lastAllowInteraction != !isOverlayBlockingWeb) {
                host.lastAllowInteraction = !isOverlayBlockingWeb
                host.descendantFocusability = if (isOverlayBlockingWeb) {
                    ViewGroup.FOCUS_BLOCK_DESCENDANTS
                } else {
                    ViewGroup.FOCUS_AFTER_DESCENDANTS
                }
            }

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

            val shouldShow = !isHomeScreen && !isFullScreenOverlayOpen && !isSecretViewLocked && activeTabId != null
            val targetVisibleId = if (shouldShow) activeTabId else null
            if (host.lastVisibleTargetId == targetVisibleId && host.lastShouldBeVisible == shouldShow) {
                // Skip allocating retained map or traversing child views when visibility hasn't changed
                return@AndroidView
            }
            host.lastVisibleTargetId = targetVisibleId
            host.lastShouldBeVisible = shouldShow

            val retainedById = getRetainedWebViews().toMap()
            val retainedViews = retainedById.values.toSet()
            val visibleTargetView = targetVisibleId?.let { retainedById[it] }

            for (i in host.childCount - 1 downTo 0) {
                val child = host.getChildAt(i)
                if (child !in retainedViews) {
                    host.removeViewAt(i)
                } else {
                    val wantVis = if (child === visibleTargetView) View.VISIBLE else View.GONE
                    if (child.visibility != wantVis) {
                        child.visibility = wantVis
                    }
                }
            }
        },
        modifier = hostModifier,
    )
}

@Composable
fun BrowserScreen(
    workspaceState: BrowserWorkspaceState,
    updateState: UpdateUiState,
    historyEntries: List<HistoryEntry>,
    downloadRecords: List<DownloadItem>,
    activeDownloads: List<DownloadItem>,
    downloadToastMessage: String?,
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
    onOpenDownload: (DownloadItem) -> Unit,
    onCancelDownload: (DownloadItem) -> Unit,
    onRetryDownload: (DownloadItem) -> Unit,
    onDeleteDownload: (DownloadItem) -> Unit,
    onFindInPage: (String, Int, (Int, Int) -> Unit) -> Unit,
    onClearFindInPage: () -> Unit,
    onDismissContextMenu: () -> Unit,
    onOpenNewForegroundTab: (String) -> Unit,
    onOpenBackgroundTab: (String) -> Unit,
    onOpenSecretTab: (String) -> Unit,
    onOpenInProfileTab: (profileId: String, url: String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onAddHomeShortcut: (title: String, rawUrl: String) -> Boolean,
    onRemoveHomeShortcut: (String) -> Unit,
    onRestoreDefaultHomeShortcuts: () -> Unit,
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
    onToggleFloatingBarLiveBlur: (Boolean) -> Unit,
    onToggleVideoAssistant: (Boolean) -> Unit,
    onToggleBatterySaverMode: (Boolean) -> Unit,
    onSelectTabHibernationPolicy: (TabHibernationPolicy) -> Unit,
    onToggleLightweightAdBlockMode: (Boolean) -> Unit,
    onToggleHighRefreshRate: (Boolean) -> Unit,
    onToggleRawEngineMode: (Boolean) -> Unit,
    onResetBarCollapseTrigger: () -> Unit,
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
    var isEditShortcutsOpen by remember { mutableStateOf(false) }

    var isFindInPageOpen by remember { mutableStateOf(false) }
    var findHostTabId by remember { mutableStateOf<String?>(null) }
    var findQuery by remember { mutableStateOf("") }
    var findActiveIndex by remember { mutableIntStateOf(0) }
    var findTotalMatches by remember { mutableIntStateOf(0) }

    var pullRefreshFraction by remember { mutableFloatStateOf(0f) }
    var isPullRefreshingSpin by remember { mutableStateOf(false) }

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
        if (bottomBarMode != BottomBarMode.EDITING_URL || isHomeScreen) {
            bottomBarMode = BottomBarCollapseStateMachine.reduce(
                bottomBarMode,
                BottomBarEvent.NavigatedHomeOrNewTab,
            )
            if (!isHomeScreen) {
                onResetBarCollapseTrigger()
            }
        }
        val tabSwitchedOrExitedOverview = !isTabOverviewOpen &&
            (activeTabId != previousRenderedTabId || wasOverviewOpen)
        previousRenderedTabId = activeTabId
        wasOverviewOpen = isTabOverviewOpen

        if (isFindInPageOpen && (activeTabId != findHostTabId || isHomeScreen)) {
            onClearFindInPage()
            isFindInPageOpen = false
            findHostTabId = null
            findQuery = ""
            findActiveIndex = 0
            findTotalMatches = 0
        }
        pullRefreshFraction = 0f
        isPullRefreshingSpin = false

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

    LaunchedEffect(activeTab?.isLoading) {
        if (activeTab?.isLoading == false && isPullRefreshingSpin) {
            delay(180L)
            isPullRefreshingSpin = false
            pullRefreshFraction = 0f
        }
    }

    LaunchedEffect(activeTab?.id, activeTab?.barSignalSeq, isHomeScreen) {
        if (isHomeScreen) {
            bottomBarMode = BottomBarCollapseStateMachine.reduce(
                bottomBarMode,
                BottomBarEvent.NavigatedHomeOrNewTab,
            )
            return@LaunchedEffect
        }
        val event: BottomBarEvent = when (activeTab?.barSignal) {
            WebBarSignal.COLLAPSE_SCROLL_DOWN -> BottomBarEvent.ScrollDownPastDeadzone(isHomeScreen = false)
            WebBarSignal.COLLAPSE_CONTENT_TAP -> BottomBarEvent.WebContentTapped(
                isHomeScreen = false,
                isEditableInput = false,
            )
            WebBarSignal.EXPAND_REACHED_TOP -> BottomBarEvent.ReachedTopOfPage(isHomeScreen = false)
            WebBarSignal.NONE,
            null,
            -> return@LaunchedEffect
        }
        bottomBarMode = BottomBarCollapseStateMachine.reduce(bottomBarMode, event)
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
        isEditShortcutsOpen ||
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
        findHostTabId = null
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
        isEditShortcutsOpen ||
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
            isEditShortcutsOpen -> isEditShortcutsOpen = false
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
    val rawCroppedInsetDp by animateDpAsState(
        targetValue = when {
            viewportMode != BottomBarViewportMode.CROPPED_VIEWPORT || isHomeScreen -> 0.dp
            bottomBarMode == BottomBarMode.COLLAPSED_PILL -> collapsedCroppedInset
            else -> expandedCroppedInset
        },
        animationSpec = LucentMotion.collapseSpring(visualConfig.motionStyle),
        label = "croppedViewportBottomInset",
    )
    // Only recompute inset on WebViewHostLayer when CROPPED_VIEWPORT is actively selected
    val croppedBottomInsetDp = if (viewportMode == BottomBarViewportMode.CROPPED_VIEWPORT) rawCroppedInsetDp else 0.dp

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
        LocalLucentBackdropState provides null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (palette.isDark) Color(0xFF0E1014) else Color(0xFFF3F5F9)),
        ) {
            // Isolated WPEView Host (never recomposes on scroll collapse, load progress, or bar animations!)
            val webHostLiveFlags = remember { WebHostLiveFlags() }
            webHostLiveFlags.canPullToRefresh = !isHomeScreen &&
                !isOverlayBlockingWeb &&
                !isVideoFullscreen &&
                !workspaceState.preferences.rawEngineMode
            val onPullFractionStable = remember {
                { frac: Float ->
                    if (!isPullRefreshingSpin) {
                        pullRefreshFraction = frac
                    }
                }
            }
            val onTriggerPullRefreshStable = remember(onReloadOrStop, haptics) {
                {
                    haptics(HapticFeedbackType.TextHandleMove)
                    isPullRefreshingSpin = true
                    pullRefreshFraction = 1f
                    onReloadOrStop()
                }
            }
            WebViewHostLayer(
                activeTabId = activeTabId,
                isHomeScreen = isHomeScreen,
                showCarouselStage = showCarouselStage,
                isFullScreenOverlayOpen = isFullScreenOverlayOpen,
                isSecretViewLocked = isSecretViewLocked,
                isOverlayBlockingWeb = isOverlayBlockingWeb,
                viewportMode = viewportMode,
                croppedBottomInsetDp = croppedBottomInsetDp,
                isVideoFullscreen = isVideoFullscreen,
                isInPipMode = isInPipMode,
                liveFlags = webHostLiveFlags,
                gestureBridge = gestureBridge,
                getOrCreateWebView = getOrCreateWebView,
                getRetainedWebViews = getRetainedWebViews,
                onPullFractionChanged = onPullFractionStable,
                onTriggerPullRefresh = onTriggerPullRefreshStable,
            )

            // Smooth Pull-to-Refresh frosted Lucent indicator badge (infinite spin only when actively refreshing)
            val visiblePullFrac = if (isPullRefreshingSpin) 1f else pullRefreshFraction
            if (visiblePullFrac > 0.04f && !isHomeScreen && !isFullScreenOverlayOpen && !isVideoFullscreen && !isInPipMode) {
                val rotationDeg = if (isPullRefreshingSpin && visualConfig.motionStyle != FluidMotionStyle.REDUCED) {
                    val spinAnim = rememberInfiniteTransition(label = "pullRefreshSpin")
                    val infiniteAngle by spinAnim.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 820, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart,
                        ),
                        label = "pullRefreshSpinAngle",
                    )
                    infiniteAngle
                } else {
                    visiblePullFrac * 260f
                }
                val effectivePull = visiblePullFrac.coerceIn(0f, 1.3f)
                LucentCircleButton(
                    onClick = {},
                    size = 42.dp,
                    elevated = true,
                    fillColorOverride = palette.urlCapsuleFill(workspaceState.isPrivateMode, elevated = true),
                    borderColorOverride = palette.urlCapsuleBorder(workspaceState.isPrivateMode),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp)
                        .graphicsLayer {
                            translationY = effectivePull * 38.dp.toPx()
                            val s = (0.65f + effectivePull * 0.35f).coerceIn(0.65f, 1.08f)
                            scaleX = s
                            scaleY = s
                            alpha = (effectivePull * 1.4f).coerceIn(0f, 1f)
                        },
                ) {
                    Icon(
                        imageVector = AsmoIcons.Reload,
                        contentDescription = "Refreshing",
                        tint = palette.urlBarPrimaryInk,
                        modifier = Modifier
                            .size(19.dp)
                            .rotate(rotationDeg),
                    )
                }
            }

            // Zero-Blackout Settle Thumbnail Overlay while WPEView attaches/composites after swipe or Overview
            val settleModifier = Modifier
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
            val validSettleBitmap = activeTab?.takeIf { it.id == settleTargetTabId && !isHomeScreen }
                ?.previewBitmap?.takeUnless { it.isRecycled }
            if (validSettleBitmap != null && settleAlpha > 0.01f && !isFullScreenOverlayOpen && !showCarouselStage && !isVideoFullscreen && !isInPipMode) {
                val settleImg = remember(validSettleBitmap) { validSettleBitmap.asImageBitmap() }
                Image(
                    bitmap = settleImg,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = settleModifier.graphicsLayer {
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
                    modifier = settleModifier,
                )
            }

            // Home Screen Light-Blue & Pink Organic Gradient Canvas + One-Hand Shortcuts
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
                    shortcuts = workspaceState.homeShortcuts,
                    showInteractiveControls = true,
                    onOpenShortcut = { url -> onSubmitAddress(url) },
                    onOpenEditShortcuts = { isEditShortcutsOpen = true },
                    modifier = Modifier
                        .fillMaxSize()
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
                        },
                )
            }

            // Unified Merged Bottom Capsule & EDITING_URL Overlay (synced directly for SurfaceFlinger blur window!)
            val showBottomBar = !isFullScreenOverlayOpen &&
                !isVideoFullscreen &&
                !isInPipMode &&
                !isSecretViewLocked &&
                !isFindInPageOpen &&
                !isEditShortcutsOpen &&
                pendingContextMenu == null &&
                pendingSslWarning == null &&
                pendingExternalAppUri == null &&
                !isCreateProfileDialogOpen &&
                !isManageProfilesDialogOpen &&
                (updateState is UpdateUiState.Idle || updateState is UpdateUiState.Checking)

            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                CompactBottomBar(
                    visible = showBottomBar,
                    tabs = workspaceState.currentSpaceTabs,
                    activeTab = activeTab,
                    tabIndex = workspaceState.activeTabIndex,
                    tabCount = workspaceState.currentSpaceTabs.size,
                    isPrivateMode = workspaceState.isPrivateMode,
                    searchEngine = workspaceState.preferences.searchEngine,
                    bookmarks = workspaceState.preferences.bookmarks,
                    historyEntries = historyEntries,
                    mode = bottomBarMode,
                    gestureBridge = gestureBridge,
                    onExpandFromCollapsed = {
                        bottomBarMode = BottomBarCollapseStateMachine.reduce(
                            bottomBarMode,
                            BottomBarEvent.CollapsedPillTapped,
                        )
                        onResetBarCollapseTrigger()
                    },
                    onBeginEditAddress = {
                        bottomBarMode = BottomBarCollapseStateMachine.reduce(
                            bottomBarMode,
                            BottomBarEvent.UrlZoneTapped,
                        )
                    },
                    onCancelEditAddress = {
                        dismissFocusAndKeyboard()
                        bottomBarMode = BottomBarCollapseStateMachine.reduce(
                            bottomBarMode,
                            BottomBarEvent.SubmitOrCancelEdit,
                        )
                    },
                    onSubmitAddress = { query ->
                        onSubmitAddress(query)
                        bottomBarMode = BottomBarCollapseStateMachine.reduce(
                            bottomBarMode,
                            BottomBarEvent.SubmitOrCancelEdit,
                        )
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
                    activeDownloads = activeDownloads,
                    profileCount = workspaceState.profiles.size,
                    historyCount = historyEntries.size,
                    downloadsCount = downloadRecords.size,
                    onCancelDownload = onCancelDownload,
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
                    onToggleFloatingBarLiveBlur = onToggleFloatingBarLiveBlur,
                    onToggleVideoAssistant = onToggleVideoAssistant,
                    onToggleBatterySaverMode = onToggleBatterySaverMode,
                    onSelectTabHibernationPolicy = onSelectTabHibernationPolicy,
                    onToggleLightweightAdBlockMode = onToggleLightweightAdBlockMode,
                    onToggleHighRefreshRate = onToggleHighRefreshRate,
                    onToggleRawEngineMode = onToggleRawEngineMode,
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
                    onCancelDownload = onCancelDownload,
                    onRetryDownload = onRetryDownload,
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
                        findHostTabId = activeTab.id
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

            // Home Shortcuts Edit Sheet (lower half ergonomic one-hand access in hardware-blurred modal)
            if (isEditShortcutsOpen && isHomeScreen && !isFullScreenOverlayOpen && !isInPipMode) {
                HomeShortcutsEditSheet(
                    shortcuts = workspaceState.homeShortcuts,
                    onAddShortcut = onAddHomeShortcut,
                    onRemoveShortcut = onRemoveHomeShortcut,
                    onRestoreDefaults = onRestoreDefaultHomeShortcuts,
                    onDismiss = {
                        dismissFocusAndKeyboard()
                        isEditShortcutsOpen = false
                    },
                )
            }

            // Long-press Link / Image Context Sheet
            if (pendingContextMenu != null && !isInPipMode) {
                LinkContextMenuSheet(
                    menu = pendingContextMenu,
                    profiles = workspaceState.profiles,
                    activeProfileId = workspaceState.activeProfileId,
                    onOpenNewTab = { targetUrl ->
                        onOpenNewForegroundTab(targetUrl)
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onOpenBackgroundTab = onOpenBackgroundTab,
                    onOpenSecretTab = { targetUrl ->
                        onOpenSecretTab(targetUrl)
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onOpenInProfile = { profileId, targetUrl ->
                        onOpenInProfileTab(profileId, targetUrl)
                        bottomBarMode = BottomBarMode.EXPANDED_BAR
                    },
                    onCopyText = onCopyText,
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

            // Crisp frosted Lucent download feedback toast
            AnimatedVisibility(
                visible = downloadToastMessage != null && !isInPipMode,
                enter = fadeIn(LucentMotion.bubblySpring(visualConfig.motionStyle)) +
                    slideInVertically(LucentMotion.bubblySpring(visualConfig.motionStyle)) { it / 2 } +
                    scaleIn(LucentMotion.bubblySpring(visualConfig.motionStyle), initialScale = 0.92f),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    slideOutVertically(LucentMotion.snappySpring(visualConfig.motionStyle)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 92.dp),
            ) {
                LucentCapsule(
                    elevated = true,
                    modifier = Modifier.height(44.dp),
                ) {
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = AsmoIcons.Download,
                            contentDescription = null,
                            tint = palette.activeAccent(workspaceState.isPrivateMode),
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = downloadToastMessage.orEmpty(),
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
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
