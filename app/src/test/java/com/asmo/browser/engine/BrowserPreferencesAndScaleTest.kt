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

        assertEquals(60, AppConfig.clampDarkBrightnessPercent(20))
        assertEquals(90, AppConfig.clampDarkBrightnessPercent(90))
        assertEquals(100, AppConfig.clampDarkBrightnessPercent(140))

        assertEquals(0, AppConfig.clampDarkIntensityPercent(-10))
        assertEquals(70, AppConfig.clampDarkIntensityPercent(70))
        assertEquals(100, AppConfig.clampDarkIntensityPercent(150))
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
    fun `force dark mode script never inverts roots or media and tunes intensity & brightness`() {
        val disabledJs = WebPageJsScripts.buildWebsiteDarkModeCall(
            forceDarkEnabled = false,
            respectSiteDarkTheme = true,
            intensityPercent = 70,
            brightnessPercent = 90,
        )
        assertTrue(disabledJs.contains("st.remove()"))
        assertFalse(disabledJs.contains("createElement"))
        assertFalse(disabledJs.contains("invert("))
        assertFalse(disabledJs.contains("hue-rotate("))

        val softPalette = WebPageJsScripts.computeForceDarkPalette(0)
        val defaultPalette = WebPageJsScripts.computeForceDarkPalette(70)
        val amoledPalette = WebPageJsScripts.computeForceDarkPalette(100)
        assertEquals("#000000", amoledPalette.pageBgHex)
        assertTrue(softPalette.pageBgHex != amoledPalette.pageBgHex)
        assertTrue(defaultPalette.pageBgHex != amoledPalette.pageBgHex)

        val enabledJs = WebPageJsScripts.buildWebsiteDarkModeCall(
            forceDarkEnabled = true,
            respectSiteDarkTheme = true,
            intensityPercent = 100,
            brightnessPercent = 85,
        )
        assertFalse(enabledJs.contains("invert("))
        assertFalse(enabledJs.contains("hue-rotate("))
        assertTrue(enabledJs.contains("background-color: #000000"))
        assertTrue(enabledJs.contains("brightness(0.85)"))
        assertTrue(enabledJs.contains("img, picture, video, canvas, svg"))
    }

    @Test
    fun `find in page and long press js builders generate valid escaped invocations`() {
        val findJs = WebPageJsScripts.buildFindInPageCall("asmo's \"test\"", 2)
        assertTrue(findJs.contains("\"asmo's \\\"test\\\"\""))
        assertTrue(findJs.contains("data-asmo-find"))
        assertTrue(WebPageJsScripts.INSTALL_LONG_PRESS_LISTENER_JS.contains("__asmoLongPressInstalled"))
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
        assertEquals(FluidMotionStyle.BUBBLY, defaults.fluidMotionStyle)
        assertEquals(70, defaults.webDarkIntensityPercent)
        assertEquals(90, defaults.webDarkBrightnessPercent)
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
