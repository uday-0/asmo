package com.asmo.browser.shield

object FilterRuleParser {

    fun parse(lines: Sequence<String>): CompiledFilterSet {
        val blockedDomains = linkedSetOf<String>()
        val exceptionDomains = linkedSetOf<String>()
        val networkRules = mutableListOf<NetworkFilterRule>()
        val genericCosmetic = linkedSetOf<String>()
        val cosmeticExceptions = linkedSetOf<String>()
        val domainCosmetic = mutableListOf<CosmeticFilterRule>()
        val scriptlets = mutableListOf<ScriptletRule>()

        lines.forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("!") || line.startsWith("[")) {
                return@forEach
            }

            // Scriptlet exception (#@#+js)
            val scriptletExcIdx = line.indexOf("#@#+js(")
            if (scriptletExcIdx >= 0 && line.endsWith(")")) {
                val domainsPart = line.substring(0, scriptletExcIdx)
                val body = line.substring(scriptletExcIdx + 7, line.length - 1)
                parseScriptletBody(body, domainsPart, isException = true)?.let { scriptlets += it }
                return@forEach
            }

            // Scriptlet rule (##+js)
            val scriptletIdx = line.indexOf("##+js(")
            if (scriptletIdx >= 0 && line.endsWith(")")) {
                val domainsPart = line.substring(0, scriptletIdx)
                val body = line.substring(scriptletIdx + 6, line.length - 1)
                parseScriptletBody(body, domainsPart, isException = false)?.let { scriptlets += it }
                return@forEach
            }

            // Cosmetic exception (#@#)
            val cosmeticExcIdx = line.indexOf("#@#")
            if (cosmeticExcIdx >= 0) {
                val domainsPart = line.substring(0, cosmeticExcIdx)
                val selector = line.substring(cosmeticExcIdx + 3).trim()
                if (selector.isEmpty()) return@forEach
                val (includes, excludes) = parseDomainList(domainsPart)
                if (includes.isEmpty() && excludes.isEmpty()) {
                    cosmeticExceptions += selector
                } else {
                    domainCosmetic += CosmeticFilterRule(
                        selector = selector,
                        isException = true,
                        includeDomains = includes,
                        excludeDomains = excludes,
                    )
                }
                return@forEach
            }

            // Cosmetic hiding (##)
            val cosmeticIdx = line.indexOf("##")
            if (cosmeticIdx >= 0) {
                val domainsPart = line.substring(0, cosmeticIdx)
                val selector = line.substring(cosmeticIdx + 2).trim()
                if (selector.isEmpty()) return@forEach
                val (includes, excludes) = parseDomainList(domainsPart)
                if (includes.isEmpty() && excludes.isEmpty()) {
                    genericCosmetic += selector
                } else {
                    domainCosmetic += CosmeticFilterRule(
                        selector = selector,
                        isException = false,
                        includeDomains = includes,
                        excludeDomains = excludes,
                    )
                }
                return@forEach
            }

            // Network filter rule
            parseNetworkRule(line)?.let { rule ->
                networkRules += rule
                if (rule.isDomainAnchor && !rule.pattern.contains('/') && rule.includeDomains.isEmpty()) {
                    if (rule.isException) {
                        exceptionDomains += rule.pattern
                    } else {
                        blockedDomains += rule.pattern
                    }
                }
            }
        }

        return CompiledFilterSet(
            blockedDomains = blockedDomains,
            exceptionDomains = exceptionDomains,
            networkRules = networkRules,
            genericCosmeticSelectors = genericCosmetic.toList(),
            cosmeticExceptions = cosmeticExceptions,
            domainCosmeticRules = domainCosmetic,
            scriptletRules = scriptlets,
        )
    }

    fun parseText(rawText: String): CompiledFilterSet = parse(rawText.lineSequence())

    private fun parseNetworkRule(line: String): NetworkFilterRule? {
        var working = line
        val isException = working.startsWith("@@")
        if (isException) {
            working = working.substring(2)
        }

        var includeDomains: Set<String> = emptySet()
        var excludeDomains: Set<String> = emptySet()
        val dollarIdx = working.lastIndexOf('$')
        if (dollarIdx > 0) {
            val optionsPart = working.substring(dollarIdx + 1)
            working = working.substring(0, dollarIdx)
            optionsPart.split(',').forEach { opt ->
                val trimmedOpt = opt.trim()
                if (trimmedOpt.startsWith("domain=", ignoreCase = true)) {
                    val domainSpec = trimmedOpt.substring(7)
                    val (inc, exc) = parseDomainList(domainSpec, separator = '|')
                    includeDomains = inc
                    excludeDomains = exc
                }
            }
        }

        val isDomainAnchor = working.startsWith("||")
        if (isDomainAnchor) {
            working = working.substring(2)
        }
        working = working.trimEnd('^').trim()
        if (working.isEmpty()) return null

        return NetworkFilterRule(
            pattern = working.lowercase(),
            isDomainAnchor = isDomainAnchor,
            isException = isException,
            includeDomains = includeDomains,
            excludeDomains = excludeDomains,
        )
    }

    private fun parseScriptletBody(
        body: String,
        domainsPart: String,
        isException: Boolean,
    ): ScriptletRule? {
        val parts = body.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null
        val name = parts.first().lowercase()
        val args = parts.drop(1)
        val (includes, excludes) = parseDomainList(domainsPart)
        return ScriptletRule(
            name = name,
            args = args,
            isException = isException,
            includeDomains = includes,
            excludeDomains = excludes,
        )
    }

    private fun parseDomainList(
        rawDomains: String,
        separator: Char = ',',
    ): Pair<Set<String>, Set<String>> {
        val cleaned = rawDomains.trim()
        if (cleaned.isEmpty() || cleaned == "*") {
            return emptySet<String>() to emptySet()
        }
        val includes = linkedSetOf<String>()
        val excludes = linkedSetOf<String>()
        cleaned.split(separator).forEach { token ->
            val t = token.trim().lowercase()
            if (t.isEmpty() || t == "*") return@forEach
            if (t.startsWith("~")) {
                val stripped = t.substring(1).removePrefix("www.")
                if (stripped.isNotEmpty()) excludes += stripped
            } else {
                val stripped = t.removePrefix("www.")
                if (stripped.isNotEmpty()) includes += stripped
            }
        }
        return includes to excludes
    }

    fun domainMatches(host: String?, includeDomains: Set<String>, excludeDomains: Set<String>): Boolean {
        val normalized = ShieldState.normalizeHost(host)
        if (normalized != null && excludeDomains.any { normalized == it || normalized.endsWith(".$it") }) {
            return false
        }
        if (includeDomains.isEmpty()) return true
        if (normalized == null) return false
        return includeDomains.any { inc -> normalized == inc || normalized.endsWith(".$inc") }
    }
}
