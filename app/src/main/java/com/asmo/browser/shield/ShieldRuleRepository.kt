package com.asmo.browser.shield

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ShieldRuleRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    var compiledRules: CompiledFilterSet = CompiledFilterSet.EMPTY
        private set

    private val _state = MutableStateFlow(ShieldState())
    val state: StateFlow<ShieldState> = _state.asStateFlow()

    init {
        reloadRules()
        val enabled = prefs.getBoolean(KEY_SHIELD_ENABLED, true)
        val paused = prefs.getStringSet(KEY_PAUSED_DOMAINS, emptySet())
            ?.mapNotNull { ShieldState.normalizeHost(it) }
            ?.toSet()
            ?: emptySet()
        val blockedCount = prefs.getLong(KEY_TOTAL_BLOCKED_COUNT, 0L).coerceAtLeast(0L)

        _state.value = ShieldState(
            enabled = enabled,
            pausedDomains = paused,
            totalBlockedCount = blockedCount,
            loadedRuleCount = compiledRules.totalRuleCount,
        )
    }

    fun reloadRules() {
        val overrideFile = File(File(appContext.filesDir, SHIELD_DIR), CUSTOM_RULES_FILE)
        val parsed = runCatching {
            if (overrideFile.exists() && overrideFile.isFile) {
                overrideFile.bufferedReader().use { reader ->
                    FilterRuleParser.parse(reader.lineSequence())
                }
            } else {
                appContext.assets.open(STARTER_ASSET_PATH).bufferedReader().use { reader ->
                    FilterRuleParser.parse(reader.lineSequence())
                }
            }
        }.getOrDefault(CompiledFilterSet.EMPTY)

        compiledRules = parsed
        _state.update { it.copy(loadedRuleCount = parsed.totalRuleCount) }
    }

    fun setShieldEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHIELD_ENABLED, enabled).apply()
        _state.update { it.copy(enabled = enabled) }
    }

    fun toggleSitePaused(host: String?): Boolean {
        val normalized = ShieldState.normalizeHost(host) ?: return false
        val currentPaused = _state.value.pausedDomains
        val nextPaused = if (_state.value.isDomainPaused(normalized)) {
            currentPaused.filterNot { normalized == it || normalized.endsWith(".$it") }.toSet()
        } else {
            currentPaused + normalized
        }
        prefs.edit().putStringSet(KEY_PAUSED_DOMAINS, nextPaused).apply()
        _state.update { it.copy(pausedDomains = nextPaused) }
        return nextPaused.contains(normalized)
    }

    fun removePausedDomain(domain: String) {
        val normalized = ShieldState.normalizeHost(domain) ?: return
        val nextPaused = _state.value.pausedDomains - normalized
        prefs.edit().putStringSet(KEY_PAUSED_DOMAINS, nextPaused).apply()
        _state.update { it.copy(pausedDomains = nextPaused) }
    }

    fun clearPausedDomains() {
        prefs.edit().putStringSet(KEY_PAUSED_DOMAINS, emptySet()).apply()
        _state.update { it.copy(pausedDomains = emptySet()) }
    }

    fun addBlockedDelta(delta: Long) {
        if (delta <= 0L) return
        val updated = (_state.value.totalBlockedCount + delta).coerceAtLeast(0L)
        prefs.edit().putLong(KEY_TOTAL_BLOCKED_COUNT, updated).apply()
        _state.update { it.copy(totalBlockedCount = updated) }
    }

    private companion object {
        const val PREFS_NAME = "asmo_shield_prefs"
        const val KEY_SHIELD_ENABLED = "shield_enabled"
        const val KEY_PAUSED_DOMAINS = "paused_domains"
        const val KEY_TOTAL_BLOCKED_COUNT = "total_blocked_count"
        const val SHIELD_DIR = "shield"
        const val CUSTOM_RULES_FILE = "custom_filters.txt"
        const val STARTER_ASSET_PATH = "shield/ubo_starter_filters.txt"
    }
}
