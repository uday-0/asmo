package com.asmo.browser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.BuildConfig
import com.asmo.browser.config.AppConfig
import com.asmo.browser.engine.BottomBarViewportMode
import com.asmo.browser.engine.BrowserPreferencesState
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentBackdropState
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.lucentBackdropSource
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun SettingsScreen(
    preferences: BrowserPreferencesState,
    profileCount: Int,
    onSelectViewportMode: (BottomBarViewportMode) -> Unit,
    onChangeDesktopDefaultScale: (Int) -> Unit,
    onOpenManageProfiles: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val backdropState = LocalLucentBackdropState.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val headerController = rememberOneUiHeaderController(expandFractionOfScreen = 0.28f)
    val headerFraction = headerController.expandFraction

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .nestedScroll(headerController.nestedScrollConnection)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Compact Top Navigation Bar (allows One UI pull-down right from header or list!)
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
                                headerController.expandOffsetPx.animateTo(target)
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

        // Samsung One UI Collapsible Large Header Void pushing rows into thumb reach
        OneUiPullTitleSpacer(
            title = "Settings",
            controller = headerController,
        )

        LazyColumn(
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .weight(1f)
                .then(if (backdropState != null) Modifier.lucentBackdropSource(backdropState, zIndex = 1f) else Modifier),
        ) {
            // Section 1: Bottom Bar Layout (Safe Viewport Default vs Floating Overlay)
            item {
                SettingsGroupCard(title = "BOTTOM BAR LAYOUT") {
                    BottomBarViewportMode.entries.forEachIndexed { idx, mode ->
                        val selected = preferences.viewportMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (selected) activeAccent.copy(alpha = 0.14f)
                                    else Color.Transparent,
                                )
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectViewportMode(mode)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                    text = if (mode == BottomBarViewportMode.SAFE_VIEWPORT) {
                                        "${mode.title} (Default)"
                                    } else {
                                        mode.title
                                    },
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.primaryText,
                                )
                                Text(
                                    text = mode.description,
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
                                )
                            }
                        }
                        if (idx == 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }

            // Section 2: Desktop Site Default Scale
            item {
                SettingsGroupCard(title = "DESKTOP SITE DEFAULT SCALE") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Default Zoom Scale",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = palette.primaryText,
                            )
                            Text(
                                text = "Applied automatically when Desktop Site is enabled.",
                                fontFamily = GeistFontFamily,
                                fontSize = 12.sp,
                                color = palette.secondaryText,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        PageScaleStepperPill(
                            scalePercent = preferences.desktopDefaultScale,
                            onChangeScale = { next ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChangeDesktopDefaultScale(next)
                            },
                        )
                    }
                }
            }

            // Section 3: Profiles & Bookmarks
            item {
                SettingsGroupCard(title = "LIBRARY & PROFILES") {
                    SettingsNavRow(
                        icon = AsmoIcons.ProfilesGrid,
                        label = "Profiles",
                        trailing = "$profileCount",
                        onClick = onOpenManageProfiles,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .height(0.75.dp)
                            .background(palette.hairlineDivider),
                    )
                    SettingsNavRow(
                        icon = AsmoIcons.BookmarksList,
                        label = "Bookmarks",
                        trailing = "${preferences.bookmarks.size}",
                        onClick = onOpenBookmarks,
                    )
                }
            }

            // Section 4: Updates & About
            item {
                SettingsGroupCard(title = "UPDATES & ABOUT") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Asmo v${BuildConfig.VERSION_NAME}",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = palette.primaryText,
                            )
                            Text(
                                text = "Engine: WPE WebKit 0.3.3",
                                fontFamily = GeistFontFamily,
                                fontSize = 12.sp,
                                color = palette.secondaryText,
                            )
                        }
                        LucentCapsule(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCheckForUpdates()
                            },
                            fillColorOverride = activeAccent,
                            borderColorOverride = Color.Transparent,
                            modifier = Modifier.height(40.dp),
                        ) {
                            Text(
                                text = "Check for Updates",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = LocalLucentPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            color = palette.secondaryText,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        LucentDialogSurface(
            modifier = Modifier.fillMaxWidth(),
            elevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                content()
            }
        }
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
            .padding(horizontal = 10.dp, vertical = 12.dp),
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
            fontFamily = GeistFontFamily,
            fontSize = 13.sp,
            color = palette.secondaryText,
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
fun PageScaleStepperPill(
    scalePercent: Int,
    onChangeScale: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val canDecrease = scalePercent > AppConfig.MIN_PAGE_SCALE_PERCENT
    val canIncrease = scalePercent < AppConfig.MAX_PAGE_SCALE_PERCENT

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
                    onChangeScale(scalePercent - AppConfig.PAGE_SCALE_STEP_PERCENT)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AsmoIcons.Minus,
                contentDescription = "Decrease scale",
                tint = palette.primaryText.copy(alpha = if (canDecrease) 1f else 0.30f),
                modifier = Modifier.size(16.dp),
            )
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onChangeScale(AppConfig.DEFAULT_PAGE_SCALE_PERCENT) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${scalePercent}%",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.primaryText,
            )
        }

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = canIncrease) {
                    onChangeScale(scalePercent + AppConfig.PAGE_SCALE_STEP_PERCENT)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = AsmoIcons.Plus,
                contentDescription = "Increase scale",
                tint = palette.primaryText.copy(alpha = if (canIncrease) 1f else 0.30f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
