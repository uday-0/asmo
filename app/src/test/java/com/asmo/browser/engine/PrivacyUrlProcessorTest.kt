package com.asmo.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyUrlProcessorTest {

    @Test
    fun `smart anti tracking strips tracking query parameters in standard and strict modes`() {
        val dirtyUrl = "https://example.com/article?id=42&utm_source=x&fbclid=abc123&spm=9.1#top"

        val off = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = dirtyUrl,
            httpsFirstMode = false,
            antiTrackingMode = SmartAntiTrackingMode.OFF,
        )
        assertEquals(dirtyUrl, off.url)
        assertEquals(0, off.strippedTrackingParamsCount)

        val standard = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = dirtyUrl,
            httpsFirstMode = false,
            antiTrackingMode = SmartAntiTrackingMode.STANDARD,
        )
        assertEquals("https://example.com/article?id=42&spm=9.1#top", standard.url)
        assertEquals(2, standard.strippedTrackingParamsCount)

        val strict = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = dirtyUrl,
            httpsFirstMode = false,
            antiTrackingMode = SmartAntiTrackingMode.STRICT,
        )
        assertEquals("https://example.com/article?id=42#top", strict.url)
        assertEquals(3, strict.strippedTrackingParamsCount)
    }

    @Test
    fun `https first upgrades remote http urls while skipping localhost and allowed hosts`() {
        val upgraded = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = "http://news.example.com/story?utm_medium=feed",
            httpsFirstMode = true,
            antiTrackingMode = SmartAntiTrackingMode.STANDARD,
        )
        assertTrue(upgraded.upgradedToHttps)
        assertEquals("https://news.example.com/story", upgraded.url)
        assertEquals("http://news.example.com/story?utm_medium=feed", upgraded.originalHttpUrl)
        assertEquals(1, upgraded.strippedTrackingParamsCount)

        val local = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = "http://192.168.1.50:8080/admin",
            httpsFirstMode = true,
        )
        assertFalse(local.upgradedToHttps)
        assertEquals("http://192.168.1.50:8080/admin", local.url)
        assertNull(local.originalHttpUrl)

        val allowed = PrivacyUrlProcessor.processNavigationUrl(
            rawUrl = "http://legacy.example.org/home",
            httpsFirstMode = true,
            allowedHttpHosts = setOf("legacy.example.org"),
        )
        assertFalse(allowed.upgradedToHttps)
        assertEquals("http://legacy.example.org/home", allowed.url)
    }

    @Test
    fun `detects external app uri schemes accurately`() {
        assertTrue(PrivacyUrlProcessor.isExternalAppUri("intent://open/#Intent;scheme=app;end"))
        assertTrue(PrivacyUrlProcessor.isExternalAppUri("market://details?id=com.example"))
        assertTrue(PrivacyUrlProcessor.isExternalAppUri("tel:+15551234567"))
        assertTrue(PrivacyUrlProcessor.isExternalAppUri("mailto:hello@example.com"))

        assertFalse(PrivacyUrlProcessor.isExternalAppUri("https://example.com"))
        assertFalse(PrivacyUrlProcessor.isExternalAppUri("http://localhost:3000"))
        assertFalse(PrivacyUrlProcessor.isExternalAppUri("about:blank"))
    }
}
