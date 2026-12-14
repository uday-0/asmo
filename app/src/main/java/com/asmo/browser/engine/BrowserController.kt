package com.asmo.browser.engine

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View
import android.view.ViewGroup
import com.asmo.browser.config.AppConfig
import com.asmo.browser.shield.AsmoShieldInjector
import com.asmo.browser.shield.ShieldRuleRepository
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.wpewebkit.wpeview.WPEChromeClient
import org.wpewebkit.wpeview.WPEView
import org.wpewebkit.wpeview.WPEViewClient

data class WebPageRuntimePolicy(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val viewportMode: BottomBarViewportMode = BottomBarViewportMode.SMART_FLOATING,
    val darkModeForWebsites: Boolean = false,
    val useWebsiteDarkTheme: Boolean = true,
    val webDarkBrightnessPercent: Int = AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT,
    val pageTextSizePercent: Int = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
    val blockPopups: Boolean = true,
    val enableJavaScript: Boolean = true,
    val footerLiftCssPx: Int = 82,
    val footerScrollPadCssPx: Int = 92,
)

class BrowserController(
    initialUrl: String = "",
    private val shieldRepository: ShieldRuleRepository? = null,
) {
    private val startsAtHome = initialUrl.isBlank()
    private val _state = MutableStateFlow(
        BrowserState(
            currentUrl = initialUrl,
            title = if (startsAtHome) "Home" else UrlResolver.extractDisplayDomain(initialUrl),
            isHomeScreen = startsAtHome,
        ),
    )
    val state: StateFlow<BrowserState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wpeView: WPEView? = null
    // WKWebView initializes canGoBack/canGoForward to true until onTitleChanged fires.
    private var hasEngineNavigationState = false
    private var isPreviewInFlight = false
    private var isBackdropStripInFlight = false
    private var navGeneration = 0
    private var isDestroyed = false
    private var runtimePolicy = WebPageRuntimePolicy()

    var onPageVisualReady: (() -> Unit)? = null
    var onBackdropSampleRequested: (() -> Unit)? = null
    var onShieldBlockedDelta: ((Long) -> Unit)? = null

    val attachedView: WPEView?
        get() = wpeView

    fun attach(view: WPEView) {
        if (isDestroyed || wpeView === view) return

        wpeView = view
        hasEngineNavigationState = false
        // Allow YouTube mobile SPA playback initiated asynchronously after tapping a video card.
        view.settings.mediaPlaybackRequiresUserGesture = false
        applyDesktopUserAgent(view, _state.value.isDesktopMode)

        (view as? AsmoWebView)?.let { asmoView ->
            asmoView.onScrollDirectionChanged = { direction ->
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen) {
                    _state.update { current ->
                        current.copy(
                            scrollDirection = direction,
                            scrollEventSeq = current.scrollEventSeq + 1,
                        )
                    }
                }
            }
            asmoView.onBackdropSampleTick = {
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen) {
                    onBackdropSampleRequested?.invoke()
                }
            }
            asmoView.onScrollIdle = {
                if (!isDestroyed && wpeView === view && !_state.value.isHomeScreen) {
                    pollBlockedAdsCount(view)
                    onBackdropSampleRequested?.invoke()
                    onPageVisualReady?.invoke()
                }
            }
        }

        view.setWPEViewClient(
            object : WPEViewClient() {
                override fun onPageStarted(view: WPEView, url: String) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    val activeUrl = resolveActiveUrl(view, url)
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl ?: current.currentUrl,
                            isLoading = true,
                            progress = view.progress.coerceIn(0, 100),
                            canGoBack = true,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                            scrollDirection = WebScrollDirection.UP,
                            scrollEventSeq = current.scrollEventSeq + 1,
                            blockedAdsCount = 0,
                        )
                    }
                    applyShieldRules(view, activeUrl)
                }

                override fun onPageFinished(view: WPEView, url: String) {
                    if (isDestroyed || wpeView !== view || _state.value.isHomeScreen) return
                    (view as? AsmoWebView)?.onPageFinished()
                    val activeUrl = resolveActiveUrl(view, url) ?: _state.value.currentUrl
                    applyVisualAndLayoutPolicies(view)
                    applyShieldRules(view, activeUrl)
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl.ifBlank { current.currentUrl },
                            isLoading = false,
                            progress = 100,
                            canGoBack = true,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                        )
                    }
                    val scheduledGen = navGeneration
                    mainHandler.postDelayed(
                        {
                            if (!isDestroyed &&
                                scheduledGen == navGeneration &&
                                wpeView === view &&
                                view.isAttachedToWindow &&
                                !_state.value.isHomeScreen
                            ) {
                                onBackdropSampleRequested?.invoke()
                                onPageVisualReady?.invoke()
                            }
                        },
                        160L,
                    )
                    mainHandler.postDelayed(
                        {
                            if (!isDestroyed &&
                                scheduledGen == navGeneration &&
                                wpeView === view &&
                                view.isAttachedToWindow &&
                                !_state.value.isHomeScreen
                            ) {
                                applyVisualAndLayoutPolicies(view)
                                applyShieldRules(view, _state.value.currentUrl)
                            }
                        },
                        480L,
                    )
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
        mainHandler.removeCallbacksAndMessages(null)
        (view as? AsmoWebView)?.let {
            it.onScrollDirectionChanged = null
            it.onBackdropSampleTick = null
            it.onScrollIdle = null
        }
        if (wpeView === view) {
            wpeView = null
        }
        runCatching { view.destroy() }
    }

    fun updateRuntimePolicy(
        policy: WebPageRuntimePolicy,
        reapplyShield: Boolean = false,
    ) {
        runtimePolicy = policy
        val view = wpeView ?: return
        if (isDestroyed || _state.value.isHomeScreen) return
        applyVisualAndLayoutPolicies(view)
        if (reapplyShield) {
            applyShieldRules(view, _state.value.currentUrl)
        }
    }

    fun updateFooterLift(barLiftCssPx: Int, scrollPadCssPx: Int) {
        runtimePolicy = runtimePolicy.copy(
            footerLiftCssPx = barLiftCssPx,
            footerScrollPadCssPx = scrollPadCssPx,
        )
        val view = wpeView ?: return
        if (isDestroyed || _state.value.isHomeScreen) return
        val script = if (runtimePolicy.viewportMode == BottomBarViewportMode.SMART_FLOATING) {
            WebPageJsScripts.buildSmartFooterLiftCall(barLiftCssPx, scrollPadCssPx)
        } else {
            WebPageJsScripts.CLEAR_SMART_FOOTER_LIFT_CALL
        }
        safeEvalJs(view, script)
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
        navGeneration++
        mainHandler.removeCallbacksAndMessages(null)
        (wpeView as? AsmoWebView)?.resetVisualZoom()
        _state.update { current ->
            current.copy(
                currentUrl = url,
                title = UrlResolver.extractDisplayDomain(url),
                isHomeScreen = false,
                isLoading = true,
                progress = 0,
                canGoBack = true,
                scrollDirection = WebScrollDirection.UP,
                scrollEventSeq = current.scrollEventSeq + 1,
                blockedAdsCount = 0,
            )
        }
        wpeView?.loadUrl(url)
    }

    fun goBack(): Boolean {
        if (_state.value.isHomeScreen) return false
        val view = wpeView
        if (view != null && hasEngineNavigationState && view.canGoBack()) {
            (view as? AsmoWebView)?.resetVisualZoom()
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
            view.goForward()
        }
    }

    fun reload() {
        if (_state.value.isHomeScreen) return
        wpeView?.reload()
    }

    fun stopLoading() {
        wpeView?.stopLoading()
        _state.update { it.copy(isLoading = false) }
    }

    fun returnToHomeScreen() {
        navGeneration++
        mainHandler.removeCallbacksAndMessages(null)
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
                scrollDirection = WebScrollDirection.NONE,
                scrollEventSeq = current.scrollEventSeq + 1,
                blockedAdsCount = 0,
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
                        onBackdropSampleRequested?.invoke()
                        onPageVisualReady?.invoke()
                    }
                },
                90L,
            )
        }
    }

    fun capturePreview(maxWidthPx: Int = 440, onCaptured: (Bitmap?) -> Unit) {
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

        val targetWidth = surfaceView.width.coerceAtMost(maxWidthPx).coerceAtLeast(1)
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

    fun captureBottomBackdropStrip(stripHeightPx: Int, onCaptured: (Bitmap?) -> Unit) {
        if (isDestroyed || _state.value.isHomeScreen || isBackdropStripInFlight) {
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

        val clampedStrip = stripHeightPx.coerceIn(16, surfaceView.height)
        val srcRect = Rect(
            0,
            (surfaceView.height - clampedStrip).coerceAtLeast(0),
            surfaceView.width,
            surfaceView.height,
        )
        val destWidth = surfaceView.width.coerceAtMost(240).coerceAtLeast(1)
        val destHeight = ((destWidth.toFloat() / surfaceView.width.toFloat()) * clampedStrip)
            .roundToInt()
            .coerceIn(16, 96)

        val bitmap = try {
            Bitmap.createBitmap(destWidth, destHeight, Bitmap.Config.ARGB_8888)
        } catch (_: Throwable) {
            onCaptured(null)
            return
        }

        val copyGen = navGeneration
        isBackdropStripInFlight = true
        try {
            PixelCopy.request(
                surfaceView,
                srcRect,
                bitmap,
                { copyResult ->
                    isBackdropStripInFlight = false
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
            isBackdropStripInFlight = false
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
        mainHandler.removeCallbacksAndMessages(null)
        onPageVisualReady = null
        onBackdropSampleRequested = null
        onShieldBlockedDelta = null
        (wpeView as? AsmoWebView)?.let {
            it.onScrollDirectionChanged = null
            it.onBackdropSampleTick = null
            it.onScrollIdle = null
        }
        runCatching { wpeView?.destroy() }
        wpeView = null
    }

    private fun applyDesktopUserAgent(view: WPEView, desktop: Boolean) {
        view.settings.setUserAgentString(if (desktop) AppConfig.DESKTOP_USER_AGENT else null)
    }

    private fun applyCurrentPageScale(view: WPEView) {
        safeEvalJs(
            view,
            WebPageJsScripts.buildPageScaleCall(
                scalePercent = _state.value.pageScalePercent,
                textSizePercent = runtimePolicy.pageTextSizePercent,
            ),
        )
    }

    private fun applyVisualAndLayoutPolicies(view: WPEView) {
        applyCurrentPageScale(view)
        safeEvalJs(view, WebPageJsScripts.buildJavaScriptRuntimePolicyCall(runtimePolicy.enableJavaScript))
        safeEvalJs(
            view,
            WebPageJsScripts.buildWebsiteDarkModeCall(
                enabled = runtimePolicy.darkModeForWebsites,
                respectSiteDarkTheme = runtimePolicy.useWebsiteDarkTheme,
                brightnessPercent = runtimePolicy.webDarkBrightnessPercent,
            ),
        )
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
        )
        safeEvalJs(view, script)
        pollBlockedAdsCount(view)
    }

    private fun pollBlockedAdsCount(view: WPEView) {
        safeEvalJs(view, AsmoShieldInjector.READ_BLOCKED_DELTA_JS) { raw ->
            val cleaned = raw?.trim()?.trim('"') ?: return@safeEvalJs
            val parts = cleaned.split(':')
            if (parts.size != 2) return@safeEvalJs
            val total = parts[0].toIntOrNull() ?: return@safeEvalJs
            val delta = parts[1].toLongOrNull() ?: 0L
            _state.update { it.copy(blockedAdsCount = total) }
            if (delta > 0L) {
                onShieldBlockedDelta?.invoke(delta)
            }
        }
    }

    private fun safeEvalJs(view: WPEView, script: String, callback: ((String?) -> Unit)? = null) {
        if (isDestroyed || wpeView !== view || !view.isAttachedToWindow) return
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

    private fun resolveActiveUrl(view: WPEView, fallbackUrl: String?): String? {
        val viewUrl = view.url?.takeIf { it.isNotBlank() && it != "about:blank" }
        val fallback = fallbackUrl?.takeIf { it.isNotBlank() && it != "about:blank" }
        return viewUrl ?: fallback
    }
}
