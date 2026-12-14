package com.asmo.browser.shield

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterRuleParserTest {

    @Test
    fun `parses network rules, exceptions, and domain options`() {
        val compiled = FilterRuleParser.parse(
            sequenceOf(
                "! Comment line",
                "[Adblock Plus 2.0]",
                "||doubleclick.net^",
                "||ads.example.com^${'$'}third-party,domain=news.com|~exempt.news.com",
                "@@||doubleclick.net^",
                "/pagead/js/adsbygoogle.js",
            ),
        )

        assertTrue(compiled.blockedDomains.contains("doubleclick.net"))
        assertTrue(compiled.exceptionDomains.contains("doubleclick.net"))
        assertEquals(4, compiled.networkRules.size)

        val scopedRule = compiled.networkRules.first { it.pattern == "ads.example.com" }
        assertTrue(scopedRule.includeDomains.contains("news.com"))
        assertTrue(scopedRule.excludeDomains.contains("exempt.news.com"))
        assertTrue(
            FilterRuleParser.domainMatches(
                "m.news.com",
                scopedRule.includeDomains,
                scopedRule.excludeDomains,
            ),
        )
        assertFalse(
            FilterRuleParser.domainMatches(
                "exempt.news.com",
                scopedRule.includeDomains,
                scopedRule.excludeDomains,
            ),
        )
    }

    @Test
    fun `parses generic cosmetic rules, domain rules, and cosmetic exceptions`() {
        val compiled = FilterRuleParser.parse(
            sequenceOf(
                "##.ad-banner",
                "#@#.ad-banner",
                "youtube.com,m.youtube.com##ytm-promoted-sparkles-web-renderer",
                "youtube.com#@#ytm-promoted-sparkles-web-renderer",
            ),
        )

        assertTrue(compiled.genericCosmeticSelectors.contains(".ad-banner"))
        assertTrue(compiled.cosmeticExceptions.contains(".ad-banner"))
        assertEquals(2, compiled.domainCosmeticRules.size)

        val ytRule = compiled.domainCosmeticRules.first { !it.isException }
        assertTrue(ytRule.includeDomains.contains("youtube.com"))
        assertTrue(ytRule.includeDomains.contains("m.youtube.com"))
        assertEquals("ytm-promoted-sparkles-web-renderer", ytRule.selector)
    }

    @Test
    fun `parses uBO scriptlets and scriptlet exceptions`() {
        val compiled = FilterRuleParser.parse(
            sequenceOf(
                "youtube.com##+js(json-prune, adPlacements playerAds)",
                "example.com##+js(set-constant, adsBlocked, true)",
                "example.com#@#+js(set-constant, adsBlocked, true)",
            ),
        )

        assertEquals(3, compiled.scriptletRules.size)
        val ytScriptlet = compiled.scriptletRules[0]
        assertEquals("json-prune", ytScriptlet.name)
        assertEquals(listOf("adPlacements playerAds"), ytScriptlet.args)
        assertFalse(ytScriptlet.isException)
        assertTrue(ytScriptlet.includeDomains.contains("youtube.com"))

        val excScriptlet = compiled.scriptletRules[2]
        assertTrue(excScriptlet.isException)
        assertEquals("set-constant", excScriptlet.name)
    }

    @Test
    fun `shield state normalizes host and detects paused subdomains`() {
        val state = ShieldState(
            enabled = true,
            pausedDomains = setOf("youtube.com"),
        )
        assertTrue(state.isDomainPaused("www.youtube.com"))
        assertTrue(state.isDomainPaused("m.youtube.com"))
        assertTrue(state.isDomainPaused("youtube.com"))
        assertFalse(state.isDomainPaused("google.com"))
    }
}
