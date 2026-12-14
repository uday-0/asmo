package com.asmo.browser

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Rational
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
import androidx.fragment.app.FragmentActivity
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.engine.SecretModeAuthManager
import com.asmo.browser.ui.BrowserScreen
import com.asmo.browser.ui.theme.AsmoTheme
import com.asmo.browser.ui.theme.LucentVisualConfig
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val isInPipModeFlow = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val workspaceState by viewModel.tabManager.workspaceState.collectAsState()
            val updateState by viewModel.appUpdater.uiState.collectAsState()
            val bottomBackdropBitmap by viewModel.tabManager.bottomBackdropBitmap.collectAsState()
            val activeVideoState by viewModel.tabManager.activeVideoState.collectAsState()
            val pendingSslWarning by viewModel.tabManager.pendingSslWarning.collectAsState()
            val pendingExternalAppUri by viewModel.tabManager.pendingExternalAppUri.collectAsState()
            val customVideoView by viewModel.tabManager.customVideoView.collectAsState()
            val isInPipMode by isInPipModeFlow.collectAsState()

            var secretLockFeedback by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(viewModel.appUpdater) {
                viewModel.appUpdater.messages.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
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

            val visualConfig = LucentVisualConfig(
                glassIntensity = workspaceState.preferences.lucentGlassIntensity,
                motionStyle = workspaceState.preferences.fluidMotionStyle,
                colorfulTabAccents = workspaceState.preferences.colorfulTabAccents,
                hapticsEnabled = workspaceState.preferences.hapticsEnabled,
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
                    bottomBackdropBitmap = bottomBackdropBitmap,
                    activeVideoState = activeVideoState,
                    pendingSslWarning = pendingSslWarning,
                    pendingExternalAppUri = pendingExternalAppUri,
                    customVideoView = customVideoView,
                    isInPipMode = isInPipMode,
                    secretLockFeedbackMessage = secretLockFeedback,
                    getOrCreateWebView = viewModel.tabManager::getOrCreateWebView,
                    getRetainedWebViews = viewModel.tabManager::getRetainedWebViews,
                    onCapturePreview = { viewModel.tabManager.captureActiveTabPreview() },
                    onRequestBottomBackdropSample = viewModel.tabManager::requestBottomBackdropSample,
                    onBack = viewModel.tabManager::goBack,
                    onForward = viewModel.tabManager::goForward,
                    onReloadOrStop = viewModel.tabManager::reloadOrStop,
                    onSubmitAddress = viewModel.tabManager::loadInput,
                    onToggleBookmark = viewModel.tabManager::toggleActiveTabBookmark,
                    onOpenBookmark = viewModel.tabManager::openBookmark,
                    onDeleteBookmark = viewModel.tabManager::removeBookmark,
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
                    onChangeWebDarkBrightness = viewModel.tabManager::setWebDarkBrightnessPercent,
                    onSelectHomeGradientPreset = viewModel.tabManager::setHomeGradientPreset,
                    onSelectGlassIntensity = viewModel.tabManager::setLucentGlassIntensity,
                    onToggleColorfulTabAccents = viewModel.tabManager::setColorfulTabAccents,
                    onSelectMotionStyle = viewModel.tabManager::setFluidMotionStyle,
                    onToggleHaptics = viewModel.tabManager::setHapticsEnabled,
                    onToggleVideoAssistant = viewModel.tabManager::setVideoAssistantEnabled,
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
                    onClearBrowsingData = viewModel.tabManager::clearBrowsingData,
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

    override fun onResume() {
        super.onResume()
        viewModel.appUpdater.onAppResumed()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            viewModel.tabManager.onAppBackgrounded()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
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
