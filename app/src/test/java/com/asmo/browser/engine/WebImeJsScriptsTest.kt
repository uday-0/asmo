package com.asmo.browser.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebImeJsScriptsTest {
    @Test
    fun `escapes quotes newlines and backslashes in JS string literals`() {
        val escaped = WebImeJsScripts.escapeJsString("hi \"world\"\nline\\2")
        assertEquals("\"hi \\\"world\\\"\\nline\\\\2\"", escaped)
    }

    @Test
    fun `builds replace composing and delete calls cleanly`() {
        val replaceCall = WebImeJsScripts.buildReplaceComposingCall(3, "hello", true)
        assertTrue(replaceCall.contains("__asmoReplaceComposing(3, \"hello\", true)"))

        val deleteCall = WebImeJsScripts.buildDeleteSurroundingCall(2, 1)
        assertTrue(deleteCall.contains("__asmoDeleteSurrounding(2, 1)"))
    }

    @Test
    fun `maps wire input categories accurately`() {
        assertEquals(WebInputCategory.PASSWORD, WebInputCategory.fromWire("password"))
        assertEquals(WebInputCategory.SEARCH, WebInputCategory.fromWire("search"))
        assertEquals(WebInputCategory.EMAIL, WebInputCategory.fromWire("email"))
        assertEquals(WebInputCategory.NUMBER, WebInputCategory.fromWire("number"))
        assertEquals(WebInputCategory.TEL, WebInputCategory.fromWire("tel"))
        assertEquals(WebInputCategory.URL, WebInputCategory.fromWire("url"))
        assertEquals(WebInputCategory.TEXT, WebInputCategory.fromWire("text"))
        assertEquals(WebInputCategory.NONE, WebInputCategory.fromWire("unknown"))
    }
}
