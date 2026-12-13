package com.asmo.browser.ui

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.viewinterop.AndroidView
import com.asmo.browser.engine.AsmoWebView
import com.asmo.browser.engine.BrowserState
import com.asmo.browser.updater.ReleaseInfo
import com.asmo.browser.updater.UpdateUiState
import org.wpewebkit.wpeview.WPEView

@Composable
fun BrowserScreen(
    browserState: BrowserState,
    updateState: UpdateUiState,
    onAttachWpeView: (WPEView) -> Unit,
    onReleaseWpeView: (WPEView) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onSubmitAddress: (String) -> Unit,
    onCheckUpdate: () -> Unit,
    onConfirmUpdate: (ReleaseInfo) -> Unit,
    onDismissUpdate: () -> Unit,
) {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            BackHandler(enabled = browserState.canGoBack) {
                onBack()
            }

            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            var addressInput by remember { mutableStateOf(browserState.currentUrl) }
            var isAddressFocused by remember { mutableStateOf(false) }

            fun submitAddress(rawInput: String) {
                val sanitized = rawInput.replace("\r", "").replace("\n", "")
                addressInput = sanitized
                keyboardController?.hide()
                focusManager.clearFocus()
                onSubmitAddress(sanitized)
            }

            LaunchedEffect(browserState.currentUrl, isAddressFocused) {
                if (!isAddressFocused) {
                    addressInput = browserState.currentUrl
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding(),
            ) {
                AndroidView(
                    factory = { context ->
                        AsmoWebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            onAttachWpeView(this)
                        }
                    },
                    onRelease = onReleaseWpeView,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                if (browserState.isLoading) {
                    LinearProgressIndicator(
                        progress = { browserState.progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        enabled = browserState.canGoBack,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }

                    IconButton(
                        onClick = onForward,
                        enabled = browserState.canGoForward,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Forward",
                        )
                    }

                    IconButton(onClick = onReload) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reload",
                        )
                    }

                    TextField(
                        value = addressInput,
                        onValueChange = { newValue ->
                            if ('\n' in newValue || '\r' in newValue) {
                                val sanitized = newValue.replace("\r", "").replace("\n", "")
                                val submittedViaEnter =
                                    newValue.length == addressInput.length + 1 &&
                                        (newValue.endsWith('\n') || newValue.endsWith('\r'))
                                addressInput = sanitized
                                if (submittedViaEnter) {
                                    submitAddress(sanitized)
                                }
                            } else {
                                addressInput = newValue
                            }
                        },
                        singleLine = true,
                        maxLines = 1,
                        placeholder = { Text("Search or URL") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = { submitAddress(addressInput) },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isAddressFocused = it.isFocused }
                            .onPreviewKeyEvent { keyEvent ->
                                val isEnterKey =
                                    keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                                if (!isEnterKey) {
                                    false
                                } else {
                                    if (keyEvent.type == KeyEventType.KeyDown &&
                                        keyEvent.nativeKeyEvent.repeatCount == 0
                                    ) {
                                        submitAddress(addressInput)
                                    }
                                    true
                                }
                            },
                    )

                    TextButton(
                        onClick = onCheckUpdate,
                        enabled = updateState !is UpdateUiState.Checking,
                    ) {
                        Text(if (updateState is UpdateUiState.Checking) "..." else "Update")
                    }
                }
            }

            UpdateDialog(
                state = updateState,
                onConfirmUpdate = onConfirmUpdate,
                onDismiss = onDismissUpdate,
            )
        }
    }
}
