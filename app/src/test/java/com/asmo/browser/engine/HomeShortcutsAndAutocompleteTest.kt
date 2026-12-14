package com.asmo.browser.engine

import com.asmo.browser.history.HistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeShortcutsAndAutocompleteTest {

    @Test
    fun `default home shortcuts cover Google, Amazon India, and YouTube mobile`() {
        val defaults = HomeShortcutDefaults.LIST
        assertEquals(3, defaults.size)
        assertEquals("Google", defaults[0].title)
        assertEquals("https://www.google.com", defaults[0].url)
        assertEquals("Amazon", defaults[1].title)
        assertEquals("https://www.amazon.in", defaults[1].url)
        assertEquals("YouTube", defaults[2].title)
        assertEquals("https://m.youtube.com", defaults[2].url)
    }

    @Test
    fun `home shortcut codec adds normalizes removes restores and round-trips cleanly`() {
        val added = HomeShortcutCodec.addShortcut(
            existing = HomeShortcutDefaults.LIST,
            rawTitle = "Reddit",
            rawUrl = "reddit.com",
            idProvider = { "sc_reddit" },
        )
        assertNotNull(added)
        assertEquals(4, added!!.size)
        val reddit = added.last()
        assertEquals("sc_reddit", reddit.id)
        assertEquals("Reddit", reddit.title)
        assertEquals("https://reddit.com", reddit.url)
        assertEquals("R", reddit.monogram)

        val encoded = HomeShortcutCodec.serialize(added)
        val decoded = HomeShortcutCodec.deserialize(encoded)
        assertEquals(added, decoded)

        val removed = HomeShortcutCodec.removeShortcut(added, "sc_reddit")
        assertEquals(3, removed.size)
        assertFalse(removed.any { it.id == "sc_reddit" })

        assertEquals(HomeShortcutDefaults.LIST, HomeShortcutCodec.restoreDefaults())
        assertNull(HomeShortcutCodec.addShortcut(HomeShortcutDefaults.LIST, "Blank", "   "))
    }

    @Test
    fun `search suggestion parser supports Google DuckDuckGo and Brave payloads`() {
        val googlePayload = """["kotlin",["kotlin flows","kotlin compose","kotlin coroutines"]]"""
        assertEquals(
            listOf("kotlin flows", "kotlin compose", "kotlin coroutines"),
            SearchSuggestionParser.parseForEngine(SearchEngine.GOOGLE, googlePayload),
        )

        val ddgTuplePayload = """["android",["android studio","android jetpack"]]"""
        assertEquals(
            listOf("android studio", "android jetpack"),
            SearchSuggestionParser.parseForEngine(SearchEngine.DUCKDUCKGO, ddgTuplePayload),
        )

        val ddgObjectPayload = """[{"phrase":"wpe webkit"},{"phrase":"wpe android"}]"""
        assertEquals(
            listOf("wpe webkit", "wpe android"),
            SearchSuggestionParser.parseForEngine(SearchEngine.DUCKDUCKGO, ddgObjectPayload),
        )

        val bravePayload = """["asmo",["asmo browser","asmo apk"]]"""
        assertEquals(
            listOf("asmo browser", "asmo apk"),
            SearchSuggestionParser.parseForEngine(SearchEngine.BRAVE, bravePayload),
        )
    }

    @Test
    fun `autocomplete ranker merges local and remote sources and isolates Secret Mode`() {
        val bookmarks = listOf(
            BookmarkEntry(
                id = "b1",
                title = "Reddit Home",
                url = "https://www.reddit.com",
                createdAtMs = 1L,
            ),
        )
        val history = listOf(
            HistoryEntry(
                id = "h1",
                title = "Reddit Kotlin",
                url = "https://www.reddit.com/r/Kotlin",
                domain = "reddit.com",
                visitedAtMs = 2L,
            ),
        )
        val remote = listOf("reddit status", "reddit api")

        val normalSuggestions = AutocompleteRanker.mergeSuggestions(
            rawQuery = "reddit",
            searchEngine = SearchEngine.GOOGLE,
            isPrivateMode = false,
            bookmarks = bookmarks,
            history = history,
            remoteSuggestions = remote,
        )
        assertTrue(normalSuggestions.any { it.source == AutocompleteSource.BOOKMARK })
        assertTrue(normalSuggestions.any { it.source == AutocompleteSource.HISTORY })
        assertTrue(normalSuggestions.any { it.source == AutocompleteSource.SEARCH_SUGGESTION })
        assertEquals(AutocompleteSource.DIRECT_INPUT, normalSuggestions.last().source)

        val secretSuggestions = AutocompleteRanker.mergeSuggestions(
            rawQuery = "reddit",
            searchEngine = SearchEngine.GOOGLE,
            isPrivateMode = true,
            bookmarks = bookmarks,
            history = history,
            remoteSuggestions = remote,
        )
        assertTrue(secretSuggestions.any { it.source == AutocompleteSource.BOOKMARK })
        assertFalse(secretSuggestions.any { it.source == AutocompleteSource.HISTORY })
        assertFalse(secretSuggestions.any { it.source == AutocompleteSource.SEARCH_SUGGESTION })
        assertEquals(AutocompleteSource.DIRECT_INPUT, secretSuggestions.last().source)
    }

    @Test
    fun `clipboard paste action distinguishes URL vs search and ignores matching current URL`() {
        val urlClip = AutocompleteRanker.buildClipboardAction(
            rawClipboard = "https://github.com/uday-0/asmo",
            currentTabUrl = "https://www.google.com",
        )
        assertNotNull(urlClip)
        assertTrue(urlClip!!.isUrl)
        assertTrue(urlClip.label.startsWith("Paste & Go"))

        val queryClip = AutocompleteRanker.buildClipboardAction(
            rawClipboard = "jetpack compose pull to refresh",
            currentTabUrl = "https://www.google.com",
        )
        assertNotNull(queryClip)
        assertFalse(queryClip!!.isUrl)
        assertTrue(queryClip.label.startsWith("Paste & Search"))

        assertNull(
            AutocompleteRanker.buildClipboardAction(
                rawClipboard = "https://www.google.com",
                currentTabUrl = "https://www.google.com",
            ),
        )
    }

    @Test
    fun `long press payload parser handles links images linked-images and JSON-escaped strings`() {
        val linkOnly = WebPageJsScripts.parseLongPressPayload(
            """{"linkUrl":"https://example.com/article","imageUrl":"","linkText":"Read article"}""",
        )
        assertNotNull(linkOnly)
        assertEquals("https://example.com/article", linkOnly!!.linkUrl)
        assertNull(linkOnly.imageUrl)
        assertEquals("Read article", linkOnly.text)

        val imageOnly = WebPageJsScripts.parseLongPressPayload(
            """{"linkUrl":"","imageUrl":"https://cdn.example.com/hero.png","linkText":""}""",
        )
        assertNotNull(imageOnly)
        assertNull(imageOnly!!.linkUrl)
        assertEquals("https://cdn.example.com/hero.png", imageOnly.imageUrl)

        val escapedLinkedImage = WebPageJsScripts.parseLongPressPayload(
            """"{\"linkUrl\":\"https://reddit.com/r/android\",\"imageUrl\":\"https://i.redd.it/pic.jpg\",\"linkText\":\"Photo post\"}"""",
        )
        assertNotNull(escapedLinkedImage)
        assertEquals("https://reddit.com/r/android", escapedLinkedImage!!.linkUrl)
        assertEquals("https://i.redd.it/pic.jpg", escapedLinkedImage.imageUrl)
        assertEquals("Photo post", escapedLinkedImage.text)

        assertNull(WebPageJsScripts.parseLongPressPayload("null"))
        assertNull(WebPageJsScripts.parseLongPressPayload("""{"linkUrl":"","imageUrl":""}"""))
    }
}
