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

enum class HomeGradientPreset(
    val wireKey: String,
    val label: String,
) {
    LUMINOUS_PASTEL("luminous_pastel", "Luminous Pastel"),
    MORNING_SKY("morning_sky", "Morning Sky"),
    PEACH_BLOSSOM("peach_blossom", "Peach Blossom"),
    PURE_FROST("pure_frost", "Pure Frost"),
    ;

    companion object {
        fun fromWireKey(key: String?): HomeGradientPreset {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: LUMINOUS_PASTEL
        }
    }
}

enum class LucentGlassIntensity(
    val wireKey: String,
    val label: String,
) {
    SUBTLE("subtle", "Subtle"),
    BALANCED("balanced", "Balanced"),
    VIVID("vivid", "Vivid"),
    ;

    companion object {
        fun fromWireKey(key: String?): LucentGlassIntensity {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: BALANCED
        }
    }
}

enum class FluidMotionStyle(
    val wireKey: String,
    val label: String,
) {
    BUBBLY("bubbly", "Bubbly"),
    CRISP("crisp", "Crisp"),
    REDUCED("reduced", "Reduced Motion"),
    ;

    companion object {
        fun fromWireKey(key: String?): FluidMotionStyle {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: BUBBLY
        }
    }
}

enum class SmartAntiTrackingMode(
    val wireKey: String,
    val label: String,
    val description: String,
) {
    OFF("off", "Off", "Allow standard URL query parameters and page analytics."),
    STANDARD("standard", "Standard (Default)", "Strips tracking parameters automatically from links."),
    STRICT("strict", "Strict", "Strips trackers and blocks script telemetry beacons."),
    ;

    companion object {
        fun fromWireKey(key: String?): SmartAntiTrackingMode {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: STANDARD
        }
    }
}

enum class TabHibernationPolicy(
    val wireKey: String,
    val label: String,
    val maxWarmViews: Int,
    val description: String,
) {
    IMMEDIATE(
        wireKey = "immediate",
        label = "Immediate",
        maxWarmViews = 1,
        description = "Destroy background tab renderers immediately upon switching (lowest RAM & battery).",
    ),
    SMART(
        wireKey = "smart",
        label = "Smart",
        maxWarmViews = 1,
        description = "Keep only 1 active tab live and hibernate background renderers cleanly.",
    ),
    KEEP_TWO(
        wireKey = "keep_two",
        label = "Keep 2 Warm",
        maxWarmViews = 2,
        description = "Keep up to 2 recent tabs warm in memory for instant back-and-forth switching.",
    ),
    ;

    companion object {
        fun fromWireKey(key: String?): TabHibernationPolicy {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: SMART
        }
    }
}

enum class SkiaRendererMode(
    val wireKey: String,
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    GPU_SINGLE_THREAD(
        wireKey = "gpu_single_thread",
        label = "GPU Single-Thread (Recommended)",
        shortLabel = "GPU 1-Thread",
        description = "Sets WEBKIT_SKIA_GPU_PAINTING_THREADS=0 to eliminate multi-threaded Skia GPU jank.",
    ),
    CPU_WORKERS(
        wireKey = "cpu_workers",
        label = "CPU Workers",
        shortLabel = "CPU Workers",
        description = "Sets WEBKIT_SKIA_ENABLE_CPU_RENDERING=1 to paint smoothly with CPU tile workers.",
    ),
    ENGINE_DEFAULT(
        wireKey = "engine_default",
        label = "Engine Default",
        shortLabel = "Default",
        description = "Leaves stock WPE WebKit 0.3.3 Skia threading environment variables unset.",
    ),
    ;

    companion object {
        fun fromWireKey(key: String?): SkiaRendererMode {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: GPU_SINGLE_THREAD
        }
    }
}

data class PrivacyStatsState(
    val trackersStrippedCount: Long = 0L,
    val popupsBlockedCount: Long = 0L,
    val httpsUpgradesCount: Long = 0L,
    val dailyEventBuckets: List<Int> = List(7) { 0 },
)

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
    val webDarkIntensityPercent: Int = AppConfig.DEFAULT_DARK_INTENSITY_PERCENT,
    val webDarkBrightnessPercent: Int = AppConfig.DEFAULT_DARK_BRIGHTNESS_PERCENT,
    val pageTextSizePercent: Int = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
    val desktopDefaultScale: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    val blockPopups: Boolean = true,
    val enableJavaScript: Boolean = true,
    val bookmarks: List<BookmarkEntry> = emptyList(),
    // Visuals & Motion
    val homeGradientPreset: HomeGradientPreset = HomeGradientPreset.LUMINOUS_PASTEL,
    val lucentGlassIntensity: LucentGlassIntensity = LucentGlassIntensity.BALANCED,
    val fluidMotionStyle: FluidMotionStyle = FluidMotionStyle.BUBBLY,
    val hapticsEnabled: Boolean = true,
    val floatingBarLiveBlur: Boolean = false,
    // Secret Mode
    val lockSecretMode: Boolean = false,
    val autoLockSecretOnLeave: Boolean = true,
    val blockSecretScreenshots: Boolean = true,
    val autoClearSecretOnClose: Boolean = false,
    // Security & Privacy Hub
    val smartAntiTrackingMode: SmartAntiTrackingMode = SmartAntiTrackingMode.STANDARD,
    val httpsFirstMode: Boolean = true,
    val gpcAndDntEnabled: Boolean = true,
    val blockAutoRedirects: Boolean = true,
    val askBeforeExternalApps: Boolean = true,
    val clearDataOnExit: Boolean = false,
    val privacyStats: PrivacyStatsState = PrivacyStatsState(),
    // Useful Features
    val videoAssistantEnabled: Boolean = true,
    // Performance & Battery
    val batterySaverMode: Boolean = false,
    val tabHibernationPolicy: TabHibernationPolicy = TabHibernationPolicy.SMART,
    val lightweightAdBlockMode: Boolean = false,
    val skiaRendererMode: SkiaRendererMode = SkiaRendererMode.GPU_SINGLE_THREAD,
    val highRefreshRateEnabled: Boolean = true,
    val rawEngineMode: Boolean = false,
)
