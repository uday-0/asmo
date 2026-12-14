package com.asmo.browser.engine

import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import com.asmo.browser.config.AppConfig
import com.asmo.browser.shield.AsmoShieldInjector
import com.asmo.browser.shield.ShieldRuleRepository
import com.asmo.browser.video.VideoAssistantJsBridge
import com.asmo.browser.video.VideoAssistantStateParser
import com.asmo.browser.video.WebVideoState
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import org.wpewebkit.wpeview.WPEChromeClient
import org.wpewebkit.wpeview.WPEView
import org.wpewebkit.wpeview.WPEViewClient

data class PendingSslWarning(
    val url: String,
    val host: String,
    val errorSummary: String,
    val canFallbackHttp: Boolean,
    val originalHttpUrl: String?,
    val proceed: () -> Unit,
    val cancel: () -> Unit,
)

data class PendingWebContextMenu(
    val linkUrl: String? = null,
    val imageUrl: String? = null,
    val text: String = "",
)

data class DownloadRequestPayload(
    val url: String,
    val suggestedFileName: String? = null,
    val referer: String? = null,
    val userAgent: String? = null,
    val cookieHeader: String? = null,
)

data class WebPageRuntimePolicy(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val viewportMode: BottomBarViewportMode = BottomBarViewportMode.SMART_FLOATING,
    val darkModeForWebsites: Boolean = false,
    val useWebsiteDarkTheme: Boolean = true,
    val webDarkIntensityPercent: Int = AppConfig.DEFAULT_DARK_INTENSITY_PERCENT,
    val webDarkBrightnessPercent: Int = AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT,
    val pageTextSizePercent: Int = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
    val blockPopups: Boolean = true,
    val enableJavaScript: Boolean = true,
    val footerLiftCssPx: Int = 82,
    val footerScrollPadCssPx: Int = 92,
    val smartAntiTrackingMode: SmartAntiTrackingMode = SmartAntiTrackingMode.STANDARD,
    val httpsFirstMode: Boolean = true,
    val gpcAndDntEnabled: Boolean = true,
    val blockAutoRedirects: Boolean = true,
    val askBeforeExternalApps: Boolean = true,
    val videoAssistantEnabled: Boolean = true,
    val batterySaverMode: Boolean = false,
    val lightweightAdBlockMode: Boolean = false,
    val highRefreshRateEnabled: Boolean = true,
    val rawEngineMode: Boolean = false,
    val peakRefreshRateHz: Float = 0f,
)

