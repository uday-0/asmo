package com.asmo.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserTabStateTest {
    @Test
    fun `profile icon wire keys resolve cleanly including legacy migration`() {
        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey("circle"))
        assertEquals(ProfileIconKey.GLOBE, ProfileIconKey.fromWireKey("DIAMOND"))
        assertEquals(ProfileIconKey.STAR, ProfileIconKey.fromWireKey("orbit"))
        assertEquals(ProfileIconKey.SPARKLES, ProfileIconKey.fromWireKey("hexagon"))
        assertEquals(ProfileIconKey.BRIEFCASE, ProfileIconKey.fromWireKey("briefcase"))
        assertEquals(ProfileIconKey.CODE, ProfileIconKey.fromWireKey("code"))
        assertEquals(ProfileIconKey.GRAD_CAP, ProfileIconKey.fromWireKey("grad_cap"))
        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey("unknown_icon"))
        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey(null))
        assertEquals(10, ProfileIconKey.entries.size)
    }

    @Test
    fun `new tabs default to home screen state and workspace partitions spaces`() {
        val homeTab = BrowserTab(id = "home1")
        assertTrue(homeTab.isHomeScreen)
        assertEquals("", homeTab.url)
        assertEquals("Home", homeTab.title)
        assertEquals("Search or enter URL", homeTab.displayDomain)

        val loadedTab = BrowserTab(
            id = "p2",
            title = "GitHub",
            url = "https://github.com",
            displayDomain = "github.com",
            isHomeScreen = false,
        )
        val workTab = BrowserTab(
            id = "w1",
            title = "Docs",
            url = "https://developer.android.com",
            displayDomain = "developer.android.com",
            isHomeScreen = false,
        )
        val privateTab = BrowserTab(
            id = "priv1",
            title = "Secret",
            url = "https://duckduckgo.com",
            displayDomain = "duckduckgo.com",
            isPrivate = true,
            isHomeScreen = false,
        )

        val workProfile = BrowserProfile(
            id = "work",
            name = "Work",
            iconKey = ProfileIconKey.BRIEFCASE,
            accentTint = 0xFF5E5CE6L,
        )

        val normalState = BrowserWorkspaceState(
            profiles = listOf(BrowserProfile.DEFAULT_PROFILE, workProfile),
            activeProfileId = BrowserProfile.DEFAULT_PROFILE_ID,
            isPrivateMode = false,
            profileTabs = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to listOf(homeTab, loadedTab),
                "work" to listOf(workTab),
            ),
            privateTabs = listOf(privateTab),
            activeNormalTabIds = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to "p2",
                "work" to "w1",
            ),
            activePrivateTabId = "priv1",
        )

        assertFalse(normalState.isPrivateMode)
        assertEquals(2, normalState.currentSpaceTabs.size)
        assertEquals("p2", normalState.activeTabId)
        assertEquals(1, normalState.activeTabIndex)
        assertEquals(2, normalState.activeProfileTabCount)
        assertEquals(1, normalState.privateTabCount)

        val privateState = normalState.copy(isPrivateMode = true)
        assertTrue(privateState.isPrivateMode)
        assertEquals(1, privateState.currentSpaceTabs.size)
        assertEquals("priv1", privateState.activeTabId)
        assertEquals(0, privateState.activeTabIndex)
        assertEquals(2, privateState.activeProfileTabCount)

        val emptyPrivateState = privateState.copy(privateTabs = emptyList(), activePrivateTabId = null)
        assertNull(emptyPrivateState.activeTab)
        assertEquals(-1, emptyPrivateState.activeTabIndex)
    }
}
