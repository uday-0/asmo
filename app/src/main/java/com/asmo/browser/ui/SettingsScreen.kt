package com.asmo.browser.ui

import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.BuildConfig
import com.asmo.browser.config.AppConfig
import com.asmo.browser.downloads.DownloadItem
import com.asmo.browser.engine.AppThemeMode
import com.asmo.browser.engine.BottomBarViewportMode
import com.asmo.browser.engine.BrowserPreferencesState
import com.asmo.browser.engine.ClearDataSummary
import com.asmo.browser.engine.FluidMotionStyle
import com.asmo.browser.engine.HomeGradientPreset
import com.asmo.browser.engine.LucentGlassIntensity
import com.asmo.browser.engine.SearchEngine
import com.asmo.browser.engine.TabHibernationPolicy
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
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    preferences: BrowserPreferencesState,
    shieldState: ShieldState,
    activeDownloads: List<DownloadItem>,
    profileCount: Int,
    historyCount: Int,
    downloadsCount: Int,
    onCancelDownload: (DownloadItem) -> Unit,
    onSelectSearchEngine: (SearchEngine) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onToggleDarkModeForWebsites: (Boolean) -> Unit,
    onToggleUseWebsiteDarkTheme: (Boolean) -> Unit,
    onChangeWebDarkIntensity: (Int) -> Unit,
    onChangeWebDarkBrightness: (Int) -> Unit,
    onSelectHomeGradientPreset: (HomeGradientPreset) -> Unit,
    onSelectGlassIntensity: (LucentGlassIntensity) -> Unit,
    onSelectMotionStyle: (FluidMotionStyle) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleFloatingBarLiveBlur: (Boolean) -> Unit,
    onToggleVideoAssistant: (Boolean) -> Unit,
    onToggleBatterySaverMode: (Boolean) -> Unit,
    onSelectTabHibernationPolicy: (TabHibernationPolicy) -> Unit,
    onToggleLightweightAdBlockMode: (Boolean) -> Unit,
    onToggleHighRefreshRate: (Boolean) -> Unit,
    onToggleRawEngineMode: (Boolean) -> Unit,
    onOpenSecurityPrivacy: () -> Unit,
    onToggleShieldEnabled: (Boolean) -> Unit,
    onRemovePausedShieldDomain: (String) -> Unit,
    onClearPausedShieldDomains: () -> Unit,
    onSelectViewportMode: (BottomBarViewportMode) -> Unit,
    onChangePageTextSize: (Int) -> Unit,
    onChangeDesktopDefaultScale: (Int) -> Unit,
    onToggleBlockPopups: (Boolean) -> Unit,
    onToggleEnableJavaScript: (Boolean) -> Unit,
    onInspectClearData: () -> ClearDataSummary,
    onClearSelectedBrowsingData: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, closeOpenNormalTabs: Boolean) -> Unit,
    onOpenManageProfiles: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onCheckForUpdates: () -> Unit,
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

    var showPausedSitesDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }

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
                    text = "Settings",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = palette.primaryText.copy(alpha = (1f - headerFraction * 1.4f).coerceIn(0f, 1f)),
                )
            }

            OneUiPullTitleSpacer(
                title = "Settings",
                controller = headerController,
            )

            // IMPORTANT: Do NOT attach lucentBackdropSource here; child SettingsGroupCards sample OverviewAmbientBackdrop.
            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                // 0. Pinned Active Downloads Card (hidden automatically when idle)
                item(key = "active_downloads_pinned") {
                    AnimatedVisibility(
                        visible = activeDownloads.isNotEmpty(),
                        enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                            expandVertically(LucentMotion.snappySpring(visualConfig.motionStyle)),
                        exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                            shrinkVertically(LucentMotion.snappySpring(visualConfig.motionStyle)),
                    ) {
                        PinnedActiveDownloadsCard(
                            activeDownloads = activeDownloads,
                            activeAccent = activeAccent,
                            onViewAll = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onOpenDownloads()
                            },
                            onCancelDownload = { item ->
                                haptics(HapticFeedbackType.TextHandleMove)
                                onCancelDownload(item)
                            },
                        )
                    }
                }

                // 1. Security & Privacy Hub Shortcut
                item(key = "security_privacy_hub") {
                    SettingsGroupCard(title = "SECURITY & PRIVACY") {
                        SettingsNavRow(
                            icon = AsmoIcons.Shield,
                            label = "Security & Privacy Hub",
                            trailing = if (preferences.lockSecretMode) "Secret Locked" else "Dashboard",
                            onClick = onOpenSecurityPrivacy,
                        )
                    }
                }

                // 2. Visuals & Motion Customization
                item(key = "visuals_and_motion") {
                    SettingsGroupCard(title = "VISUALS & MOTION") {
                        Text(
                            text = "Home & New Tab Gradient",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = palette.primaryText,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeGradientPreset.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    pair.forEach { preset ->
                                        val selected = preferences.homeGradientPreset == preset
                                        val swatchColors = homeGradientSpecFor(
                                            preset = preset,
                                            isPrivateMode = false,
                                            isDark = palette.isDark,
                                        ).previewSwatch
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(
                                                    if (selected) activeAccent.copy(alpha = 0.16f)
                                                    else palette.subtleControlFill,
                                                )
                                                .then(
                                                    if (selected) {
                                                        Modifier.border(1.25.dp, activeAccent, RoundedCornerShape(18.dp))
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .clickable {
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    onSelectHomeGradientPreset(preset)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(swatchColors))
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                                            )
                                            Text(
                                                text = preset.label,
                                                fontFamily = GeistFontFamily,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                color = palette.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        SettingsSegmentLabel("Lucent Glass Intensity")
                        SettingsSegmentedPill(
                            options = LucentGlassIntensity.entries.map { it to it.label },
                            selected = preferences.lucentGlassIntensity,
                            activeAccent = activeAccent,
                            onSelect = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onSelectGlassIntensity(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSegmentLabel("Fluid Motion Style")
                        SettingsSegmentedPill(
                            options = FluidMotionStyle.entries.map {
                                it to if (it == FluidMotionStyle.REDUCED) "Reduced" else it.label
                            },
                            selected = preferences.fluidMotionStyle,
                            activeAccent = activeAccent,
                            onSelect = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onSelectMotionStyle(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Haptic Feedback",
                            subtitle = "Tactile response on swipes, tab holds, and controls",
                            checked = preferences.hapticsEnabled,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                onToggleHaptics(it)
                                if (it) haptics(HapticFeedbackType.TextHandleMove)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Floating Bar Live Blur",
                            subtitle = if (preferences.batterySaverMode || preferences.rawEngineMode) {
                                "Paused while Battery Saver or Raw Engine Mode is active"
                            } else {
                                "Real-time SurfaceFlinger blur on bottom URL bar (off by default for locked 120Hz HWC scrolling)"
                            },
                            checked = preferences.floatingBarLiveBlur,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleFloatingBarLiveBlur(it)
                            },
                        )
                    }
                }

                // 3. Useful Features (Asmo Video Assistant)
                item(key = "useful_features") {
                    SettingsGroupCard(title = "USEFUL FEATURES") {
                        SettingsSwitchRow(
                            title = "Asmo Video Assistant",
                            subtitle = "Floating controls, brightness/volume swipe gestures, speed & PiP for web videos",
                            checked = preferences.videoAssistantEnabled,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleVideoAssistant(it)
                            },
                        )
                    }
                }

                // 3b. Performance & Battery Optimization
                item(key = "performance_battery") {
                    SettingsGroupCard(title = "PERFORMANCE & BATTERY") {
                        SettingsSwitchRow(
                            title = "Battery Saver Mode",
                            subtitle = "Immediately hibernate background tabs, disable hardware window blurs, and enforce reduced motion",
                            checked = preferences.batterySaverMode,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleBatterySaverMode(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSegmentLabel("Background Tab Hibernation")
                        SettingsSegmentedPill(
                            options = TabHibernationPolicy.entries.map { it to it.label },
                            selected = preferences.tabHibernationPolicy,
                            activeAccent = activeAccent,
                            onSelect = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onSelectTabHibernationPolicy(it)
                            },
                        )
                        Text(
                            text = preferences.tabHibernationPolicy.description,
                            fontFamily = GeistFontFamily,
                            fontSize = 11.5.sp,
                            color = palette.secondaryText,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "High Refresh Rate (120Hz)",
                            subtitle = if (preferences.batterySaverMode) {
                                "Temporarily capped for Battery Saver Mode"
                            } else {
                                "Request peak display & WPE surface refresh rate for smooth 120Hz scrolling"
                            },
                            checked = preferences.highRefreshRateEnabled,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleHighRefreshRate(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Lightweight Ad-Blocking Mode",
                            subtitle = "Apply pure CSS cosmetic hiding + pop-up protection without JS fetch/XHR interception for maximum scroll speed",
                            checked = preferences.lightweightAdBlockMode,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleLightweightAdBlockMode(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Raw Engine Mode (Zero JS / Zero Blur)",
                            subtitle = "Diagnostic toggle: disable all injected JS & blur overlays to test raw WPEView scrolling",
                            checked = preferences.rawEngineMode,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleRawEngineMode(it)
                            },
                        )
                    }
                }

                // 4. Search Engine
                item(key = "search_engine") {
                    SettingsGroupCard(title = "SEARCH ENGINE") {
                        SearchEngine.entries.forEach { engine ->
                            val selected = preferences.searchEngine == engine
                            SettingsRadioRow(
                                title = if (engine == SearchEngine.GOOGLE) "${engine.label} (Default)" else engine.label,
                                subtitle = engine.searchUrlPrefix.removePrefix("https://").substringBefore('/'),
                                selected = selected,
                                activeAccent = activeAccent,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onSelectSearchEngine(engine)
                                },
                            )
                        }
                    }
                }

                // 5. Samsung Internet-Inspired Appearance & Dark Mode
                item(key = "dark_mode") {
                    SettingsGroupCard(title = "APPEARANCE & DARK MODE") {
                        SettingsSegmentLabel("App Theme")

                        SettingsSegmentedPill(
                            options = listOf(
                                AppThemeMode.FOLLOW_SYSTEM to "System",
                                AppThemeMode.LIGHT to "Light",
                                AppThemeMode.DARK to "Dark",
                            ),
                            selected = preferences.appThemeMode,
                            activeAccent = activeAccent,
                            onSelect = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onSelectAppThemeMode(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Use Website Dark Theme",
                            subtitle = "Let sites with native dark themes render natively",
                            checked = preferences.useWebsiteDarkTheme,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleUseWebsiteDarkTheme(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Force Dark Mode for Websites",
                            subtitle = "Semantically darken light pages with true natural media colors (zero negatives)",
                            checked = preferences.darkModeForWebsites,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleDarkModeForWebsites(it)
                            },
                        )

                        AnimatedVisibility(visible = preferences.darkModeForWebsites) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SettingsDivider()

                                val intensityLabel = when {
                                    preferences.webDarkIntensityPercent <= 35 -> "Soft Dark"
                                    preferences.webDarkIntensityPercent <= 80 -> "Deep Dark"
                                    else -> "AMOLED Black"
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Dark Mode Intensity",
                                                fontFamily = GeistFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.5.sp,
                                                color = palette.primaryText,
                                            )
                                            Text(
                                                text = "$intensityLabel palette",
                                                fontFamily = GeistFontFamily,
                                                fontSize = 11.5.sp,
                                                color = palette.secondaryText,
                                            )
                                        }
                                        Text(
                                            text = "${preferences.webDarkIntensityPercent}%",
                                            style = TextStyle(
                                                fontFamily = GeistFontFamily,
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = activeAccent,
                                            ),
                                        )
                                    }
                                    Slider(
                                        value = preferences.webDarkIntensityPercent.toFloat(),
                                        onValueChange = { raw ->
                                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                                                AppConfig.MIN_DARK_INTENSITY_PERCENT,
                                                AppConfig.MAX_DARK_INTENSITY_PERCENT,
                                            )
                                            onChangeWebDarkIntensity(snapped)
                                        },
                                        valueRange = AppConfig.MIN_DARK_INTENSITY_PERCENT.toFloat()..
                                            AppConfig.MAX_DARK_INTENSITY_PERCENT.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = activeAccent,
                                            activeTrackColor = activeAccent,
                                            inactiveTrackColor = palette.subtleControlFill,
                                        ),
                                    )
                                }

                                SettingsDivider()

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Webpage & Image Brightness",
                                            fontFamily = GeistFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.5.sp,
                                            color = palette.primaryText,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = "${preferences.webDarkBrightnessPercent}%",
                                            style = TextStyle(
                                                fontFamily = GeistFontFamily,
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = activeAccent,
                                            ),
                                        )
                                    }
                                    Slider(
                                        value = preferences.webDarkBrightnessPercent.toFloat(),
                                        onValueChange = { raw ->
                                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                                                AppConfig.MIN_DARK_BRIGHTNESS_PERCENT,
                                                AppConfig.MAX_DARK_BRIGHTNESS_PERCENT,
                                            )
                                            onChangeWebDarkBrightness(snapped)
                                        },
                                        valueRange = AppConfig.MIN_DARK_BRIGHTNESS_PERCENT.toFloat()..
                                            AppConfig.MAX_DARK_BRIGHTNESS_PERCENT.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = activeAccent,
                                            activeTrackColor = activeAccent,
                                            inactiveTrackColor = palette.subtleControlFill,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Asmo Shield (uBO-Compatible Ad Blocker)
                item(key = "asmo_shield") {
                    SettingsGroupCard(title = "ASMO SHIELD (AD BLOCKER)") {
                        SettingsSwitchRow(
                            title = "Asmo Shield",
                            subtitle = "${shieldState.loadedRuleCount} uBO-style rules loaded · ${shieldState.totalBlockedCount} blocked total",
                            checked = shieldState.enabled,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleShieldEnabled(it)
                            },
                        )

                        SettingsDivider()

                        SettingsNavRow(
                            icon = AsmoIcons.Shield,
                            label = "Paused Websites",
                            trailing = if (shieldState.pausedDomains.isEmpty()) {
                                "None"
                            } else {
                                "${shieldState.pausedDomains.size} sites"
                            },
                            onClick = { showPausedSitesDialog = true },
                        )
                    }
                }

                // 7. Bottom Bar Layout & Display Scale
                item(key = "bottom_bar_layout") {
                    SettingsGroupCard(title = "BOTTOM BAR & DISPLAY") {
                        BottomBarViewportMode.entries.forEach { mode ->
                            val selected = preferences.viewportMode == mode
                            SettingsRadioRow(
                                title = if (mode == BottomBarViewportMode.SMART_FLOATING) {
                                    "${mode.title} (Default)"
                                } else {
                                    mode.title
                                },
                                subtitle = mode.description,
                                selected = selected,
                                activeAccent = activeAccent,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onSelectViewportMode(mode)
                                },
                            )
                        }

                        SettingsDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Page Text Size",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.primaryText,
                                )
                                Text(
                                    text = "Adjust webpage text zoom on loaded pages",
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                )
                            }
                            PercentStepperPill(
                                percent = preferences.pageTextSizePercent,
                                minPercent = AppConfig.MIN_TEXT_SIZE_PERCENT,
                                maxPercent = AppConfig.MAX_TEXT_SIZE_PERCENT,
                                stepPercent = AppConfig.TEXT_SIZE_STEP_PERCENT,
                                defaultPercent = AppConfig.DEFAULT_TEXT_SIZE_PERCENT,
                                onChangePercent = { next ->
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onChangePageTextSize(next)
                                },
                            )
                        }

                        SettingsDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Desktop Site Default Scale",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.primaryText,
                                )
                                Text(
                                    text = "Applied when Desktop Site is enabled",
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                )
                            }
                            PageScaleStepperPill(
                                scalePercent = preferences.desktopDefaultScale,
                                onChangeScale = { next ->
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onChangeDesktopDefaultScale(next)
                                },
                            )
                        }
                    }
                }

                // 8. Privacy & Web Controls
                item(key = "privacy_controls") {
                    SettingsGroupCard(title = "WEB CONTROLS & STORAGE") {
                        SettingsSwitchRow(
                            title = "Block Pop-ups",
                            subtitle = "Prevent pages from opening unsolicited pop-up windows",
                            checked = preferences.blockPopups,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleBlockPopups(it)
                            },
                        )

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "Enable JavaScript",
                            subtitle = "Allow websites to run interactive scripts (WPE CSP bridge)",
                            checked = preferences.enableJavaScript,
                            activeAccent = activeAccent,
                            onCheckedChange = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onToggleEnableJavaScript(it)
                            },
                        )

                        SettingsDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showClearDataDialog = true }
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Clear Browsing Data",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = palette.destructiveRed,
                                )
                                Text(
                                    text = "Remove cookies and cached web session state",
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

                // 9. Workspace Shortcuts
                item(key = "workspace") {
                    SettingsGroupCard(title = "WORKSPACE") {
                        SettingsNavRow(
                            icon = AsmoIcons.Globe,
                            label = "Profiles",
                            trailing = "$profileCount profiles",
                            onClick = onOpenManageProfiles,
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = AsmoIcons.BookmarksList,
                            label = "Bookmarks",
                            trailing = "${preferences.bookmarks.size}",
                            onClick = onOpenBookmarks,
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = AsmoIcons.History,
                            label = "Browsing History",
                            trailing = "$historyCount",
                            onClick = onOpenHistory,
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = AsmoIcons.Download,
                            label = "Downloads",
                            trailing = "$downloadsCount",
                            onClick = onOpenDownloads,
                        )
                    }
                }

                // 10. Updates & About
                item(key = "updates_about") {
                    SettingsGroupCard(title = "UPDATES & ABOUT") {
                        SettingsInfoRow(label = "Asmo Version", value = BuildConfig.VERSION_NAME)
                        SettingsDivider()
                        SettingsInfoRow(label = "Rendering Engine", value = "WPE WebKit 0.3.3")
                        SettingsDivider()
                        LucentCapsule(
                            onClick = onCheckForUpdates,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Check for Updates",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = activeAccent,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showPausedSitesDialog) {
            PausedShieldSitesDialog(
                pausedDomains = shieldState.pausedDomains.sorted(),
                activeAccent = activeAccent,
                onRemoveDomain = onRemovePausedShieldDomain,
                onClearAll = onClearPausedShieldDomains,
                onDismiss = { showPausedSitesDialog = false },
            )
        }

        if (showClearDataDialog) {
            val summary = remember(showClearDataDialog) { onInspectClearData() }
            ClearBrowsingDataDialog(
                summary = summary,
                activeAccent = activeAccent,
                onViewHistory = {
                    showClearDataDialog = false
                    onOpenHistory()
                },
                onConfirm = { clearHist, clearCookies, clearCache, closeTabs ->
                    showClearDataDialog = false
                    onClearSelectedBrowsingData(clearHist, clearCookies, clearCache, closeTabs)
                },
                onDismiss = { showClearDataDialog = false },
            )
        }
    }
}

@Composable
private fun SettingsSegmentLabel(text: String) {
    val palette = LocalLucentPalette.current
    Text(
        text = text,
        fontFamily = GeistFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        color = palette.secondaryText,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
private fun <T> SettingsSegmentedPill(
    options: List<Pair<T, String>>,
    selected: T,
    activeAccent: Color,
    onSelect: (T) -> Unit,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.subtleControlFill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) activeAccent.copy(alpha = 0.22f)
                        else Color.Transparent,
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontFamily = GeistFontFamily,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    color = if (isSelected) activeAccent else palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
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
private fun SettingsRadioRow(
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
private fun SettingsSwitchRow(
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
private fun SettingsInfoRow(
    label: String,
    value: String,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = palette.primaryText,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = GeistFontFamily,
                fontFeatureSettings = "tnum",
                fontSize = 14.sp,
                color = palette.secondaryText,
            ),
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    trailing: String,
    onClick: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryText,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            color = palette.primaryText,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = trailing,
            style = TextStyle(
                fontFamily = GeistFontFamily,
                fontFeatureSettings = "tnum",
                fontSize = 13.sp,
                color = palette.secondaryText,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = AsmoIcons.ChevronRight,
            contentDescription = null,
            tint = palette.secondaryText,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SettingsDivider() {
    val palette = LocalLucentPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(palette.hairlineDivider),
    )
}

@Composable
private fun PausedShieldSitesDialog(
    pausedDomains: List<String>,
    activeAccent: Color,
    onRemoveDomain: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 44.dp).coerceIn(280.dp, 380.dp)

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
                    text = "Paused Websites",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.primaryText,
                )
                if (pausedDomains.isEmpty()) {
                    Text(
                        text = "No websites have Asmo Shield paused right now.",
                        fontFamily = GeistFontFamily,
                        fontSize = 14.sp,
                        color = palette.secondaryText,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        pausedDomains.forEach { domain ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.subtleControlFill)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = domain,
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onRemoveDomain(domain) }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "Resume",
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = activeAccent,
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (pausedDomains.isNotEmpty()) {
                        LucentCapsule(
                            onClick = onClearAll,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Resume All",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = activeAccent,
                                )
                            }
                        }
                    }
                    LucentCapsule(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Done",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.primaryText,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearBrowsingDataDialog(
    summary: ClearDataSummary,
    activeAccent: Color,
    onViewHistory: () -> Unit,
    onConfirm: (clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean, closeOpenNormalTabs: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val dialogWidth = (LocalConfiguration.current.screenWidthDp.dp - 44.dp).coerceIn(280.dp, 390.dp)
    var clearHistory by remember { mutableStateOf(true) }
    var clearCookies by remember { mutableStateOf(true) }
    var clearCache by remember { mutableStateOf(true) }
    var closeNormalTabs by remember { mutableStateOf(false) }

    val formattedCache = remember(summary.cacheBytes) {
        when {
            summary.cacheBytes >= 1024L * 1024L ->
                String.format(Locale.US, "%.1f MB", summary.cacheBytes / (1024f * 1024f))
            summary.cacheBytes >= 1024L ->
                String.format(Locale.US, "%.1f KB", summary.cacheBytes / 1024f)
            else -> "${summary.cacheBytes} B"
        }
    }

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
                    text = "Clear Browsing Data",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = palette.primaryText,
                )
                Text(
                    text = "Inspect and select exactly which locally stored items to remove.",
                    fontFamily = GeistFontFamily,
                    fontSize = 13.sp,
                    color = palette.secondaryText,
                )

                ClearDataInspectRow(
                    title = "Browsing History",
                    subtitle = "${summary.historyCount} ${if (summary.historyCount == 1) "entry" else "entries"} recorded",
                    checked = clearHistory,
                    activeAccent = activeAccent,
                    onCheckedChange = { clearHistory = it },
                    trailingActionLabel = "View",
                    onTrailingAction = onViewHistory,
                )
                ClearDataInspectRow(
                    title = "Cookies & Site Storage",
                    subtitle = summary.cookieStoreSummary,
                    checked = clearCookies,
                    activeAccent = activeAccent,
                    onCheckedChange = { clearCookies = it },
                )
                ClearDataInspectRow(
                    title = "Cached Pages & Thumbnails",
                    subtitle = "$formattedCache temporary cache (excludes updates)",
                    checked = clearCache,
                    activeAccent = activeAccent,
                    onCheckedChange = { clearCache = it },
                )
                ClearDataInspectRow(
                    title = "Close Open Normal Tabs",
                    subtitle = "${summary.openNormalTabsCount} open normal tabs across profiles (excludes Secret)",
                    checked = closeNormalTabs,
                    activeAccent = activeAccent,
                    onCheckedChange = { closeNormalTabs = it },
                )

                val anythingSelected = clearHistory || clearCookies || clearCache || closeNormalTabs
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
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Cancel",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = palette.primaryText,
                            )
                        }
                    }
                    LucentCapsule(
                        onClick = {
                            if (anythingSelected) {
                                onConfirm(clearHistory, clearCookies, clearCache, closeNormalTabs)
                            }
                        },
                        enabled = anythingSelected,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Clear Selected",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (anythingSelected) {
                                    palette.destructiveRed
                                } else {
                                    palette.secondaryText.copy(alpha = 0.45f)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearDataInspectRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    activeAccent: Color,
    onCheckedChange: (Boolean) -> Unit,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null,
) {
    val palette = LocalLucentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.subtleControlFill)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) activeAccent else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (checked) activeAccent else palette.secondaryText,
                    shape = RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = AsmoIcons.Check,
                    contentDescription = null,
                    tint = if (activeAccent == palette.privateAccent) Color.White else palette.onAccent,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = palette.primaryText,
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontFeatureSettings = "tnum",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText,
                ),
            )
        }
        if (trailingActionLabel != null && onTrailingAction != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surfaceFill(isPrivate = false, elevated = true))
                    .clickable(onClick = onTrailingAction)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = trailingActionLabel,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = palette.primaryText,
                )
            }
        }
    }
}

