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
            desktopDefaultScale = loadDesktopDefaultScale(),
            bookmarks = loadBookmarks(),
        )
    }

    fun loadViewportMode(): BottomBarViewportMode {
        return BottomBarViewportMode.fromWireKey(prefs.getString(KEY_VIEWPORT_MODE, null))
    }

    fun saveViewportMode(mode: BottomBarViewportMode) {
        prefs.edit().putString(KEY_VIEWPORT_MODE, mode.wireKey).apply()
    }

    fun loadDesktopDefaultScale(): Int {
        val raw = prefs.getInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.DEFAULT_PAGE_SCALE_PERCENT)
        return AppConfig.clampPageScalePercent(raw)
    }

    fun saveDesktopDefaultScale(scalePercent: Int) {
        prefs.edit().putInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.clampPageScalePercent(scalePercent)).apply()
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
        const val KEY_DESKTOP_DEFAULT_SCALE = "desktop_default_scale"
        const val KEY_BOOKMARKS_JSON = "bookmarks_json"
    }
}
