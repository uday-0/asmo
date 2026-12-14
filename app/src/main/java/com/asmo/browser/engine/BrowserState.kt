package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

enum class WebScrollDirection {
    NONE,
    DOWN,
    UP,
}

enum class WebBarSignal {
    NONE,
    COLLAPSE_SCROLL_DOWN,
    COLLAPSE_CONTENT_TAP,
    EXPAND_REACHED_TOP,
}

data class PageLoadError(
    val url: String,
    val title: String,
    val description: String,
    val statusCode: Int? = null,
)

data class BrowserState(
    val currentUrl: String = "",
    val title: String = "Home",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val pageScalePercent: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    val isHomeScreen: Boolean = true,
    val isAtTop: Boolean = true,
    val scrollY: Int = 0,
    val scrollDirection: WebScrollDirection = WebScrollDirection.NONE,
    val scrollEventSeq: Int = 0,
    val barSignal: WebBarSignal = WebBarSignal.NONE,
    val barSignalSeq: Int = 0,
    val blockedAdsCount: Int = 0,
    val loadError: PageLoadError? = null,
)