@Composable
fun PageScaleStepperPill(
    scalePercent: Int,
    onChangeScale: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PercentStepperPill(
        percent = scalePercent,
        minPercent = AppConfig.MIN_PAGE_SCALE_PERCENT,
        maxPercent = AppConfig.MAX_PAGE_SCALE_PERCENT,
        stepPercent = AppConfig.PAGE_SCALE_STEP_PERCENT,
        defaultPercent = AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
        onChangePercent = onChangeScale,
        modifier = modifier,
    )
}

@Composable
fun PercentStepperPill(
    percent: Int,
    minPercent: Int,
    maxPercent: Int,
    stepPercent: Int,
    defaultPercent: Int,
    onChangePercent: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val canDecrease = percent > minPercent
    val canIncrease = percent < maxPercent

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(palette.subtleControlFill)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = canDecrease) {
                    onChangePercent(percent - stepPercent)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AsmoIcons.Minus,
                contentDescription = "Decrease",
                tint = palette.primaryText.copy(alpha = if (canDecrease) 1f else 0.30f),
                modifier = Modifier.size(16.dp),
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onChangePercent(defaultPercent) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${percent}%",
                style = TextStyle(
                    fontFamily = GeistFontFamily,
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.primaryText,
                ),
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = canIncrease) {
                    onChangePercent(percent + stepPercent)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AsmoIcons.Plus,
                contentDescription = "Increase",
                tint = palette.primaryText.copy(alpha = if (canIncrease) 1f else 0.30f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun PinnedActiveDownloadsCard(
    activeDownloads: List<DownloadItem>,
    activeAccent: Color,
    onViewAll: () -> Unit,
    onCancelDownload: (DownloadItem) -> Unit,
) {
    val palette = LocalLucentPalette.current
    LucentSettingsCardSurface(
        modifier = Modifier.fillMaxWidth(),
        elevation = 8.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = AsmoIcons.Download,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Downloading",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = palette.primaryText,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(activeAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${activeDownloads.size} active",
                        style = TextStyle(
                            fontFamily = GeistFontFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = activeAccent,
                        ),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .clickable(onClick = onViewAll)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "View All",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = activeAccent,
                    )
                }
            }

            activeDownloads.forEachIndexed { idx, item ->
                if (idx > 0) {
                    SettingsDivider()
                }
                val frac = item.progressFraction
                val animatedFraction by animateFloatAsState(
                    targetValue = (frac ?: 0f).coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 280),
                    label = "settingsDlProgress_${item.id}",
                )
                val pctLabel = item.progressPercent?.let { "$it%" } ?: "..."

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.fileName,
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = pctLabel,
                                style = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = activeAccent,
                                ),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(palette.subtleControlFill),
                        ) {
                            if (frac != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction.coerceAtLeast(0.03f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(activeAccent),
                                )
                            } else {
                                val infinite = rememberInfiniteTransition(label = "settingsDlInd_${item.id}")
                                val pos by infinite.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 1050, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse,
                                    ),
                                    label = "settingsDlIndPos_${item.id}",
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.32f + pos * 0.48f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(activeAccent.copy(alpha = 0.72f)),
                                )
                            }
                        }

                        Text(
                            text = item.formattedProgressSummary,
                            style = TextStyle(
                                fontFamily = GeistFontFamily,
                                fontFeatureSettings = "tnum",
                                fontSize = 11.5.sp,
                                color = palette.secondaryText,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.subtleControlFill)
                            .clickable { onCancelDownload(item) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.Close,
                            contentDescription = "Cancel download",
                            tint = palette.primaryText,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
