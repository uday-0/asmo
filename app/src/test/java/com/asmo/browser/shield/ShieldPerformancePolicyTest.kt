package com.asmo.browser.shield

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShieldPerformancePolicyTest {

    private fun sampleFilterSet(): CompiledFilterSet {
        return FilterRuleParser.parse(
            sequenceOf(
                "||doubleclick.net^",
                "||googlesyndication.com^",
                "||youtube.com/youtubei/v1/player/ad_break",
                "/pagead/js/adsbygoogle.js",
                "##.adsbygoogle",
                "##div:has(.promotedlink)",
                "##[data-ad*='sponsored']",
                "##*",
                "reddit.com##shreddit-ad-post",
                "m.youtube.com##ytm-promoted-sparkles-web-renderer",
                "youtube.com,m.youtube.com##+js(json-prune, playerAds adPlacements adSlots)",
                "reddit.com##+js(no-window-open)",
            ),
        )
    }

    @Test
    fun `reddit host policy excludes youtube path rules json-prune and heavy CSS selectors`() {
        val compiled = sampleFilterSet()
        val policy = AsmoShieldInjector.buildHostPolicy(
            pageHost = "www.reddit.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = false,
            blockPopups = true,
            strictAntiTracking = true,
        )

        assertTrue(policy.activeBlocking)
        assertTrue(policy.blockedDomains.contains("doubleclick.net"))
        assertTrue(policy.blockedDomains.contains("google-analytics.com"))
        assertTrue(policy.urlSubstrings.contains("/pagead/js/adsbygoogle.js"))
        assertFalse(policy.urlSubstrings.any { it.contains("youtube.com") })

        assertTrue(policy.cssSelectors.contains(".adsbygoogle"))
        assertTrue(policy.cssSelectors.contains("shreddit-ad-post"))
        assertFalse(policy.cssSelectors.any { it.contains(":has(") })
        assertFalse(policy.cssSelectors.any { it.contains("*=") })
        assertFalse(policy.cssSelectors.any { it == "*" })
        assertFalse(policy.cssSelectors.contains("ytm-promoted-sparkles-web-renderer"))

        assertFalse(policy.scriptlets.any { it.name == "json-prune" })
        assertTrue(policy.scriptlets.any { it.name == "no-window-open" })

        val js = AsmoShieldInjector.buildShieldInjectionJs(
            pageHost = "www.reddit.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = false,
            blockPopups = true,
            strictAntiTracking = true,
        )
        assertTrue(js.contains("extractHostFast"))
        assertTrue(js.contains("hostInSet"))
        assertFalse(js.contains("Element.prototype.appendChild"))
        assertFalse(js.contains("Element.prototype.insertBefore"))
        assertFalse(js.contains("__asmoJsonPruneInstalled"))
    }

    @Test
    fun `lightweight ad-blocking mode keeps CSS and popups without network or json hooks`() {
        val compiled = sampleFilterSet()
        val js = AsmoShieldInjector.buildShieldInjectionJs(
            pageHost = "www.reddit.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = false,
            blockPopups = true,
            lightweightMode = true,
        )
        assertTrue(js.contains("asmo-shield-css"))
        assertTrue(js.contains("shreddit-ad-post"))
        assertTrue(js.contains("window.open"))
        assertFalse(js.contains("window.fetch"))
        assertFalse(js.contains("XMLHttpRequest"))
        assertFalse(js.contains("Element.prototype.appendChild"))
        assertFalse(js.contains("JSON.parse"))
    }

    @Test
    fun `mobile youtube host policy retains json-prune fast path and youtube rules`() {
        val compiled = sampleFilterSet()
        val policy = AsmoShieldInjector.buildHostPolicy(
            pageHost = "m.youtube.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = false,
            blockPopups = true,
        )

        assertTrue(policy.activeBlocking)
        assertTrue(policy.urlSubstrings.any { it.contains("youtube.com/youtubei/v1/player/ad_break") })
        assertTrue(policy.cssSelectors.contains("ytm-promoted-sparkles-web-renderer"))
        assertTrue(policy.scriptlets.any { it.name == "json-prune" })

        val js = AsmoShieldInjector.buildShieldInjectionJs(
            pageHost = "m.youtube.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = false,
            blockPopups = true,
        )
        assertTrue(js.contains("fastPruneObject"))
        assertTrue(js.contains("__asmoJsonPruneInstalled"))
        assertTrue(js.contains("playerAds"))
    }

    @Test
    fun `paused site disables host policy and skips ad blocking injection`() {
        val compiled = sampleFilterSet()
        val policy = AsmoShieldInjector.buildHostPolicy(
            pageHost = "www.reddit.com",
            compiled = compiled,
            shieldEnabled = true,
            isSitePaused = true,
            blockPopups = true,
        )

        assertFalse(policy.activeBlocking)
        assertTrue(policy.blockedDomains.isEmpty())
        assertTrue(policy.cssSelectors.isEmpty())
        assertTrue(policy.scriptlets.isEmpty())
    }
}
