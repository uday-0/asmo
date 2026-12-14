package com.asmo.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlResolverTest {
    @Test
    fun `blank input returns null`() {
        assertNull(UrlResolver.resolve("   "))
    }

    @Test
    fun `preserves explicit http and https schemes`() {
        assertEquals("https://example.com/path?q=1", UrlResolver.resolve("https://example.com/path?q=1"))
        assertEquals("http://localhost:8080", UrlResolver.resolve("http://localhost:8080"))
    }

    @Test
    fun `prepends https to domains and hosts without scheme`() {
        assertEquals("https://example.com", UrlResolver.resolve("example.com"))
        assertEquals("https://github.com/uday-0/asmo", UrlResolver.resolve("github.com/uday-0/asmo"))
        assertEquals("https://localhost:3000/app", UrlResolver.resolve("localhost:3000/app"))
        assertEquals("https://192.168.1.1:8080", UrlResolver.resolve("192.168.1.1:8080"))
    }

    @Test
    fun `routes search queries and non-url terms to selected search engine`() {
        assertEquals(
            "https://www.google.com/search?q=wpe+webkit+android",
            UrlResolver.resolve("wpe webkit android"),
        )
        assertEquals(
            "https://www.google.com/search?q=site%3Agithub.com",
            UrlResolver.resolve("site:github.com", SearchEngine.GOOGLE),
        )
        assertEquals(
            "https://duckduckgo.com/?q=wpe+webkit+android",
            UrlResolver.resolve("wpe webkit android", SearchEngine.DUCKDUCKGO),
        )
        assertEquals(
            "https://search.brave.com/search?q=wpe+webkit+android",
            UrlResolver.resolve("wpe webkit android", SearchEngine.BRAVE),
        )
    }

    @Test
    fun `extracts clean display domain and raw host`() {
        assertEquals("google.com", UrlResolver.extractDisplayDomain("https://www.google.com/search?q=test"))
        assertEquals("www.google.com", UrlResolver.extractRawHost("https://www.google.com/search?q=test"))
        assertEquals("github.com", UrlResolver.extractDisplayDomain("https://github.com/uday-0/asmo"))
        assertEquals("m.youtube.com", UrlResolver.extractDisplayDomain("https://m.youtube.com/watch?v=123"))
        assertEquals("m.youtube.com", UrlResolver.extractRawHost("https://m.youtube.com/watch?v=123"))
        assertEquals("New Tab", UrlResolver.extractDisplayDomain(""))
        assertEquals("New Tab", UrlResolver.extractDisplayDomain("about:blank"))
        assertNull(UrlResolver.extractRawHost("about:blank"))
    }
}
