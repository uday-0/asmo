package com.asmo.browser.engine

import com.asmo.browser.config.PureJson
import com.asmo.browser.history.HistoryEntry
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AutocompleteSource {
    BOOKMARK,
    HISTORY,
    SEARCH_SUGGESTION,
    DIRECT_INPUT,
}

data class AutocompleteSuggestion(
    val title: String,
    val urlOrQuery: String,
    val subtitle: String,
    val source: AutocompleteSource,
    val canFillInput: Boolean = true,
)

data class ClipboardPasteAction(
    val rawText: String,
    val label: String,
    val isUrl: Boolean,
)

object SearchSuggestionParser {
    fun parseForEngine(engine: SearchEngine, rawJson: String?): List<String> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return when (engine) {
            SearchEngine.GOOGLE -> parseOpenSearchTuple(rawJson)
            SearchEngine.BRAVE -> parseOpenSearchTuple(rawJson)
            SearchEngine.DUCKDUCKGO -> parseDuckDuckGo(rawJson)
        }
    }

    private fun parseOpenSearchTuple(rawJson: String): List<String> {
        val parsed = runCatching { PureJson.parse(rawJson) }.getOrNull()
        val outerList = parsed as? List<*> ?: return emptyList()
        val suggestionsRaw = outerList.getOrNull(1) as? List<*> ?: return emptyList()
        return suggestionsRaw.mapNotNull { item ->
            (item as? String)?.trim()?.takeIf { it.isNotEmpty() }
        }.distinct().take(6)
    }

    private fun parseDuckDuckGo(rawJson: String): List<String> {
        val parsed = runCatching { PureJson.parse(rawJson) }.getOrNull() ?: return emptyList()
        if (parsed is List<*>) {
            // DuckDuckGo `type=list` returns OpenSearch tuple ["q", ["s1", ...]]; standard ac returns [{"phrase": "..."}]
            val second = parsed.getOrNull(1)
            if (second is List<*>) {
                return second.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    .distinct()
                    .take(6)
            }
            return parsed.mapNotNull { item ->
                ((item as? Map<*, *>)?.get("phrase") as? String)?.trim()?.takeIf { it.isNotEmpty() }
            }.distinct().take(6)
        }
        return emptyList()
    }
}

object AutocompleteRanker {
    fun buildClipboardAction(rawClipboard: String?, currentTabUrl: String): ClipboardPasteAction? {
        val trimmed = rawClipboard?.trim()?.takeIf { it.isNotEmpty() && it.length <= 512 && !it.contains('\n') }
            ?: return null
        if (trimmed == currentTabUrl.trim()) return null

        val isUrl = trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            (!trimmed.contains(' ') && trimmed.contains('.') && UrlResolver.extractRawHost(trimmed) != null)
        val preview = if (isUrl) {
            "Paste & Go · ${UrlResolver.extractDisplayDomain(trimmed)}"
        } else {
            val snippet = if (trimmed.length > 26) trimmed.take(25) + "…" else trimmed
            "Paste & Search · \"$snippet\""
        }
        return ClipboardPasteAction(
            rawText = trimmed,
            label = preview,
            isUrl = isUrl,
        )
    }

