package com.asmo.browser.video

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class WebVideoState(
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTimeSec: Float = 0f,
    val durationSec: Float = 0f,
    val playbackRate: Float = 1f,
    val muted: Boolean = false,
    val title: String = "",
    val isFullscreen: Boolean = false,
    val aspectFill: Boolean = false,
)

object VideoAssistantStateParser {
    val PLAYBACK_SPEED_STEPS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    fun nextSpeed(current: Float): Float {
        val currentIdx = PLAYBACK_SPEED_STEPS.indexOfFirst { abs(it - current) < 0.05f }
        return if (currentIdx < 0) {
            1.25f
        } else {
            PLAYBACK_SPEED_STEPS[(currentIdx + 1) % PLAYBACK_SPEED_STEPS.size]
        }
    }

    fun formatSpeedLabel(rate: Float): String {
        return when {
            abs(rate - 1.0f) < 0.02f -> "1.0x"
            abs(rate - 0.5f) < 0.02f -> "0.5x"
            abs(rate - 0.75f) < 0.02f -> "0.75x"
            abs(rate - 1.25f) < 0.02f -> "1.25x"
            abs(rate - 1.5f) < 0.02f -> "1.5x"
            abs(rate - 2.0f) < 0.02f -> "2.0x"
            else -> String.format(Locale.US, "%.2fx", rate)
        }
    }

    fun formatDuration(secondsFloat: Float): String {
        val total = if (secondsFloat.isFinite() && secondsFloat > 0f) secondsFloat.roundToInt() else 0
        val hours = total / 3600
        val mins = (total % 3600) / 60
        val secs = total % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }

    fun formatSeekDelta(deltaSec: Float): String {
        val sign = if (deltaSec >= 0f) "+" else "-"
        val absFormatted = formatDuration(abs(deltaSec))
        return "$sign$absFormatted"
    }

    fun parseFromJsResult(rawResult: String?): WebVideoState? {
        if (rawResult.isNullOrBlank() || rawResult == "null" || rawResult == "undefined") return null

        val unwrapped = unwrapJsString(rawResult) ?: return null
        if (!unwrapped.startsWith("{") || !unwrapped.endsWith("}")) return null

        val fields = parseFlatJsonObject(unwrapped) ?: return null
        val hasVideo = fields["hasVideo"]?.equals("true", ignoreCase = true) == true
        val isPlaying = fields["isPlaying"]?.equals("true", ignoreCase = true) == true
        val currentTime = fields["currentTime"]?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it >= 0f } ?: 0f
        val duration = fields["duration"]?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it > 0f } ?: 0f
        val rate = fields["playbackRate"]?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it in 0.25f..4f } ?: 1f
        val muted = fields["muted"]?.equals("true", ignoreCase = true) == true
        val title = fields["title"].orEmpty().trim()
        val isFullscreen = fields["isFullscreen"]?.equals("true", ignoreCase = true) == true
        val aspectFill = fields["aspectFill"]?.equals("true", ignoreCase = true) == true

        return WebVideoState(
            hasVideo = hasVideo,
            isPlaying = isPlaying,
            currentTimeSec = currentTime,
            durationSec = duration,
            playbackRate = rate,
            muted = muted,
            title = title,
            isFullscreen = isFullscreen,
            aspectFill = aspectFill,
        )
    }

    private fun unwrapJsString(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "\"\"") return null
        if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length >= 2) {
            return unescapeJsonString(trimmed.substring(1, trimmed.length - 1)).trim().takeIf { it.isNotEmpty() }
        }
        return trimmed
    }

    private fun parseFlatJsonObject(json: String): Map<String, String>? {
        val map = linkedMapOf<String, String>()
        var i = 1
        val n = json.length - 1
        while (i < n) {
            while (i < n && (json[i].isWhitespace() || json[i] == ',')) i++
            if (i >= n) break
            if (json[i] != '"') return null
            val (key, afterKey) = readJsonStringToken(json, i) ?: return null
            i = afterKey
            while (i < n && json[i].isWhitespace()) i++
            if (i >= n || json[i] != ':') return null
            i++
            while (i < n && json[i].isWhitespace()) i++
            if (i >= n) break

            if (json[i] == '"') {
                val (valStr, afterVal) = readJsonStringToken(json, i) ?: return null
                map[key] = valStr
                i = afterVal
            } else {
                val start = i
                while (i < n && json[i] != ',' && json[i] != '}') i++
                map[key] = json.substring(start, i).trim()
            }
        }
        return map
    }

    private fun readJsonStringToken(src: String, openQuoteIdx: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var i = openQuoteIdx + 1
        val n = src.length
        while (i < n) {
            val ch = src[i]
            if (ch == '"') {
                return sb.toString() to (i + 1)
            }
            if (ch == '\\' && i + 1 < n) {
                val next = src[i + 1]
                when (next) {
                    '"', '\\', '/' -> {
                        sb.append(next)
                        i += 2
                    }
                    'b' -> {
                        sb.append('\b')
                        i += 2
                    }
                    'f' -> {
                        sb.append('\u000C')
                        i += 2
                    }
                    'n' -> {
                        sb.append('\n')
                        i += 2
                    }
                    'r' -> {
                        sb.append('\r')
                        i += 2
                    }
                    't' -> {
                        sb.append('\t')
                        i += 2
                    }
                    'u' -> if (i + 5 < n) {
                        val code = src.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 6
                        } else {
                            sb.append(next)
                            i += 2
                        }
                    } else {
                        sb.append(next)
                        i += 2
                    }
                    else -> {
                        sb.append(next)
                        i += 2
                    }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return null
    }

    private fun unescapeJsonString(rawInner: String): String {
        val sb = StringBuilder(rawInner.length)
        var i = 0
        val n = rawInner.length
        while (i < n) {
            val ch = rawInner[i]
            if (ch == '\\' && i + 1 < n) {
                val next = rawInner[i + 1]
                when (next) {
                    '"', '\\', '/' -> {
                        sb.append(next)
                        i += 2
                    }
                    'b' -> {
                        sb.append('\b')
                        i += 2
                    }
                    'f' -> {
                        sb.append('\u000C')
                        i += 2
                    }
                    'n' -> {
                        sb.append('\n')
                        i += 2
                    }
                    'r' -> {
                        sb.append('\r')
                        i += 2
                    }
                    't' -> {
                        sb.append('\t')
                        i += 2
                    }
                    'u' -> if (i + 5 < n) {
                        val code = rawInner.substring(i + 2, i + 6).toIntOrNull(16)
                        if (code != null) {
                            sb.append(code.toChar())
                            i += 6
                        } else {
                            sb.append(next)
                            i += 2
                        }
                    } else {
                        sb.append(next)
                        i += 2
                    }
                    else -> {
                        sb.append(next)
                        i += 2
                    }
                }
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