class BrowserController(
    initialUrl: String = "",
    initialTitle: String = "",
    initialDesktopMode: Boolean = false,
    initialPageScalePercent: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    initialScrollY: Int = 0,
    private val shieldRepository: ShieldRuleRepository? = null,
) {
    private val startsAtHome = initialUrl.isBlank()
    private val _state = MutableStateFlow(
        BrowserState(
            currentUrl = initialUrl,
            title = if (startsAtHome) {
                "Home"
            } else {
                initialTitle.ifBlank { UrlResolver.extractDisplayDomain(initialUrl) }
            },
            isDesktopMode = initialDesktopMode,
            pageScalePercent = AppConfig.clampPageScalePercent(initialPageScalePercent),
            isHomeScreen = startsAtHome,
            scrollY = initialScrollY.coerceAtLeast(0),
        ),
    )
    val state: StateFlow<BrowserState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wpeView: WPEView? = null
    // WKWebView initializes canGoBack/canGoForward to true until onTitleChanged fires.
    private var hasEngineNavigationState = false
    private var isPreviewInFlight = false
    private var navGeneration = 0
    private var isDestroyed = false
    private var pendingRestoreScrollY: Int = initialScrollY.coerceAtLeast(0)
    private var runtimePolicy = WebPageRuntimePolicy()
    private var allowedHttpHosts: Set<String> = emptySet()
    private var lastUpgradedOriginalHttpUrl: String? = null
    private var isPollScheduled = false
    private var hasInjectedDarkModeCss = false
    private var lastPageScaleSent: Pair<Int, Int> = 100 to 100
    private var lastJsPolicyEnabled = true
    private var lastBlockedPollMs = 0L

    private val _videoState = MutableStateFlow(WebVideoState())
    val videoState: StateFlow<WebVideoState> = _videoState.asStateFlow()

    var onPageVisualReady: (() -> Unit)? = null
    var onPageVisited: ((url: String, title: String) -> Unit)? = null
    var onDownloadRequested: ((DownloadRequestPayload) -> Unit)? = null
    var onContextMenuRequested: ((PendingWebContextMenu) -> Unit)? = null
    var onShieldBlockedDelta: ((Long) -> Unit)? = null
    var onTrackersStrippedDelta: ((Long) -> Unit)? = null
    var onPopupsBlockedDelta: ((Long) -> Unit)? = null
    var onHttpsUpgradeDetected: (() -> Unit)? = null
    var onExternalAppRequested: ((String) -> Unit)? = null
    var onSslWarning: ((PendingSslWarning) -> Unit)? = null
    var onCustomViewStateChanged: ((View?, (() -> Unit)?) -> Unit)? = null
    var onVideoStateChanged: ((WebVideoState) -> Unit)? = null

    private val privacyAndVideoPollRunnable = object : Runnable {
        override fun run() {
            isPollScheduled = false
            val view = wpeView
            if (isDestroyed || view == null || _state.value.isHomeScreen ||
                !view.isAttachedToWindow || view.windowVisibility != View.VISIBLE
            ) {
                return
            }
            val scrollingNow = (view as? AsmoWebView)?.isActivelyScrolling == true
            if (!scrollingNow && !runtimePolicy.rawEngineMode) {
                pollPrivacyAndVideoTick(view)
            }
            val intervalMs = when {
                _videoState.value.isFullscreen && _videoState.value.isPlaying -> 450L
                runtimePolicy.batterySaverMode -> 3600L
                else -> 1800L
            }
            isPollScheduled = true
            mainHandler.postDelayed(this, intervalMs)
        }
    }

    val attachedView: WPEView?
        get() = wpeView

    fun attach(view: WPEView) {
        if (isDestroyed || wpeView === view) return

        wpeView = view
        hasEngineNavigationState = false
        // Allow YouTube mobile SPA playback initiated asynchronously after tapping a video card.
        view.settings.mediaPlaybackRequiresUserGesture = false
        // WEBKIT_TLS_ERRORS_POLICY_FAIL = 1 so invalid certs route through onReceivedSslError cleanly.
        runCatching { view.setTLSErrorsPolicy(1) }
        applyDesktopUserAgent(view, _state.value.isDesktopMode)

        (view as? AsmoWebView)?.let { asmoView ->
            asmoView.updateEngineRuntimeFlags(
                highRefreshEnabled = RefreshRatePolicy.effectiveHighRefreshEnabled(
                    highRefreshPref = runtimePolicy.highRefreshRateEnabled,
                    batterySaverMode = runtimePolicy.batterySaverMode,
                ),
                rawModeEnabled = runtimePolicy.rawEngineMode,
                peakRefreshRateHz = runtimePolicy.peakRefreshRateHz,
            )
            asmoView.onBarSignal = { signal ->
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen && !runtimePolicy.rawEngineMode) {
                    _state.update { current ->
                        current.copy(
                            barSignal = signal,
                            barSignalSeq = current.barSignalSeq + 1,
                        )
                    }
                }
            }
            asmoView.onLongPressWindowReached = {
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen && !runtimePolicy.rawEngineMode) {
                    checkLongPressContextNow(view)
                }
            }
            asmoView.onTapEventCheck = {
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen && !runtimePolicy.rawEngineMode) {
                    pollPendingDownloadOnTap(view)
                }
            }
            asmoView.onScrollIdle = {
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen && !runtimePolicy.rawEngineMode) {
                    pollBlockedAdsCountIfDue(view)
                    onPageVisualReady?.invoke()
                }
            }
        }

        view.setWPEViewClient(
            object : WPEViewClient() {
                override fun onPageStarted(view: WPEView, url: String) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    val activeUrl = resolveActiveUrl(view, url)
                    hasInjectedDarkModeCss = false
                    lastPageScaleSent = 100 to 100
                    lastJsPolicyEnabled = true
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl ?: current.currentUrl,
                            isLoading = true,
                            progress = view.progress.coerceIn(0, 100),
                            canGoBack = true,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                            isAtTop = true,
                            blockedAdsCount = 0,
                            loadError = null,
                        )
                    }
                }

                override fun onPageFinished(view: WPEView, url: String) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    val activeUrl = resolveActiveUrl(view, url) ?: _state.value.currentUrl
                    (view as? AsmoWebView)?.applySurfaceFrameRate()
                    if (!runtimePolicy.rawEngineMode) {
                        (view as? AsmoWebView)?.onPageFinished()
                        applyShieldRules(view, activeUrl)
                        applyVisualAndLayoutPolicies(view)
                        val auxBootstrap = buildString {
                            append(WebPageJsScripts.INSTALL_LONG_PRESS_LISTENER_JS)
                            append('\n')
                            append(WebPageJsScripts.INSTALL_DOWNLOAD_LINK_LISTENER_JS)
                            if (runtimePolicy.videoAssistantEnabled) {
                                append('\n')
                                append(VideoAssistantJsBridge.INSTALL_VIDEO_EVENTS_JS)
                            }
                        }
                        safeEvalJs(view, auxBootstrap)
                        schedulePrivacyAndVideoPolling()
                    }
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl.ifBlank { current.currentUrl },
                            isLoading = false,
                            progress = 100,
                            canGoBack = true,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                        )
                    }
                    if (activeUrl.isNotBlank() && _state.value.loadError == null) {
                        onPageVisited?.invoke(activeUrl, _state.value.title)
                    }
                    val scheduledGen = navGeneration
                    val restoreY = pendingRestoreScrollY
                    pendingRestoreScrollY = 0
                    if (!runtimePolicy.rawEngineMode) {
                        mainHandler.postDelayed(
                            {
                                if (!isDestroyed &&
                                    scheduledGen == navGeneration &&
                                    wpeView === view &&
                                    view.isAttachedToWindow &&
                                    !_state.value.isHomeScreen &&
                                    !runtimePolicy.rawEngineMode
                                ) {
                                    if (restoreY > 0) {
                                        safeEvalJs(view, "window.scrollTo(0, $restoreY);")
                                    }
                                    if (runtimePolicy.viewportMode == BottomBarViewportMode.SMART_FLOATING) {
                                        safeEvalJs(
                                            view,
                                            WebPageJsScripts.buildSmartFooterLiftCall(
                                                barLiftCssPx = runtimePolicy.footerLiftCssPx,
                                                scrollPaddingCssPx = runtimePolicy.footerScrollPadCssPx,
                                            ),
                                        )
                                    }
                                    pollBlockedAdsCountIfDue(view, force = true)
                                    onPageVisualReady?.invoke()
                                }
                            },
                            360L,
                        )
                    } else {
                        mainHandler.postDelayed(
                            {
                                if (!isDestroyed &&
                                    scheduledGen == navGeneration &&
                                    wpeView === view &&
                                    view.isAttachedToWindow &&
                                    !_state.value.isHomeScreen
                                ) {
                                    onPageVisualReady?.invoke()
                                }
                            },
                            360L,
                        )
                    }
                }

                override fun onReceivedHttpError(
                    view: WPEView,
                    request: org.wpewebkit.wpeview.WPEResourceRequest,
                    errorResponse: org.wpewebkit.wpeview.WPEResourceResponse,
                ) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    val reqUrl = request.url?.toString()?.trim().orEmpty()
                    val currentUrl = _state.value.currentUrl.trim()
                    val code = errorResponse.statusCode
                    val sameMainTarget = reqUrl.isNotEmpty() && (
                        reqUrl.equals(currentUrl, ignoreCase = true) ||
                            reqUrl.trimEnd('/').equals(currentUrl.trimEnd('/'), ignoreCase = true)
                        )
                    val mime = errorResponse.mimeType.orEmpty()
                    val htmlOrEmpty = mime.isBlank() || mime.contains("html", ignoreCase = true)
                    if (sameMainTarget && htmlOrEmpty && (code == 0 || code >= 500 || code == 404)) {
                        val title = when (code) {
                            404 -> "Page Not Found (404)"
                            in 500..599 -> "Server Error ($code)"
                            else -> "Unable to Load Page"
                        }
                        val detail = when (code) {
                            404 -> "The page you requested could not be found on this server."
                            in 500..599 -> "The server encountered an issue while loading this page."
                            else -> "Check your internet connection and try again."
                        }
                        _state.update { current ->
                            current.copy(
                                isLoading = false,
                                loadError = PageLoadError(
                                    url = reqUrl,
                                    title = title,
                                    description = detail,
                                    statusCode = code.takeIf { it > 0 },
                                ),
                            )
                        }
                    }
                }

                override fun onReceivedSslError(
                    view: WPEView,
                    handler: WPEViewClient.SslErrorHandler,
                    error: SslError,
                ) {
                    if (isDestroyed || wpeView !== view) {
                        runCatching { handler.cancel() }
                        return
                    }
                    val failingUrl = error.url?.takeIf { it.isNotBlank() } ?: _state.value.currentUrl
                    val host = UrlResolver.extractRawHost(failingUrl) ?: UrlResolver.extractDisplayDomain(failingUrl)
                    val summary = when (error.primaryError) {
                        SslError.SSL_EXPIRED -> "This website's security certificate has expired."
                        SslError.SSL_IDMISMATCH -> "The security certificate does not match \"$host\"."
                        SslError.SSL_UNTRUSTED -> "The certificate authority for this website is not trusted."
                        SslError.SSL_NOTYETVALID -> "This website's security certificate is not yet valid."
                        SslError.SSL_DATE_INVALID -> "The certificate date could not be verified."
                        else -> "This connection is not private and could not be verified."
                    }
                    val origHttp = lastUpgradedOriginalHttpUrl?.takeIf {
                        UrlResolver.extractRawHost(it) == UrlResolver.extractRawHost(failingUrl)
                    }
                    val callback = onSslWarning
                    if (callback == null) {
                        runCatching { handler.cancel() }
                        return
                    }
                    val warning = PendingSslWarning(
                        url = failingUrl,
                        host = host,
                        errorSummary = summary,
                        canFallbackHttp = origHttp != null,
                        originalHttpUrl = origHttp,
                        proceed = { runCatching { handler.proceed() } },
                        cancel = { runCatching { handler.cancel() } },
                    )
                    mainHandler.post { callback(warning) }
                }
            },
        )

        view.setWPEChromeClient(
            object : WPEChromeClient {
                override fun onProgressChanged(view: WPEView, progress: Int) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    val clamped = progress.coerceIn(0, 100)
                    _state.update { current ->
                        current.copy(
                            progress = clamped,
                            isLoading = clamped in 1..99,
                        )
                    }
                }

                override fun onReceivedTitle(view: WPEView, title: String) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    hasEngineNavigationState = true
                    val activeUrl = resolveActiveUrl(view, null)
                    _state.update { current ->
                        current.copy(
                            title = title,
                            currentUrl = activeUrl ?: current.currentUrl,
                            canGoBack = true,
                            canGoForward = view.canGoForward(),
                        )
                    }
                    val visitedUrl = activeUrl ?: _state.value.currentUrl
                    if (visitedUrl.isNotBlank() && title.isNotBlank() && _state.value.loadError == null) {
                        onPageVisited?.invoke(visitedUrl, title)
                    }
                }

                override fun onShowCustomView(
                    customView: View,
                    callback: WPEChromeClient.CustomViewCallback,
                ) {
                    if (isDestroyed) {
                        runCatching { callback.onCustomViewHidden() }
                        return
                    }
                    onCustomViewStateChanged?.invoke(customView) {
                        runCatching { callback.onCustomViewHidden() }
                    }
                }

                override fun onHideCustomView() {
                    onCustomViewStateChanged?.invoke(null, null)
                }
            },
        )

        val currentState = _state.value
        if (!currentState.isHomeScreen && currentState.currentUrl.isNotBlank()) {
            view.loadUrl(currentState.currentUrl)
        }
    }

    fun detach(view: WPEView) {
        navGeneration++
        isPollScheduled = false
        mainHandler.removeCallbacksAndMessages(null)
        onCustomViewStateChanged?.invoke(null, null)
        _videoState.value = WebVideoState()
        onVideoStateChanged?.invoke(_videoState.value)
        (view as? AsmoWebView)?.let {
            it.onBarSignal = null
            it.onTapEventCheck = null
            it.onLongPressWindowReached = null
            it.onScrollIdle = null
        }
        if (wpeView === view) {
            wpeView = null
        }
        runCatching { view.destroy() }
    }

    fun pauseMediaAndPolling() {
        isPollScheduled = false
        mainHandler.removeCallbacks(privacyAndVideoPollRunnable)
        val view = wpeView ?: return
        if (!isDestroyed && !_state.value.isHomeScreen && view.isAttachedToWindow) {
            safeEvalJs(view, VideoAssistantJsBridge.PAUSE_ALL_MEDIA_JS)
        }
    }

    fun resumePollingIfActive() {
        val view = wpeView
        if (!isDestroyed && view != null && !_state.value.isHomeScreen) {
            schedulePrivacyAndVideoPolling()
        }
    }

    /**
     * Releases the underlying WPEView & its :WPEWebProcess renderer while preserving controller
     * URL, title, desktop/zoom settings, and scroll offset for instant restore upon return.
     */
    fun hibernateView() {
        if (isDestroyed) return
        val view = wpeView ?: return
        pendingRestoreScrollY = ((view as? AsmoWebView)?.lastScrollY ?: _state.value.scrollY).coerceAtLeast(0)
        navGeneration++
        isPollScheduled = false
        mainHandler.removeCallbacksAndMessages(null)
        onCustomViewStateChanged?.invoke(null, null)
        runCatching {
            if (!runtimePolicy.rawEngineMode) {
                view.evaluateJavascript(VideoAssistantJsBridge.PAUSE_ALL_MEDIA_JS, null)
            }
            view.stopLoading()
        }
        (view as? AsmoWebView)?.let {
            it.onBarSignal = null
            it.onTapEventCheck = null
            it.onLongPressWindowReached = null
            it.onScrollIdle = null
        }
        wpeView = null
        hasEngineNavigationState = false
        _state.update { it.copy(isLoading = false) }
        runCatching { view.destroy() }
    }

    fun updateRuntimePolicy(
        policy: WebPageRuntimePolicy,
        httpAllowedHosts: Set<String> = this.allowedHttpHosts,
        reapplyShield: Boolean = false,
    ) {
        val oldTracking = runtimePolicy.smartAntiTrackingMode
        val oldVideoEnabled = runtimePolicy.videoAssistantEnabled
        val oldLightweight = runtimePolicy.lightweightAdBlockMode
        val oldRawMode = runtimePolicy.rawEngineMode
        runtimePolicy = policy
        allowedHttpHosts = httpAllowedHosts
        if (!policy.videoAssistantEnabled && oldVideoEnabled || policy.rawEngineMode) {
            _videoState.value = WebVideoState()
            onVideoStateChanged?.invoke(_videoState.value)
        }
        val view = wpeView ?: return
        (view as? AsmoWebView)?.updateEngineRuntimeFlags(
            highRefreshEnabled = RefreshRatePolicy.effectiveHighRefreshEnabled(
                highRefreshPref = policy.highRefreshRateEnabled,
                batterySaverMode = policy.batterySaverMode,
            ),
            rawModeEnabled = policy.rawEngineMode,
            peakRefreshRateHz = policy.peakRefreshRateHz,
        )
        if (policy.rawEngineMode) {
            isPollScheduled = false
            mainHandler.removeCallbacks(privacyAndVideoPollRunnable)
            return
        }
        if (isDestroyed || _state.value.isHomeScreen) return
        applyVisualAndLayoutPolicies(view)
        if (oldRawMode || reapplyShield || oldTracking != policy.smartAntiTrackingMode || oldLightweight != policy.lightweightAdBlockMode) {
            applyShieldRules(view, _state.value.currentUrl)
        }
        if (policy.videoAssistantEnabled && (!oldVideoEnabled || oldRawMode)) {
            schedulePrivacyAndVideoPolling()
        }
    }

    fun resetBarCollapseTrigger() {
        val view = wpeView ?: return
        if (!isDestroyed && !_state.value.isHomeScreen && !runtimePolicy.rawEngineMode) {
            safeEvalJs(view, WebScrollJsScripts.RESET_SCROLL_DOWN_SIGNAL_CALL)
        }
    }

    fun videoTogglePlay() {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildTogglePlayCall())
        val updated = _videoState.value.copy(isPlaying = !_videoState.value.isPlaying)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoSeekBy(deltaSec: Float) {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildSeekByCall(deltaSec))
        val cur = _videoState.value
        val maxDur = if (cur.durationSec > 0f) cur.durationSec else Float.MAX_VALUE
        val next = (cur.currentTimeSec + deltaSec).coerceIn(0f, maxDur)
        val updated = cur.copy(currentTimeSec = next)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoSeekTo(targetSec: Float) {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildSeekToCall(targetSec))
        val cur = _videoState.value
        val maxDur = if (cur.durationSec > 0f) cur.durationSec else Float.MAX_VALUE
        val next = targetSec.coerceIn(0f, maxDur)
        val updated = cur.copy(currentTimeSec = next)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoCycleSpeed() {
        val view = wpeView ?: return
        val nextRate = VideoAssistantStateParser.nextSpeed(_videoState.value.playbackRate)
        safeEvalJs(view, VideoAssistantJsBridge.buildSetPlaybackRateCall(nextRate))
        val updated = _videoState.value.copy(playbackRate = nextRate)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoToggleMute() {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildToggleMuteCall())
        val updated = _videoState.value.copy(muted = !_videoState.value.muted)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoToggleAspectFill() {
        val view = wpeView ?: return
        val nextFill = !_videoState.value.aspectFill
        safeEvalJs(view, VideoAssistantJsBridge.buildSetAspectFillCall(nextFill))
        val updated = _videoState.value.copy(aspectFill = nextFill)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
    }

    fun videoSetFullscreen(enable: Boolean) {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildSetFullscreenCall(enable))
        val updated = _videoState.value.copy(isFullscreen = enable)
        _videoState.value = updated
        onVideoStateChanged?.invoke(updated)
        if (enable) {
            schedulePrivacyAndVideoPolling()
        }
    }

    fun setVideoHudExpanded(expanded: Boolean) {
        val view = wpeView ?: return
        safeEvalJs(view, VideoAssistantJsBridge.buildSetHudExpandedCall(expanded))
    }

    fun updateFooterLift(barLiftCssPx: Int, scrollPadCssPx: Int) {
        runtimePolicy = runtimePolicy.copy(
            footerLiftCssPx = barLiftCssPx,
            footerScrollPadCssPx = scrollPadCssPx,
        )
        if (runtimePolicy.rawEngineMode) return
        val view = wpeView ?: return
        if (isDestroyed || _state.value.isHomeScreen) return
        val script = if (runtimePolicy.viewportMode == BottomBarViewportMode.SMART_FLOATING) {
            WebPageJsScripts.buildUpdateFooterOffsetCall(barLiftCssPx, scrollPadCssPx)
        } else {
            WebPageJsScripts.CLEAR_SMART_FOOTER_LIFT_CALL
        }
        safeEvalJs(view, script)
    }

    fun findInPage(query: String, activeIndex: Int, onResult: (activeZeroIdx: Int, totalMatches: Int) -> Unit) {
        val view = wpeView ?: run {
            onResult(0, 0)
            return
        }
        if (isDestroyed || _state.value.isHomeScreen) {
            onResult(0, 0)
            return
        }
        if (query.isBlank()) {
            clearFindInPage()
            onResult(0, 0)
            return
        }
        safeEvalJs(view, WebPageJsScripts.buildFindInPageCall(query, activeIndex)) { raw ->
            val cleaned = raw?.trim()?.trim('"') ?: ""
            val parts = cleaned.split(':')
            if (parts.size == 2) {
                val active = parts[0].toIntOrNull() ?: 0
                val total = parts[1].toIntOrNull() ?: 0
                onResult(active, total)
            } else {
                onResult(0, 0)
            }
        }
    }

    fun clearFindInPage() {
        val view = wpeView ?: return
        if (!isDestroyed) {
            safeEvalJs(view, WebPageJsScripts.CLEAR_FIND_IN_PAGE_CALL)
        }
    }

    fun loadInput(input: String) {
        val resolvedUrl = UrlResolver.resolve(input, runtimePolicy.searchEngine) ?: return
        loadUrl(resolvedUrl)
    }

    fun loadUrl(url: String) {
        if (isDestroyed) return
        val isBlank = url.isBlank() || url.equals("about:blank", ignoreCase = true)
        if (isBlank) {
            returnToHomeScreen()
            return
        }
        if (PrivacyUrlProcessor.isExternalAppUri(url)) {
            if (runtimePolicy.askBeforeExternalApps) {
                onExternalAppRequested?.invoke(url)
            }
            return
        }
        if (com.asmo.browser.downloads.AsmoDownloadManager.looksLikeDownloadableFileUrl(url)) {
            onDownloadRequested?.invoke(
                DownloadRequestPayload(
                    url = url,
                    referer = _state.value.currentUrl.takeIf { it.isNotBlank() },
                    userAgent = wpeView?.settings?.userAgentString,
                ),
            )
            return
        }
        val processed = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = url,
            httpsFirstMode = runtimePolicy.httpsFirstMode,
            allowedHttpHosts = allowedHttpHosts,
            antiTrackingMode = runtimePolicy.smartAntiTrackingMode,
        )
        if (processed.strippedTrackingParamsCount > 0) {
            onTrackersStrippedDelta?.invoke(processed.strippedTrackingParamsCount.toLong())
        }
        if (processed.upgradedToHttps) {
            lastUpgradedOriginalHttpUrl = processed.originalHttpUrl
            onHttpsUpgradeDetected?.invoke()
        } else {
            lastUpgradedOriginalHttpUrl = null
        }

        val finalUrl = processed.url
        navGeneration++
        isPollScheduled = false
        pendingRestoreScrollY = 0
        mainHandler.removeCallbacksAndMessages(null)
        _videoState.value = WebVideoState()
        onVideoStateChanged?.invoke(_videoState.value)
        (wpeView as? AsmoWebView)?.resetVisualZoom()
        _state.update { current ->
            current.copy(
                currentUrl = finalUrl,
                title = UrlResolver.extractDisplayDomain(finalUrl),
                isHomeScreen = false,
                isLoading = true,
                progress = 0,
                canGoBack = true,
                scrollY = 0,
                scrollDirection = WebScrollDirection.NONE,
                scrollEventSeq = current.scrollEventSeq + 1,
                blockedAdsCount = 0,
                loadError = null,
            )
        }
        wpeView?.loadUrl(finalUrl)
    }

    fun goBack(): Boolean {
        if (_state.value.isHomeScreen) return false
        val view = wpeView
        if (view != null && hasEngineNavigationState && view.canGoBack()) {
            (view as? AsmoWebView)?.resetVisualZoom()
            _state.update { it.copy(loadError = null) }
            view.goBack()
            return true
        }
        returnToHomeScreen()
        return true
    }

    fun goForward() {
        val view = wpeView ?: return
        if (!_state.value.isHomeScreen && _state.value.canGoForward && view.canGoForward()) {
            (view as? AsmoWebView)?.resetVisualZoom()
            _state.update { it.copy(loadError = null) }
            view.goForward()
        }
    }

    fun reload() {
        if (_state.value.isHomeScreen) return
        val hadError = _state.value.loadError != null
        val targetUrl = _state.value.currentUrl
        _state.update { it.copy(loadError = null, isLoading = true) }
        val view = wpeView ?: return
        val activeViewUrl = view.url?.takeIf { it.isNotBlank() && it != "about:blank" }
        if (hadError || activeViewUrl == null) {
            if (targetUrl.isNotBlank()) {
                view.loadUrl(targetUrl)
            }
        } else {
            view.reload()
        }
    }

    fun stopLoading() {
        wpeView?.stopLoading()
        _state.update { it.copy(isLoading = false) }
    }

    fun returnToHomeScreen() {
        navGeneration++
        isPollScheduled = false
        pendingRestoreScrollY = 0
        mainHandler.removeCallbacksAndMessages(null)
        onCustomViewStateChanged?.invoke(null, null)
        _videoState.value = WebVideoState()
        onVideoStateChanged?.invoke(_videoState.value)
        hasEngineNavigationState = false
        (wpeView as? AsmoWebView)?.resetVisualZoom()
        wpeView?.let { view ->
            runCatching {
                view.stopLoading()
                view.loadUrl("about:blank")
            }
        }
        _state.update { current ->
            current.copy(
                currentUrl = "",
                title = "Home",
                progress = 0,
                isLoading = false,
                canGoBack = false,
                canGoForward = false,
                isHomeScreen = true,
                isAtTop = true,
                scrollY = 0,
                scrollDirection = WebScrollDirection.NONE,
                scrollEventSeq = current.scrollEventSeq + 1,
                blockedAdsCount = 0,
                loadError = null,
            )
        }
    }

    fun setDesktopMode(enabled: Boolean, preferredDesktopScale: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT) {
        if (_state.value.isDesktopMode == enabled) return
        val nextScale = if (enabled) {
            AppConfig.clampPageScalePercent(preferredDesktopScale)
        } else {
            AppConfig.DEFAULT_PAGE_SCALE_PERCENT
        }
        _state.update { it.copy(isDesktopMode = enabled, pageScalePercent = nextScale) }
        val view = wpeView ?: return
        applyDesktopUserAgent(view, enabled)
        if (!_state.value.isHomeScreen) {
            view.reload()
        }
    }

    fun setPageScale(scalePercent: Int) {
        val clamped = AppConfig.clampPageScalePercent(scalePercent)
        _state.update { it.copy(pageScalePercent = clamped) }
        val view = wpeView ?: return
        if (!isDestroyed && !_state.value.isHomeScreen) {
            applyCurrentPageScale(view)
            val scheduledGen = navGeneration
            mainHandler.postDelayed(
                {
                    if (!isDestroyed &&
                        scheduledGen == navGeneration &&
                        wpeView === view &&
                        view.isAttachedToWindow &&
                        !_state.value.isHomeScreen
                    ) {
                        onPageVisualReady?.invoke()
                    }
                },
                140L,
            )
        }
    }

    fun capturePreview(maxWidthPx: Int = 540, onCaptured: (Bitmap?) -> Unit) {
        if (isDestroyed || _state.value.isHomeScreen || isPreviewInFlight) {
            onCaptured(null)
            return
        }
        val view = wpeView ?: run {
            onCaptured(null)
            return
        }
        if (!view.isAttachedToWindow || view.windowVisibility != View.VISIBLE) {
            onCaptured(null)
            return
        }
        val surfaceView = findSurfaceView(view) ?: run {
            onCaptured(null)
            return
        }
        if (!surfaceView.isAttachedToWindow || surfaceView.windowVisibility != View.VISIBLE) {
            onCaptured(null)
            return
        }
        val surface = surfaceView.holder?.surface
        if (surface == null || !surface.isValid || surfaceView.width <= 0 || surfaceView.height <= 0) {
            onCaptured(null)
            return
        }

        val targetWidth = (surfaceView.width * 0.5f).roundToInt().coerceIn(1, maxWidthPx)
        val scale = targetWidth.toFloat() / surfaceView.width.toFloat()
        val targetHeight = (surfaceView.height * scale).roundToInt().coerceAtLeast(1)
        val bitmap = try {
            Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            onCaptured(null)
            return
        }

        val copyGen = navGeneration
        isPreviewInFlight = true
        try {
            PixelCopy.request(
                surfaceView,
                bitmap,
                { copyResult ->
                    isPreviewInFlight = false
                    val validCopy = copyResult == PixelCopy.SUCCESS &&
                        !isDestroyed &&
                        copyGen == navGeneration &&
                        wpeView === view &&
                        surfaceView.isAttachedToWindow &&
                        !bitmap.isRecycled
                    if (validCopy) {
                        onCaptured(bitmap)
                    } else {
                        if (!bitmap.isRecycled) {
                            bitmap.recycle()
                        }
                        onCaptured(null)
                    }
                },
                mainHandler,
            )
        } catch (_: Throwable) {
            isPreviewInFlight = false
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            onCaptured(null)
        }
    }

    fun destroy() {
        if (isDestroyed) return
        isDestroyed = true
        navGeneration++
        isPollScheduled = false
        mainHandler.removeCallbacksAndMessages(null)
        onPageVisualReady = null
        onPageVisited = null
        onDownloadRequested = null
        onContextMenuRequested = null
        onShieldBlockedDelta = null
        onTrackersStrippedDelta = null
        onPopupsBlockedDelta = null
        onHttpsUpgradeDetected = null
        onExternalAppRequested = null
        onSslWarning = null
        onCustomViewStateChanged = null
        onVideoStateChanged = null
        (wpeView as? AsmoWebView)?.let {
            it.onBarSignal = null
            it.onTapEventCheck = null
            it.onLongPressWindowReached = null
            it.onScrollIdle = null
        }
        runCatching { wpeView?.destroy() }
        wpeView = null
    }

    private fun applyDesktopUserAgent(view: WPEView, desktop: Boolean) {
        view.settings.setUserAgentString(if (desktop) AppConfig.DESKTOP_USER_AGENT else null)
    }

    private fun applyCurrentPageScale(view: WPEView) {
        val targetPair = _state.value.pageScalePercent to runtimePolicy.pageTextSizePercent
        if (targetPair.first == AppConfig.DEFAULT_PAGE_SCALE_PERCENT &&
            targetPair.second == AppConfig.DEFAULT_TEXT_SIZE_PERCENT &&
            lastPageScaleSent == (100 to 100)
        ) {
            return
        }
        lastPageScaleSent = targetPair
        safeEvalJs(
            view,
            WebPageJsScripts.buildPageScaleCall(
                scalePercent = targetPair.first,
                textSizePercent = targetPair.second,
            ),
        )
    }

    private fun applyVisualAndLayoutPolicies(view: WPEView) {
        if (runtimePolicy.rawEngineMode) return
        applyCurrentPageScale(view)
        if (!runtimePolicy.enableJavaScript || !lastJsPolicyEnabled) {
            lastJsPolicyEnabled = runtimePolicy.enableJavaScript
            safeEvalJs(view, WebPageJsScripts.buildJavaScriptRuntimePolicyCall(runtimePolicy.enableJavaScript))
        }
        safeEvalJs(
            view,
            WebPageJsScripts.buildPrivacySignalsCall(
                gpcAndDntEnabled = runtimePolicy.gpcAndDntEnabled,
                blockAutoRedirects = runtimePolicy.blockAutoRedirects,
                askBeforeExternalApps = runtimePolicy.askBeforeExternalApps,
                strictAntiTracking = runtimePolicy.smartAntiTrackingMode == SmartAntiTrackingMode.STRICT,
            ),
        )
        if (runtimePolicy.darkModeForWebsites || hasInjectedDarkModeCss) {
            hasInjectedDarkModeCss = runtimePolicy.darkModeForWebsites
            safeEvalJs(
                view,
                WebPageJsScripts.buildWebsiteDarkModeCall(
                    forceDarkEnabled = runtimePolicy.darkModeForWebsites,
                    respectSiteDarkTheme = runtimePolicy.useWebsiteDarkTheme,
                    intensityPercent = runtimePolicy.webDarkIntensityPercent,
                    brightnessPercent = runtimePolicy.webDarkBrightnessPercent,
                ),
            )
        }
        val liftScript = if (runtimePolicy.viewportMode == BottomBarViewportMode.SMART_FLOATING) {
            WebPageJsScripts.buildSmartFooterLiftCall(
                barLiftCssPx = runtimePolicy.footerLiftCssPx,
                scrollPaddingCssPx = runtimePolicy.footerScrollPadCssPx,
            )
        } else {
            WebPageJsScripts.CLEAR_SMART_FOOTER_LIFT_CALL
        }
        safeEvalJs(view, liftScript)
    }

    private fun applyShieldRules(view: WPEView, url: String?) {
        if (runtimePolicy.rawEngineMode) return
        val repo = shieldRepository ?: return
        val shieldState = repo.state.value
        val host = UrlResolver.extractRawHost(url.orEmpty())
        val isPaused = shieldState.isDomainPaused(host)
        val script = AsmoShieldInjector.buildShieldInjectionJs(
            pageHost = host,
            compiled = repo.compiledRules,
            shieldEnabled = shieldState.enabled,
            isSitePaused = isPaused,
            blockPopups = runtimePolicy.blockPopups,
            strictAntiTracking = runtimePolicy.smartAntiTrackingMode == SmartAntiTrackingMode.STRICT,
            lightweightMode = runtimePolicy.lightweightAdBlockMode,
        )
        safeEvalJs(view, script)
    }

    private fun schedulePrivacyAndVideoPolling() {
        if (isDestroyed || isPollScheduled || runtimePolicy.rawEngineMode) return
        isPollScheduled = true
        mainHandler.postDelayed(privacyAndVideoPollRunnable, 1200L)
    }

    private fun checkLongPressContextNow(view: WPEView) {
        if (runtimePolicy.rawEngineMode) return
        safeEvalJs(view, WebPageJsScripts.READ_LONG_PRESS_CONTEXT_CALL) { raw ->
            val parsed = WebPageJsScripts.parseLongPressPayload(raw) ?: return@safeEvalJs
            onContextMenuRequested?.invoke(parsed)
        }
    }

    private fun pollPendingDownloadOnTap(view: WPEView) {
        if (runtimePolicy.rawEngineMode) return
        safeEvalJs(view, WebPageJsScripts.READ_PENDING_DOWNLOAD_CALL) { raw ->
            val unwrapped = unwrapJsString(raw) ?: return@safeEvalJs
            handleDownloadJsonPayload(view, unwrapped)
        }
    }

    private fun pollPrivacyAndVideoTick(view: WPEView) {
        if (runtimePolicy.rawEngineMode) return
        safeEvalJs(view, WebPageJsScripts.READ_PRIVACY_EVENTS_JS) { raw ->
            val clean = unwrapJsString(raw) ?: return@safeEvalJs
            if (!clean.startsWith("{")) return@safeEvalJs
            runCatching {
                val obj = JSONObject(clean)
                val popups = obj.optLong("p", 0L)
                val trackers = obj.optLong("t", 0L)
                val ext = obj.optString("ext", "").trim()
                val dl = obj.optString("dl", "").trim()
                if (popups > 0L) onPopupsBlockedDelta?.invoke(popups)
                if (trackers > 0L) onTrackersStrippedDelta?.invoke(trackers)
                if (ext.isNotEmpty() && runtimePolicy.askBeforeExternalApps) {
                    onExternalAppRequested?.invoke(ext)
                }
                if (dl.isNotEmpty()) {
                    handleDownloadJsonPayload(view, dl)
                }
            }
        }
        if (runtimePolicy.videoAssistantEnabled) {
            safeEvalJs(view, VideoAssistantJsBridge.READ_VIDEO_STATE_ONLY_JS) { raw ->
                val parsed = VideoAssistantStateParser.parseFromJsResult(raw) ?: return@safeEvalJs
                if (_videoState.value != parsed) {
                    _videoState.value = parsed
                    onVideoStateChanged?.invoke(parsed)
                }
            }
        }
        pollBlockedAdsCountIfDue(view)
    }

    private fun pollBlockedAdsCountIfDue(view: WPEView, force: Boolean = false) {
        val now = SystemClock.uptimeMillis()
        if (!force && (now - lastBlockedPollMs) < 3000L) return
        lastBlockedPollMs = now
        safeEvalJs(view, AsmoShieldInjector.READ_BLOCKED_DELTA_JS) { raw ->
            val cleaned = raw?.trim()?.trim('"') ?: return@safeEvalJs
            val parts = cleaned.split(':')
            if (parts.size != 2) return@safeEvalJs
            val total = parts[0].toIntOrNull() ?: return@safeEvalJs
            val delta = parts[1].toLongOrNull() ?: 0L
            if (_state.value.blockedAdsCount != total) {
                _state.update { it.copy(blockedAdsCount = total) }
            }
            if (delta > 0L) {
                onShieldBlockedDelta?.invoke(delta)
            }
        }
    }

    private fun safeEvalJs(view: WPEView, script: String, callback: ((String?) -> Unit)? = null) {
        if (isDestroyed || wpeView !== view || !view.isAttachedToWindow || runtimePolicy.rawEngineMode) return
        val asmo = view as? AsmoWebView
        if (asmo != null) {
            asmo.safeEvaluateJavascript(script, callback)
        } else {
            runCatching {
                view.evaluateJavascript(script) { result ->
                    if (!isDestroyed && wpeView === view) {
                        callback?.invoke(result)
                    }
                }
            }
        }
    }

    private fun findSurfaceView(group: ViewGroup): SurfaceView? {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child is SurfaceView) return child
            if (child is ViewGroup) {
                val nested = findSurfaceView(child)
                if (nested != null) return nested
            }
        }
        return null
    }

    private fun unwrapJsString(raw: String?): String? {
        val str = raw?.trim() ?: return null
        if (str.isEmpty() || str == "null") return null
        return if (str.startsWith("\"") && str.endsWith("\"")) {
            runCatching { JSONObject("{\"v\":$str}").getString("v") }.getOrNull()
        } else {
            str
        }
    }

    private fun handleDownloadJsonPayload(view: WPEView, rawJson: String) {
        if (!rawJson.startsWith("{")) return
        runCatching {
            val obj = JSONObject(rawJson)
            val url = obj.optString("u", "").trim()
            if (url.isBlank()) return
            val suggested = obj.optString("fn", "").trim().ifBlank { null }
            val referer = obj.optString("ref", "").trim().ifBlank { null }
            val cookie = obj.optString("ck", "").trim().ifBlank { null }
            onDownloadRequested?.invoke(
                DownloadRequestPayload(
                    url = url,
                    suggestedFileName = suggested,
                    referer = referer,
                    userAgent = view.settings.userAgentString,
                    cookieHeader = cookie,
                ),
            )
        }
    }

    private fun resolveActiveUrl(view: WPEView, fallbackUrl: String?): String? {
        val viewUrl = view.url?.takeIf { it.isNotBlank() && it != "about:blank" }
        val fallback = fallbackUrl?.takeIf { it.isNotBlank() && it != "about:blank" }
        return viewUrl ?: fallback
    }
}
