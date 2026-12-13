package com.asmo.browser.engine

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
    val isHomeScreen: Boolean = true,
    val scrollDirection: WebScrollDirection = WebScrollDirection.NONE,
    val scrollEventSeq: Int = 0,
)
