package com.asmo.browser

import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.Display
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.fragment.app.FragmentActivity
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.engine.BootCrashBreaker
import com.asmo.browser.engine.DisplayModeSpec
import com.asmo.browser.engine.FluidMotionStyle
import com.asmo.browser.engine.RefreshRatePolicy
import com.asmo.browser.engine.SecretModeAuthManager
import com.asmo.browser.ui.BrowserScreen
import com.asmo.browser.ui.theme.AsmoTheme
import com.asmo.browser.ui.theme.LucentVisualConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val isInPipModeFlow = MutableStateFlow(false)
    private var lastEffectiveHighRefresh: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val recoveredFromCrashLoop = BootCrashBreaker.prepareStartup(this)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleExternalViewIntent(intent)
        }

        setContent {
            LaunchedEffect(Unit) {
                if (recoveredFromCrashLoop) {
                    Toast.makeText(
                        this@MainActivity,
                        "Recovered from a startup issue",
                        Toast.LENGTH_LONG,
                    ).show()
                }
                withFrameNanos { }
                delay(BootCrashBreaker.HEALTHY_UPTIME_MS)
                BootCrashBreaker.markStartupHealthy(this@MainActivity)
            }
            val workspaceState by viewModel.tabManager.workspaceState.collectAsState()
            val updateState by viewModel.appUpdater.uiState.collectAsState()
            val historyEntries by viewModel.tabManager.historyEntries.collectAsState()
            val downloadRecords by viewModel.tabManager.downloadRecords.collectAsState()
            val activeDownloads by viewModel.tabManager.activeDownloads.collectAsState()
            val activeVideoState by viewModel.tabManager.activeVideoState.collectAsState()
            val pendingSslWarning by viewModel.tabManager.pendingSslWarning.collectAsState()
            val pendingExternalAppUri by viewModel.tabManager.pendingExternalAppUri.collectAsState()
            val pendingContextMenu by viewModel.tabManager.pendingContextMenu.collectAsState()
            val customVideoView by viewModel.tabManager.customVideoView.collectAsState()
            val isInPipMode by isInPipModeFlow.collectAsState()

            var secretLockFeedback by remember { mutableStateOf<String?>(null) }
            var downloadToastMessage by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(viewModel.appUpdater) {
                viewModel.appUpdater.messages.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
            }

            LaunchedEffect(viewModel.tabManager) {
                viewModel.tabManager.downloadEvents.collect { msg ->
                    downloadToastMessage = msg
                }
            }

            LaunchedEffect(downloadToastMessage) {
                if (downloadToastMessage != null) {
                    delay(2500L)
                    downloadToastMessage = null
                }
            }

            // Dynamic screenshot & recents protection (FLAG_SECURE) when Secret Mode is visible
            LaunchedEffect(
                workspaceState.isPrivateMode,
                workspaceState.preferences.blockSecretScreenshots,
            ) {
                if (workspaceState.isPrivateMode && workspaceState.preferences.blockSecretScreenshots) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val darkTheme = when (workspaceState.preferences.appThemeMode) {
                AppThemeMode.FOLLOW_SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            val effectiveMotionStyle = if (workspaceState.preferences.batterySaverMode) {
                FluidMotionStyle.REDUCED
            } else {
                workspaceState.preferences.fluidMotionStyle
            }
            val effectiveHighRefresh = RefreshRatePolicy.effectiveHighRefreshEnabled(
                highRefreshPref = workspaceState.preferences.highRefreshRateEnabled,
                batterySaverMode = workspaceState.preferences.batterySaverMode,
            )
            LaunchedEffect(effectiveHighRefresh) {
                lastEffectiveHighRefresh = effectiveHighRefresh
                applyDisplayRefreshRate(effectiveHighRefresh)
            }
            val visualConfig = LucentVisualConfig(
                glassIntensity = workspaceState.preferences.lucentGlassIntensity,
                motionStyle = effectiveMotionStyle,
                hapticsEnabled = workspaceState.preferences.hapticsEnabled,
                batterySaverMode = workspaceState.preferences.batterySaverMode,
                floatingBarLiveBlur = workspaceState.preferences.floatingBarLiveBlur &&
                    !workspaceState.preferences.rawEngineMode &&
                    !workspaceState.preferences.batterySaverMode,
                rawEngineMode = workspaceState.preferences.rawEngineMode,
            )

            fun requestUnlockSecret() {
                SecretModeAuthManager.authenticate(
                    activity = this@MainActivity,
                    title = "Unlock Secret Mode",
                    subtitle = "Verify identity to view your Secret tabs",
                    onSuccess = {
                        secretLockFeedback = null
                        viewModel.tabManager.unlockSecretMode()
                    },
                    onError = { msg ->
                        secretLockFeedback = msg
                        Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                    },
                )
            }

            fun toggleLockSecretMode(enable: Boolean) {
                if (enable) {
                    SecretModeAuthManager.authenticate(
                        activity = this@MainActivity,
                        title = "Enable Secret Mode Lock",
                        subtitle = "Confirm device lock to protect Secret Mode",
                        onSuccess = {
                            secretLockFeedback = null
                            viewModel.tabManager.setLockSecretMode(true)
                        },
                        onError = { msg ->
                            secretLockFeedback = msg
                            Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                        },
                    )
                } else {
                    secretLockFeedback = null
                    viewModel.tabManager.setLockSecretMode(false)
                }
            }

            AsmoTheme(
                darkTheme = darkTheme,
                visualConfig = visualConfig,
            ) {
                BrowserScreen(
                    workspaceState = workspaceState,
                    updateState = updateState,
                    historyEntries = historyEntries,
                    downloadRecords = downloadRecords,
                    activeDownloads = activeDownloads,
                    downloadToastMessage = downloadToastMessage,
                    activeVideoState = activeVideoState,
                    pendingSslWarning = pendingSslWarning,
                    pendingExternalAppUri = pendingExternalAppUri,
                    pendingContextMenu = pendingContextMenu,
                    customVideoView = customVideoView,
                    isInPipMode = isInPipMode,
                    secretLockFeedbackMessage = secretLockFeedback,
                    getOrCreateWebView = viewModel.tabManager::getOrCreateWebView,
                    getRetainedWebViews = viewModel.tabManager::getRetainedWebViews,
                    onCapturePreview = { viewModel.tabManager.captureActiveTabPreview() },
                    onBack = viewModel.tabManager::goBack,
                    onForward = viewModel.tabManager::goForward,
                    onReloadOrStop = viewModel.tabManager::reloadOrStop,
                    onReturnHome = { viewModel.tabManager.activeController()?.returnToHomeScreen() },
                    onSubmitAddress = viewModel.tabManager::loadInput,
                    onToggleBookmark = viewModel.tabManager::toggleActiveTabBookmark,
                    onOpenBookmark = viewModel.tabManager::openBookmark,
                    onDeleteBookmark = viewModel.tabManager::removeBookmark,
                    onOpenHistoryEntry = viewModel.tabManager::openHistoryEntry,
                    onDeleteHistoryEntry = viewModel.tabManager::deleteHistoryEntry,
                    onClearAllHistory = viewModel.tabManager::clearAllHistory,
                    onRefreshDownloads = viewModel.tabManager::refreshDownloads,
                    onOpenDownload = { item ->
                        if (!viewModel.tabManager.openDownload(item)) {
                            Toast.makeText(this@MainActivity, "No app available to open this file.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onCancelDownload = viewModel.tabManager::cancelDownload,
                    onRetryDownload = { item ->
                        if (viewModel.tabManager.retryDownload(item) == null) {
                            Toast.makeText(this@MainActivity, "Unable to retry download", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onDeleteDownload = viewModel.tabManager::deleteDownload,
                    onFindInPage = viewModel.tabManager::findInPage,
                    onClearFindInPage = viewModel.tabManager::clearFindInPage,
                    onDismissContextMenu = viewModel.tabManager::dismissContextMenu,
                    onOpenNewForegroundTab = { url -> viewModel.tabManager.openUrlInNewForegroundTab(url) },
                    onOpenBackgroundTab = { url ->
                        viewModel.tabManager.openUrlInBackgroundTab(url)
                        Toast.makeText(this@MainActivity, "Opened in background", Toast.LENGTH_SHORT).show()
                    },
                    onOpenSecretTab = { url -> viewModel.tabManager.openUrlInSecretTab(url) },
                    onOpenInProfileTab = { profileId, url ->
                        val name = workspaceState.profiles.firstOrNull { it.id == profileId }?.name ?: "profile"
                        viewModel.tabManager.openUrlInProfileTab(profileId, url)
                        Toast.makeText(this@MainActivity, "Opened in $name", Toast.LENGTH_SHORT).show()
                    },
                    onCopyText = ::copyTextWithFeedback,
                    onDownloadUrl = { url ->
                        if (viewModel.tabManager.enqueueDownload(url) == null) {
                            Toast.makeText(this@MainActivity, "Unable to start download", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onAddHomeShortcut = viewModel.tabManager::addHomeShortcut,
                    onRemoveHomeShortcut = viewModel.tabManager::removeHomeShortcut,
                    onRestoreDefaultHomeShortcuts = viewModel.tabManager::restoreDefaultHomeShortcuts,
                    onSelectTab = viewModel.tabManager::switchTab,
                    onCloseTab = viewModel.tabManager::closeTab,
                    onCloseAllTabs = viewModel.tabManager::closeAllTabsInCurrentSpace,
                    onCreateNewTab = { viewModel.tabManager.createTab() },
                    onSwitchAdjacentTab = viewModel.tabManager::switchAdjacentTab,
                    onSetPrivateMode = viewModel.tabManager::setPrivateMode,
                    onLeaveOverview = viewModel.tabManager::ensureTabBeforeLeavingOverview,
                    onToggleDesktopMode = viewModel.tabManager::toggleDesktopMode,
                    onChangePageScale = viewModel.tabManager::setPageScale,
                    onUpdateFooterLift = viewModel.tabManager::updateActiveFooterLift,
                    onSelectSearchEngine = viewModel.tabManager::setSearchEngine,
                    onSelectAppThemeMode = viewModel.tabManager::setAppThemeMode,
                    onToggleDarkModeForWebsites = viewModel.tabManager::setDarkModeForWebsites,
                    onToggleUseWebsiteDarkTheme = viewModel.tabManager::setUseWebsiteDarkTheme,
                    onChangeWebDarkIntensity = viewModel.tabManager::setWebDarkIntensityPercent,
                    onChangeWebDarkBrightness = viewModel.tabManager::setWebDarkBrightnessPercent,
                    onSelectHomeGradientPreset = viewModel.tabManager::setHomeGradientPreset,
                    onSelectGlassIntensity = viewModel.tabManager::setLucentGlassIntensity,
                    onSelectMotionStyle = viewModel.tabManager::setFluidMotionStyle,
                    onToggleHaptics = viewModel.tabManager::setHapticsEnabled,
                    onToggleFloatingBarLiveBlur = viewModel.tabManager::setFloatingBarLiveBlur,
                    onToggleVideoAssistant = viewModel.tabManager::setVideoAssistantEnabled,
                    onToggleBatterySaverMode = viewModel.tabManager::setBatterySaverMode,
                    onSelectTabHibernationPolicy = viewModel.tabManager::setTabHibernationPolicy,
                    onToggleLightweightAdBlockMode = viewModel.tabManager::setLightweightAdBlockMode,
                    onToggleHighRefreshRate = viewModel.tabManager::setHighRefreshRateEnabled,
                    onToggleRawEngineMode = viewModel.tabManager::setRawEngineMode,
                    onResetBarCollapseTrigger = viewModel.tabManager::resetActiveBarCollapseTrigger,
                    onSelectSmartAntiTracking = viewModel.tabManager::setSmartAntiTrackingMode,
                    onToggleHttpsFirst = viewModel.tabManager::setHttpsFirstMode,
                    onToggleGpcAndDnt = viewModel.tabManager::setGpcAndDntEnabled,
                    onToggleBlockAutoRedirects = viewModel.tabManager::setBlockAutoRedirects,
                    onToggleAskExternalApps = viewModel.tabManager::setAskBeforeExternalApps,
                    onToggleClearDataOnExit = viewModel.tabManager::setClearDataOnExit,
                    onResetPrivacyStats = viewModel.tabManager::resetPrivacyStats,
                    onToggleLockSecretMode = ::toggleLockSecretMode,
                    onToggleAutoLockSecretOnLeave = viewModel.tabManager::setAutoLockSecretOnLeave,
                    onToggleBlockSecretScreenshots = viewModel.tabManager::setBlockSecretScreenshots,
                    onToggleAutoClearSecretOnClose = viewModel.tabManager::setAutoClearSecretOnClose,
                    onResetSecretMode = viewModel.tabManager::resetSecretMode,
                    onRequestUnlockSecret = ::requestUnlockSecret,
                    onResolveSslWarning = viewModel.tabManager::resolveSslWarning,
                    onContinueOverHttpFromSsl = viewModel.tabManager::allowHttpFallbackFromSslWarning,
                    onConfirmExternalApp = ::launchExternalAppUri,
                    onDismissExternalApp = viewModel.tabManager::dismissExternalAppPrompt,
                    onVideoTogglePlay = viewModel.tabManager::videoTogglePlay,
                    onVideoSeekBy = viewModel.tabManager::videoSeekBy,
                    onVideoSeekTo = viewModel.tabManager::videoSeekTo,
                    onVideoCycleSpeed = viewModel.tabManager::videoCycleSpeed,
                    onVideoToggleMute = viewModel.tabManager::videoToggleMute,
                    onVideoToggleAspectFill = viewModel.tabManager::videoToggleAspectFill,
                    onVideoSetFullscreen = viewModel.tabManager::videoSetFullscreen,
                    onDismissCustomVideoView = viewModel.tabManager::dismissCustomVideoView,
                    onEnterPipMode = ::enterVideoPipMode,
                    onToggleShieldEnabled = viewModel.tabManager::setShieldEnabled,
                    onToggleSiteShield = { viewModel.tabManager.toggleActiveSiteShield() },
                    onRemovePausedShieldDomain = viewModel.tabManager::removePausedShieldDomain,
                    onClearPausedShieldDomains = viewModel.tabManager::clearPausedShieldDomains,
                    onSelectViewportMode = viewModel.tabManager::setViewportMode,
                    onChangePageTextSize = viewModel.tabManager::setPageTextSizePercent,
                    onChangeDesktopDefaultScale = viewModel.tabManager::setDesktopDefaultScale,
                    onToggleBlockPopups = viewModel.tabManager::setBlockPopups,
                    onToggleEnableJavaScript = viewModel.tabManager::setEnableJavaScript,
                    onInspectClearData = viewModel.tabManager::inspectClearBrowsingData,
                    onClearSelectedBrowsingData = viewModel.tabManager::clearSelectedBrowsingData,
                    onSharePage = ::sharePage,
                    onSelectProfile = viewModel.tabManager::selectProfile,
                    onCreateProfile = viewModel.tabManager::createProfile,
                    onDeleteProfile = viewModel.tabManager::deleteProfile,
                    onCheckUpdate = viewModel.appUpdater::forceCheck,
                    onConfirmUpdate = viewModel.appUpdater::confirmUpdate,
                    onDismissUpdate = viewModel.appUpdater::dismissDialog,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalViewIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        applyDisplayRefreshRate(lastEffectiveHighRefresh)
        viewModel.appUpdater.onAppResumed()
        viewModel.tabManager.onAppForegrounded()
    }

    private fun applyDisplayRefreshRate(enabled: Boolean) {
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        val activeMode = currentDisplay?.mode
        val specs = currentDisplay?.supportedModes?.map { mode ->
            DisplayModeSpec(
                modeId = mode.modeId,
                physicalWidth = mode.physicalWidth,
                physicalHeight = mode.physicalHeight,
                refreshRate = mode.refreshRate,
            )
        }.orEmpty()
        val bestMode = RefreshRatePolicy.selectBestDisplayMode(
            modes = specs,
            currentWidth = activeMode?.physicalWidth ?: 0,
            currentHeight = activeMode?.physicalHeight ?: 0,
        )
        viewModel.tabManager.setPeakDisplayRefreshRateHz(bestMode?.refreshRate ?: 0f)

        val params = window.attributes
        val nextModeId = if (enabled && bestMode != null) bestMode.modeId else 0
        val nextRate = if (enabled && bestMode != null) bestMode.refreshRate else 0f
        if (params.preferredDisplayModeId != nextModeId || params.preferredRefreshRate != nextRate) {
            params.preferredDisplayModeId = nextModeId
            params.preferredRefreshRate = nextRate
            window.attributes = params
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                window.isFrameRatePowerSavingsBalanced = !enabled
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.tabManager.onAppBackgrounded(inPipMode = isInPictureInPictureMode)
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            BootCrashBreaker.markStartupHealthy(this)
            viewModel.tabManager.clearDataOnExitIfConfigured()
        }
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val prefs = viewModel.tabManager.workspaceState.value.preferences
        val videoState = viewModel.tabManager.activeVideoState.value
        if (prefs.videoAssistantEnabled && videoState.isFullscreen && videoState.isPlaying && !isInPictureInPictureMode) {
            enterVideoPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeFlow.value = isInPictureInPictureMode
    }

    private fun enterVideoPipMode() {
        runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }.onFailure {
            Toast.makeText(this, "Picture-in-Picture is unavailable right now.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchExternalAppUri(rawUri: String) {
        viewModel.tabManager.dismissExternalAppPrompt()
        val intent = runCatching {
            if (rawUri.startsWith("intent:", ignoreCase = true)) {
                Intent.parseUri(rawUri, Intent.URI_INTENT_SCHEME)
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse(rawUri))
            }
        }.getOrNull() ?: return

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching {
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, "No app installed to handle this link.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleExternalViewIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uriString = intent.dataString?.trim() ?: return
        if (uriString.startsWith("http://", ignoreCase = true) ||
            uriString.startsWith("https://", ignoreCase = true)
        ) {
            viewModel.tabManager.openExternalIntentUrl(uriString)
        }
    }

    private fun copyTextWithFeedback(label: String, text: String) {
        if (text.isBlank()) return
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Asmo", text))
        Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
    }

    private fun sharePage(url: String, title: String) {
        if (url.isBlank()) return
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            if (title.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title)
            }
        }
        startActivity(Intent.createChooser(sendIntent, "Share Page"))
    }
}
