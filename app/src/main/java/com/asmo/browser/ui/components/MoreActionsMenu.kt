package com.asmo.browser.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.config.AppConfig
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.shield.ShieldState
import com.asmo.browser.ui.PageScaleStepperPill
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

@Composable
fun MoreActionsMenu(
    visible: Boolean,
    activeTab: BrowserTab?,
    isBookmarked: Boolean,
    totalSpaceTabs: Int,
    shieldState: ShieldState,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleSiteShield: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onOpenAllTabs: () -> Unit,
    onNewTab: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onChangePageScale: (Int) -> Unit,
    onSharePage: () -> Unit,
    onOpenSecurityHub: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val onActiveAccent = palette.onActiveAccent(isPrivateMode)
    val haptics = rememberLucentHapticTrigger()
    val isWebPage = activeTab != null && !activeTab.isHomeScreen && activeTab.url.isNotBlank()
    val currentScale = activeTab?.pageScalePercent ?: AppConfig.DEFAULT_PAGE_SCALE_PERCENT
    val activeHost = activeTab?.takeIf { !it.isHomeScreen && it.url.isNotBlank() }?.let {
        UrlResolver.extractRawHost(it.url)?.removePrefix("www.") ?: it.displayDomain
    }
    val isSitePaused = activeHost != null && shieldState.isDomainPaused(activeHost)
    val isSiteShieldSwitchChecked = shieldState.enabled && !isSitePaused

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(LucentMotion.snappySpring()),
        exit = fadeOut(LucentMotion.snappySpring()),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.popoverScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.BottomEnd,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleIn(
                        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
                        initialScale = 0.80f,
                        transformOrigin = TransformOrigin(0.92f, 0.96f),
                    ),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleOut(
                        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
                        targetScale = 0.84f,
                        transformOrigin = TransformOrigin(0.92f, 0.96f),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = 24.dp, end = 16.dp, bottom = 84.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    LucentDialogSurface(
                        modifier = Modifier.widthIn(min = 286.dp, max = 336.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // Prominent 1-tap Asmo Shield status + Privacy Hub link + site toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSiteShieldSwitchChecked) {
                                            activeAccent.copy(alpha = 0.14f)
                                        } else {
                                            palette.subtleControlFill
                                        },
                                    )
                                    .clickable {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        onDismiss()
                                        onOpenSecurityHub()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Shield,
                                    contentDescription = "Asmo Shield",
                                    tint = if (isSiteShieldSwitchChecked) activeAccent else palette.secondaryText,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(modifier = Modifier.size(11.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Asmo Shield",
                                            fontFamily = GeistFontFamily,
                                            color = palette.primaryText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Icon(
                                            imageVector = AsmoIcons.ChevronRight,
                                            contentDescription = "Open Security & Privacy Hub",
                                            tint = palette.secondaryText,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    Text(
                                        text = when {
                                            !shieldState.enabled -> "Shield Off · ${shieldState.totalBlockedCount} total"
                                            activeHost == null -> "Shield Active · ${shieldState.loadedRuleCount} rules"
                                            isSitePaused -> "Shield Paused on $activeHost"
                                            else -> "Shield Active · ${activeTab?.blockedAdsCount ?: 0} blocked"
                                        },
                                        style = TextStyle(
                                            fontFamily = GeistFontFamily,
                                            fontFeatureSettings = "tnum",
                                            color = if (isSiteShieldSwitchChecked) activeAccent else palette.secondaryText,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (activeHost != null) {
                                    Switch(
                                        checked = isSiteShieldSwitchChecked,
                                        enabled = shieldState.enabled,
                                        onCheckedChange = {
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onToggleSiteShield()
                                            onDismiss()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = onActiveAccent,
                                            checkedTrackColor = activeAccent,
                                            uncheckedThumbColor = palette.secondaryText,
                                            uncheckedTrackColor = palette.subtleControlFill,
                                        ),
                                    )
                                }
                            }

                            // Page header + Prominent Bookmark toggle pill
                            if (activeTab != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (activeTab.isHomeScreen) "Asmo Home" else activeTab.title.ifBlank { activeTab.displayDomain },
                                            fontFamily = GeistFontFamily,
                                            color = palette.primaryText,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = activeTab.displayDomain,
                                            fontFamily = GeistFontFamily,
                                            color = palette.secondaryText,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isWebPage) {
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (isBookmarked) {
                                                        Color(0xFFF59E0B).copy(alpha = 0.16f)
                                                    } else {
                                                        palette.subtleControlFill
                                                    },
                                                )
                                                .clickable {
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    onToggleBookmark()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isBookmarked) AsmoIcons.StarFilled else AsmoIcons.StarOutline,
                                                contentDescription = if (isBookmarked) "Bookmarked" else "Bookmark Page",
                                                tint = if (isBookmarked) Color(0xFFF59E0B) else palette.primaryText,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                text = if (isBookmarked) "Saved" else "Bookmark",
                                                fontFamily = GeistFontFamily,
                                                color = if (isBookmarked) Color(0xFFF59E0B) else palette.primaryText,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )
                            }

                            // 2x3 Quick Action Tiles: Bookmarks, History, Downloads / Find, New Tab, Share
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QuickMenuTile(
                                        icon = AsmoIcons.BookmarksList,
                                        label = "Bookmarks",
                                        onClick = {
                                            onDismiss()
                                            onOpenBookmarks()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    QuickMenuTile(
                                        icon = AsmoIcons.History,
                                        label = "History",
                                        onClick = {
                                            onDismiss()
                                            onOpenHistory()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    QuickMenuTile(
                                        icon = AsmoIcons.Download,
                                        label = "Downloads",
                                        onClick = {
                                            onDismiss()
                                            onOpenDownloads()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    QuickMenuTile(
                                        icon = AsmoIcons.FindInPage,
                                        label = "Find in Page",
                                        enabled = isWebPage,
                                        onClick = {
                                            onDismiss()
                                            onOpenFindInPage()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    QuickMenuTile(
                                        icon = AsmoIcons.Plus,
                                        label = "New Tab",
                                        onClick = {
                                            onDismiss()
                                            onNewTab()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    QuickMenuTile(
                                        icon = AsmoIcons.Share,
                                        label = "Share",
                                        enabled = isWebPage,
                                        onClick = {
                                            onDismiss()
                                            onSharePage()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            // Grouped Page Settings + All Tabs + Desktop Site + Page Scale + Settings
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(palette.subtleControlFill),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onOpenAllTabs()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = AsmoIcons.Tabs,
                                        contentDescription = null,
                                        tint = palette.primaryText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "All Tabs",
                                        fontFamily = GeistFontFamily,
                                        color = palette.primaryText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(activeAccent)
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = totalSpaceTabs.toString(),
                                            style = TextStyle(
                                                fontFamily = GeistFontFamily,
                                                fontFeatureSettings = "tnum",
                                                color = onActiveAccent,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 46.dp)
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onToggleDesktopMode()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = AsmoIcons.Desktop,
                                        contentDescription = null,
                                        tint = palette.primaryText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.size(12.dp))
                                    Text(
                                        text = "Desktop Site",
                                        fontFamily = GeistFontFamily,
                                        color = palette.primaryText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = activeTab?.isDesktopMode == true,
                                        onCheckedChange = {
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onToggleDesktopMode()
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = onActiveAccent,
                                            checkedTrackColor = activeAccent,
                                            uncheckedThumbColor = palette.secondaryText,
                                            uncheckedTrackColor = palette.subtleControlFill,
                                        ),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 46.dp)
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Page Scale",
                                        fontFamily = GeistFontFamily,
                                        color = palette.primaryText,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    PageScaleStepperPill(
                                        scalePercent = currentScale,
                                        onChangeScale = { next ->
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onChangePageScale(next)
                                        },
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 46.dp)
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )

                                MenuRowItem(
                                    icon = AsmoIcons.SettingsGear,
                                    label = "Settings",
                                    onClick = {
                                        onDismiss()
                                        onOpenSettings()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMenuTile(
    icon: ImageVector,
    label: String,
    badge: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val contentColor = if (enabled) palette.primaryText else palette.secondaryText.copy(alpha = 0.42f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(palette.subtleControlFill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .size(21.dp),
            )
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.activeAccent(isPrivateMode))
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = badge,
                        fontFamily = GeistFontFamily,
                        color = palette.onActiveAccent(isPrivateMode),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MenuRowItem(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val resolvedTint = when {
        !enabled -> palette.secondaryText.copy(alpha = 0.45f)
        tint != null -> tint
        else -> palette.primaryText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = resolvedTint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            color = resolvedTint,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
    }
}
