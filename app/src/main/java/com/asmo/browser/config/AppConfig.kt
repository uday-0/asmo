package com.asmo.browser.config

object AppConfig {
    const val GITHUB_OWNER = "uday-0"
    const val GITHUB_REPO = "asmo"
    const val UPDATE_CHECK_INTERVAL_HOURS = 24L

    const val DEFAULT_HOMEPAGE_URL = "https://www.google.com"
    const val SEARCH_URL_PREFIX = "https://www.google.com/search?q="
    const val GITHUB_LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    const val UPDATE_CACHE_DIR = "updates"
    const val UPDATE_APK_FILE_NAME = "asmo-update.apk"
}
