package com.asmo.browser.updater

object VersionComparator {
    private data class ParsedVersion(
        val coreParts: List<Int>,
        val preReleaseParts: List<String>,
    )

    fun isNewer(remoteVersion: String, currentVersion: String): Boolean {
        val remote = parse(remoteVersion) ?: return false
        val current = parse(currentVersion) ?: return false

        val maxCore = maxOf(remote.coreParts.size, current.coreParts.size)
        for (index in 0 until maxCore) {
            val remotePart = remote.coreParts.getOrElse(index) { 0 }
            val currentPart = current.coreParts.getOrElse(index) { 0 }
            if (remotePart != currentPart) {
                return remotePart > currentPart
            }
        }

        if (remote.preReleaseParts.isEmpty() && current.preReleaseParts.isEmpty()) {
            return false
        }
        if (remote.preReleaseParts.isEmpty()) return true
        if (current.preReleaseParts.isEmpty()) return false

        return comparePreRelease(remote.preReleaseParts, current.preReleaseParts) > 0
    }

    private fun parse(raw: String): ParsedVersion? {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('+')
            .trim()
        if (cleaned.isEmpty()) return null

        val coreString = cleaned.substringBefore('-')
        val preReleaseString = if ('-' in cleaned) cleaned.substringAfter('-') else ""

        val coreTokens = coreString.split('.')
        if (coreTokens.isEmpty()) return null

        val coreParts = coreTokens.map { token ->
            token.toIntOrNull() ?: return null
        }

        val preReleaseParts = if (preReleaseString.isBlank()) {
            emptyList()
        } else {
            preReleaseString.split('.').filter { it.isNotBlank() }
        }

        return ParsedVersion(coreParts = coreParts, preReleaseParts = preReleaseParts)
    }

    private fun comparePreRelease(remote: List<String>, current: List<String>): Int {
        val maxLen = maxOf(remote.size, current.size)
        for (index in 0 until maxLen) {
            if (index >= remote.size) return -1
            if (index >= current.size) return 1

            val r = remote[index]
            val c = current[index]
            val rNum = r.toIntOrNull()
            val cNum = c.toIntOrNull()

            val diff = when {
                rNum != null && cNum != null -> rNum.compareTo(cNum)
                rNum != null -> -1 // Numeric identifiers always have lower precedence than non-numeric.
                cNum != null -> 1
                else -> r.compareTo(c)
            }
            if (diff != 0) return diff
        }
        return 0
    }
}
