package com.asmo.browser.engine

import org.json.JSONObject
import org.json.JSONTokener

enum class WebInputCategory {
    NONE,
    TEXT,
    SEARCH,
    PASSWORD,
    EMAIL,
    NUMBER,
    TEL,
    URL,
    ;

    companion object {
        fun fromWire(value: String): WebInputCategory = when (value.lowercase()) {
            "password" -> PASSWORD
            "email" -> EMAIL
            "number" -> NUMBER
            "tel" -> TEL
            "url" -> URL
            "search" -> SEARCH
            "text" -> TEXT
            else -> NONE
        }
    }
}

data class WebInputState(
    val editable: Boolean = false,
    val category: WebInputCategory = WebInputCategory.NONE,
    val isPassword: Boolean = false,
    val isSearch: Boolean = false,
    val isContentEditable: Boolean = false,
    val isMultiline: Boolean = false,
    val hasForm: Boolean = false,
    val beforeCursor: String = "",
) {
    fun hasSameImeConfiguration(other: WebInputState): Boolean {
        return editable == other.editable &&
            category == other.category &&
            isPassword == other.isPassword &&
            isSearch == other.isSearch
    }

    companion object {
        fun parseFromJsResult(rawResult: String?): WebInputState? {
            if (rawResult.isNullOrBlank() || rawResult == "null" || rawResult == "undefined") {
                return null
            }

            val jsonObject = unwrapJsonObject(rawResult) ?: return null
            val editable = jsonObject.optBoolean("editable", false)
            val category = WebInputCategory.fromWire(jsonObject.optString("inputCategory", "none"))
            val isPassword = jsonObject.optBoolean("isPassword", false)
            val isSearch = jsonObject.optBoolean("isSearch", false)
            val isContentEditable = jsonObject.optBoolean("isContentEditable", false)
            val isMultiline = jsonObject.optBoolean("isMultiline", false)
            val hasForm = jsonObject.optBoolean("hasForm", false)
            val beforeCursor = if (isPassword) "" else jsonObject.optString("beforeCursor", "")

            return WebInputState(
                editable = editable,
                category = category,
                isPassword = isPassword,
                isSearch = isSearch,
                isContentEditable = isContentEditable,
                isMultiline = isMultiline,
                hasForm = hasForm,
                beforeCursor = beforeCursor,
            )
        }

        private fun unwrapJsonObject(rawResult: String): JSONObject? {
            var current: Any? = runCatching { JSONTokener(rawResult).nextValue() }.getOrNull()
            if (current is String) {
                current = runCatching { JSONTokener(current).nextValue() }.getOrNull()
            }
            return current as? JSONObject
        }
    }
}
