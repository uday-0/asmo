package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

enum class WebScrollDirection {
    NONE,
    DOWN,
    UP,
}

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
    val scrollDirection: WebScrollDirection = WebScrollDirection.NONE,
    val scrollEventSeq: Int = 0,
    val blockedAdsCount: Int = 0,
)
