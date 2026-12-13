package com.asmo.browser.updater

import android.content.Context
import com.asmo.browser.BuildConfig
import com.asmo.browser.config.AppConfig
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppUpdater(
    context: Context,
    private val scope: CoroutineScope,
    private val currentVersion: String = BuildConfig.VERSION_NAME,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var activeJob: Job? = null

    fun checkOnLaunch() {
        val now = System.currentTimeMillis()
        val lastCheckTime = prefs.getLong(KEY_LAST_CHECK_TIME_MS, 0L)
        val intervalMs = TimeUnit.HOURS.toMillis(AppConfig.UPDATE_CHECK_INTERVAL_HOURS)
        if ((now - lastCheckTime) < intervalMs) {
            return
        }
        runCheck(isManual = false)
    }

    fun forceCheck() {
        runCheck(isManual = true)
    }

    fun confirmUpdate(release: ReleaseInfo) {
        if (!ApkInstaller.canRequestPackageInstalls(appContext)) {
            _uiState.value = UpdateUiState.PermissionRequired(release)
            _messages.tryEmit("Please allow installing unknown apps for Asmo")
            ApkInstaller.openUnknownAppSourcesSettings(appContext)
            return
        }
        downloadAndInstall(release)
    }

    fun onAppResumed() {
        val currentState = _uiState.value
        if (currentState is UpdateUiState.PermissionRequired &&
            ApkInstaller.canRequestPackageInstalls(appContext)
        ) {
            downloadAndInstall(currentState.release)
        }
    }

    fun dismissDialog() {
        activeJob?.cancel()
        activeJob = null
        _uiState.value = UpdateUiState.Idle
    }

    private fun runCheck(isManual: Boolean) {
        val current = _uiState.value
        if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading) {
            return
        }

        if (isManual) {
            _uiState.value = UpdateUiState.Checking
        }

        activeJob?.cancel()
        activeJob = scope.launch(Dispatchers.IO) {
            val result = GitHubReleaseClient.fetchLatestRelease(userAgent = buildUserAgent())
            val now = System.currentTimeMillis()

            when (result) {
                is ReleaseFetchResult.Success -> {
                    prefs.edit().putLong(KEY_LAST_CHECK_TIME_MS, now).apply()
                    val release = result.release
                    if (release == null) {
                        resetIfChecking()
                        if (isManual) {
                            _messages.tryEmit("No release APK available yet")
                        }
                    } else if (VersionComparator.isNewer(release.versionName, currentVersion)) {
                        _uiState.value = UpdateUiState.Available(release)
                    } else {
                        resetIfChecking()
                        if (isManual) {
                            _messages.tryEmit("Already up to date ($currentVersion)")
                        }
                    }
                }
                ReleaseFetchResult.NoReleaseFound -> {
                    prefs.edit().putLong(KEY_LAST_CHECK_TIME_MS, now).apply()
                    resetIfChecking()
                    if (isManual) {
                        _messages.tryEmit("No releases published yet")
                    }
                }
                is ReleaseFetchResult.Error -> {
                    if (result.httpCode == 403 || result.httpCode == 429) {
                        prefs.edit().putLong(KEY_LAST_CHECK_TIME_MS, now).apply()
                    }
                    resetIfChecking()
                    if (isManual) {
                        _messages.tryEmit("Update check failed: ${result.message}")
                    }
                }
            }
        }
    }

    private fun downloadAndInstall(release: ReleaseInfo) {
        activeJob?.cancel()
        activeJob = scope.launch(Dispatchers.IO) {
            _uiState.value = UpdateUiState.Downloading(release = release, progress = null)

            val updatesDir = File(appContext.cacheDir, AppConfig.UPDATE_CACHE_DIR)
            val destinationFile = File(updatesDir, AppConfig.UPDATE_APK_FILE_NAME)

            val downloadResult = ApkDownloader.download(
                downloadUrl = release.apkDownloadUrl,
                destinationFile = destinationFile,
                userAgent = buildUserAgent(),
                onProgress = { progress ->
                    _uiState.value = UpdateUiState.Downloading(
                        release = release,
                        progress = progress,
                    )
                },
            )

            downloadResult.fold(
                onSuccess = { apkFile ->
                    val installResult = ApkInstaller.installApk(appContext, apkFile)
                    if (installResult.isSuccess) {
                        _uiState.value = UpdateUiState.Idle
                    } else {
                        val reason = installResult.exceptionOrNull()?.message
                            ?: "Could not start package installer"
                        _uiState.value = UpdateUiState.Failed(release = release, message = reason)
                    }
                },
                onFailure = { error ->
                    val reason = error.message ?: "Download failed"
                    _uiState.value = UpdateUiState.Failed(release = release, message = reason)
                },
            )
        }
    }

    private fun resetIfChecking() {
        if (_uiState.value is UpdateUiState.Checking) {
            _uiState.value = UpdateUiState.Idle
        }
    }

    private fun buildUserAgent(): String = "Asmo-Android/$currentVersion"

    private companion object {
        const val PREFS_NAME = "asmo_updater_prefs"
        const val KEY_LAST_CHECK_TIME_MS = "last_check_time_ms"
    }
}
