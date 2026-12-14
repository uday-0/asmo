package com.asmo.browser.ui

import android.view.Gravity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserPreferencesState
import com.asmo.browser.engine.PendingSslWarning
import com.asmo.browser.engine.SmartAntiTrackingMode
import com.asmo.browser.shield.ShieldState
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentHardwareBlurEnabled
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentBlurredDialog
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentSettingsCardSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlinx.coroutines.launch

@Composable
fun SecurityPrivacyScreen(
    preferences: BrowserPreferencesState,
    shieldState: ShieldState,
    secretLockFeedbackMessage: String?,
    onSelectSmartAntiTracking: (SmartAntiTrackingMode) -> Unit,
    onToggleHttpsFirst: (Boolean) -> Unit,
    onToggleGpcAndDnt: (Boolean) -> Unit,
    onToggleBlockAutoRedirects: (Boolean) -> Unit,
    onToggleAskExternalApps: (Boolean) -> Unit,
    onToggleClearDataOnExit: (Boolean) -> Unit,
    onResetPrivacyStats: () -> Unit,
    onToggleLockSecretMode: (Boolean) -> Unit,
    onToggleAutoLockSecretOnLeave: (Boolean) -> Unit,
    onToggleBlockSecretScreenshots: (Boolean) -> Unit,
    onToggleAutoClearSecretOnClose: (Boolean) -> Unit,
    onResetSecretMode: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val haptics = rememberLucentHapticTrigger()
    val scope = rememberCoroutineScope()

    val headerController = rememberOneUiHeaderController(expandFractionOfScreen = 0.28f)
    val headerFraction = headerController.expandFraction
    var showResetSecretConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.settingsBackdrop),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .nestedScroll(headerController.nestedScrollConnection)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(headerController) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    val target = if (headerController.expandFraction >= 0.36f) {
                                        headerController.maxExpandPx
                                    } else {
                                        0f
                                    }
                                    headerController.expandOffsetPx.animateTo(
                                        targetValue = target,
                                        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
                                    )
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    val next = (headerController.expandOffsetPx.value + dragAmount)
                                        .coerceIn(0f, headerController.maxExpandPx)
                                    headerController.expandOffsetPx.snapTo(next)
                                }
                            },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucentCircleButton(
                    onClick = onClose,
                    size = 46.dp,
                ) {
                    Icon(
                        imageVector = AsmoIcons.ChevronLeft,
                        contentDescription = "Back",
                        tint = palette.primaryText,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Security & Privacy",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = palette.primaryText.copy(alpha = (1f - headerFraction * 1.4f).coerceIn(0f, 1f)),
                )
            }

            OneUiPullTitleSpacer(
                title = "Privacy",
                controller = headerController,
            )

            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                // 1. Live Privacy Dashboard Hero Card
                item(key = "privacy_dashboard") {
                    PrivacyDashboardCard(
                        adsBlocked = shieldState.totalBlockedCount,
                        trackersStripped = preferences.privacyStats.trackersStrippedCount,
                        popupsBlocked = preferences.privacyStats.popupsBlockedCount,
                        httpsUpgrades = preferences.privacyStats.httpsUpgradesCount,
                        dailyBuckets = preferences.privacyStats.dailyEventBuckets,
                        activeAccent = activeAccent,
                        onResetStats = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onResetPrivacyStats()
                        },
                    )
                }

                // 2. Smart Anti-Tracking
                item(key = "anti_tracking") {
                    HubGroupCard(title = "SMART ANTI-TRACKING") {
                        SmartAntiTrackingMode.entries.forEach { mode ->
                            val selected = preferences.smartAntiTrackingMode == mode
                            HubRadioRow(
                                title = mode.label,
                                subtitle = mode.description,
                                selected = selected,
                                activeAccent = activeAccent,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onSelectSmartAntiTracking(mode)
                                },
                            )
                        }
                    }
                }

                // 3. Proactive Connections & Privacy Protections
                item(key = "proactive_privacy") {
                    HubGroupCard(title = "CONNECTIONS & PROTECTION") {
                        HubSwitchRow(
                            title = "HTTPS-First Mode",
                            subtitle = "Automatically upgrade HTTP sites to encrypted HTTPS",
                            checked = preferences.httpsFirstMode,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleHttpsFirst(it)
                            },
                        )
                        HubDivider()
                        HubSwitchRow(
                            title = "Global Privacy Control & Do Not Track",
                            subtitle = "Send GPC and DNT headers/signals requesting no data sale",
                            checked = preferences.gpcAndDntEnabled,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleGpcAndDnt(it)
                            },
                        )
                        HubDivider()
                        HubSwitchRow(
                            title = "Block Auto-Redirects & Tab-Napping",
                            subtitle = "Prevent unsolicited pop-ups and background script redirects",
                            checked = preferences.blockAutoRedirects,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleBlockAutoRedirects(it)
                            },
                        )
                        HubDivider()
                        HubSwitchRow(
                            title = "Ask Before Opening External Apps",
                            subtitle = "Confirm before intent://, market://, tel:, or mailto: links launch apps",
                            checked = preferences.askBeforeExternalApps,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleAskExternalApps(it)
                            },
                        )
                        HubDivider()
                        HubSwitchRow(
                            title = "Clear Browsing Data on Exit",
                            subtitle = "Automatically clear cookies and cache when Asmo closes",
                            checked = preferences.clearDataOnExit,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleClearDataOnExit(it)
                            },
                        )
                    }
                }

                // 4. Secret Mode Lock & Privacy Hygiene
                item(key = "secret_mode_settings") {
                    HubGroupCard(title = "SECRET MODE SECURITY") {
                        HubSwitchRow(
                            title = "Lock Secret Mode",
                            subtitle = "Require fingerprint, face, or device PIN to view Secret tabs",
                            checked = preferences.lockSecretMode,
                            activeAccent = palette.privateAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleLockSecretMode(it)
                            },
                        )

                        if (!secretLockFeedbackMessage.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.destructiveRed.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = secretLockFeedbackMessage,
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.destructiveRed,
                                )
                            }
                        }

                        AnimatedVisibility(visible = preferences.lockSecretMode) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HubDivider()
                                HubSwitchRow(
                                    title = "Auto-Lock When Leaving App",
                                    subtitle = "Lock Secret Mode immediately when Asmo goes to background",
                                    checked = preferences.autoLockSecretOnLeave,
                                    activeAccent = palette.privateAccent,
                                    onCheckedChange = {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        onToggleAutoLockSecretOnLeave(it)
                                    },
                                )
                            }
                        }

                        HubDivider()
                        HubSwitchRow(
                            title = "Block Screenshots in Secret Mode",
                            subtitle = "Prevent screenshots and hide previews in Android Recents (FLAG_SECURE)",
                            checked = preferences.blockSecretScreenshots,
                            activeAccent = palette.privateAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleBlockSecretScreenshots(it)
                            },
                        )

                        HubDivider()
                        HubSwitchRow(
                            title = "Auto-Clear Cookies on Secret Exit",
                            subtitle = "Run cookie cleanup when closing Secret tabs (note: WPE 0.3.3 shares one engine store across open profiles)",
                            checked = preferences.autoClearSecretOnClose,
                            activeAccent = palette.privateAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleAutoClearSecretOnClose(it)
                            },
                        )

                        HubDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showResetSecretConfirm = true }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reset Secret Mode",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.destructiveRed,
                                )
                                Text(
                                    text = "Close all Secret tabs, clear cookies, and disable Secret lock",
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                )
                            }
                            Icon(
                                imageVector = AsmoIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.secondaryText,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        if (showResetSecretConfirm) {
            ResetSecretModeConfirmDialog(
                onConfirm = {
                    showResetSecretConfirm = false
                    haptics(HapticFeedbackType.LongPress)
                    onResetSecretMode()
                },
                onDismiss = { showResetSecretConfirm = false },
            )
        }
    }
}

