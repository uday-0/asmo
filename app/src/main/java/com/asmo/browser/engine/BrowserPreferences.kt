package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

enum class BottomBarViewportMode(
    val wireKey: String,
    val title: String,
    val description: String,
) {
    SAFE_VIEWPORT(
        wireKey = "safe_viewport",
        title = "Safe Viewport",
        description = "Sizes webpages above the bottom bar so site footers stay unobstructed.",
    ),
    FLOATING_OVERLAY(
        wireKey = "floating_overlay",
        title = "Floating Overlay",
        description = "Flows full-bleed webpages behind the frosted bottom capsule.",
    ),
    ;

    companion object {
        fun fromWireKey(key: String?): BottomBarViewportMode {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: SAFE_VIEWPORT
        }
    }
}

data class BookmarkEntry(
    val id: String,
    val title: String,
    val url: String,
    val createdAtMs: Long,
)

data class BrowserPreferencesState(
    val viewportMode: BottomBarViewportMode = BottomBarViewportMode.SAFE_VIEWPORT,
    val desktopDefaultScale: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    val bookmarks: List<BookmarkEntry> = emptyList(),
)
