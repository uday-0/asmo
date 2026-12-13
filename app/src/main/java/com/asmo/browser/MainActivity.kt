package com.asmo.browser

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.asmo.browser.ui.BrowserScreen

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val browserState by viewModel.browserController.state.collectAsState()
            val updateState by viewModel.appUpdater.uiState.collectAsState()

            LaunchedEffect(viewModel.appUpdater) {
                viewModel.appUpdater.messages.collect { message ->
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_SHORT).show()
                }
            }

            BrowserScreen(
                browserState = browserState,
                updateState = updateState,
                onAttachWpeView = viewModel.browserController::attach,
                onReleaseWpeView = viewModel.browserController::detach,
                onBack = { viewModel.browserController.goBack() },
                onForward = viewModel.browserController::goForward,
                onReload = viewModel.browserController::reload,
                onSubmitAddress = viewModel.browserController::loadInput,
                onCheckUpdate = viewModel.appUpdater::forceCheck,
                onConfirmUpdate = viewModel.appUpdater::confirmUpdate,
                onDismissUpdate = viewModel.appUpdater::dismissDialog,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.appUpdater.onAppResumed()
    }
}
