package com.asmo.browser.history

import android.content.Context
import com.asmo.browser.config.PureJson
import com.asmo.browser.engine.UrlResolver
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object HistoryPersistenceLogic {
    private const val DEDUP_WINDOW_MS = 30L * 60L * 1000L
    private const val MAX_HISTORY_ENTRIES = 1000

    fun recordVisit(
        existing: List<HistoryEntry>,
        url: String,
        title: String,
        isPrivate: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        idProvider: () -> String = { UUID.randomUUID().toString() },
    ): List<HistoryEntry> {
        if (isPrivate) return existing
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty() || cleanUrl.equals("about:blank", ignoreCase = true)) {
            return existing
        }

        val domain = UrlResolver.extractDisplayDomain(cleanUrl)
        val cleanTitle = title.trim().ifBlank { domain }
        val latest = existing.firstOrNull()
        if (latest != null &&
            latest.url == cleanUrl &&
            (nowMs - latest.visitedAtMs) in 0L..DEDUP_WINDOW_MS
        ) {
            val updatedTop = latest.copy(
                title = cleanTitle.ifBlank { latest.title },
                visitedAtMs = nowMs,
            )
            return listOf(updatedTop) + existing.drop(1)
        }

        val nextEntry = HistoryEntry(
            id = idProvider(),
            title = cleanTitle,
            url = cleanUrl,
            domain = domain,
            visitedAtMs = nowMs,
        )
        return (listOf(nextEntry) + existing).take(MAX_HISTORY_ENTRIES)
    }

    fun serialize(entries: List<HistoryEntry>): String {
        val list = entries.map { item ->
            linkedMapOf<String, Any?>(
                "id" to item.id,
                "title" to item.title,
                "url" to item.url,
                "domain" to item.domain,
                "visitedAtMs" to item.visitedAtMs,
            )
        }
        return PureJson.encode(list)
    }

    fun deserialize(raw: String?): List<HistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = PureJson.parse(raw) as? List<*> ?: return emptyList()
            buildList {
                for (rawItem in array) {
                    val obj = rawItem as? Map<*, *> ?: continue
                    val url = (obj["url"] as? String).orEmpty().trim()
                    if (url.isEmpty()) continue
                    val id = (obj["id"] as? String).orEmpty().ifBlank { UUID.randomUUID().toString() }
                    val domain = (obj["domain"] as? String).orEmpty().ifBlank { UrlResolver.extractDisplayDomain(url) }
                    val title = (obj["title"] as? String).orEmpty().ifBlank { domain }
                    val visitedAt = (obj["visitedAtMs"] as? Number)?.toLong() ?: 0L
                    add(
                        HistoryEntry(
                            id = id,
                            title = title,
                            url = url,
                            domain = domain,
                            visitedAtMs = visitedAt,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

class HistoryRepository(context: Context) {
    private val historyFile = File(context.applicationContext.filesDir, FILE_NAME)
    private val _entries = MutableStateFlow(loadFromDisk())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    fun recordVisit(url: String, title: String, isPrivate: Boolean) {
        if (isPrivate) return
        val next = HistoryPersistenceLogic.recordVisit(
            existing = _entries.value,
            url = url,
            title = title,
            isPrivate = false,
        )
        if (next != _entries.value) {
            _entries.value = next
            saveToDisk(next)
        }
    }

    fun deleteEntry(entryId: String) {
        val next = _entries.value.filterNot { it.id == entryId }
        _entries.value = next
        saveToDisk(next)
    }

    fun clearAll() {
        _entries.value = emptyList()
        runCatching {
            if (historyFile.exists()) historyFile.delete()
        }
    }

    fun storageBytes(): Long = if (historyFile.exists()) historyFile.length() else 0L

    private fun loadFromDisk(): List<HistoryEntry> {
        val raw = runCatching {
            if (historyFile.exists() && historyFile.isFile) historyFile.readText() else null
        }.getOrNull()
        return HistoryPersistenceLogic.deserialize(raw)
    }

    private fun saveToDisk(list: List<HistoryEntry>) {
        runCatching {
            historyFile.writeText(HistoryPersistenceLogic.serialize(list))
        }
    }

    private companion object {
        const val FILE_NAME = "history.json"
    }
}
