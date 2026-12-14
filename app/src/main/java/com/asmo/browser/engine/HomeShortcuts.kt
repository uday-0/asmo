package com.asmo.browser.engine

import android.content.Context
import com.asmo.browser.config.PureJson
import java.util.UUID

data class HomeShortcut(
    val id: String,
    val title: String,
    val url: String,
    val monogram: String = deriveMonogram(title, url),
) {
    companion object {
        fun deriveMonogram(title: String, url: String): String {
            val fromTitle = title.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()
            if (fromTitle != null) return fromTitle.toString()
            val domain = UrlResolver.extractDisplayDomain(url)
            val fromDomain = domain.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: 'A'
            return fromDomain.toString()
        }
    }
}

object HomeShortcutDefaults {
    val LIST: List<HomeShortcut> = listOf(
        HomeShortcut(
            id = "default_google",
            title = "Google",
            url = "https://www.google.com",
            monogram = "G",
        ),
        HomeShortcut(
            id = "default_amazon",
            title = "Amazon",
            url = "https://www.amazon.in",
            monogram = "A",
        ),
        HomeShortcut(
            id = "default_youtube",
            title = "YouTube",
            url = "https://m.youtube.com",
            monogram = "Y",
        ),
    )
}

object HomeShortcutCodec {
    fun addShortcut(
        existing: List<HomeShortcut>,
        rawTitle: String,
        rawUrl: String,
        idProvider: () -> String = { "sc_${UUID.randomUUID().toString().take(8)}" },
    ): List<HomeShortcut>? {
        val trimmedUrl = rawUrl.trim()
        if (trimmedUrl.isEmpty()) return null
        val normalizedUrl = normalizeShortcutUrl(trimmedUrl) ?: return null
        val cleanTitle = rawTitle.trim().ifBlank {
            UrlResolver.extractDisplayDomain(normalizedUrl)
                .substringBefore('.')
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
        val entry = HomeShortcut(
            id = idProvider(),
            title = cleanTitle.take(24),
            url = normalizedUrl,
            monogram = HomeShortcut.deriveMonogram(cleanTitle, normalizedUrl),
        )
        return existing + entry
    }

    fun removeShortcut(existing: List<HomeShortcut>, id: String): List<HomeShortcut> {
        return existing.filterNot { it.id == id }
    }

    fun restoreDefaults(): List<HomeShortcut> = HomeShortcutDefaults.LIST

    fun serialize(shortcuts: List<HomeShortcut>): String {
        val list = shortcuts.map { item ->
            linkedMapOf<String, Any?>(
                "id" to item.id,
                "title" to item.title,
                "url" to item.url,
                "monogram" to item.monogram,
            )
        }
        return PureJson.encode(list)
    }

    fun deserialize(raw: String?): List<HomeShortcut>? {
        if (raw == null) return null
        return runCatching {
            val arr = PureJson.parse(raw) as? List<*> ?: return null
            buildList {
                for (item in arr) {
                    val map = item as? Map<*, *> ?: continue
                    val url = (map["url"] as? String).orEmpty().trim()
                    if (url.isEmpty()) continue
                    val id = (map["id"] as? String).orEmpty().ifBlank { UUID.randomUUID().toString() }
                    val title = (map["title"] as? String).orEmpty().ifBlank { UrlResolver.extractDisplayDomain(url) }
                    val monogram = (map["monogram"] as? String).orEmpty().ifBlank {
                        HomeShortcut.deriveMonogram(title, url)
                    }
                    add(
                        HomeShortcut(
                            id = id,
                            title = title,
                            url = url,
                            monogram = monogram,
                        ),
                    )
                }
            }
        }.getOrNull()
    }

    fun normalizeShortcutUrl(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        val resolved = UrlResolver.resolve(trimmed, SearchEngine.GOOGLE) ?: return null
        return if (resolved.startsWith("https://www.google.com/search?q=") && !trimmed.contains(' ')) {
            "https://$trimmed"
        } else {
            resolved
        }
    }
}

class HomeShortcutStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadShortcuts(): List<HomeShortcut> {
        return runCatching {
            if (!prefs.contains(KEY_SHORTCUTS_JSON)) {
                return@runCatching HomeShortcutDefaults.LIST
            }
            val raw = prefs.getString(KEY_SHORTCUTS_JSON, null)
            HomeShortcutCodec.deserialize(raw) ?: HomeShortcutDefaults.LIST
        }.getOrElse {
            runCatching { prefs.edit().remove(KEY_SHORTCUTS_JSON).apply() }
            HomeShortcutDefaults.LIST
        }
    }

    fun saveShortcuts(shortcuts: List<HomeShortcut>) {
        runCatching {
            prefs.edit().putString(KEY_SHORTCUTS_JSON, HomeShortcutCodec.serialize(shortcuts)).apply()
        }
    }

    private companion object {
        const val PREFS_NAME = "asmo_home_shortcuts"
        const val KEY_SHORTCUTS_JSON = "shortcuts_json"
    }
}
