package com.asmo.browser.engine

import com.asmo.browser.downloads.DownloadsRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStoreCodecTest {
    @Test
    fun `session serializer persists normal tabs per profile and excludes secret mode`() {
        val workProfile = BrowserProfile(
            id = "work",
            name = "Work",
            iconKey = ProfileIconKey.BRIEFCASE,
            accentTint = BrowserProfile.ACCENT_OPTIONS[1],
        )
        val workspace = BrowserWorkspaceState(
            profiles = listOf(BrowserProfile.DEFAULT_PROFILE, workProfile),
            activeProfileId = "work",
            isPrivateMode = true,
            profileTabs = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to listOf(
                    BrowserTab(
                        id = "n1",
                        title = "Home",
                        url = "",
                        isHomeScreen = true,
                        isPrivate = false,
                    ),
                    BrowserTab(
                        id = "n2",
                        title = "Amazon India",
                        url = "https://www.amazon.in/dp/B001",
                        isHomeScreen = false,
                        isDesktopMode = true,
                        pageScalePercent = 130,
                        isPrivate = false,
                    ),
                ),
                "work" to listOf(
                    BrowserTab(
                        id = "w1",
                        title = "GitHub",
                        url = "https://github.com/uday-0/asmo",
                        isHomeScreen = false,
                        isPrivate = false,
                    ),
                ),
            ),
            privateTabs = listOf(
                BrowserTab(
                    id = "sec1",
                    title = "Private Banking",
                    url = "https://bank.example.com",
                    isHomeScreen = false,
                    isPrivate = true,
                ),
            ),
            activeNormalTabIds = mapOf(
                BrowserProfile.DEFAULT_PROFILE_ID to "n2",
                "work" to "w1",
            ),
            activePrivateTabId = "sec1",
        )

        val encoded = SessionJsonCodec.serializeWorkspace(workspace)
        assertFalse(encoded.contains("Private Banking"))
        assertFalse(encoded.contains("bank.example.com"))

        val decoded = SessionJsonCodec.deserialize(
            rawJson = encoded,
            validProfileIds = setOf(BrowserProfile.DEFAULT_PROFILE_ID, "work"),
        )
        assertNotNull(decoded)
        assertEquals("work", decoded!!.activeProfileId)
        assertEquals(2, decoded.profileTabs[BrowserProfile.DEFAULT_PROFILE_ID]?.size)
        assertEquals("n2", decoded.activeNormalTabIds[BrowserProfile.DEFAULT_PROFILE_ID])
        val restoredAmazon = decoded.profileTabs[BrowserProfile.DEFAULT_PROFILE_ID]?.get(1)
        assertEquals("https://www.amazon.in/dp/B001", restoredAmazon?.url)
        assertTrue(restoredAmazon?.isDesktopMode == true)
        assertEquals(130, restoredAmazon?.pageScalePercent)
    }

    @Test
    fun `download url detector identifies direct file downloads without false positives`() {
        assertTrue(DownloadsRepository.looksLikeDownloadableFileUrl("https://example.com/spec/guide.pdf"))
        assertTrue(DownloadsRepository.looksLikeDownloadableFileUrl("https://github.com/uday-0/asmo/releases/download/v1/asmo.apk?raw=1"))
        assertTrue(DownloadsRepository.looksLikeDownloadableFileUrl("https://cdn.site.com/archive.zip"))

        assertFalse(DownloadsRepository.looksLikeDownloadableFileUrl("https://m.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(DownloadsRepository.looksLikeDownloadableFileUrl("https://www.amazon.in/s?k=headphones"))
        assertFalse(DownloadsRepository.looksLikeDownloadableFileUrl("https://www.reddit.com/r/androiddev/"))
    }
}
