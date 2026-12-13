package com.asmo.browser.updater

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class PermissionRequired(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(
        val release: ReleaseInfo,
        val progress: Float?,
    ) : UpdateUiState
    data class Failed(
        val release: ReleaseInfo,
        val message: String,
    ) : UpdateUiState
}
