package com.asmo.browser.config

object AppConfig {
    const val GITHUB_OWNER = "uday-0"
    const val GITHUB_REPO = "asmo"
    const val UPDATE_CHECK_INTERVAL_HOURS = 24L

    const val DEFAULT_HOMEPAGE_URL = "https://www.google.com"
    const val SEARCH_URL_PREFIX = "https://www.google.com/search?q="
    const val DESKTOP_USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.6 Safari/605.1.15"
    const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    const val UPDATE_CACHE_DIR = "updates"
    const val UPDATE_APK_FILE_NAME = "asmo-update.apk"

    const val DEFAULT_PAGE_SCALE_PERCENT = 100
    const val MIN_PAGE_SCALE_PERCENT = 50
    const val MAX_PAGE_SCALE_PERCENT = 200
    const val PAGE_SCALE_STEP_PERCENT = 10

    const val DEFAULT_TEXT_SIZE_PERCENT = 100
    const val MIN_TEXT_SIZE_PERCENT = 75
    const val MAX_TEXT_SIZE_PERCENT = 150
    const val TEXT_SIZE_STEP_PERCENT = 5

    const val DEFAULT_DARK_INTENSITY_PERCENT = 70
    const val MIN_DARK_INTENSITY_PERCENT = 0
    const val MAX_DARK_INTENSITY_PERCENT = 100

    const val DEFAULT_DARK_BRIGHTNESS_PERCENT = 90
    const val MIN_DARK_BRIGHTNESS_PERCENT = 60
    const val MAX_DARK_BRIGHTNESS_PERCENT = 100
    const val DARK_BRIGHTNESS_STEP_PERCENT = 5

    fun clampPageScalePercent(value: Int): Int {
        val stepped = ((value + (PAGE_SCALE_STEP_PERCENT / 2)) / PAGE_SCALE_STEP_PERCENT) * PAGE_SCALE_STEP_PERCENT
        return stepped.coerceIn(MIN_PAGE_SCALE_PERCENT, MAX_PAGE_SCALE_PERCENT)
    }

    fun clampTextSizePercent(value: Int): Int {
        val stepped = ((value + (TEXT_SIZE_STEP_PERCENT / 2)) / TEXT_SIZE_STEP_PERCENT) * TEXT_SIZE_STEP_PERCENT
        return stepped.coerceIn(MIN_TEXT_SIZE_PERCENT, MAX_TEXT_SIZE_PERCENT)
    }

    fun clampDarkIntensityPercent(value: Int): Int {
        return value.coerceIn(MIN_DARK_INTENSITY_PERCENT, MAX_DARK_INTENSITY_PERCENT)
    }

    fun clampDarkBrightnessPercent(value: Int): Int {
        return value.coerceIn(MIN_DARK_BRIGHTNESS_PERCENT, MAX_DARK_BRIGHTNESS_PERCENT)
    }
}
