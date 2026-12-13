package com.asmo.browser.engine

import android.graphics.Bitmap
import android.os.Build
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
    initialUrl: String = AppConfig.DEFAULT_HOMEPAGE_URL,
) {
    private val _state = MutableStateFlow(BrowserState(currentUrl = initialUrl))
    val state: StateFlow<BrowserState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var wpeView: WPEView? = null
    private var hasLoadedInitialPage = false
    // WKWebView initializes canGoBack/canGoForward to true until onTitleChanged fires.
    private var hasEngineNavigationState = false

    val attachedView: WPEView?
        get() = wpeView

    fun attach(view: WPEView) {
        if (wpeView === view) return

        wpeView = view
        hasEngineNavigationState = false
        // Allow YouTube mobile SPA playback initiated asynchronously after tapping a video card.
        view.settings.mediaPlaybackRequiresUserGesture = false
        applyDesktopUserAgent(view, _state.value.isDesktopMode)

        view.setWPEViewClient(
            object : WPEViewClient() {
                override fun onPageStarted(view: WPEView, url: String) {
                    val activeUrl = resolveActiveUrl(view, url)
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl ?: current.currentUrl,
                            isLoading = true,
                            progress = view.progress.coerceIn(0, 100),
                            canGoBack = if (hasEngineNavigationState) view.canGoBack() else false,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                        )
                    }
                }

                override fun onPageFinished(view: WPEView, url: String) {
                    (view as? AsmoWebView)?.onPageFinished()
                    val activeUrl = resolveActiveUrl(view, url)
                    _state.update { current ->
                        current.copy(
                            currentUrl = activeUrl ?: current.currentUrl,
                            isLoading = false,
                            progress = 100,
                            canGoBack = if (hasEngineNavigationState) view.canGoBack() else false,
                            canGoForward = if (hasEngineNavigationState) view.canGoForward() else false,
                        )
                    }
                }
            },
        )

        view.setWPEChromeClient(
            object : WPEChromeClient {
                override fun onProgressChanged(view: WPEView, progress: Int) {
                    val clamped = progress.coerceIn(0, 100)
                    _state.update { current ->
                        current.copy(
                            progress = clamped,
                            isLoading = clamped in 1..99,
                        )
                    }
                }

                override fun onReceivedTitle(view: WPEView, title: String) {
                    hasEngineNavigationState = true
                    val activeUrl = resolveActiveUrl(view, null)
                    _state.update { current ->
                        current.copy(
                            title = title,
                            currentUrl = activeUrl ?: current.currentUrl,
                            canGoBack = view.canGoBack(),
                            canGoForward = view.canGoForward(),
                        )
                    }
                }
            },
        )

        val urlToLoad = _state.value.currentUrl.ifBlank { AppConfig.DEFAULT_HOMEPAGE_URL }
        if (!hasLoadedInitialPage) {
            hasLoadedInitialPage = true
        }
        view.loadUrl(urlToLoad)
    }

    fun detach(view: WPEView) {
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
        _state.update { it.copy(currentUrl = url, isLoading = true, progress = 0) }
        wpeView?.loadUrl(url)
    }

    fun goBack(): Boolean {
        val view = wpeView ?: return false
        if (!_state.value.canGoBack || !view.canGoBack()) {
            return false
        }
        view.goBack()
        return true
    }

    fun goForward() {
        val view = wpeView ?: return
        if (_state.value.canGoForward && view.canGoForward()) {
            view.goForward()
        }
    }

    fun reload() {
        wpeView?.reload()
    }

    fun stopLoading() {
        wpeView?.stopLoading()
        _state.update { it.copy(isLoading = false) }
    }

    fun setDesktopMode(enabled: Boolean) {
        if (_state.value.isDesktopMode == enabled) return
        _state.update { it.copy(isDesktopMode = enabled) }
        val view = wpeView ?: return
        applyDesktopUserAgent(view, enabled)
        view.reload()
    }

    fun capturePreview(maxWidthPx: Int = 360, onCaptured: (Bitmap?) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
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

        try {
            PixelCopy.request(
                surfaceView,
                bitmap,
                { copyResult ->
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
            bitmap.recycle()
            onCaptured(null)
        }
    }

    fun destroy() {
        wpeView?.destroy()
        wpeView = null
    }

    private fun applyDesktopUserAgent(view: WPEView, desktop: Boolean) {
        view.settings.setUserAgentString(if (desktop) AppConfig.DESKTOP_USER_AGENT else null)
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
        if (viewUrl != null) return viewUrl
        return fallbackUrl?.takeIf { it.isNotBlank() && it != "about:blank" }
    }
}
