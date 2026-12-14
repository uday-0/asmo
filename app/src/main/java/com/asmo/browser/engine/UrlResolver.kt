package com.asmo.browser.engine

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object UrlResolver {
    private val EXPLICIT_SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")
    private val SPECIAL_SCHEME_REGEX = Regex("^(about|data|javascript|file):.*", RegexOption.IGNORE_CASE)
    private val DOMAIN_REGEX =
        Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d{1,5})?([/?#].*)?$")
    private val LOCALHOST_REGEX =
        Regex("^localhost(:\\d{1,5})?([/?#].*)?$", RegexOption.IGNORE_CASE)
    private val IPV4_REGEX =
        Regex("^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(:\\d{1,5})?([/?#].*)?$")
    private val WHITESPACE_REGEX = Regex("\\s")

    fun resolve(
        rawInput: String,
        searchEngine: SearchEngine = SearchEngine.GOOGLE,
    ): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        val hasWhitespace = WHITESPACE_REGEX.containsMatchIn(trimmed)
        if (!hasWhitespace) {
            if (EXPLICIT_SCHEME_REGEX.matches(trimmed) || SPECIAL_SCHEME_REGEX.matches(trimmed)) {
                return trimmed
            }
            if (looksLikeHost(trimmed)) {
                return "https://$trimmed"
            }
        }

        val encoded = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        return "${searchEngine.searchUrlPrefix}$encoded"
    }

    fun extractRawHost(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.equals("about:blank", ignoreCase = true)) {
            return null
        }
        val parsed = runCatching { URI(trimmed).host }.getOrNull()?.takeIf { it.isNotBlank() }
        if (parsed != null) return parsed.lowercase()
        val fallback = trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
            .trim()
            .lowercase()
        return fallback.takeIf { it.isNotEmpty() && !it.startsWith("about") }
    }

    fun extractDisplayDomain(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.equals("about:blank", ignoreCase = true)) {
            return "New Tab"
        }
        val host = extractRawHost(trimmed)
        if (host != null) {
            return host.removePrefix("www.")
        }
        return "New Tab"
    }

    private fun looksLikeHost(input: String): Boolean {
        return LOCALHOST_REGEX.matches(input) ||
            IPV4_REGEX.matches(input) ||
            DOMAIN_REGEX.matches(input)
    }
}
