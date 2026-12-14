package com.asmo.browser.shield

data class NetworkFilterRule(
    val pattern: String,
    val isDomainAnchor: Boolean,
    val isException: Boolean,
    val includeDomains: Set<String> = emptySet(),
    val excludeDomains: Set<String> = emptySet(),
)

data class CosmeticFilterRule(
    val selector: String,
    val isException: Boolean,
    val includeDomains: Set<String> = emptySet(),
    val excludeDomains: Set<String> = emptySet(),
)

data class ScriptletRule(
    val name: String,
    val args: List<String>,
    val isException: Boolean = false,
    val includeDomains: Set<String> = emptySet(),
    val excludeDomains: Set<String> = emptySet(),
)

data class CompiledFilterSet(
    val blockedDomains: Set<String>,
    val exceptionDomains: Set<String>,
    val networkRules: List<NetworkFilterRule>,
    val genericCosmeticSelectors: List<String>,
    val cosmeticExceptions: Set<String>,
    val domainCosmeticRules: List<CosmeticFilterRule>,
    val scriptletRules: List<ScriptletRule>,
) {
    val totalRuleCount: Int
        get() = networkRules.size +
            genericCosmeticSelectors.size +
            domainCosmeticRules.size +
            scriptletRules.size

    companion object {
        val EMPTY = CompiledFilterSet(
            blockedDomains = emptySet(),
            exceptionDomains = emptySet(),
            networkRules = emptyList(),
            genericCosmeticSelectors = emptyList(),
            cosmeticExceptions = emptySet(),
            domainCosmeticRules = emptyList(),
            scriptletRules = emptyList(),
        )
    }
}

data class ShieldState(
    val enabled: Boolean = true,
    val pausedDomains: Set<String> = emptySet(),
    val totalBlockedCount: Long = 0L,
    val loadedRuleCount: Int = 0,
) {
    fun isDomainPaused(host: String?): Boolean {
        val normalized = normalizeHost(host) ?: return false
        return pausedDomains.any { paused ->
            normalized == paused || normalized.endsWith(".$paused")
        }
    }

    companion object {
        fun normalizeHost(host: String?): String? {
            return host?.trim()?.lowercase()?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        }
    }
}