    fun mergeSuggestions(
        rawQuery: String,
        searchEngine: SearchEngine,
        isPrivateMode: Boolean,
        bookmarks: List<BookmarkEntry>,
        history: List<HistoryEntry>,
        remoteSuggestions: List<String>,
        maxResults: Int = 8,
    ): List<AutocompleteSuggestion> {
        val query = rawQuery.trim()
        val seenUrls = hashSetOf<String>()
        val results = mutableListOf<AutocompleteSuggestion>()

        if (query.isEmpty()) {
            bookmarks.take(4).forEach { b ->
                if (seenUrls.add(b.url)) {
                    results += AutocompleteSuggestion(
                        title = b.title.ifBlank { UrlResolver.extractDisplayDomain(b.url) },
                        urlOrQuery = b.url,
                        subtitle = UrlResolver.extractDisplayDomain(b.url),
                        source = AutocompleteSource.BOOKMARK,
                    )
                }
            }
            if (!isPrivateMode) {
                history.take(5).forEach { h ->
                    if (seenUrls.add(h.url)) {
                        results += AutocompleteSuggestion(
                            title = h.title.ifBlank { h.domain },
                            urlOrQuery = h.url,
                            subtitle = h.domain,
                            source = AutocompleteSource.HISTORY,
                        )
                    }
                }
            }
            return results.take(maxResults)
        }

        val lowerQ = query.lowercase()
        val matchedBookmarks = bookmarks.filter { b ->
            b.title.lowercase().contains(lowerQ) || b.url.lowercase().contains(lowerQ)
        }.sortedByDescending { b ->
            val domain = UrlResolver.extractDisplayDomain(b.url).lowercase()
            when {
                domain.startsWith(lowerQ) -> 3
                b.title.lowercase().startsWith(lowerQ) -> 2
                else -> 1
            }
        }
        matchedBookmarks.take(3).forEach { b ->
            if (seenUrls.add(b.url)) {
                results += AutocompleteSuggestion(
                    title = b.title.ifBlank { UrlResolver.extractDisplayDomain(b.url) },
                    urlOrQuery = b.url,
                    subtitle = UrlResolver.extractDisplayDomain(b.url),
                    source = AutocompleteSource.BOOKMARK,
                )
            }
        }

        if (!isPrivateMode) {
            val matchedHistory = history.filter { h ->
                h.title.lowercase().contains(lowerQ) ||
                    h.domain.lowercase().contains(lowerQ) ||
                    h.url.lowercase().contains(lowerQ)
            }.sortedByDescending { h ->
                when {
                    h.domain.lowercase().startsWith(lowerQ) -> 3
                    h.title.lowercase().startsWith(lowerQ) -> 2
                    else -> 1
                }
            }
            matchedHistory.take(4).forEach { h ->
                if (seenUrls.add(h.url)) {
                    results += AutocompleteSuggestion(
                        title = h.title.ifBlank { h.domain },
                        urlOrQuery = h.url,
                        subtitle = h.domain,
                        source = AutocompleteSource.HISTORY,
                    )
                }
            }
        }

        val seenPhrases = hashSetOf(lowerQ)
        if (!isPrivateMode) {
            remoteSuggestions.forEach { phrase ->
                val clean = phrase.trim()
                if (clean.isNotEmpty() && seenPhrases.add(clean.lowercase())) {
                    results += AutocompleteSuggestion(
                        title = clean,
                        urlOrQuery = clean,
                        subtitle = "Search with ${searchEngine.label}",
                        source = AutocompleteSource.SEARCH_SUGGESTION,
                    )
                }
            }
        }

        val directResolved = UrlResolver.resolve(query, searchEngine)
        val looksLikeUrl = !query.contains(' ') &&
            (query.startsWith("http://", ignoreCase = true) ||
                query.startsWith("https://", ignoreCase = true) ||
                (directResolved != null && !directResolved.startsWith(searchEngine.searchUrlPrefix)))
        val directSubtitle = if (looksLikeUrl) "Open website" else "Search ${searchEngine.label}"
        results += AutocompleteSuggestion(
            title = query,
            urlOrQuery = query,
            subtitle = directSubtitle,
            source = AutocompleteSource.DIRECT_INPUT,
            canFillInput = false,
        )

        return results.take(maxResults)
    }
}

object SearchSuggestionFetcher {
    fun buildSuggestionEndpointUrl(engine: SearchEngine, query: String): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return when (engine) {
            SearchEngine.GOOGLE -> "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
            SearchEngine.DUCKDUCKGO -> "https://duckduckgo.com/ac/?q=$encoded&type=list"
            SearchEngine.BRAVE -> "https://search.brave.com/api/suggest?q=$encoded"
        }
    }

    suspend fun fetchSuggestions(
        query: String,
        searchEngine: SearchEngine,
        isPrivateMode: Boolean,
    ): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (isPrivateMode || trimmed.length < 2) return@withContext emptyList()
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext emptyList()
        }

        val endpoint = buildSuggestionEndpointUrl(searchEngine, trimmed)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 2500
                readTimeout = 2500
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext emptyList()
            }
            val body = BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).use { reader ->
                reader.readText()
            }
            SearchSuggestionParser.parseForEngine(searchEngine, body)
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
