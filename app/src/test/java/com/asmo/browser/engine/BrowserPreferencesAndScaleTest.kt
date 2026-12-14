package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig
import com.asmo.browser.shield.ShieldState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserPreferencesAndScaleTest {
    @Test
    fun `viewport mode defaults to SMART_FLOATING and parses legacy or new wire keys`() {
        assertEquals(BottomBarViewportMode.SMART_FLOATING, BottomBarViewportMode.fromWireKey(null))
        assertEquals(BottomBarViewportMode.SMART_FLOATING, BottomBarViewportMode.fromWireKey("invalid"))
        assertEquals(BottomBarViewportMode.SMART_FLOATING, BottomBarViewportMode.fromWireKey("smart_floating"))
        assertEquals(BottomBarViewportMode.SMART_FLOATING, BottomBarViewportMode.fromWireKey("floating_overlay"))
        assertEquals(BottomBarViewportMode.CROPPED_VIEWPORT, BottomBarViewportMode.fromWireKey("cropped_viewport"))
        assertEquals(BottomBarViewportMode.CROPPED_VIEWPORT, BottomBarViewportMode.fromWireKey("safe_viewport"))
    }

    @Test
    fun `search engine and app theme defaults and wire key parsing`() {
        assertEquals(SearchEngine.GOOGLE, SearchEngine.fromWireKey(null))
        assertEquals(SearchEngine.DUCKDUCKGO, SearchEngine.fromWireKey("duckduckgo"))
        assertEquals(SearchEngine.BRAVE, SearchEngine.fromWireKey("brave"))

        assertEquals(AppThemeMode.FOLLOW_SYSTEM, AppThemeMode.fromWireKey(null))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromWireKey("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromWireKey("dark"))
    }

    @Test
    fun `page scale, text size, and dark brightness clamp cleanly`() {
        assertEquals(50, AppConfig.clampPageScalePercent(20))
        assertEquals(50, AppConfig.clampPageScalePercent(50))
        assertEquals(100, AppConfig.clampPageScalePercent(100))
        assertEquals(110, AppConfig.clampPageScalePercent(106))
        assertEquals(200, AppConfig.clampPageScalePercent(260))

        assertEquals(75, AppConfig.clampTextSizePercent(40))
        assertEquals(100, AppConfig.clampTextSizePercent(100))
        assertEquals(115, AppConfig.clampTextSizePercent(114))
        assertEquals(150, AppConfig.clampTextSizePercent(210))

        assertEquals(50, AppConfig.clampDarkBrightnessPercent(20))
        assertEquals(90, AppConfig.clampDarkBrightnessPercent(90))
        assertEquals(100, AppConfig.clampDarkBrightnessPercent(140))
    }

    @Test
    fun `page scale javascript builder resets at 100 and formats zoom and text size`() {
        val defaultJs = WebPageJsScripts.buildPageScaleCall(100, 100)
        assertTrue(defaultJs.contains("root.style.zoom = ''"))
        assertTrue(defaultJs.contains("root.style.textSizeAdjust = ''"))

        val scaledJs = WebPageJsScripts.buildPageScaleCall(140, 125)
        assertTrue(scaledJs.contains("root.style.zoom = '1.4'"))
        assertTrue(scaledJs.contains("root.style.textSizeAdjust = '125%'"))

        val clampedLowJs = WebPageJsScripts.buildPageScaleCall(10, 10)
        assertTrue(clampedLowJs.contains("root.style.zoom = '0.5'"))
        assertTrue(clampedLowJs.contains("root.style.textSizeAdjust = '75%'"))
    }

    @Test
    fun `dark mode script respects media elements and brightness`() {
        val disabledJs = WebPageJsScripts.buildWebsiteDarkModeCall(
            enabled = false,
            respectSiteDarkTheme = true,
            brightnessPercent = 90,
        )
        assertTrue(disabledJs.contains("if (!false)"))

        val enabledJs = WebPageJsScripts.buildWebsiteDarkModeCall(
            enabled = true,
            respectSiteDarkTheme = true,
            brightnessPercent = 85,
        )
        assertTrue(enabledJs.contains("brightness(0.85)"))
        assertTrue(enabledJs.contains("img, video, picture, canvas, svg"))
    }

    @Test
    fun `bookmark state and paused shield domain matching respect active tab`() {
        val bookmark = BookmarkEntry(
            id = "b1",
            title = "GitHub",
            url = "https://github.com/uday-0/asmo",
            createdAtMs = 100L,
        )
        val homeTab = BrowserTab(id = "t1", isHomeScreen = true, url = "")
        val loadedTab = BrowserTab(
            id = "t2",
            title = "GitHub",
            url = "https://github.com/uday-0/asmo",
            displayDomain = "github.com",
            isHomeScreen = false,
        )

        val baseState = BrowserWorkspaceState(
            profileTabs = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to listOf(homeTab, loadedTab)),
            activeNormalTabIds = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to "t1"),
            preferences = BrowserPreferencesState(bookmarks = listOf(bookmark)),
            shieldState = ShieldState(enabled = true, pausedDomains = setOf("github.com")),
        )

        assertFalse(baseState.isActiveTabBookmarked)
        assertFalse(baseState.isActiveSiteShieldPaused())

        val onLoadedState = baseState.copy(
            activeNormalTabIds = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to "t2"),
        )
        assertTrue(onLoadedState.isActiveTabBookmarked)
        assertTrue(onLoadedState.isActiveSiteShieldPaused())
    }

    @Test
    fun `phase 5 visual, secret mode, privacy and video assistant defaults match spec`() {
        val defaults = BrowserPreferencesState()
        assertEquals(HomeGradientPreset.LUMINOUS_PASTEL, defaults.homeGradientPreset)
        assertEquals(LucentGlassIntensity.BALANCED, defaults.lucentGlassIntensity)
        assertTrue(defaults.colorfulTabAccents)
        assertEquals(FluidMotionStyle.BUBBLY, defaults.fluidMotionStyle)
        assertTrue(defaults.hapticsEnabled)

        assertFalse(defaults.lockSecretMode)
        assertTrue(defaults.autoLockSecretOnLeave)
        assertTrue(defaults.blockSecretScreenshots)
        assertFalse(defaults.autoClearSecretOnClose)

        assertEquals(SmartAntiTrackingMode.STANDARD, defaults.smartAntiTrackingMode)
        assertTrue(defaults.httpsFirstMode)
        assertTrue(defaults.gpcAndDntEnabled)
        assertTrue(defaults.blockAutoRedirects)
        assertTrue(defaults.askBeforeExternalApps)
        assertFalse(defaults.clearDataOnExit)
        assertTrue(defaults.videoAssistantEnabled)

        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey("circle"))
        assertEquals(ProfileIconKey.BRIEFCASE, ProfileIconKey.fromWireKey("square"))
        assertEquals(ProfileIconKey.GRAD_CAP, ProfileIconKey.fromWireKey("ring"))
        assertEquals(ProfileIconKey.ROCKET, ProfileIconKey.fromWireKey("triangle"))
        assertEquals(ProfileIconKey.SPARKLES, ProfileIconKey.fromWireKey("hexagon"))
    }
}
