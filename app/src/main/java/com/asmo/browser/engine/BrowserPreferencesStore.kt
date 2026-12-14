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
            webDarkIntensityPercent = AppConfig.clampDarkIntensityPercent(
                prefs.getInt(KEY_WEB_DARK_INTENSITY, AppConfig.DEFAULT_DARK_INTENSITY_PERCENT),
            ),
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
            // Visuals & Motion
            homeGradientPreset = HomeGradientPreset.fromWireKey(prefs.getString(KEY_HOME_GRADIENT_PRESET, null)),
            lucentGlassIntensity = LucentGlassIntensity.fromWireKey(prefs.getString(KEY_GLASS_INTENSITY, null)),
            fluidMotionStyle = FluidMotionStyle.fromWireKey(prefs.getString(KEY_FLUID_MOTION_STYLE, null)),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true),
            floatingBarLiveBlur = prefs.getBoolean(KEY_FLOATING_BAR_LIVE_BLUR, false),
            lockSecretMode = prefs.getBoolean(KEY_LOCK_SECRET_MODE, false),
            autoLockSecretOnLeave = prefs.getBoolean(KEY_AUTO_LOCK_SECRET_ON_LEAVE, true),
            blockSecretScreenshots = prefs.getBoolean(KEY_BLOCK_SECRET_SCREENSHOTS, true),
            autoClearSecretOnClose = prefs.getBoolean(KEY_AUTO_CLEAR_SECRET_ON_CLOSE, false),
            smartAntiTrackingMode = SmartAntiTrackingMode.fromWireKey(
                prefs.getString(KEY_SMART_ANTI_TRACKING, null),
            ),
            httpsFirstMode = prefs.getBoolean(KEY_HTTPS_FIRST_MODE, true),
            gpcAndDntEnabled = prefs.getBoolean(KEY_GPC_AND_DNT, true),
            blockAutoRedirects = prefs.getBoolean(KEY_BLOCK_AUTO_REDIRECTS, true),
            askBeforeExternalApps = prefs.getBoolean(KEY_ASK_EXTERNAL_APPS, true),
            clearDataOnExit = prefs.getBoolean(KEY_CLEAR_DATA_ON_EXIT, false),
            privacyStats = loadPrivacyStats(),
            videoAssistantEnabled = prefs.getBoolean(KEY_VIDEO_ASSISTANT_ENABLED, true),
            batterySaverMode = prefs.getBoolean(KEY_BATTERY_SAVER_MODE, false),
            tabHibernationPolicy = TabHibernationPolicy.fromWireKey(
                prefs.getString(KEY_TAB_HIBERNATION_POLICY, null),
            ),
            lightweightAdBlockMode = prefs.getBoolean(KEY_LIGHTWEIGHT_ADBLOCK_MODE, false),
            skiaRendererMode = SkiaRendererMode.fromWireKey(
                prefs.getString(KEY_SKIA_RENDERER_MODE, null),
            ),
            highRefreshRateEnabled = prefs.getBoolean(KEY_HIGH_REFRESH_RATE, true),
            rawEngineMode = prefs.getBoolean(KEY_RAW_ENGINE_MODE, false),
        )
    }

    fun loadViewportMode(): BottomBarViewportMode =
        BottomBarViewportMode.fromWireKey(prefs.getString(KEY_VIEWPORT_MODE, null))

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

    fun saveWebDarkIntensityPercent(percent: Int) {
        prefs.edit().putInt(KEY_WEB_DARK_INTENSITY, AppConfig.clampDarkIntensityPercent(percent)).apply()
    }

    fun saveWebDarkBrightnessPercent(percent: Int) {
        prefs.edit().putInt(KEY_WEB_DARK_BRIGHTNESS, AppConfig.clampDarkBrightnessPercent(percent)).apply()
    }

    fun savePageTextSizePercent(percent: Int) {
        prefs.edit().putInt(KEY_PAGE_TEXT_SIZE, AppConfig.clampTextSizePercent(percent)).apply()
    }

    fun loadDesktopDefaultScale(): Int =
        AppConfig.clampPageScalePercent(
            prefs.getInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.DEFAULT_PAGE_SCALE_PERCENT),
        )

    fun saveDesktopDefaultScale(scalePercent: Int) {
        prefs.edit().putInt(KEY_DESKTOP_DEFAULT_SCALE, AppConfig.clampPageScalePercent(scalePercent)).apply()
    }

    fun saveBlockPopups(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_POPUPS, enabled).apply()
    }

    fun saveEnableJavaScript(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_JAVASCRIPT, enabled).apply()
    }

    fun saveHomeGradientPreset(preset: HomeGradientPreset) {
        prefs.edit().putString(KEY_HOME_GRADIENT_PRESET, preset.wireKey).apply()
    }

    fun saveLucentGlassIntensity(intensity: LucentGlassIntensity) {
        prefs.edit().putString(KEY_GLASS_INTENSITY, intensity.wireKey).apply()
    }

    fun saveFluidMotionStyle(style: FluidMotionStyle) {
        prefs.edit().putString(KEY_FLUID_MOTION_STYLE, style.wireKey).apply()
    }

    fun saveHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun saveFloatingBarLiveBlur(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLOATING_BAR_LIVE_BLUR, enabled).apply()
    }

    fun saveLockSecretMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_SECRET_MODE, enabled).apply()
    }

    fun saveAutoLockSecretOnLeave(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_LOCK_SECRET_ON_LEAVE, enabled).apply()
    }

    fun saveBlockSecretScreenshots(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_SECRET_SCREENSHOTS, enabled).apply()
    }

    fun saveAutoClearSecretOnClose(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CLEAR_SECRET_ON_CLOSE, enabled).apply()
    }

    fun saveSmartAntiTrackingMode(mode: SmartAntiTrackingMode) {
        prefs.edit().putString(KEY_SMART_ANTI_TRACKING, mode.wireKey).apply()
    }

    fun saveHttpsFirstMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HTTPS_FIRST_MODE, enabled).apply()
    }

    fun saveGpcAndDntEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GPC_AND_DNT, enabled).apply()
    }

    fun saveBlockAutoRedirects(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BLOCK_AUTO_REDIRECTS, enabled).apply()
    }

    fun saveAskBeforeExternalApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ASK_EXTERNAL_APPS, enabled).apply()
    }

    fun saveClearDataOnExit(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLEAR_DATA_ON_EXIT, enabled).apply()
    }

    fun saveVideoAssistantEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIDEO_ASSISTANT_ENABLED, enabled).apply()
    }

    fun saveBatterySaverMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BATTERY_SAVER_MODE, enabled).apply()
    }

    fun saveTabHibernationPolicy(policy: TabHibernationPolicy) {
        prefs.edit().putString(KEY_TAB_HIBERNATION_POLICY, policy.wireKey).apply()
    }

    fun saveLightweightAdBlockMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIGHTWEIGHT_ADBLOCK_MODE, enabled).apply()
    }

    fun saveSkiaRendererMode(mode: SkiaRendererMode) {
        prefs.edit().putString(KEY_SKIA_RENDERER_MODE, mode.wireKey).commit()
    }

    fun saveHighRefreshRateEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIGH_REFRESH_RATE, enabled).apply()
    }

    fun saveRawEngineMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RAW_ENGINE_MODE, enabled).apply()
    }

    fun incrementPrivacyCounters(
        trackersDelta: Long = 0L,
        popupsDelta: Long = 0L,
        httpsDelta: Long = 0L,
        adActivityDelta: Int = 0,
    ): PrivacyStatsState {
        val current = loadPrivacyStats()
        val totalBucketBump = trackersDelta.toInt() + popupsDelta.toInt() + httpsDelta.toInt() + adActivityDelta
        val today = currentEpochDay()
        val rawMap = loadDailyMap().toMutableMap()
        if (totalBucketBump > 0) {
            rawMap[today] = (rawMap[today] ?: 0) + totalBucketBump
        }
        val minKeepDay = today - 6L
        val trimmedMap = rawMap.filterKeys { it in minKeepDay..today }
        val nextBuckets = (0 until 7).map { offset ->
            trimmedMap[today - (6 - offset).toLong()] ?: 0
        }

        val updated = PrivacyStatsState(
            trackersStrippedCount = (current.trackersStrippedCount + trackersDelta).coerceAtLeast(0L),
            popupsBlockedCount = (current.popupsBlockedCount + popupsDelta).coerceAtLeast(0L),
            httpsUpgradesCount = (current.httpsUpgradesCount + httpsDelta).coerceAtLeast(0L),
            dailyEventBuckets = nextBuckets,
        )

        val bucketsJson = JSONObject().apply {
            trimmedMap.forEach { (day, count) -> put(day.toString(), count) }
        }

        prefs.edit()
            .putLong(KEY_STAT_TRACKERS_STRIPPED, updated.trackersStrippedCount)
            .putLong(KEY_STAT_POPUPS_BLOCKED, updated.popupsBlockedCount)
            .putLong(KEY_STAT_HTTPS_UPGRADES, updated.httpsUpgradesCount)
            .putString(KEY_STAT_DAILY_BUCKETS_JSON, bucketsJson.toString())
            .apply()
        return updated
    }

    fun resetPrivacyStats(): PrivacyStatsState {
        prefs.edit()
            .putLong(KEY_STAT_TRACKERS_STRIPPED, 0L)
            .putLong(KEY_STAT_POPUPS_BLOCKED, 0L)
            .putLong(KEY_STAT_HTTPS_UPGRADES, 0L)
            .putString(KEY_STAT_DAILY_BUCKETS_JSON, "{}")
            .apply()
        return PrivacyStatsState()
    }

    private fun loadPrivacyStats(): PrivacyStatsState {
        val today = currentEpochDay()
        val dailyMap = loadDailyMap()
        val buckets = (0 until 7).map { offset ->
            dailyMap[today - (6 - offset).toLong()] ?: 0
        }
        return PrivacyStatsState(
            trackersStrippedCount = prefs.getLong(KEY_STAT_TRACKERS_STRIPPED, 0L).coerceAtLeast(0L),
            popupsBlockedCount = prefs.getLong(KEY_STAT_POPUPS_BLOCKED, 0L).coerceAtLeast(0L),
            httpsUpgradesCount = prefs.getLong(KEY_STAT_HTTPS_UPGRADES, 0L).coerceAtLeast(0L),
            dailyEventBuckets = buckets,
        )
    }

    private fun loadDailyMap(): Map<Long, Int> {
        val raw = prefs.getString(KEY_STAT_DAILY_BUCKETS_JSON, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { key ->
                    val day = key.toLongOrNull() ?: return@forEach
                    val value = obj.optInt(key, 0).coerceAtLeast(0)
                    put(day, value)
                }
            }
        }.getOrDefault(emptyMap())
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

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    companion object {
        private const val PREFS_NAME = "asmo_browser_prefs"
        private const val KEY_VIEWPORT_MODE = "viewport_mode"
        private const val KEY_SEARCH_ENGINE = "search_engine"
        private const val KEY_APP_THEME_MODE = "app_theme_mode"
        private const val KEY_DARK_MODE_WEBSITES = "dark_mode_websites"
        private const val KEY_USE_WEBSITE_DARK_THEME = "use_website_dark_theme"
        private const val KEY_WEB_DARK_INTENSITY = "web_dark_intensity"
        private const val KEY_WEB_DARK_BRIGHTNESS = "web_dark_brightness"
        private const val KEY_PAGE_TEXT_SIZE = "page_text_size"
        private const val KEY_DESKTOP_DEFAULT_SCALE = "desktop_default_scale"
        private const val KEY_BLOCK_POPUPS = "block_popups"
        private const val KEY_ENABLE_JAVASCRIPT = "enable_javascript"
        private const val KEY_BOOKMARKS_JSON = "bookmarks_json"

        // Phase 5 Visuals & Motion
        private const val KEY_HOME_GRADIENT_PRESET = "home_gradient_preset"
        private const val KEY_GLASS_INTENSITY = "lucent_glass_intensity"
        private const val KEY_FLUID_MOTION_STYLE = "fluid_motion_style"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_FLOATING_BAR_LIVE_BLUR = "floating_bar_live_blur"

        // Phase 5 Secret Mode
        private const val KEY_LOCK_SECRET_MODE = "lock_secret_mode"
        private const val KEY_AUTO_LOCK_SECRET_ON_LEAVE = "auto_lock_secret_on_leave"
        private const val KEY_BLOCK_SECRET_SCREENSHOTS = "block_secret_screenshots"
        private const val KEY_AUTO_CLEAR_SECRET_ON_CLOSE = "auto_clear_secret_on_close"

        // Phase 5 Security & Privacy
        private const val KEY_SMART_ANTI_TRACKING = "smart_anti_tracking"
        private const val KEY_HTTPS_FIRST_MODE = "https_first_mode"
        private const val KEY_GPC_AND_DNT = "gpc_and_dnt_enabled"
        private const val KEY_BLOCK_AUTO_REDIRECTS = "block_auto_redirects"
        private const val KEY_ASK_EXTERNAL_APPS = "ask_before_external_apps"
        private const val KEY_CLEAR_DATA_ON_EXIT = "clear_data_on_exit"
        private const val KEY_STAT_TRACKERS_STRIPPED = "stat_trackers_stripped"
        private const val KEY_STAT_POPUPS_BLOCKED = "stat_popups_blocked"
        private const val KEY_STAT_HTTPS_UPGRADES = "stat_https_upgrades"
        private const val KEY_STAT_DAILY_BUCKETS_JSON = "stat_daily_buckets_json"

        // Phase 5 Useful Features
        private const val KEY_VIDEO_ASSISTANT_ENABLED = "video_assistant_enabled"

        // Phase 7 Performance & Battery
        private const val KEY_BATTERY_SAVER_MODE = "battery_saver_mode"
        private const val KEY_TAB_HIBERNATION_POLICY = "tab_hibernation_policy"
        private const val KEY_LIGHTWEIGHT_ADBLOCK_MODE = "lightweight_adblock_mode"

        // Phase 7B Skia, 120Hz & Raw Engine
        private const val KEY_SKIA_RENDERER_MODE = "skia_renderer_mode"
        private const val KEY_HIGH_REFRESH_RATE = "high_refresh_rate"
        private const val KEY_RAW_ENGINE_MODE = "raw_engine_mode"

        @JvmStatic
        fun readSkiaRendererModeBlocking(context: Context): SkiaRendererMode {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return SkiaRendererMode.fromWireKey(
                runCatching { sp.getString(KEY_SKIA_RENDERER_MODE, null) }.getOrNull(),
            )
        }
    }
}
