package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.wpewebkit.wpeview.WPEChromeClient
import org.wpewebkit.wpeview.WPEView
import org.wpewebkit.wpeview.WPEViewClient

class BrowserController {
    private val _state = MutableStateFlow(BrowserState())
    val state: StateFlow<BrowserState> = _state.asStateFlow()

    private var wpeView: WPEView? = null
    private var hasLoadedInitialPage = false
    // WKWebView initializes canGoBack/canGoForward to true until onTitleChanged fires.
    private var hasEngineNavigationState = false

    fun attach(view: WPEView) {
        if (wpeView === view) return

        wpeView = view
        hasEngineNavigationState = false
        // Allow YouTube mobile SPA playback initiated asynchronously after tapping a video card.
        view.settings.mediaPlaybackRequiresUserGesture = false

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
                    view.evaluateJavascript(SEARCH_ENTER_FIX_JS, null)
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

        if (!hasLoadedInitialPage) {
            hasLoadedInitialPage = true
            view.loadUrl(AppConfig.DEFAULT_HOMEPAGE_URL)
        } else {
            val urlToRestore = _state.value.currentUrl.ifBlank { AppConfig.DEFAULT_HOMEPAGE_URL }
            view.loadUrl(urlToRestore)
        }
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
        val view = wpeView ?: return
        _state.update { it.copy(currentUrl = url, isLoading = true, progress = 0) }
        view.loadUrl(url)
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

    fun destroy() {
        wpeView?.destroy()
        wpeView = null
    }

    private fun resolveActiveUrl(view: WPEView, fallbackUrl: String?): String? {
        val viewUrl = view.url?.takeIf { it.isNotBlank() && it != "about:blank" }
        if (viewUrl != null) return viewUrl
        return fallbackUrl?.takeIf { it.isNotBlank() && it != "about:blank" }
    }

    private companion object {
        val SEARCH_ENTER_FIX_JS = """
            (function() {
              if (window.__asmoSearchEnterFixInstalled) return;
              window.__asmoSearchEnterFixInstalled = true;

              function isSearchInput(el) {
                if (!el || el.nodeType !== 1) return false;
                var form = el.form || (typeof el.closest === 'function' ? el.closest('form') : null);
                if (!form) return false;
                if (el.matches('textarea[name="q"], input[name="q"], input[type="search"], input[name="search_query"]')) {
                  return true;
                }
                if (el.tagName === 'TEXTAREA') {
                  var rowsAttr = el.getAttribute('rows');
                  var enterHint = (el.getAttribute('enterkeyhint') || '').toLowerCase();
                  var role = (el.getAttribute('role') || '').toLowerCase();
                  if (rowsAttr === '1' || el.rows === 1 || enterHint === 'search' || role === 'searchbox') {
                    return true;
                  }
                }
                return false;
              }

              function submitParentForm(el) {
                var form = el.form || (typeof el.closest === 'function' ? el.closest('form') : null);
                if (!form) return;
                try {
                  if (typeof form.requestSubmit === 'function') {
                    form.requestSubmit();
                    return;
                  }
                } catch (_e) {}
                form.submit();
              }

              var lastSubmitTs = 0;
              function triggerSubmitOnce(el) {
                var now = Date.now();
                if (now - lastSubmitTs < 150) return;
                lastSubmitTs = now;
                submitParentForm(el);
              }

              document.addEventListener('keydown', function(event) {
                if (event.key !== 'Enter' || event.shiftKey || event.isComposing) return;
                var target = event.target;
                if (!isSearchInput(target)) return;
                event.preventDefault();
                triggerSubmitOnce(target);
              }, true);

              // WPEView forwards Enter via InputMethodContext.setContent("\n"), which can bypass keydown.
              document.addEventListener('beforeinput', function(event) {
                var target = event.target;
                if (!isSearchInput(target)) return;
                if (event.inputType === 'insertLineBreak' ||
                    (event.inputType === 'insertText' && (event.data === '\n' || event.data === '\r'))) {
                  event.preventDefault();
                  triggerSubmitOnce(target);
                }
              }, true);

              document.addEventListener('input', function(event) {
                var target = event.target;
                if (!isSearchInput(target)) return;
                if (typeof target.value === 'string' && /[\r\n]/.test(target.value)) {
                  target.value = target.value.replace(/[\r\n]+/g, '');
                  triggerSubmitOnce(target);
                }
              }, true);
            })();
        """.trimIndent()
    }
}
