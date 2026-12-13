package com.asmo.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserTabStateTest {
    @Test
    fun `profile icon wire key resolves case insensitively with safe fallback`() {
        assertEquals(ProfileIconKey.BRIEFCASE, ProfileIconKey.fromWireKey("briefcase"))
        assertEquals(ProfileIconKey.CODE, ProfileIconKey.fromWireKey("CODE"))
        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey("unknown_icon"))
        assertEquals(ProfileIconKey.PERSON, ProfileIconKey.fromWireKey(null))
    }

    @Test
    fun `workspace state partitions normal profile tabs and private tabs`() {
        val personalTab1 = BrowserTab(id = "p1", title = "Google", url = "https://www.google.com")
        val personalTab2 = BrowserTab(id = "p2", title = "GitHub", url = "https://github.com")
        val workTab = BrowserTab(id = "w1", title = "Docs", url = "https://developer.android.com")
        val privateTab = BrowserTab(id = "priv1", title = "Secret", url = "https://duckduckgo.com", isPrivate = true)

        val workProfile = BrowserProfile(
            id = "work",
            name = "Work",
            iconKey = ProfileIconKey.BRIEFCASE,
            accentTint = 0xFF5856D6L,
        )

        val normalState = BrowserWorkspaceState(
            profiles = listOf(BrowserProfile.DEFAULT_PROFILE, workProfile),
            activeProfileId = BrowserProfile.DEFAULT_PROFILE_ID,
            isPrivateMode = false,
            profileTabs = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to listOf(personalTab1, personalTab2),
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
