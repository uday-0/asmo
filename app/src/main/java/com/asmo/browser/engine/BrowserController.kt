package com.asmo.browser.engine

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.ViewGroup
import com.asmo.browser.config.AppConfig
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.wpewebkit.wpeview.WPEChromeClient
import org.wpewebkit.wpeview.WPEView
import org.wpewebkit.wpeview.WPEViewClient

class BrowserController(
    initialUrl: String = "",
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

    var onPageVisualReady: (() -> Unit)? = null
    var onBackdropSampleRequested: (() -> Unit)? = null

    val attachedView: WPEView?
        get() = wpeView

    fun attach(view: WPEView) {
        if (wpeView === view) return

        wpeView = view
        hasEngineNavigationState = false
        // Allow YouTube mobile SPA playback initiated asynchronously after tapping a video card.
        view.settings.mediaPlaybackRequiresUserGesture = false
        applyDesktopUserAgent(view, _state.value.isDesktopMode)

        (view as? AsmoWebView)?.let { asmoView ->
            asmoView.onScrollDirectionChanged = { direction ->
                if (!_state.value.isHomeScreen) {
                    _state.update { current ->
                        current.copy(
                            scrollDirection = direction,
                            scrollEventSeq = current.scrollEventSeq + 1,
                        )
                    }
                }
            }
            asmoView.onBackdropSampleTick = {
                if (!_state.value.isHomeScreen) {
                    onBackdropSampleRequested?.invoke()
                }
            }
            asmoView.onScrollIdle = {
                if (!_state.value.isHomeScreen) {
                    onBackdropSampleRequested?.invoke()
                    onPageVisualReady?.invoke()
                }
            }
        }

        view.setWPEViewClient(
            object : WPEViewClient() {
                override fun onPageStarted(view: WPEView, url: String) {
                    if (_state.value.isHomeScreen) return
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
                        )
                    }
                }

                override fun onPageFinished(view: WPEView, url: String) {
                    if (_state.value.isHomeScreen) return
                    (view as? AsmoWebView)?.onPageFinished()
                    applyCurrentPageScale(view)
                    val activeUrl = resolveActiveUrl(view, url)
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl ?: current.currentUrl,
                            isLoading = false,
                            progress = 100,
                            canGoBack = true,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                        )
                    }
                    mainHandler.postDelayed(
                        {
                            if (!_state.value.isHomeScreen && wpeView === view) {
                                onBackdropSampleRequested?.invoke()
                                onPageVisualReady?.invoke()
                            }
                        },
                        160L,
                    )
                }
            },
        )

        view.setWPEChromeClient(
            object : WPEChromeClient {
                override fun onProgressChanged(view: WPEView, progress: Int) {
                    if (_state.value.isHomeScreen) return
                    val clamped = progress.coerceIn(0, 100)
                    _state.update { current ->
                        current.copy(
                            progress = clamped,
                            isLoading = clamped in 1..99,
                        )
                    }
                }

                override fun onReceivedTitle(view: WPEView, title: String) {
                    if (_state.value.isHomeScreen) return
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
        (view as? AsmoWebView)?.let {
            it.onScrollDirectionChanged = null
            it.onBackdropSampleTick = null
            it.onScrollIdle = null
        }
        if (wpeView === view) {
            wpeView = null
        }
        view.destroy()
    }

    fun loadInput(input: String) {
        val resolvedUrl = UrlResolver.resolve(input) ?: return
        loadUrl(resolvedUrl)
    }

    fun loadUrl(url: String) {
        val isBlank = url.isBlank() || url.equals("about:blank", ignoreCase = true)
        if (isBlank) {
            returnToHomeScreen()
            return
        }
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
        hasEngineNavigationState = false
        (wpeView as? AsmoWebView)?.resetVisualZoom()
        wpeView?.let { view ->
            view.stopLoading()
            view.loadUrl("about:blank")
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
        if (!_state.value.isHomeScreen) {
            applyCurrentPageScale(view)
            mainHandler.postDelayed(
                {
                    if (wpeView === view && !_state.value.isHomeScreen) {
                        onBackdropSampleRequested?.invoke()
                        onPageVisualReady?.invoke()
                    }
                },
                90L,
            )
        }
    }

    fun capturePreview(maxWidthPx: Int = 440, onCaptured: (Bitmap?) -> Unit) {
        if (_state.value.isHomeScreen || isPreviewInFlight) {
            onCaptured(null)
            return
        }
        val view = wpeView ?: run {
            onCaptured(null)
            return
        }
        val surfaceView = findSurfaceView(view) ?: run {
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

        isPreviewInFlight = true
        try {
            PixelCopy.request(
                surfaceView,
                bitmap,
                { copyResult ->
                    isPreviewInFlight = false
                    if (copyResult == PixelCopy.SUCCESS) {
                        onCaptured(bitmap)
                    } else {
                        bitmap.recycle()
                        onCaptured(null)
                    }
                },
                mainHandler,
            )
        } catch (_: Throwable) {
            isPreviewInFlight = false
            bitmap.recycle()
            onCaptured(null)
        }
    }

    fun captureBottomBackdropStrip(stripHeightPx: Int, onCaptured: (Bitmap?) -> Unit) {
        if (_state.value.isHomeScreen || isBackdropStripInFlight) {
            onCaptured(null)
            return
        }
        val view = wpeView ?: run {
            onCaptured(null)
            return
        }
        val surfaceView = findSurfaceView(view) ?: run {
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

        isBackdropStripInFlight = true
        try {
            PixelCopy.request(
                surfaceView,
                srcRect,
                bitmap,
                { copyResult ->
                    isBackdropStripInFlight = false
                    if (copyResult == PixelCopy.SUCCESS) {
                        onCaptured(bitmap)
                    } else {
                        bitmap.recycle()
                        onCaptured(null)
                    }
                },
                mainHandler,
            )
        } catch (_: Throwable) {
            isBackdropStripInFlight = false
            bitmap.recycle()
            onCaptured(null)
        }
    }

    fun destroy() {
        onPageVisualReady = null
        onBackdropSampleRequested = null
        (wpeView as? AsmoWebView)?.let {
            it.onScrollDirectionChanged = null
            it.onBackdropSampleTick = null
            it.onScrollIdle = null
        }
        wpeView?.destroy()
        wpeView = null
    }

    private fun applyDesktopUserAgent(view: WPEView, desktop: Boolean) {
        view.settings.setUserAgentString(if (desktop) AppConfig.DESKTOP_USER_AGENT else null)
    }

    private fun applyCurrentPageScale(view: WPEView) {
        view.evaluateJavascript(WebPageJsScripts.buildPageScaleCall(_state.value.pageScalePercent), null)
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
