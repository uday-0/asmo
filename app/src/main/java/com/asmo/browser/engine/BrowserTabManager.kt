package com.asmo.browser.engine

import android.content.Context
import android.graphics.Bitmap
import android.view.View
import com.asmo.browser.config.AppConfig
import com.asmo.browser.downloads.AsmoDownloadManager
import com.asmo.browser.downloads.DownloadItem
import com.asmo.browser.history.HistoryEntry
import com.asmo.browser.history.HistoryRepository
import com.asmo.browser.shield.ShieldRuleRepository
import com.asmo.browser.video.WebVideoState
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.wpewebkit.wpeview.WPECallback
import org.wpewebkit.wpeview.WPEContext

data class ClearDataSummary(
    val historyCount: Int,
    val cookieStoreSummary: String,
    val cacheBytes: Long,
    val openNormalTabsCount: Int,
)

class BrowserTabManager(
    context: Context,
    private val scope: CoroutineScope,
) {
    private class TabSession(
        val profileId: String?,
        val isPrivate: Boolean,
        val controller: BrowserController,
        var webView: AsmoWebView? = null,
        var observerJob: Job? = null,
    )

    private val appContext = context.applicationContext
    private val profileStore = ProfileStore(appContext)
    private val preferencesStore = BrowserPreferencesStore(appContext)
    private val shortcutStore = HomeShortcutStore(appContext)
    private val shieldRepository = ShieldRuleRepository(appContext)
    private val historyRepository = HistoryRepository(appContext)
    private val downloadManager = AsmoDownloadManager(appContext, scope)
    private val sessionStore = SessionStore(appContext)
    private val sessions = mutableMapOf<String, TabSession>()
    private val mruTabOrder = mutableListOf<String>()
    private var sharedWpeContext: WPEContext? = null

    private val _workspaceState = MutableStateFlow(BrowserWorkspaceState())
    val workspaceState: StateFlow<BrowserWorkspaceState> = _workspaceState.asStateFlow()

    val historyEntries: StateFlow<List<HistoryEntry>> = historyRepository.entries
    val downloadRecords: StateFlow<List<DownloadItem>> = downloadManager.downloads
    val activeDownloads: StateFlow<List<DownloadItem>> = downloadManager.activeDownloads
    val downloadEvents: SharedFlow<String> = downloadManager.events

    private val _activeVideoState = MutableStateFlow(WebVideoState())
    val activeVideoState: StateFlow<WebVideoState> = _activeVideoState.asStateFlow()

    private val _pendingSslWarning = MutableStateFlow<PendingSslWarning?>(null)
    val pendingSslWarning: StateFlow<PendingSslWarning?> = _pendingSslWarning.asStateFlow()

    private val _pendingExternalAppUri = MutableStateFlow<String?>(null)
    val pendingExternalAppUri: StateFlow<String?> = _pendingExternalAppUri.asStateFlow()

    private val _pendingContextMenu = MutableStateFlow<PendingWebContextMenu?>(null)
    val pendingContextMenu: StateFlow<PendingWebContextMenu?> = _pendingContextMenu.asStateFlow()

    private val _customVideoView = MutableStateFlow<Pair<View, () -> Unit>?>(null)
    val customVideoView: StateFlow<Pair<View, () -> Unit>?> = _customVideoView.asStateFlow()

    private val allowedHttpHosts = mutableSetOf<String>()
    private var footerLiftCssPx: Int = 82
    private var footerScrollPadCssPx: Int = 92
    private var peakDisplayRefreshRateHz: Float = 0f

    init {
        val loadedProfiles = profileStore.loadProfiles()
        val storedActiveProfileId = profileStore.loadActiveProfileId(loadedProfiles)
        val loadedPreferences = preferencesStore.loadState()
        val loadedShortcuts = shortcutStore.loadShortcuts()
        val initialShieldState = shieldRepository.state.value
        val validProfileIds = loadedProfiles.map { it.id }.toSet()
        val restored = sessionStore.loadSession(validProfileIds)

        val resolvedActiveProfileId = restored?.activeProfileId
            ?.takeIf { it in validProfileIds }
            ?: storedActiveProfileId

        _workspaceState.value = BrowserWorkspaceState(
            profiles = loadedProfiles,
            activeProfileId = resolvedActiveProfileId,
            isPrivateMode = false,
            profileTabs = emptyMap(),
            privateTabs = emptyList(),
            activeNormalTabIds = emptyMap(),
            activePrivateTabId = null,
            isSecretLocked = loadedPreferences.lockSecretMode,
            preferences = loadedPreferences,
            homeShortcuts = loadedShortcuts,
            shieldState = initialShieldState,
        )

        val restoredProfileTabs = linkedMapOf<String, List<BrowserTab>>()
        val restoredActiveIds = linkedMapOf<String, String>()
        restored?.profileTabs?.forEach { (profileId, savedList) ->
            val converted = savedList.map { saved ->
                val tab = buildTabRecord(
                    id = saved.id,
                    url = if (saved.isHomeScreen) "" else saved.url,
                    isPrivate = false,
                    titleOverride = if (saved.isHomeScreen) "Home" else saved.title,
                    isDesktopMode = saved.isDesktopMode,
                    pageScalePercent = saved.pageScalePercent,
                )
                createSession(tab = tab, profileId = profileId, isPrivate = false)
                tab
            }
            if (converted.isNotEmpty()) {
                restoredProfileTabs[profileId] = converted
                val wantedActive = restored.activeNormalTabIds[profileId]
                    ?.takeIf { targetId -> converted.any { it.id == targetId } }
                    ?: converted.first().id
                restoredActiveIds[profileId] = wantedActive
            }
        }

        if (restoredProfileTabs[resolvedActiveProfileId].isNullOrEmpty()) {
            val initialTab = buildTabRecord(
                id = newTabId(),
                url = "",
                isPrivate = false,
            )
            createSession(
                tab = initialTab,
                profileId = resolvedActiveProfileId,
                isPrivate = false,
            )
            restoredProfileTabs[resolvedActiveProfileId] = listOf(initialTab)
            restoredActiveIds[resolvedActiveProfileId] = initialTab.id
        }

        _workspaceState.update { state ->
            state.copy(
                activeProfileId = resolvedActiveProfileId,
                profileTabs = restoredProfileTabs,
                activeNormalTabIds = restoredActiveIds,
            )
        }
        profileStore.saveActiveProfileId(resolvedActiveProfileId)
        saveSessionNow()
        scope.launch {
            shieldRepository.state.collect { nextShield ->
                _workspaceState.update { it.copy(shieldState = nextShield) }
            }
        }
    }

    fun getOrCreateWebView(tabId: String, activityContext: Context): AsmoWebView? {
        val session = sessions[tabId] ?: return null
        touchMruTab(tabId)
        val existing = session.webView
        if (existing != null) {
            return existing
        }
        val wpeCtx = sharedWpeContext ?: WPEContext(appContext).also { sharedWpeContext = it }
        val created = AsmoWebView(wpeCtx)
        session.webView = created
        session.controller.updateRuntimePolicy(
            policy = buildRuntimePolicy(),
            httpAllowedHosts = allowedHttpHosts.toSet(),
            reapplyShield = false,
        )
        session.controller.attach(created)
        enforceHibernationPool()
        return created
    }

    fun getActiveWebView(): AsmoWebView? {
        val activeId = _workspaceState.value.activeTabId ?: return null
        return sessions[activeId]?.webView
    }

    fun getRetainedWebViews(): List<Pair<String, AsmoWebView>> {
        return sessions.entries.mapNotNull { (id, session) ->
            session.webView?.let { view -> id to view }
        }
    }

    fun activeController(): BrowserController? {
        val activeId = _workspaceState.value.activeTabId ?: return null
        return sessions[activeId]?.controller
    }

    fun loadInput(input: String) {
        val controller = activeController()
        if (controller != null) {
            controller.loadInput(input)
            return
        }
        val resolved = UrlResolver.resolve(
            rawInput = input,
            searchEngine = _workspaceState.value.preferences.searchEngine,
        ) ?: return
        createTab(initialUrl = resolved, isPrivate = _workspaceState.value.isPrivateMode, switchToNew = true)
    }

    fun goBack(): Boolean = activeController()?.goBack() ?: false

    fun goForward() {
        activeController()?.goForward()
    }

    fun reloadOrStop() {
        val controller = activeController() ?: return
        if (controller.state.value.isLoading) {
            controller.stopLoading()
        } else {
            controller.reload()
        }
    }

    fun toggleDesktopMode() {
        val controller = activeController() ?: return
        val nextEnabled = !controller.state.value.isDesktopMode
        val defaultDesktopScale = _workspaceState.value.preferences.desktopDefaultScale
        controller.setDesktopMode(enabled = nextEnabled, preferredDesktopScale = defaultDesktopScale)
    }

    fun setPageScale(scalePercent: Int) {
        val clamped = AppConfig.clampPageScalePercent(scalePercent)
        val controller = activeController() ?: return
        controller.setPageScale(clamped)
        if (controller.state.value.isDesktopMode) {
            preferencesStore.saveDesktopDefaultScale(clamped)
            _workspaceState.update { current ->
                current.copy(
                    preferences = current.preferences.copy(desktopDefaultScale = clamped),
                )
            }
        }
    }

    fun setDesktopDefaultScale(scalePercent: Int) {
        val clamped = AppConfig.clampPageScalePercent(scalePercent)
        preferencesStore.saveDesktopDefaultScale(clamped)
        _workspaceState.update { current ->
            current.copy(
                preferences = current.preferences.copy(desktopDefaultScale = clamped),
            )
        }
        val active = activeController()
        if (active != null && active.state.value.isDesktopMode) {
            active.setPageScale(clamped)
        }
    }

    fun setViewportMode(mode: BottomBarViewportMode) {
        if (_workspaceState.value.preferences.viewportMode == mode) return
        preferencesStore.saveViewportMode(mode)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(viewportMode = mode))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun updateActiveFooterLift(barLiftCssPx: Int, scrollPadCssPx: Int) {
        if (footerLiftCssPx == barLiftCssPx && footerScrollPadCssPx == scrollPadCssPx) return
        footerLiftCssPx = barLiftCssPx
        footerScrollPadCssPx = scrollPadCssPx
        activeController()?.updateFooterLift(barLiftCssPx, scrollPadCssPx)
    }

    fun setSearchEngine(engine: SearchEngine) {
        if (_workspaceState.value.preferences.searchEngine == engine) return
        preferencesStore.saveSearchEngine(engine)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(searchEngine = engine))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        if (_workspaceState.value.preferences.appThemeMode == mode) return
        preferencesStore.saveAppThemeMode(mode)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(appThemeMode = mode))
        }
    }

    fun setDarkModeForWebsites(enabled: Boolean) {
        if (_workspaceState.value.preferences.darkModeForWebsites == enabled) return
        preferencesStore.saveDarkModeForWebsites(enabled)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(darkModeForWebsites = enabled))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setUseWebsiteDarkTheme(enabled: Boolean) {
        if (_workspaceState.value.preferences.useWebsiteDarkTheme == enabled) return
        preferencesStore.saveUseWebsiteDarkTheme(enabled)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(useWebsiteDarkTheme = enabled))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setWebDarkIntensityPercent(percent: Int) {
        val clamped = AppConfig.clampDarkIntensityPercent(percent)
        if (_workspaceState.value.preferences.webDarkIntensityPercent == clamped) return
        preferencesStore.saveWebDarkIntensityPercent(clamped)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(webDarkIntensityPercent = clamped))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setWebDarkBrightnessPercent(percent: Int) {
        val clamped = AppConfig.clampDarkBrightnessPercent(percent)
        if (_workspaceState.value.preferences.webDarkBrightnessPercent == clamped) return
        preferencesStore.saveWebDarkBrightnessPercent(clamped)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(webDarkBrightnessPercent = clamped))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setPageTextSizePercent(percent: Int) {
        val clamped = AppConfig.clampTextSizePercent(percent)
        if (_workspaceState.value.preferences.pageTextSizePercent == clamped) return
        preferencesStore.savePageTextSizePercent(clamped)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(pageTextSizePercent = clamped))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setBlockPopups(enabled: Boolean) {
        if (_workspaceState.value.preferences.blockPopups == enabled) return
        preferencesStore.saveBlockPopups(enabled)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(blockPopups = enabled))
        }
        broadcastRuntimePolicy(reapplyShield = true)
    }

    fun setEnableJavaScript(enabled: Boolean) {
        if (_workspaceState.value.preferences.enableJavaScript == enabled) return
        preferencesStore.saveEnableJavaScript(enabled)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(enableJavaScript = enabled))
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setShieldEnabled(enabled: Boolean) {
        shieldRepository.setShieldEnabled(enabled)
        broadcastRuntimePolicy(reapplyShield = true)
        val active = activeController()
        if (active != null && !active.state.value.isHomeScreen) {
            active.reload()
        }
    }

    fun toggleActiveSiteShield(): Boolean {
        val activeTab = _workspaceState.value.activeTab ?: return false
        if (activeTab.isHomeScreen || activeTab.url.isBlank()) return false
        val host = UrlResolver.extractRawHost(activeTab.url) ?: return false
        val nowPaused = shieldRepository.toggleSitePaused(host)
        activeController()?.reload()
        return nowPaused
    }

    fun removePausedShieldDomain(domain: String) {
        shieldRepository.removePausedDomain(domain)
        broadcastRuntimePolicy(reapplyShield = true)
    }

    fun clearPausedShieldDomains() {
        shieldRepository.clearPausedDomains()
        broadcastRuntimePolicy(reapplyShield = true)
    }

    fun inspectClearBrowsingData(): ClearDataSummary {
        val state = _workspaceState.value
        val openNormalTabs = state.profileTabs.values.sumOf { it.size }
        val cacheBytes = computeCacheSizeBytesExcludingUpdates()
        val cookieNote = "Shared WPE WebKit cookie & site storage"
        return ClearDataSummary(
            historyCount = historyRepository.entries.value.size,
            cookieStoreSummary = cookieNote,
            cacheBytes = cacheBytes,
            openNormalTabsCount = openNormalTabs,
        )
    }

    fun clearSelectedBrowsingData(
        clearHistory: Boolean,
        clearCookies: Boolean,
        clearCache: Boolean,
        closeOpenNormalTabs: Boolean,
    ) {
        if (clearHistory) {
            historyRepository.clearAll()
        }
        if (clearCookies) {
            runCatching {
                sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> })
            }
        }
        if (clearCache) {
            clearAppCacheExcludingUpdates()
        }
        if (closeOpenNormalTabs) {
            closeAllNormalTabsAcrossProfiles()
        } else if (clearCookies || clearCache) {
            sessions.values.forEach { session ->
                if (!session.controller.state.value.isHomeScreen) {
                    session.controller.reload()
                }
            }
        }
        saveSessionNow()
    }

    fun clearBrowsingData(closeOpenTabs: Boolean = false) {
        clearSelectedBrowsingData(
            clearHistory = false,
            clearCookies = true,
            clearCache = true,
            closeOpenNormalTabs = closeOpenTabs,
        )
    }

    fun clearDataOnExitIfConfigured() {
        val prefs = _workspaceState.value.preferences
        if (prefs.clearDataOnExit) {
            runCatching {
                sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> })
            }
            clearAppCacheExcludingUpdates()
            historyRepository.clearAll()
        }
        if (prefs.autoClearSecretOnClose) {
            val secretIds = _workspaceState.value.privateTabs.map { it.id }
            secretIds.forEach { destroySession(it) }
        }
        saveSessionNow()
    }

    // Visuals & Motion Preferences
    fun setHomeGradientPreset(preset: HomeGradientPreset) {
        if (_workspaceState.value.preferences.homeGradientPreset == preset) return
        preferencesStore.saveHomeGradientPreset(preset)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(homeGradientPreset = preset)) }
    }

    fun setLucentGlassIntensity(intensity: LucentGlassIntensity) {
        if (_workspaceState.value.preferences.lucentGlassIntensity == intensity) return
        preferencesStore.saveLucentGlassIntensity(intensity)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(lucentGlassIntensity = intensity)) }
    }

    fun setFluidMotionStyle(style: FluidMotionStyle) {
        if (_workspaceState.value.preferences.fluidMotionStyle == style) return
        preferencesStore.saveFluidMotionStyle(style)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(fluidMotionStyle = style)) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        if (_workspaceState.value.preferences.hapticsEnabled == enabled) return
        preferencesStore.saveHapticsEnabled(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(hapticsEnabled = enabled)) }
    }

    fun setFloatingBarLiveBlur(enabled: Boolean) {
        if (_workspaceState.value.preferences.floatingBarLiveBlur == enabled) return
        preferencesStore.saveFloatingBarLiveBlur(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(floatingBarLiveBlur = enabled)) }
    }

    fun resetActiveBarCollapseTrigger() {
        activeController()?.resetBarCollapseTrigger()
    }

    // Secret Mode Lock & Privacy Hygiene
    fun setLockSecretMode(enabled: Boolean) {
        preferencesStore.saveLockSecretMode(enabled)
        _workspaceState.update { current ->
            current.copy(
                preferences = current.preferences.copy(lockSecretMode = enabled),
                isSecretLocked = if (!enabled) false else current.isSecretLocked,
            )
        }
    }

    fun unlockSecretMode() {
        _workspaceState.update { it.copy(isSecretLocked = false) }
    }

    fun onAppBackgrounded(inPipMode: Boolean = false) {
        saveSessionNow()
        val state = _workspaceState.value
        if (state.preferences.lockSecretMode && state.preferences.autoLockSecretOnLeave) {
            _workspaceState.update { it.copy(isSecretLocked = true) }
        }
        if (!inPipMode) {
            sessions.values.forEach { session ->
                if (session.webView != null) {
                    session.controller.pauseMediaAndPolling()
                }
            }
            if (state.preferences.batterySaverMode) {
                enforceHibernationPool()
            }
        }
    }

    fun onAppForegrounded() {
        activeController()?.resumePollingIfActive()
        downloadManager.refreshStatuses()
    }

    fun setAutoLockSecretOnLeave(enabled: Boolean) {
        preferencesStore.saveAutoLockSecretOnLeave(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(autoLockSecretOnLeave = enabled)) }
    }

    fun setBlockSecretScreenshots(enabled: Boolean) {
        preferencesStore.saveBlockSecretScreenshots(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(blockSecretScreenshots = enabled)) }
    }

    fun setAutoClearSecretOnClose(enabled: Boolean) {
        preferencesStore.saveAutoClearSecretOnClose(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(autoClearSecretOnClose = enabled)) }
    }

    fun resetSecretMode() {
        val secretIds = _workspaceState.value.privateTabs.map { it.id }
        secretIds.forEach { destroySession(it) }
        runCatching {
            sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> })
        }
        preferencesStore.saveLockSecretMode(false)
        _workspaceState.update { current ->
            val fallbackProfileId = current.activeProfileId
            val normalList = current.profileTabs[fallbackProfileId].orEmpty()
            val ensuredTabs = if (normalList.isEmpty()) {
                val fresh = buildTabRecord(id = newTabId(), url = "", isPrivate = false)
                createSession(tab = fresh, profileId = fallbackProfileId, isPrivate = false)
                listOf(fresh)
            } else {
                normalList
            }
            val nextNormalId = current.activeNormalTabIds[fallbackProfileId]
                ?.takeIf { id -> ensuredTabs.any { it.id == id } }
                ?: ensuredTabs.first().id

            current.copy(
                isPrivateMode = false,
                privateTabs = emptyList(),
                activePrivateTabId = null,
                isSecretLocked = false,
                profileTabs = current.profileTabs + (fallbackProfileId to ensuredTabs),
                activeNormalTabIds = current.activeNormalTabIds + (fallbackProfileId to nextNormalId),
                preferences = current.preferences.copy(lockSecretMode = false),
            )
        }
        syncActiveVideoState()
        saveSessionNow()
    }

    // Security & Privacy Hub Controls
    fun setSmartAntiTrackingMode(mode: SmartAntiTrackingMode) {
        if (_workspaceState.value.preferences.smartAntiTrackingMode == mode) return
        preferencesStore.saveSmartAntiTrackingMode(mode)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(smartAntiTrackingMode = mode)) }
        broadcastRuntimePolicy(reapplyShield = true)
    }

    fun setHttpsFirstMode(enabled: Boolean) {
        if (_workspaceState.value.preferences.httpsFirstMode == enabled) return
        preferencesStore.saveHttpsFirstMode(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(httpsFirstMode = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setGpcAndDntEnabled(enabled: Boolean) {
        if (_workspaceState.value.preferences.gpcAndDntEnabled == enabled) return
        preferencesStore.saveGpcAndDntEnabled(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(gpcAndDntEnabled = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setBlockAutoRedirects(enabled: Boolean) {
        if (_workspaceState.value.preferences.blockAutoRedirects == enabled) return
        preferencesStore.saveBlockAutoRedirects(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(blockAutoRedirects = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setAskBeforeExternalApps(enabled: Boolean) {
        if (_workspaceState.value.preferences.askBeforeExternalApps == enabled) return
        preferencesStore.saveAskBeforeExternalApps(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(askBeforeExternalApps = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setClearDataOnExit(enabled: Boolean) {
        if (_workspaceState.value.preferences.clearDataOnExit == enabled) return
        preferencesStore.saveClearDataOnExit(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(clearDataOnExit = enabled)) }
    }

    fun resetPrivacyStats() {
        val reset = preferencesStore.resetPrivacyStats()
        _workspaceState.update { it.copy(preferences = it.preferences.copy(privacyStats = reset)) }
    }

    fun resolveSslWarning(proceed: Boolean) {
        val current = _pendingSslWarning.value ?: return
        _pendingSslWarning.value = null
        if (proceed) {
            current.proceed()
        } else {
            current.cancel()
        }
    }

    fun allowHttpFallbackFromSslWarning(originalHttpUrl: String) {
        val current = _pendingSslWarning.value
        _pendingSslWarning.value = null
        current?.cancel()
        val host = UrlResolver.extractRawHost(originalHttpUrl)
        if (host != null) {
            allowedHttpHosts += host
            broadcastRuntimePolicy(reapplyShield = false)
        }
        activeController()?.loadUrl(originalHttpUrl)
    }

    fun dismissExternalAppPrompt() {
        _pendingExternalAppUri.value = null
    }

    // Video Assistant Actions
    fun setVideoAssistantEnabled(enabled: Boolean) {
        if (_workspaceState.value.preferences.videoAssistantEnabled == enabled) return
        preferencesStore.saveVideoAssistantEnabled(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(videoAssistantEnabled = enabled)) }
        if (!enabled) {
            _activeVideoState.value = WebVideoState()
        }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    // Performance & Battery Controls
    fun setBatterySaverMode(enabled: Boolean) {
        if (_workspaceState.value.preferences.batterySaverMode == enabled) return
        preferencesStore.saveBatterySaverMode(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(batterySaverMode = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
        enforceHibernationPool()
    }

    fun setTabHibernationPolicy(policy: TabHibernationPolicy) {
        if (_workspaceState.value.preferences.tabHibernationPolicy == policy) return
        preferencesStore.saveTabHibernationPolicy(policy)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(tabHibernationPolicy = policy)) }
        enforceHibernationPool()
    }

    fun setLightweightAdBlockMode(enabled: Boolean) {
        if (_workspaceState.value.preferences.lightweightAdBlockMode == enabled) return
        preferencesStore.saveLightweightAdBlockMode(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(lightweightAdBlockMode = enabled)) }
        broadcastRuntimePolicy(reapplyShield = true)
    }

    fun setHighRefreshRateEnabled(enabled: Boolean) {
        if (_workspaceState.value.preferences.highRefreshRateEnabled == enabled) return
        preferencesStore.saveHighRefreshRateEnabled(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(highRefreshRateEnabled = enabled)) }
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun setRawEngineMode(enabled: Boolean) {
        if (_workspaceState.value.preferences.rawEngineMode == enabled) return
        preferencesStore.saveRawEngineMode(enabled)
        _workspaceState.update { it.copy(preferences = it.preferences.copy(rawEngineMode = enabled)) }
        broadcastRuntimePolicy(reapplyShield = !enabled)
    }

    fun setPeakDisplayRefreshRateHz(peakHz: Float) {
        val safePeak = peakHz.coerceAtLeast(0f)
        if (peakDisplayRefreshRateHz == safePeak) return
        peakDisplayRefreshRateHz = safePeak
        broadcastRuntimePolicy(reapplyShield = false)
    }

    fun videoTogglePlay() = activeController()?.videoTogglePlay() ?: Unit
    fun videoSeekBy(deltaSec: Float) = activeController()?.videoSeekBy(deltaSec) ?: Unit
    fun videoSeekTo(targetSec: Float) = activeController()?.videoSeekTo(targetSec) ?: Unit
    fun videoCycleSpeed() = activeController()?.videoCycleSpeed() ?: Unit
    fun videoToggleMute() = activeController()?.videoToggleMute() ?: Unit
    fun videoToggleAspectFill() = activeController()?.videoToggleAspectFill() ?: Unit
    fun videoSetFullscreen(enable: Boolean) = activeController()?.videoSetFullscreen(enable) ?: Unit

    fun dismissCustomVideoView() {
        val pair = _customVideoView.value ?: return
        _customVideoView.value = null
        runCatching { pair.second.invoke() }
    }

    fun toggleActiveTabBookmark(): Boolean {
        val tab = _workspaceState.value.activeTab ?: return false
        if (tab.isHomeScreen || tab.url.isBlank()) return false

        val existing = _workspaceState.value.preferences.bookmarks
        val alreadyBookmarked = existing.any { it.url == tab.url }
        val updated = if (alreadyBookmarked) {
            existing.filterNot { it.url == tab.url }
        } else {
            val entry = BookmarkEntry(
                id = UUID.randomUUID().toString(),
                title = tab.title.ifBlank { tab.displayDomain },
                url = tab.url,
                createdAtMs = System.currentTimeMillis(),
            )
            listOf(entry) + existing
        }
        preferencesStore.saveBookmarks(updated)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(bookmarks = updated))
        }
        return !alreadyBookmarked
    }

    fun removeBookmark(bookmarkId: String) {
        val updated = _workspaceState.value.preferences.bookmarks.filterNot { it.id == bookmarkId }
        preferencesStore.saveBookmarks(updated)
        _workspaceState.update { current ->
            current.copy(preferences = current.preferences.copy(bookmarks = updated))
        }
    }

    fun openBookmark(bookmark: BookmarkEntry) {
        loadInput(bookmark.url)
    }

    // Browsing History
    fun openHistoryEntry(entry: HistoryEntry) {
        loadInput(entry.url)
    }

    fun deleteHistoryEntry(entryId: String) {
        historyRepository.deleteEntry(entryId)
    }

    fun clearAllHistory() {
        historyRepository.clearAll()
    }

    // Downloads
    fun enqueueDownload(
        url: String,
        suggestedFileName: String? = null,
        referer: String? = null,
        userAgent: String? = null,
        cookieHeader: String? = null,
    ): DownloadItem? {
        val state = _workspaceState.value
        val activeTab = state.activeTab
        val resolvedReferer = if (!state.isPrivateMode) {
            referer ?: activeTab?.url?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val resolvedUa = userAgent ?: getActiveWebView()?.settings?.userAgentString
        val resolvedCookie = if (!state.isPrivateMode) cookieHeader else null
        return downloadManager.enqueueDownload(
            url = url,
            suggestedFileName = suggestedFileName,
            referer = resolvedReferer,
            userAgent = resolvedUa,
            cookieHeader = resolvedCookie,
        )
    }

    fun refreshDownloads() {
        downloadManager.refreshStatuses()
    }

    fun openDownload(item: DownloadItem): Boolean {
        return downloadManager.openDownload(item)
    }

    fun cancelDownload(item: DownloadItem) {
        downloadManager.cancelDownload(item)
    }

    fun retryDownload(item: DownloadItem): DownloadItem? {
        val resolvedUa = getActiveWebView()?.settings?.userAgentString
        return downloadManager.retryDownload(item, userAgent = resolvedUa)
    }

    fun deleteDownload(item: DownloadItem) {
        downloadManager.deleteDownload(item)
    }

    // Find in Page
    fun findInPage(query: String, activeIndex: Int, onResult: (activeZeroIdx: Int, totalMatches: Int) -> Unit) {
        activeController()?.findInPage(query, activeIndex, onResult) ?: onResult(0, 0)
    }

    fun clearFindInPage() {
        activeController()?.clearFindInPage()
    }

    // Long-press Link / Image Context Menu
    fun dismissContextMenu() {
        _pendingContextMenu.value = null
    }

    fun openUrlInNewForegroundTab(url: String): String {
        return createTab(
            initialUrl = url,
            isPrivate = _workspaceState.value.isPrivateMode,
            switchToNew = true,
        )
    }

    fun openUrlInBackgroundTab(url: String): String {
        return createTab(
            initialUrl = url,
            isPrivate = _workspaceState.value.isPrivateMode,
            switchToNew = false,
        )
    }

    fun openUrlInSecretTab(url: String): String {
        return createTab(
            initialUrl = url,
            isPrivate = true,
            switchToNew = true,
        )
    }

    fun openUrlInProfileTab(profileId: String, url: String): String? {
        val current = _workspaceState.value
        if (current.profiles.none { it.id == profileId }) return null
        captureActiveTabPreview(onComplete = { enforceHibernationPool() })
        profileStore.saveActiveProfileId(profileId)
        val newTab = buildTabRecord(
            id = newTabId(),
            url = url,
            isPrivate = false,
        )
        createSession(tab = newTab, profileId = profileId, isPrivate = false)
        _workspaceState.update { state ->
            val existing = state.profileTabs[profileId].orEmpty()
            state.copy(
                activeProfileId = profileId,
                isPrivateMode = false,
                profileTabs = state.profileTabs + (profileId to (existing + newTab)),
                activeNormalTabIds = state.activeNormalTabIds + (profileId to newTab.id),
            )
        }
        syncActiveVideoState()
        saveSessionNow()
        return newTab.id
    }

    // Home Screen Shortcuts
    fun addHomeShortcut(title: String, rawUrl: String): Boolean {
        val next = HomeShortcutCodec.addShortcut(_workspaceState.value.homeShortcuts, title, rawUrl)
            ?: return false
        shortcutStore.saveShortcuts(next)
        _workspaceState.update { it.copy(homeShortcuts = next) }
        return true
    }

    fun removeHomeShortcut(shortcutId: String) {
        val next = HomeShortcutCodec.removeShortcut(_workspaceState.value.homeShortcuts, shortcutId)
        shortcutStore.saveShortcuts(next)
        _workspaceState.update { it.copy(homeShortcuts = next) }
    }

    fun restoreDefaultHomeShortcuts() {
        val next = HomeShortcutCodec.restoreDefaults()
        shortcutStore.saveShortcuts(next)
        _workspaceState.update { it.copy(homeShortcuts = next) }
    }

    // Default Browser / External HTTP(S) Intent
    fun openExternalIntentUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        return createTab(
            initialUrl = clean,
            isPrivate = false,
            switchToNew = true,
        )
    }

    fun captureActiveTabPreview(onComplete: (() -> Unit)? = null) {
        val activeId = _workspaceState.value.activeTabId
        if (activeId == null) {
            onComplete?.invoke()
            return
        }
        val controller = sessions[activeId]?.controller
        if (controller == null) {
            onComplete?.invoke()
            return
        }
        controller.capturePreview { bitmap ->
            if (bitmap != null) {
                updateTabPreview(activeId, bitmap)
            }
            onComplete?.invoke()
        }
    }

    fun switchTab(tabId: String) {
        val current = _workspaceState.value
        if (current.activeTabId == tabId) return

        val isPrivateTarget = current.privateTabs.any { it.id == tabId }
        val targetProfileId = if (isPrivateTarget) {
            current.activeProfileId
        } else {
            current.profileTabs.entries.firstOrNull { (_, tabs) -> tabs.any { it.id == tabId } }?.key
                ?: current.activeProfileId
        }

        touchMruTab(tabId)
        captureActiveTabPreview(onComplete = { enforceHibernationPool() })

        _workspaceState.update { state ->
            if (isPrivateTarget) {
                state.copy(
                    isPrivateMode = true,
                    activePrivateTabId = tabId,
                )
            } else {
                state.copy(
                    isPrivateMode = false,
                    activeProfileId = targetProfileId,
                    activeNormalTabIds = state.activeNormalTabIds + (targetProfileId to tabId),
                )
            }
        }
        syncActiveVideoState()
        saveSessionNow()
    }

    fun switchAdjacentTab(delta: Int): Boolean {
        val state = _workspaceState.value
        val tabs = state.currentSpaceTabs
        if (tabs.isEmpty()) return false
        val currentIndex = state.activeTabIndex.coerceAtLeast(0)
        val targetIndex = currentIndex + delta

        if (targetIndex in tabs.indices) {
            switchTab(tabs[targetIndex].id)
            return true
        }
        return false
    }

    fun createTab(
        initialUrl: String = "",
        isPrivate: Boolean = _workspaceState.value.isPrivateMode,
        switchToNew: Boolean = true,
    ): String {
        if (switchToNew) {
            captureActiveTabPreview(onComplete = { enforceHibernationPool() })
        }

        val currentProfileId = _workspaceState.value.activeProfileId
        val newTab = buildTabRecord(
            id = newTabId(),
            url = initialUrl,
            isPrivate = isPrivate,
        )
        touchMruTab(newTab.id)
        createSession(
            tab = newTab,
            profileId = if (isPrivate) null else currentProfileId,
            isPrivate = isPrivate,
        )

        _workspaceState.update { state ->
            if (isPrivate) {
                state.copy(
                    isPrivateMode = if (switchToNew) true else state.isPrivateMode,
                    privateTabs = state.privateTabs + newTab,
                    activePrivateTabId = if (switchToNew || state.activePrivateTabId == null) {
                        newTab.id
                    } else {
                        state.activePrivateTabId
                    },
                )
            } else {
                val existing = state.profileTabs[currentProfileId].orEmpty()
                state.copy(
                    isPrivateMode = if (switchToNew) false else state.isPrivateMode,
                    profileTabs = state.profileTabs + (currentProfileId to (existing + newTab)),
                    activeNormalTabIds = if (switchToNew || state.activeNormalTabIds[currentProfileId] == null) {
                        state.activeNormalTabIds + (currentProfileId to newTab.id)
                    } else {
                        state.activeNormalTabIds
                    },
                )
            }
        }
        if (switchToNew) {
            syncActiveVideoState()
        }
        saveSessionNow()
        return newTab.id
    }

    fun closeTab(tabId: String) {
        val state = _workspaceState.value
        val isPrivateTab = state.privateTabs.any { it.id == tabId }
        val ownerProfileId = if (isPrivateTab) {
            null
        } else {
            state.profileTabs.entries.firstOrNull { (_, list) -> list.any { it.id == tabId } }?.key
        }

        destroySession(tabId)

        if (isPrivateTab) {
            val remainingSecretCount = state.privateTabs.count { it.id != tabId }
            _workspaceState.update { current ->
                val idx = current.privateTabs.indexOfFirst { it.id == tabId }
                val remaining = current.privateTabs.filterNot { it.id == tabId }
                val nextActive = when {
                    remaining.isEmpty() -> null
                    current.activePrivateTabId == tabId ->
                        remaining[idx.coerceAtMost(remaining.lastIndex)].id
                    else -> current.activePrivateTabId
                }
                current.copy(
                    privateTabs = remaining,
                    activePrivateTabId = nextActive,
                )
            }
            if (remainingSecretCount == 0 && state.preferences.autoClearSecretOnClose) {
                runCatching { sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> }) }
            }
            syncActiveVideoState()
            return
        }

        val profileId = ownerProfileId ?: return
        val existingList = state.profileTabs[profileId].orEmpty()
        val closedIdx = existingList.indexOfFirst { it.id == tabId }
        val remaining = existingList.filterNot { it.id == tabId }

        if (remaining.isEmpty()) {
            val replacement = buildTabRecord(
                id = newTabId(),
                url = "",
                isPrivate = false,
            )
            createSession(tab = replacement, profileId = profileId, isPrivate = false)
            _workspaceState.update { current ->
                current.copy(
                    profileTabs = current.profileTabs + (profileId to listOf(replacement)),
                    activeNormalTabIds = current.activeNormalTabIds + (profileId to replacement.id),
                )
            }
            } else {
                _workspaceState.update { current ->
                    val nextActive = if (current.activeNormalTabIds[profileId] == tabId) {
                        remaining[closedIdx.coerceAtMost(remaining.lastIndex)].id
                    } else {
                        current.activeNormalTabIds[profileId] ?: remaining.first().id
                    }
                    current.copy(
                        profileTabs = current.profileTabs + (profileId to remaining),
                        activeNormalTabIds = current.activeNormalTabIds + (profileId to nextActive),
                    )
                }
            }
            saveSessionNow()
        }

    fun closeAllTabsInCurrentSpace() {
        val state = _workspaceState.value
        if (state.isPrivateMode) {
            state.privateTabs.forEach { destroySession(it.id) }
            _workspaceState.update { current ->
                current.copy(
                    privateTabs = emptyList(),
                    activePrivateTabId = null,
                )
            }
            if (state.preferences.autoClearSecretOnClose) {
                runCatching { sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> }) }
            }
            syncActiveVideoState()
        } else {
            val profileId = state.activeProfileId
            state.profileTabs[profileId].orEmpty().forEach { destroySession(it.id) }
            val replacement = buildTabRecord(
                id = newTabId(),
                url = "",
                isPrivate = false,
            )
            createSession(tab = replacement, profileId = profileId, isPrivate = false)
            _workspaceState.update { current ->
                current.copy(
                    profileTabs = current.profileTabs + (profileId to listOf(replacement)),
                    activeNormalTabIds = current.activeNormalTabIds + (profileId to replacement.id),
                )
            }
            saveSessionNow()
        }
    }

    fun setPrivateMode(enabled: Boolean) {
        if (_workspaceState.value.isPrivateMode == enabled) return
        captureActiveTabPreview(onComplete = { enforceHibernationPool() })
        val wasPrivate = _workspaceState.value.isPrivateMode
        _workspaceState.update { current ->
            if (!enabled) {
                val shouldAutoLock = current.preferences.lockSecretMode && current.preferences.autoLockSecretOnLeave
                val profileId = current.activeProfileId
                val existing = current.profileTabs[profileId].orEmpty()
                if (existing.isEmpty()) {
                    val fresh = buildTabRecord(
                        id = newTabId(),
                        url = "",
                        isPrivate = false,
                    )
                    createSession(tab = fresh, profileId = profileId, isPrivate = false)
                    current.copy(
                        isPrivateMode = false,
                        isSecretLocked = if (wasPrivate && shouldAutoLock) true else current.isSecretLocked,
                        profileTabs = current.profileTabs + (profileId to listOf(fresh)),
                        activeNormalTabIds = current.activeNormalTabIds + (profileId to fresh.id),
                    )
                } else {
                    current.copy(
                        isPrivateMode = false,
                        isSecretLocked = if (wasPrivate && shouldAutoLock) true else current.isSecretLocked,
                    )
                }
            } else {
                current.copy(isPrivateMode = true)
            }
        }
        if (wasPrivate && !enabled && _workspaceState.value.preferences.autoClearSecretOnClose) {
            runCatching { sharedWpeContext?.cookieManager?.removeAllCookies(WPECallback { _ -> }) }
        }
        syncActiveVideoState()
        saveSessionNow()
    }

    fun ensureTabBeforeLeavingOverview() {
        val state = _workspaceState.value
        if (state.isPrivateMode && state.privateTabs.isEmpty()) {
            _workspaceState.update { it.copy(isPrivateMode = false) }
        }
    }

    fun selectProfile(profileId: String) {
        val current = _workspaceState.value
        if (current.profiles.none { it.id == profileId }) return

        captureActiveTabPreview(onComplete = { enforceHibernationPool() })
        profileStore.saveActiveProfileId(profileId)

        val existingTabs = current.profileTabs[profileId].orEmpty()
        if (existingTabs.isEmpty()) {
            val fresh = buildTabRecord(
                id = newTabId(),
                url = "",
                isPrivate = false,
            )
            createSession(tab = fresh, profileId = profileId, isPrivate = false)
            _workspaceState.update { state ->
                state.copy(
                    activeProfileId = profileId,
                    isPrivateMode = false,
                    profileTabs = state.profileTabs + (profileId to listOf(fresh)),
                    activeNormalTabIds = state.activeNormalTabIds + (profileId to fresh.id),
                )
            }
            } else {
                _workspaceState.update { state ->
                    state.copy(
                        activeProfileId = profileId,
                        isPrivateMode = false,
                        activeNormalTabIds = state.activeNormalTabIds + (
                            profileId to (state.activeNormalTabIds[profileId] ?: existingTabs.first().id)
                        ),
                    )
                }
            }
            saveSessionNow()
        }

    fun createProfile(
        name: String,
        iconKey: ProfileIconKey,
        accentTint: Long,
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false

        val newProfile = BrowserProfile(
            id = "profile_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            iconKey = iconKey,
            accentTint = accentTint,
            isDefault = false,
        )
        val updatedProfiles = _workspaceState.value.profiles + newProfile
        profileStore.saveProfiles(updatedProfiles)
        profileStore.saveActiveProfileId(newProfile.id)

        val initialTab = buildTabRecord(
            id = newTabId(),
            url = "",
            isPrivate = false,
        )
        createSession(tab = initialTab, profileId = newProfile.id, isPrivate = false)

        _workspaceState.update { state ->
            state.copy(
                profiles = updatedProfiles,
                activeProfileId = newProfile.id,
                isPrivateMode = false,
                profileTabs = state.profileTabs + (newProfile.id to listOf(initialTab)),
                activeNormalTabIds = state.activeNormalTabIds + (newProfile.id to initialTab.id),
            )
        }
        saveSessionNow()
        return true
    }

    fun deleteProfile(profileId: String) {
        if (profileId == BrowserProfile.DEFAULT_PROFILE_ID) return
        val current = _workspaceState.value
        val target = current.profiles.firstOrNull { it.id == profileId } ?: return
        if (target.isDefault) return

        current.profileTabs[profileId].orEmpty().forEach { destroySession(it.id) }

        val updatedProfiles = current.profiles.filterNot { it.id == profileId }
        profileStore.saveProfiles(updatedProfiles)

        val nextActiveProfileId = if (current.activeProfileId == profileId) {
            BrowserProfile.DEFAULT_PROFILE_ID
        } else {
            current.activeProfileId
        }
        profileStore.saveActiveProfileId(nextActiveProfileId)

        _workspaceState.update { state ->
            state.copy(
                profiles = updatedProfiles,
                activeProfileId = nextActiveProfileId,
                profileTabs = state.profileTabs - profileId,
                activeNormalTabIds = state.activeNormalTabIds - profileId,
            )
        }
        if (nextActiveProfileId == BrowserProfile.DEFAULT_PROFILE_ID &&
            _workspaceState.value.profileTabs[nextActiveProfileId].isNullOrEmpty()
        ) {
            selectProfile(BrowserProfile.DEFAULT_PROFILE_ID)
        }
        saveSessionNow()
    }

    fun destroyAll() {
        sessions.keys.toList().forEach { destroySession(it) }
        downloadManager.destroy()
        runCatching { sharedWpeContext?.destroy() }
        sharedWpeContext = null
    }

    private fun buildRuntimePolicy(): WebPageRuntimePolicy {
        val prefs = _workspaceState.value.preferences
        return WebPageRuntimePolicy(
            searchEngine = prefs.searchEngine,
            viewportMode = prefs.viewportMode,
            darkModeForWebsites = prefs.darkModeForWebsites,
            useWebsiteDarkTheme = prefs.useWebsiteDarkTheme,
            webDarkIntensityPercent = prefs.webDarkIntensityPercent,
            webDarkBrightnessPercent = prefs.webDarkBrightnessPercent,
            pageTextSizePercent = prefs.pageTextSizePercent,
            blockPopups = prefs.blockPopups,
            enableJavaScript = prefs.enableJavaScript,
            footerLiftCssPx = footerLiftCssPx,
            footerScrollPadCssPx = footerScrollPadCssPx,
            smartAntiTrackingMode = prefs.smartAntiTrackingMode,
            httpsFirstMode = prefs.httpsFirstMode,
            gpcAndDntEnabled = prefs.gpcAndDntEnabled,
            blockAutoRedirects = prefs.blockAutoRedirects,
            askBeforeExternalApps = prefs.askBeforeExternalApps,
            videoAssistantEnabled = prefs.videoAssistantEnabled,
            batterySaverMode = prefs.batterySaverMode,
            lightweightAdBlockMode = prefs.lightweightAdBlockMode,
            highRefreshRateEnabled = prefs.highRefreshRateEnabled,
            rawEngineMode = prefs.rawEngineMode,
            peakRefreshRateHz = peakDisplayRefreshRateHz,
        )
    }

    private fun touchMruTab(tabId: String) {
        mruTabOrder.remove(tabId)
        mruTabOrder.add(0, tabId)
    }

    private fun enforceHibernationPool() {
        val state = _workspaceState.value
        val activeId = state.activeTabId
        val warmTabIds = sessions.entries.mapNotNull { (id, s) -> if (s.webView != null) id else null }.toSet()
        if (warmTabIds.isEmpty()) return

        val protectedIds = buildSet {
            if (activeId != null && _activeVideoState.value.isFullscreen) {
                add(activeId)
            }
        }
        val maxWarm = TabHibernationPool.effectiveMaxWarmViews(
            policy = state.preferences.tabHibernationPolicy,
            batterySaverMode = state.preferences.batterySaverMode,
        )
        val evictIds = TabHibernationPool.selectTabsToHibernate(
            mruOrder = mruTabOrder,
            warmTabIds = warmTabIds,
            activeTabId = activeId,
            protectedTabIds = protectedIds,
            maxWarmViews = maxWarm,
        )
        evictIds.forEach { evictId ->
            val session = sessions[evictId] ?: return@forEach
            session.controller.hibernateView()
            session.webView = null
        }
    }

    private fun broadcastRuntimePolicy(reapplyShield: Boolean) {
        val policy = buildRuntimePolicy()
        val allowed = allowedHttpHosts.toSet()
        sessions.values.forEach { session ->
            session.controller.updateRuntimePolicy(
                policy = policy,
                httpAllowedHosts = allowed,
                reapplyShield = reapplyShield,
            )
        }
    }

    private fun syncActiveVideoState() {
        _activeVideoState.value = activeController()?.videoState?.value ?: WebVideoState()
        _pendingSslWarning.value = null
        _pendingExternalAppUri.value = null
        _pendingContextMenu.value = null
    }

    private fun bumpPrivacyStats(
        trackersDelta: Long = 0L,
        popupsDelta: Long = 0L,
        httpsDelta: Long = 0L,
        adActivityDelta: Int = 0,
    ) {
        val updated = preferencesStore.incrementPrivacyCounters(
            trackersDelta = trackersDelta,
            popupsDelta = popupsDelta,
            httpsDelta = httpsDelta,
            adActivityDelta = adActivityDelta,
        )
        _workspaceState.update { it.copy(preferences = it.preferences.copy(privacyStats = updated)) }
    }

    private fun createSession(
        tab: BrowserTab,
        profileId: String?,
        isPrivate: Boolean,
    ) {
        val controller = BrowserController(
            initialUrl = tab.url,
            initialTitle = tab.title,
            initialDesktopMode = tab.isDesktopMode,
            initialPageScalePercent = tab.pageScalePercent,
            shieldRepository = shieldRepository,
        )
        controller.updateRuntimePolicy(
            policy = buildRuntimePolicy(),
            httpAllowedHosts = allowedHttpHosts.toSet(),
            reapplyShield = false,
        )
        controller.onPageVisited = { visitedUrl, visitedTitle ->
            historyRepository.recordVisit(visitedUrl, visitedTitle, isPrivate)
        }
        controller.onDownloadRequested = { req ->
            downloadManager.enqueueDownload(
                url = req.url,
                suggestedFileName = req.suggestedFileName,
                referer = if (isPrivate) null else req.referer,
                userAgent = req.userAgent,
                cookieHeader = if (isPrivate) null else req.cookieHeader,
            )
        }
        controller.onContextMenuRequested = { menu ->
            if (_workspaceState.value.activeTabId == tab.id) {
                _pendingContextMenu.value = menu
            }
        }
        controller.onShieldBlockedDelta = { delta ->
            shieldRepository.addBlockedDelta(delta)
            bumpPrivacyStats(adActivityDelta = delta.toInt())
        }
        controller.onTrackersStrippedDelta = { delta ->
            bumpPrivacyStats(trackersDelta = delta)
        }
        controller.onPopupsBlockedDelta = { delta ->
            bumpPrivacyStats(popupsDelta = delta)
        }
        controller.onHttpsUpgradeDetected = {
            bumpPrivacyStats(httpsDelta = 1L)
        }
        controller.onExternalAppRequested = { uri ->
            if (_workspaceState.value.activeTabId == tab.id) {
                _pendingExternalAppUri.value = uri
            }
        }
        controller.onSslWarning = { warning ->
            if (_workspaceState.value.activeTabId == tab.id) {
                _pendingSslWarning.value = warning
            } else {
                warning.cancel()
            }
        }
        controller.onCustomViewStateChanged = { customView, hideCallback ->
            if (_workspaceState.value.activeTabId == tab.id) {
                _customVideoView.value = if (customView != null && hideCallback != null) {
                    customView to hideCallback
                } else {
                    null
                }
            } else if (hideCallback != null) {
                hideCallback.invoke()
            }
        }
        controller.onVideoStateChanged = { nextVideo ->
            if (_workspaceState.value.activeTabId == tab.id) {
                _activeVideoState.value = nextVideo
            }
        }
        controller.onPageVisualReady = {
            if (_workspaceState.value.activeTabId == tab.id) {
                controller.capturePreview { bitmap ->
                    if (bitmap != null) {
                        updateTabPreview(tab.id, bitmap)
                    }
                }
            }
        }
        var lastSavedUrl = tab.url
        var lastSavedTitle = tab.title
        var lastSavedHome = tab.isHomeScreen
        var lastSavedDesktop = tab.isDesktopMode
        var lastSavedScale = tab.pageScalePercent
        val job = scope.launch {
            controller.state.collect { browserState ->
                updateTabFromController(tab.id, browserState)
                val structuralChange = browserState.currentUrl != lastSavedUrl ||
                    browserState.title != lastSavedTitle ||
                    browserState.isHomeScreen != lastSavedHome ||
                    browserState.isDesktopMode != lastSavedDesktop ||
                    browserState.pageScalePercent != lastSavedScale
                if (!isPrivate && structuralChange && !browserState.isLoading) {
                    lastSavedUrl = browserState.currentUrl
                    lastSavedTitle = browserState.title
                    lastSavedHome = browserState.isHomeScreen
                    lastSavedDesktop = browserState.isDesktopMode
                    lastSavedScale = browserState.pageScalePercent
                    saveSessionNow()
                }
            }
        }
        sessions[tab.id] = TabSession(
            profileId = profileId,
            isPrivate = isPrivate,
            controller = controller,
            observerJob = job,
        )
    }

    private fun destroySession(tabId: String) {
        mruTabOrder.remove(tabId)
        val session = sessions.remove(tabId) ?: return
        session.observerJob?.cancel()
        session.controller.destroy()
        session.webView = null
    }

    private fun updateTabFromController(tabId: String, browserState: BrowserState) {
        val domain = if (browserState.isHomeScreen) {
            "Search or enter URL"
        } else {
            UrlResolver.extractDisplayDomain(browserState.currentUrl)
        }
        val displayTitle = if (browserState.isHomeScreen) {
            "Home"
        } else {
            browserState.title.takeIf { it.isNotBlank() } ?: domain
        }
        val progressFraction = (browserState.progress / 100f).coerceIn(0f, 1f)

        mutateTab(tabId) { tab ->
            tab.copy(
                title = displayTitle,
                url = browserState.currentUrl,
                displayDomain = domain,
                loadingProgress = progressFraction,
                isLoading = browserState.isLoading,
                canGoBack = browserState.canGoBack,
                canGoForward = browserState.canGoForward,
                isDesktopMode = browserState.isDesktopMode,
                pageScalePercent = browserState.pageScalePercent,
                isHomeScreen = browserState.isHomeScreen,
                isAtTop = browserState.isAtTop,
                savedScrollY = browserState.scrollY,
                scrollDirection = browserState.scrollDirection,
                scrollEventSeq = browserState.scrollEventSeq,
                barSignal = browserState.barSignal,
                barSignalSeq = browserState.barSignalSeq,
                blockedAdsCount = browserState.blockedAdsCount,
                loadError = browserState.loadError,
            )
        }
    }

    private fun closeAllNormalTabsAcrossProfiles() {
        val current = _workspaceState.value
        val updatedTabs = linkedMapOf<String, List<BrowserTab>>()
        val updatedActiveIds = linkedMapOf<String, String>()
        current.profiles.forEach { profile ->
            current.profileTabs[profile.id].orEmpty().forEach { destroySession(it.id) }
            val fresh = buildTabRecord(id = newTabId(), url = "", isPrivate = false)
            createSession(tab = fresh, profileId = profile.id, isPrivate = false)
            updatedTabs[profile.id] = listOf(fresh)
            updatedActiveIds[profile.id] = fresh.id
        }
        _workspaceState.update { state ->
            state.copy(
                profileTabs = updatedTabs,
                activeNormalTabIds = updatedActiveIds,
            )
        }
    }

    private fun saveSessionNow() {
        sessionStore.saveWorkspace(_workspaceState.value)
    }

    private fun computeCacheSizeBytesExcludingUpdates(): Long {
        fun dirSize(file: File): Long {
            if (!file.exists()) return 0L
            if (file.isFile) return file.length()
            return file.listFiles()?.sumOf { child -> dirSize(child) } ?: 0L
        }
        return runCatching {
            appContext.cacheDir.listFiles()
                ?.filter { it.name != "updates" }
                ?.sumOf { dirSize(it) } ?: 0L
        }.getOrDefault(0L)
    }

    private fun clearAppCacheExcludingUpdates() {
        runCatching {
            appContext.cacheDir.listFiles()?.forEach { file ->
                if (file.name != "updates") {
                    file.deleteRecursively()
                }
            }
        }
    }

    private fun updateTabPreview(tabId: String, bitmap: Bitmap) {
        mutateTab(tabId) { tab -> tab.copy(previewBitmap = bitmap) }
    }

    private inline fun mutateTab(tabId: String, crossinline transform: (BrowserTab) -> BrowserTab) {
        _workspaceState.update { state ->
            val privateIdx = state.privateTabs.indexOfFirst { it.id == tabId }
            if (privateIdx >= 0) {
                val updated = state.privateTabs.toMutableList()
                updated[privateIdx] = transform(updated[privateIdx])
                return@update state.copy(privateTabs = updated)
            }

            var updatedProfileTabs: Map<String, List<BrowserTab>>? = null
            for ((profileId, list) in state.profileTabs) {
                val idx = list.indexOfFirst { it.id == tabId }
                if (idx >= 0) {
                    val mutable = list.toMutableList()
                    mutable[idx] = transform(mutable[idx])
                    updatedProfileTabs = state.profileTabs + (profileId to mutable)
                    break
                }
            }
            if (updatedProfileTabs != null) {
                state.copy(profileTabs = updatedProfileTabs)
            } else {
                state
            }
        }
    }

    private fun buildTabRecord(
        id: String,
        url: String,
        isPrivate: Boolean,
        titleOverride: String? = null,
        isDesktopMode: Boolean = false,
        pageScalePercent: Int = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
    ): BrowserTab {
        val isHome = url.isBlank()
        val domain = if (isHome) "Search or enter URL" else UrlResolver.extractDisplayDomain(url)
        val title = if (isHome) "Home" else titleOverride?.takeIf { it.isNotBlank() } ?: domain
        return BrowserTab(
            id = id,
            title = title,
            url = url,
            displayDomain = domain,
            isDesktopMode = isDesktopMode,
            pageScalePercent = pageScalePercent,
            isPrivate = isPrivate,
            isHomeScreen = isHome,
        )
    }

    private fun newTabId(): String = UUID.randomUUID().toString()
}
