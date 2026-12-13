package com.asmo.browser.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState

@Composable
fun UpdateDialog(
    state: UpdateUiState,
    onConfirmUpdate: (ReleaseInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        UpdateUiState.Idle,
        UpdateUiState.Checking,
        -> Unit

        is UpdateUiState.Available -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Available (${state.release.versionName})") },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Text(state.release.releaseNotes.ifBlank { "A new release is ready to install." })
                    }
                },
                confirmButton = {
                    TextButton(onClick = { onConfirmUpdate(state.release) }) {
                        Text("Update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                },
            )
        }

        is UpdateUiState.PermissionRequired -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Permission Required") },
                text = {
                    Text(
                        "Please allow \"Install unknown apps\" for Asmo in Settings, then tap Update to install ${state.release.versionName}.",
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onConfirmUpdate(state.release) }) {
                        Text("Update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                },
            )
        }

        is UpdateUiState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Downloading ${state.release.versionName}") },
                text = {
                    val progress = state.progress
                    if (progress == null) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                },
            )
        }

        is UpdateUiState.Failed -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Failed") },
                text = { Text(state.message) },
                confirmButton = {
                    TextButton(onClick = { onConfirmUpdate(state.release) }) {
                        Text("Update")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                },
            )
        }
    }
}
