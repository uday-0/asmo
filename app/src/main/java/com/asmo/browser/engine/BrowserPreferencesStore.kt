package com.asmo.browser.engine

import android.content.Context
import com.asmo.browser.config.AppConfig
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

class BrowserPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(): BrowserPreferencesState {
        return BrowserPreferencesState(
            viewportMode = loadViewportMode(),
            searchEngine = SearchEngine.fromWireKey(prefs.getString(KEY_SEARCH_ENGINE, null)),
            appThemeMode = AppThemeMode.fromWireKey(prefs.getString(KEY_APP_THEME_MODE, null)),
            darkModeForWebsites = prefs.getBoolean(KEY_DARK_MODE_WEBSITES, false),
            useWebsiteDarkTheme = prefs.getBoolean(KEY_USE_WEBSITE_DARK_THEME, true),
            webDarkBrightnessPercent = AppConfig.clampDarkBrightnessPercent(
                prefs.getInt(KEY_WEB_DARK_BRIGHTNESS, AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT),
            ),
            pageTextSizePercent = AppConfig.clampTextSizePercent(
                prefs.getInt(KEY_PAGE_TEXT_SIZE, AppConfig.DEFAULT_TEXT_SIZE_PERCENT),
            ),
            desktopDefaultScale = loadDesktopDefaultScale(),
            blockPopups = prefs.getBoolean(KEY_BLOCK_POPUPS, true),
            enableJavaScript = prefs.getBoolean(KEY_ENABLE_JAVASCRIPT, true),
            bookmarks = loadBookmarks(),
        )
    }

    fun loadViewportMode(): BottomBarViewportMode {
        return BottomBarViewportMode.fromWireKey(prefs.getString(KEY_VIEWPORT_MODE, null))
    }

    fun saveViewportMode(mode: BottomBarViewportMode) {
        prefs.edit().putString(KEY_VIEWPORT_MODE, mode.wireKey).apply()
    }

    fun saveSearchEngine(engine: SearchEngine) {
        prefs.edit().putString(KEY_SEARCH_ENGINE, engine.wireKey).apply()
    }

    fun saveAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_APP_THEME_MODE, mode.wireKey).apply()
    }

    fun saveDarkModeForWebsites(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE_WEBSITES, enabled).apply()
    }

    fun saveUseWebsiteDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_WEBSITE_DARK_THEME, enabled).apply()
    }

    fun saveWebDarkBrightnessPercent(percent: Int) {
        prefs.edit().putInt(KEY_WEB_DARK_BRIGHTNESS, AppConfig.clampDarkBrightnessPercent(percent)).apply()
    }

    fun savePageTextSizePercent(percent: Int) {
        prefs.edit().putInt(KEY_PAGE_TEXT_SIZE, AppConfig.clampTextSizePercent(percent)).apply()
    }

    fun loadDesktopDefaultScale(): Int {
        val raw = prefs.getInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.DEFAULT_PAGE_SCALE_PERCENT)
        return AppConfig.clampPageScalePercent(raw)
    }

    fun saveDesktopDefaultScale(scalePercent: Int) {
        prefs.edit().putInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.clampPageScalePercent(scalePercent)).apply()
    }

    fun saveBlockPopups(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_POPUPS, enabled).apply()
    }

    fun saveEnableJavaScript(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_JAVASCRIPT, enabled).apply()
    }

    fun loadBookmarks(): List<BookmarkEntry> {
        val raw = prefs.getString(KEY_BOOKMARKS_JSON, null)
        if (raw.isNullOrBlank()) return emptyList()

        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url", "").trim()
                    if (url.isEmpty()) continue
                    val id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                    val title = obj.optString("title", "").ifBlank { UrlResolver.extractDisplayDomain(url) }
                    val createdAt = obj.optLong("createdAtMs", 0L)
                    add(
                        BookmarkEntry(
                            id = id,
                            title = title,
                            url = url,
                            createdAtMs = createdAt,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(bookmarks: List<BookmarkEntry>) {
        val array = JSONArray()
        bookmarks.forEach { bookmark ->
            array.put(
                JSONObject().apply {
                    put("id", bookmark.id)
                    put("title", bookmark.title)
                    put("url", bookmark.url)
                    put("createdAtMs", bookmark.createdAtMs)
                },
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS_JSON, array.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "asmo_browser_prefs"
        const val KEY_VIEWPORT_MODE = "viewport_mode"
        const val KEY_SEARCH_ENGINE = "search_engine"
        const val KEY_APP_THEME_MODE = "app_theme_mode"
        const val KEY_DARK_MODE_WEBSITES = "dark_mode_websites"
        const val KEY_USE_WEBSITE_DARK_THEME = "use_website_dark_theme"
        const val KEY_WEB_DARK_BRIGHTNESS = "web_dark_brightness"
        const val KEY_PAGE_TEXT_SIZE = "page_text_size"
        const val KEY_DESKTOP_DEFAULT_SCALE = "desktop_default_scale"
        const val KEY_BLOCK_POPUPS = "block_popups"
        const val KEY_ENABLE_JAVASCRIPT = "enable_javascript"
        const val KEY_BOOKMARKS_JSON = "bookmarks_json"
    }
}
