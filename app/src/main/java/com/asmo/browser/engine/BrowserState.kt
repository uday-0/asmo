package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

data class BrowserState(
    val currentUrl: String = AppConfig.DEFAULT_HOMEPAGE_URL,
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
)