@Composable
private fun PrivacyDashboardCard(
    adsBlocked: Long,
    trackersStripped: Long,
    popupsBlocked: Long,
    httpsUpgrades: Long,
    dailyBuckets: List<Int>,
    activeAccent: Color,
    onResetStats: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val maxBucket = dailyBuckets.maxOrNull()?.coerceAtLeast(1) ?: 1

    LucentDialogSurface {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(activeAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AsmoIcons.Shield,
                        contentDescription = null,
                        tint = activeAccent,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Privacy Dashboard",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = palette.primaryText,
                    )
                    Text(
                        text = "Protected protections across your sessions",
                        fontFamily = GeistFontFamily,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .clickable(onClick = onResetStats)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Reset",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashboardStatTile(
                        label = "Ads Blocked",
                        value = adsBlocked,
                        accent = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatTile(
                        label = "Trackers Stripped",
                        value = trackersStripped,
                        accent = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DashboardStatTile(
                        label = "Pop-ups & Redirects",
                        value = popupsBlocked,
                        accent = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatTile(
                        label = "HTTPS Upgrades",
                        value = httpsUpgrades,
                        accent = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 7-day protection bar activity indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "7-DAY PROTECTION ACTIVITY",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.7.sp,
                    color = palette.secondaryText,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.subtleControlFill)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val safeBuckets = if (dailyBuckets.size == 7) dailyBuckets else List(7) { 0 }
                    safeBuckets.forEachIndexed { idx, value ->
                        val frac = if (value == 0) 0.14f else (value.toFloat() / maxBucket.toFloat()).coerceIn(0.20f, 1f)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(frac)
                                .clip(CircleShape)
                                .background(
                                    if (value > 0) activeAccent.copy(alpha = if (idx == 6) 0.95f else 0.56f)
                                    else palette.secondaryText.copy(alpha = 0.22f),
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatTile(
    label: String,
    value: Long,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.subtleControlFill)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        AnimatedContent(targetState = value, label = "statTileValue") { count ->
            Text(
                text = count.toString(),
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = accent,
                ),
                maxLines = 1,
            )
        }
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            color = palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SecretModeLockedOverlay(
    onUnlockClick: () -> Unit,
    onSwitchToPersonal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (palette.isDark) {
                        listOf(Color(0xEE231A38), Color(0xF5191429))
                    } else {
                        listOf(Color(0xEDE8E0FF), Color(0xF2DCD0FF))
                    },
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        LucentDialogSurface(
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(palette.privateAccent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AsmoIcons.LockClosed,
                        contentDescription = "Locked",
                        tint = palette.privateAccent,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = "Secret Mode Locked",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = palette.primaryText,
                )
                Text(
                    text = "Verify with fingerprint, face, or your device screen lock to access Secret tabs.",
                    fontFamily = GeistFontFamily,
                    fontSize = 13.5.sp,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                LucentCapsule(
                    onClick = onUnlockClick,
                    fillColorOverride = palette.privateAccent,
                    borderColorOverride = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                ) {
                    Text(
                        text = "Unlock Secret Mode",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = Color.White,
                    )
                }
                LucentCapsule(
                    onClick = onSwitchToPersonal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                ) {
                    Text(
                        text = "Return to Personal",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = palette.primaryText,
                    )
                }
            }
        }
    }
}

@Composable
fun SslConnectionWarningDialog(
    warning: PendingSslWarning,
    onGoBackSafely: () -> Unit,
    onProceedAnyway: () -> Unit,
    onContinueOverHttp: (String) -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 44.dp).coerceIn(280.dp, 380.dp)
    var showAdvanced by remember(warning) { mutableStateOf(false) }

    LucentBlurredDialog(
        onDismissRequest = onGoBackSafely,
        cornerRadiusDp = 28.dp,
        gravity = Gravity.CENTER,
        dismissOnClickOutside = false,
        useBlurBehind = true,
        dimAmount = 0.34f,
    ) {
        LucentDialogSurface(
            fillColorOverride = palette.adaptiveSurfaceFill(isPrivateMode, elevated = true, hardwareBlurActive = hwBlurActive),
            modifier = Modifier.width(dialogWidth),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(palette.destructiveRed.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.ShieldAlert,
                            contentDescription = null,
                            tint = palette.destructiveRed,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Connection Not Private",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = palette.primaryText,
                        )
                        Text(
                            text = warning.host,
                            fontFamily = GeistFontFamily,
                            fontSize = 12.sp,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Text(
                    text = warning.errorSummary,
                    fontFamily = GeistFontFamily,
                    fontSize = 13.5.sp,
                    color = palette.secondaryText,
                )

                LucentCapsule(
                    onClick = onGoBackSafely,
                    fillColorOverride = palette.accent,
                    borderColorOverride = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text(
                        text = "Go Back Safely",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.onAccent,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showAdvanced = !showAdvanced }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (showAdvanced) "Hide Advanced" else "Advanced",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = palette.secondaryText,
                    )
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (warning.canFallbackHttp && warning.originalHttpUrl != null) {
                            LucentCapsule(
                                onClick = { onContinueOverHttp(warning.originalHttpUrl) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp),
                            ) {
                                Text(
                                    text = "Continue over HTTP",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.5.sp,
                                    color = palette.primaryText,
                                )
                            }
                        }
                        LucentCapsule(
                            onClick = onProceedAnyway,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp),
                        ) {
                            Text(
                                text = "Proceed Anyway (Unsafe)",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = palette.destructiveRed,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExternalAppPromptDialog(
    externalUri: String,
    onConfirmOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 44.dp).coerceIn(280.dp, 360.dp)
    val scheme = externalUri.substringBefore(':').lowercase().ifBlank { "external" }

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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.ExternalLink,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "Open in external app?",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = palette.primaryText,
                    )
                }

                Text(
                    text = "A webpage requested to leave Asmo via \"$scheme:\" ($externalUri).",
                    fontFamily = GeistFontFamily,
                    fontSize = 13.sp,
                    color = palette.secondaryText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LucentCapsule(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Block",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.primaryText,
                        )
                    }
                    LucentCapsule(
                        onClick = onConfirmOpen,
                        fillColorOverride = palette.accent,
                        borderColorOverride = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Open App",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = palette.onAccent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResetSecretModeConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 44.dp).coerceIn(280.dp, 360.dp)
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Reset Secret Mode?",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.primaryText,
                )
                Text(
                    text = "This closes all Secret Mode tabs, clears cookies and cache, and turns off Secret Mode lock.",
                    fontFamily = GeistFontFamily,
                    fontSize = 13.5.sp,
                    color = palette.secondaryText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LucentCapsule(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.primaryText,
                        )
                    }
                    LucentCapsule(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Reset",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = palette.destructiveRed,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalLucentPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = palette.secondaryText,
            modifier = Modifier.padding(start = 10.dp),
        )
        LucentSettingsCardSurface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun HubRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) activeAccent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    BorderStroke(
                        width = if (selected) 6.dp else 1.6.dp,
                        color = if (selected) activeAccent else palette.secondaryText,
                    ),
                    CircleShape,
                ),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = palette.primaryText,
            )
            Text(
                text = subtitle,
                fontFamily = GeistFontFamily,
                fontSize = 12.sp,
                color = palette.secondaryText,
            )
        }
    }
}

@Composable
private fun HubSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    activeAccent: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = palette.primaryText,
            )
            Text(
                text = subtitle,
                fontFamily = GeistFontFamily,
                fontSize = 12.sp,
                color = palette.secondaryText,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (activeAccent == palette.privateAccent) Color.White else palette.onAccent,
                checkedTrackColor = activeAccent,
                uncheckedThumbColor = palette.secondaryText,
                uncheckedTrackColor = palette.subtleControlFill,
            ),
        )
    }
}

@Composable
private fun HubDivider() {
    val palette = LocalLucentPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(palette.hairlineDivider),
    )
}
