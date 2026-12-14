package com.asmo.browser

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.ui.BrowserScreen
import com.asmo.browser.ui.theme.AsmoTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val workspaceState by viewModel.tabManager.workspaceState.collectAsState()
            val updateState by viewModel.appUpdater.uiState.collectAsState()
            val bottomBackdropBitmap by viewModel.tabManager.bottomBackdropBitmap.collectAsState()

            LaunchedEffect(viewModel.appUpdater) {
                viewModel.appUpdater.messages.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
            }

            val darkTheme = when (workspaceState.preferences.appThemeMode) {
                AppThemeMode.FOLLOW_SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            AsmoTheme(darkTheme = darkTheme) {
                BrowserScreen(
                    workspaceState = workspaceState,
                    updateState = updateState,
                    bottomBackdropBitmap = bottomBackdropBitmap,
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
