package com.asmo.browser.ui

import android.view.Gravity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentHardwareBlurEnabled
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentBlurredDialog
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentDialogSurface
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
            LucentAlertModal(
                title = "Update Available (${state.release.versionName})",
                onDismiss = onDismiss,
                confirmLabel = "Update",
                dismissLabel = "Later",
                onConfirm = { onConfirmUpdate(state.release) },
            ) {
                val palette = LocalLucentPalette.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = state.release.releaseNotes.ifBlank { "A new release is ready to install." },
                        fontFamily = GeistFontFamily,
                        color = palette.secondaryText,
                        fontSize = 14.sp,
                    )
                }
            }
        }

        is UpdateUiState.PermissionRequired -> {
            LucentAlertModal(
                title = "Permission Required",
                onDismiss = onDismiss,
                confirmLabel = "Update",
                dismissLabel = "Later",
                onConfirm = { onConfirmUpdate(state.release) },
            ) {
                val palette = LocalLucentPalette.current
                Text(
                    text = "Please allow \"Install unknown apps\" for Asmo in Settings, then tap Update to install ${state.release.versionName}.",
                    fontFamily = GeistFontFamily,
                    color = palette.secondaryText,
                    fontSize = 14.sp,
                )
            }
        }

        is UpdateUiState.Downloading -> {
            LucentAlertModal(
                title = "Downloading ${state.release.versionName}",
                onDismiss = {},
                confirmLabel = null,
                dismissLabel = "Later",
                onConfirm = {},
                onSecondaryClick = onDismiss,
            ) {
                val palette = LocalLucentPalette.current
                val isPrivateMode = LocalLucentPrivateMode.current
                val activeAccent = palette.activeAccent(isPrivateMode)
                val progress = state.progress
                if (progress == null) {
                    LinearProgressIndicator(
                        color = activeAccent,
                        trackColor = palette.subtleControlFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = activeAccent,
                        trackColor = palette.subtleControlFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                }
            }
        }

        is UpdateUiState.Failed -> {
            LucentAlertModal(
                title = "Update Failed",
                onDismiss = onDismiss,
                confirmLabel = "Update",
                dismissLabel = "Later",
                onConfirm = { onConfirmUpdate(state.release) },
            ) {
                val palette = LocalLucentPalette.current
                Text(
                    text = state.message,
                    fontFamily = GeistFontFamily,
                    color = palette.secondaryText,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun LucentAlertModal(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String?,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onSecondaryClick: () -> Unit = onDismiss,
    body: @Composable () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 48.dp).coerceIn(280.dp, 380.dp)
    LucentBlurredDialog(
        onDismissRequest = onDismiss,
        cornerRadiusDp = 28.dp,
        gravity = Gravity.CENTER,
        useBlurBehind = true,
        dimAmount = 0.28f,
    ) {
        LucentDialogSurface(
            fillColorOverride = palette.adaptiveSurfaceFill(isPrivateMode, elevated = true, hardwareBlurActive = hwBlurActive),
            modifier = Modifier.width(dialogWidth),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = title,
                    fontFamily = GeistFontFamily,
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                body()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucentCapsule(
                        onClick = onSecondaryClick,
                        modifier = Modifier.height(42.dp),
                    ) {
                        Text(
                            text = dismissLabel,
                            fontFamily = GeistFontFamily,
                            color = palette.secondaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                    if (confirmLabel != null) {
                        Spacer(modifier = Modifier.width(10.dp))
                        LucentCapsule(
                            onClick = onConfirm,
                            fillColorOverride = activeAccent,
                            borderColorOverride = Color.Transparent,
                            modifier = Modifier.height(42.dp),
                        ) {
                            Text(
                                text = confirmLabel,
                                fontFamily = GeistFontFamily,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
