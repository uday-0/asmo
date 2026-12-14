package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig

enum class BottomBarViewportMode(
    val wireKey: String,
    val title: String,
    val description: String,
) {
    SMART_FLOATING(
        wireKey = "smart_floating",
        title = "Smart Floating",
        description = "Full-screen webpages with automatic lifting for bottom site bars.",
    ),
    CROPPED_VIEWPORT(
        wireKey = "cropped_viewport",
        title = "Cropped Viewport",
        description = "Resizes webpages above the bottom bar height.",
    ),
    ;

    companion object {
        fun fromWireKey(key: String?): BottomBarViewportMode {
            val normalized = key?.trim()?.lowercase()
            return entries.firstOrNull { it.wireKey == normalized }
                ?: when (normalized) {
                    "safe_viewport" -> CROPPED_VIEWPORT
                    "floating_overlay" -> SMART_FLOATING
                    else -> SMART_FLOATING
                }
        }
    }
}

enum class SearchEngine(
    val wireKey: String,
    val label: String,
    val searchUrlPrefix: String,
) {
    GOOGLE(
        wireKey = "google",
        label = "Google",
        searchUrlPrefix = "https://www.google.com/search?q=",
    ),
    DUCKDUCKGO(
        wireKey = "duckduckgo",
        label = "DuckDuckGo",
        searchUrlPrefix = "https://duckduckgo.com/?q=",
    ),
    BRAVE(
        wireKey = "brave",
        label = "Brave",
        searchUrlPrefix = "https://search.brave.com/search?q=",
    ),
    ;

    companion object {
        fun fromWireKey(key: String?): SearchEngine {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: GOOGLE
        }
    }
}

enum class AppThemeMode(
    val wireKey: String,
    val label: String,
) {
    FOLLOW_SYSTEM("system", "Follow System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromWireKey(key: String?): AppThemeMode {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: FOLLOW_SYSTEM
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
    val viewportMode: BottomBarViewportMode = BottomBarViewportMode.SMART_FLOATING,
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val appThemeMode: AppThemeMode = AppThemeMode.FOLLOW_SYSTEM,
    val darkModeForWebsites: Boolean = false,
    val useWebsiteDarkTheme: Boolean = true,
    val webDarkBrightnessPercent: Int = AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT,
    val pageTextSizePercent: Int = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
    val desktopDefaultScale: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    val blockPopups: Boolean = true,
    val enableJavaScript: Boolean = true,
    val bookmarks: List<BookmarkEntry> = emptyList(),
)
