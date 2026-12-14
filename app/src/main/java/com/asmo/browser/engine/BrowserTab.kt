package com.asmo.browser.engine

import android.graphics.Bitmap
import com.asmo.browser.config.AppConfig
import com.asmo.browser.shield.ShieldState

data class BrowserTab(
    val id: String,
    val title: String = "Home",
    val url: String = "",
    val displayDomain: String = "Search or enter URL",
    val loadingProgress: Float = 0f,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val pageScalePercent: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    val previewBitmap: Bitmap? = null,
    val isPrivate: Boolean = false,
    val isHomeScreen: Boolean = true,
    val isAtTop: Boolean = true,
    val savedScrollY: Int = 0,
    val scrollDirection: WebScrollDirection = WebScrollDirection.NONE,
    val scrollEventSeq: Int = 0,
    val barSignal: WebBarSignal = WebBarSignal.NONE,
    val barSignalSeq: Int = 0,
    val blockedAdsCount: Int = 0,
    val loadError: PageLoadError? = null,
)

data class BrowserWorkspaceState(
    val profiles: List<BrowserProfile> = listOf(BrowserProfile.DEFAULT_PROFILE),
    val activeProfileId: String = BrowserProfile.DEFAULT_PROFILE_ID,
    val isPrivateMode: Boolean = false,
    val profileTabs: Map<String, List<BrowserTab>> = emptyMap(),
    val privateTabs: List<BrowserTab> = emptyList(),
    val activeNormalTabIds: Map<String, String> = emptyMap(),
    val activePrivateTabId: String? = null,
    val isSecretLocked: Boolean = false,
    val preferences: BrowserPreferencesState = BrowserPreferencesState(),
    val homeShortcuts: List<HomeShortcut> = HomeShortcutDefaults.LIST,
    val shieldState: ShieldState = ShieldState(),
) {
    val activeProfile: BrowserProfile
        get() = profiles.firstOrNull { it.id == activeProfileId }
            ?: profiles.firstOrNull()
            ?: BrowserProfile.DEFAULT_PROFILE

    val currentSpaceTabs: List<BrowserTab>
        get() = if (isPrivateMode) {
            privateTabs
        } else {
            profileTabs[activeProfileId].orEmpty()
        }

    val activeTabId: String?
        get() = if (isPrivateMode) {
            activePrivateTabId ?: privateTabs.firstOrNull()?.id
        } else {
            activeNormalTabIds[activeProfileId] ?: profileTabs[activeProfileId]?.firstOrNull()?.id
        }

    val activeTab: BrowserTab?
        get() {
            val targetId = activeTabId ?: return null
            return currentSpaceTabs.firstOrNull { it.id == targetId }
        }

    val activeTabIndex: Int
        get() {
            val targetId = activeTabId ?: return -1
            return currentSpaceTabs.indexOfFirst { it.id == targetId }
        }

    val activeProfileTabCount: Int
        get() = profileTabs[activeProfileId].orEmpty().size

    val privateTabCount: Int
        get() = privateTabs.size

    val isActiveTabBookmarked: Boolean
        get() {
            val tab = activeTab ?: return false
            if (tab.isHomeScreen || tab.url.isBlank()) return false
            return preferences.bookmarks.any { it.url == tab.url }
        }

    fun isActiveSiteShieldPaused(): Boolean {
        val tab = activeTab ?: return false
        if (tab.isHomeScreen || tab.url.isBlank()) return false
        val host = UrlResolver.extractRawHost(tab.url)
        return shieldState.isDomainPaused(host)
    }
}
