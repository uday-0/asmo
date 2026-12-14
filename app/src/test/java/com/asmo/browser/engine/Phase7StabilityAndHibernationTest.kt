package com.asmo.browser.engine

import com.asmo.browser.ui.theme.LucentWindowBlurDefaults
import com.asmo.browser.video.VideoAssistantJsBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase7StabilityAndHibernationTest {

    @Test
    fun `boot crash breaker triggers recovery on two consecutive unclean startups`() {
        val firstBoot = BootCrashGuardLogic.evaluateStartup(previousCrashCount = 0)
        assertFalse(firstBoot.triggeredRecovery)
        assertEquals(1, firstBoot.nextCrashCount)

        val secondBoot = BootCrashGuardLogic.evaluateStartup(previousCrashCount = firstBoot.nextCrashCount)
        assertFalse(secondBoot.triggeredRecovery)
        assertEquals(2, secondBoot.nextCrashCount)

        val thirdBootAfterTwoCrashes = BootCrashGuardLogic.evaluateStartup(previousCrashCount = secondBoot.nextCrashCount)
        assertTrue(thirdBootAfterTwoCrashes.triggeredRecovery)
        assertEquals(1, thirdBootAfterTwoCrashes.nextCrashCount)
    }

    @Test
    fun `corrupted home shortcut payloads return null so store recovers cleanly to defaults`() {
        assertNull(HomeShortcutCodec.deserialize("{{not valid json"))
        assertNull(HomeShortcutCodec.deserialize("42"))
        assertNull(HomeShortcutCodec.deserialize("{\"unexpected\":\"object\"}"))

        val partialArray = HomeShortcutCodec.deserialize(
            """[{"url":""},{"id":"ok1","title":"","url":"https://www.wikipedia.org"}]""",
        )
        assertEquals(1, partialArray?.size)
        assertEquals("https://www.wikipedia.org", partialArray!![0].url)
        assertEquals("W", partialArray[0].monogram)
    }

    @Test
    fun `session store restores home tabs cleanly without requiring a web url`() {
        val state = BrowserWorkspaceState(
            activeProfileId = BrowserProfile.DEFAULT_PROFILE_ID,
            profileTabs = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to listOf(
                    BrowserTab(
                        id = "tab_home",
                        title = "Home",
                        url = "",
                        isHomeScreen = true,
                    ),
                    BrowserTab(
                        id = "tab_web",
                        title = "Kotlin",
                        url = "https://kotlinlang.org",
                        isHomeScreen = false,
                        isDesktopMode = true,
                        pageScalePercent = 120,
                    ),
                ),
            ),
            activeNormalTabIds = mapOf(BrowserProfile.DEFAULT_PROFILE_ID to "tab_home"),
        )

        val encoded = SessionJsonCodec.serializeWorkspace(state)
        val restored = SessionJsonCodec.deserialize(
            rawJson = encoded,
            validProfileIds = setOf(BrowserProfile.DEFAULT_PROFILE_ID),
        )
        assertEquals(2, restored?.profileTabs?.get(BrowserProfile.DEFAULT_PROFILE_ID)?.size)
        val homeRecord = restored!!.profileTabs[BrowserProfile.DEFAULT_PROFILE_ID]!![0]
        assertTrue(homeRecord.isHomeScreen)
        assertEquals("", homeRecord.url)
        assertEquals("Home", homeRecord.title)
        assertEquals("tab_home", restored.activeNormalTabIds[BrowserProfile.DEFAULT_PROFILE_ID])
    }

    @Test
    fun `hibernation pool limits live renderers and protects active and video tabs`() {
        assertEquals(1, TabHibernationPool.effectiveMaxWarmViews(TabHibernationPolicy.IMMEDIATE, batterySaverMode = false))
        assertEquals(1, TabHibernationPool.effectiveMaxWarmViews(TabHibernationPolicy.SMART, batterySaverMode = false))
        assertEquals(2, TabHibernationPool.effectiveMaxWarmViews(TabHibernationPolicy.KEEP_TWO, batterySaverMode = false))
        assertEquals(1, TabHibernationPool.effectiveMaxWarmViews(TabHibernationPolicy.KEEP_TWO, batterySaverMode = true))

        val evictSmart = TabHibernationPool.selectTabsToHibernate(
            mruOrder = listOf("t3", "t2", "t1"),
            warmTabIds = setOf("t1", "t2", "t3"),
            activeTabId = "t3",
            maxWarmViews = 1,
        )
        assertEquals(listOf("t1", "t2"), evictSmart.sorted())

        val evictKeepTwo = TabHibernationPool.selectTabsToHibernate(
            mruOrder = listOf("t3", "t2", "t1"),
            warmTabIds = setOf("t1", "t2", "t3"),
            activeTabId = "t3",
            maxWarmViews = 2,
        )
        assertEquals(listOf("t1"), evictKeepTwo)

        val protectedVideo = TabHibernationPool.selectTabsToHibernate(
            mruOrder = listOf("t3", "t2", "t1"),
            warmTabIds = setOf("t1", "t2", "t3"),
            activeTabId = "t3",
            protectedTabIds = setOf("t1"),
            maxWarmViews = 1,
        )
        assertEquals(listOf("t2"), protectedVideo)
    }

    @Test
    fun `hardware window blur respects intensity os toggle and battery saver`() {
        assertEquals(40, LucentWindowBlurDefaults.resolveBlurRadiusPx(LucentGlassIntensity.SUBTLE, true, false))
        assertEquals(68, LucentWindowBlurDefaults.resolveBlurRadiusPx(LucentGlassIntensity.BALANCED, true, false))
        assertEquals(96, LucentWindowBlurDefaults.resolveBlurRadiusPx(LucentGlassIntensity.VIVID, true, false))
        assertEquals(0, LucentWindowBlurDefaults.resolveBlurRadiusPx(LucentGlassIntensity.VIVID, false, false))
        assertEquals(0, LucentWindowBlurDefaults.resolveBlurRadiusPx(LucentGlassIntensity.BALANCED, true, true))

        assertEquals(20, LucentWindowBlurDefaults.resolveModalBlurBehindPx(true, false))
        assertEquals(0, LucentWindowBlurDefaults.resolveModalBlurBehindPx(false, false))
        assertEquals(0, LucentWindowBlurDefaults.resolveModalBlurBehindPx(true, true))

        assertEquals(0.44f, LucentWindowBlurDefaults.resolvedSurfaceAlpha(0.44f, 0.78f, hardwareBlurActive = true), 0.001f)
        assertEquals(0.78f, LucentWindowBlurDefaults.resolvedSurfaceAlpha(0.44f, 0.78f, hardwareBlurActive = false), 0.001f)
    }

    @Test
    fun `performance preferences defaults and js throttles stay lightweight`() {
        val defaults = BrowserPreferencesState()
        assertFalse(defaults.batterySaverMode)
        assertEquals(TabHibernationPolicy.SMART, defaults.tabHibernationPolicy)
        assertFalse(defaults.lightweightAdBlockMode)

        assertEquals(TabHibernationPolicy.IMMEDIATE, TabHibernationPolicy.fromWireKey("immediate"))
        assertEquals(TabHibernationPolicy.KEEP_TWO, TabHibernationPolicy.fromWireKey("keep_two"))
        assertEquals(TabHibernationPolicy.SMART, TabHibernationPolicy.fromWireKey("unknown"))

        assertTrue(WebScrollJsScripts.INSTALL_SCROLL_LISTENER_JS.contains("120"))
        assertTrue(WebScrollJsScripts.READ_SCROLL_STATE_CALL.contains("s.y"))
        assertTrue(VideoAssistantJsBridge.PAUSE_ALL_MEDIA_JS.contains(".pause()"))
    }
}
