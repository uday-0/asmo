package com.asmo.browser.engine

import java.net.URI

data class ProcessedNavigationUrl(
    val url: String,
    val originalHttpUrl: String?,
    val upgradedToHttps: Boolean,
    val strippedTrackingParamsCount: Int,
)

object PrivacyUrlProcessor {
    private val STANDARD_TRACKING_PARAMS = setOf(
        "utm_source",
        "utm_medium",
        "utm_campaign",
        "utm_term",
        "utm_content",
        "utm_id",
        "utm_name",
        "utm_reader",
        "utm_viz_id",
        "fbclid",
        "gclid",
        "gbraid",
        "wbraid",
        "dclid",
        "msclkid",
        "mc_eid",
        "mc_cid",
        "igshid",
        "si",
        "ref_src",
        "ref_url",
        "yclid",
        "_hsenc",
        "_hsmi",
        "vero_id",
        "vero_conv",
        "oly_enc_id",
        "oly_anon_id",
        "__s",
        "rb_clickid",
        "s_kwcid",
        "mkt_tok",
    )

    private val STRICT_EXTRA_PARAMS = setOf(
        "spm",
        "scm",
        "aff_id",
        "tracking_id",
        "irclickid",
        "ck_subscriber_id",
        "_ga",
        "_gl",
    )

    private val SAFE_IN_APP_SCHEMES = setOf(
        "http",
        "https",
        "about",
        "data",
        "javascript",
        "blob",
        "file",
    )

    fun processNavigationUrl(
        rawUrl: String,
        httpsFirstMode: Boolean,
        allowedHttpHosts: Set<String> = emptySet(),
        antiTrackingMode: SmartAntiTrackingMode = SmartAntiTrackingMode.STANDARD,
    ): ProcessedNavigationUrl {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || !trimmed.contains("://")) {
            return ProcessedNavigationUrl(
                url = trimmed,
                originalHttpUrl = null,
                upgradedToHttps = false,
                strippedTrackingParamsCount = 0,
            )
        }

        var working = trimmed
        var originalHttp: String? = null
        var upgraded = false

        if (httpsFirstMode && working.startsWith("http://", ignoreCase = true)) {
            val host = extractHostLower(working)
            val isAllowedFallback = host != null && allowedHttpHosts.contains(host)
            if (host != null && !isLocalOrPrivateHost(host) && !isAllowedFallback) {
                originalHttp = working
                working = "https://" + working.substring(7)
                upgraded = true
            }
        }

        val (cleanedUrl, strippedCount) = stripTrackingParameters(
            url = working,
            mode = antiTrackingMode,
        )

        return ProcessedNavigationUrl(
            url = cleanedUrl,
            originalHttpUrl = originalHttp,
            upgradedToHttps = upgraded,
            strippedTrackingParamsCount = strippedCount,
        )
    }

    fun stripTrackingParameters(
        url: String,
        mode: SmartAntiTrackingMode,
    ): Pair<String, Int> {
        if (mode == SmartAntiTrackingMode.OFF) return url to 0
        val qIdx = url.indexOf('?')
        if (qIdx < 0) return url to 0

        val hashIdx = url.indexOf('#', startIndex = qIdx)
        val base = url.substring(0, qIdx)
        val rawQuery = if (hashIdx >= 0) url.substring(qIdx + 1, hashIdx) else url.substring(qIdx + 1)
        val fragment = if (hashIdx >= 0) url.substring(hashIdx) else ""
        if (rawQuery.isEmpty()) return url to 0

        val blockedKeys = if (mode == SmartAntiTrackingMode.STRICT) {
            STANDARD_TRACKING_PARAMS + STRICT_EXTRA_PARAMS
        } else {
            STANDARD_TRACKING_PARAMS
        }

        val pairs = rawQuery.split('&')
        val kept = mutableListOf<String>()
        var stripped = 0

        pairs.forEach { pair ->
            if (pair.isEmpty()) return@forEach
            val key = pair.substringBefore('=').lowercase()
            if (key in blockedKeys) {
                stripped++
            } else {
                kept += pair
            }
        }

        if (stripped == 0) return url to 0

        val rebuilt = buildString {
            append(base)
            if (kept.isNotEmpty()) {
                append('?')
                append(kept.joinToString("&"))
            }
            append(fragment)
        }
        return rebuilt to stripped
    }

    fun isExternalAppUri(url: String): Boolean {
        val trimmed = url.trim()
        val colonIdx = trimmed.indexOf(':')
        if (colonIdx <= 0) return false
        val scheme = trimmed.substring(0, colonIdx).lowercase()
        if (!scheme.all { it.isLetterOrDigit() || it == '+' || it == '.' || it == '-' }) {
            return false
        }
        return scheme !in SAFE_IN_APP_SCHEMES
    }

    private fun extractHostLower(url: String): String? {
        return runCatching { URI(url).host?.lowercase() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    internal fun isLocalOrPrivateHost(host: String): Boolean {
        val clean = host.trim().lowercase().removeSurrounding("[", "]")
        if (clean == "localhost" || clean == "127.0.0.1" || clean == "::1") return true
        if (clean.endsWith(".local") || clean.endsWith(".localhost") || clean.endsWith(".internal")) return true
        val octets = clean.split('.')
        if (octets.size == 4) {
            val a = octets[0].toIntOrNull()
            val b = octets[1].toIntOrNull()
            val c = octets[2].toIntOrNull()
            val d = octets[3].toIntOrNull()
            if (a != null && b != null && c != null && d != null &&
                a in 0..255 && b in 0..255 && c in 0..255 && d in 0..255
            ) {
                if (a == 10 || a == 127) return true
                if (a == 192 && b == 168) return true
                if (a == 172 && b in 16..31) return true
            }
        }
        return false
    }
}
