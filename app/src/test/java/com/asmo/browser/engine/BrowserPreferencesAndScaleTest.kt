package com.asmo.browser.engine

import com.asmo.browser.config.AppConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserPreferencesAndScaleTest {
    @Test
    fun `viewport mode defaults to SAFE_VIEWPORT and parses wire keys`() {
        assertEquals(BottomBarViewportMode.SAFE_VIEWPORT, BottomBarViewportMode.fromWireKey(null))
        assertEquals(BottomBarViewportMode.SAFE_VIEWPORT, BottomBarViewportMode.fromWireKey("invalid"))
        assertEquals(BottomBarViewportMode.SAFE_VIEWPORT, BottomBarViewportMode.fromWireKey("safe_viewport"))
        assertEquals(BottomBarViewportMode.FLOATING_OVERLAY, BottomBarViewportMode.fromWireKey("floating_overlay"))
    }

    @Test
    fun `page scale clamps cleanly between 50 and 200 in 10 percent steps`() {
        assertEquals(50, AppConfig.clampPageScalePercent(20))
        assertEquals(50, AppConfig.clampPageScalePercent(50))
        assertEquals(100, AppConfig.clampPageScalePercent(100))
        assertEquals(110, AppConfig.clampPageScalePercent(106))
        assertEquals(200, AppConfig.clampPageScalePercent(260))
    }

    @Test
    fun `page scale javascript builder resets at 100 and formats decimals`() {
        val defaultJs = WebPageJsScripts.buildPageScaleCall(100)
        assertTrue(defaultJs.contains("document.documentElement.style.zoom = ''"))

        val scaledJs = WebPageJsScripts.buildPageScaleCall(140)
        assertTrue(scaledJs.contains("document.documentElement.style.zoom = '1.4'"))

        val clampedLowJs = WebPageJsScripts.buildPageScaleCall(10)
        assertTrue(clampedLowJs.contains("document.documentElement.style.zoom = '0.5'"))
    }

    @Test
    fun `bookmark state matches loaded active tab url and stays false on home screen`() {
        val bookmark = BookmarkEntry(
            id = "b1",
            title = "GitHub",
            url = "https://github.com/uday-0/asmo",
            createdAtMs = 100L,
        )
        val homeTab = BrowserTab(id = "t1", isHomeScreen = true, url = "")
        val bookmarkedTab = BrowserTab(
            id = "t2",
            title = "GitHub",
            url = "https://github.com/uday-0/asmo",
            displayDomain = "github.com",
            isHomeScreen = false,
        )

        val baseState = BrowserWorkspaceState(
            profileTabs = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to listOf(homeTab, bookmarkedTab)),
            activeNormalTabIds = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to "t1"),
            preferences = BrowserPreferencesState(bookmarks = listOf(bookmark)),
        )

        assertFalse(baseState.isActiveTabBookmarked)

        val onBookmarkedState = baseState.copy(
            activeNormalTabIds = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to "t2"),
        )
        assertTrue(onBookmarkedState.isActiveTabBookmarked)
    }
}
