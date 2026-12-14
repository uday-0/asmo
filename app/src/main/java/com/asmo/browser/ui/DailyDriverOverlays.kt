package com.asmo.browser.ui

import android.view.Gravity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.PageLoadError
import com.asmo.browser.engine.PendingWebContextMenu
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.ProfileBadgeIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentHardwareBlurEnabled
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentBlurredDialog
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

@Composable
fun LinkContextMenuSheet(
    menu: PendingWebContextMenu,
    profiles: List<BrowserProfile>,
    activeProfileId: String,
    onOpenNewTab: (String) -> Unit,
    onOpenBackgroundTab: (String) -> Unit,
    onOpenSecretTab: (String) -> Unit,
    onOpenInProfile: (profileId: String, url: String) -> Unit,
    onCopyText: (label: String, text: String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onShareUrl: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val haptics = rememberLucentHapticTrigger()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val sheetWidth = (screenWidthDp.dp - 36.dp).coerceIn(280.dp, 390.dp)
    val linkUrl = menu.linkUrl
    val imageUrl = menu.imageUrl
    val headerUrl = linkUrl ?: imageUrl.orEmpty()
    val headerDomain = remember(headerUrl) { UrlResolver.extractDisplayDomain(headerUrl) }
    val otherProfiles = remember(profiles, activeProfileId) {
        profiles.filter { it.id != activeProfileId }
    }
    var expandProfilesList by remember(menu) { mutableStateOf(false) }

    val sheetFill = palette.adaptiveUrlCapsuleFill(isPrivateMode, elevated = true, hardwareBlurActive = hwBlurActive)
    val sheetBorder = palette.urlCapsuleBorder(isPrivateMode)
    val primaryInk = palette.urlBarPrimaryInk
    val secondaryInk = palette.urlBarSecondaryInk
    val dividerInk = palette.urlBarDivider

    LucentBlurredDialog(
        onDismissRequest = onDismiss,
        cornerRadiusDp = 28.dp,
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        yOffsetDp = 16.dp,
        useBlurBehind = true,
        dimAmount = 0.28f,
    ) {
        LucentDialogSurface(
            fillColorOverride = sheetFill,
            borderColorOverride = sheetBorder,
            modifier = modifier
                .width(sheetWidth)
                .heightIn(max = 560.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = menu.text.ifBlank { headerDomain },
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = headerUrl,
                        fontFamily = GeistFontFamily,
                        fontSize = 12.sp,
                        color = secondaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.08f)),
                ) {
                    var needsDivider = false
                    @Composable
                    fun rowDividerIfNeeded() {
                        if (needsDivider) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 46.dp)
                                    .height(0.75.dp)
                                    .background(dividerInk),
                            )
                        }
                        needsDivider = true
                    }

                    if (linkUrl != null) {
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.OpenInNewTab,
                            label = "Open in New Tab",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenNewTab(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.Tabs,
                            label = "Open in Background Tab",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenBackgroundTab(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.PrivateMask,
                            label = "Open in Secret Tab",
                            ink = if (isPrivateMode) palette.privateAccent else primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenSecretTab(linkUrl)
                            },
                        )
                        if (otherProfiles.isNotEmpty()) {
                            rowDividerIfNeeded()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        expandProfilesList = !expandProfilesList
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Globe,
                                    contentDescription = null,
                                    tint = primaryInk,
                                    modifier = Modifier.size(19.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Open in Another Profile",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.5.sp,
                                    color = primaryInk,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = AsmoIcons.ChevronDown,
                                    contentDescription = null,
                                    tint = secondaryInk,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .rotate(if (expandProfilesList) 180f else -90f),
                                )
                            }

                            AnimatedVisibility(
                                visible = expandProfilesList,
                                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                                    scaleIn(
                                        LucentMotion.snappySpring(visualConfig.motionStyle),
                                        initialScale = 0.94f,
                                        transformOrigin = TransformOrigin(0.5f, 0f),
                                    ),
                                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                                    scaleOut(LucentMotion.snappySpring(visualConfig.motionStyle), targetScale = 0.95f),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 26.dp, end = 12.dp, bottom = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    otherProfiles.forEach { targetProfile ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color.White.copy(alpha = 0.08f))
                                                .clickable {
                                                    haptics(HapticFeedbackType.TextHandleMove)
                                                    onDismiss()
                                                    onOpenInProfile(targetProfile.id, linkUrl)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            ProfileBadgeIcon(
                                                iconKey = targetProfile.iconKey,
                                                accentTint = targetProfile.accentTint,
                                                badgeSize = 24.dp,
                                                iconSize = 13.dp,
                                            )
                                            Text(
                                                text = targetProfile.name,
                                                fontFamily = GeistFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp,
                                                color = primaryInk,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.CopyLink,
                            label = "Copy Link",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onCopyText("Link copied", linkUrl)
                            },
                        )
                        if (menu.text.isNotBlank()) {
                            rowDividerIfNeeded()
                            ContextSheetRow(
                                icon = AsmoIcons.CopyLink,
                                label = "Copy Link Text",
                                ink = primaryInk,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                    onCopyText("Link text copied", menu.text)
                                },
                            )
                        }
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.Download,
                            label = "Download Link",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onDownloadUrl(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.Share,
                            label = "Share Link",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onShareUrl(linkUrl, menu.text.ifBlank { headerDomain })
                            },
                        )
                    }

                    if (imageUrl != null) {
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.Download,
                            label = "Download Image",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onDownloadUrl(imageUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        ContextSheetRow(
                            icon = AsmoIcons.OpenInNewTab,
                            label = "Open Image in New Tab",
                            ink = primaryInk,
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenNewTab(imageUrl)
                            },
                        )
                        if (imageUrl != linkUrl) {
                            rowDividerIfNeeded()
                            ContextSheetRow(
                                icon = AsmoIcons.CopyLink,
                                label = "Copy Image Link",
                                ink = primaryInk,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                    onCopyText("Image link copied", imageUrl)
                                },
                            )
                            rowDividerIfNeeded()
                            ContextSheetRow(
                                icon = AsmoIcons.Share,
                                label = "Share Image Link",
                                ink = primaryInk,
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                    onShareUrl(imageUrl, headerDomain)
                                },
                            )
                        }
                    }
                }

                LucentCapsule(
                    fillColorOverride = Color.White.copy(alpha = 0.12f),
                    borderColorOverride = sheetBorder,
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                ) {
                    Text(
                        text = "Cancel",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = primaryInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextSheetRow(
    icon: ImageVector,
    label: String,
    ink: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.5.sp,
            color = ink,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun WebErrorOverlay(
    error: PageLoadError,
    onReload: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val haptics = rememberLucentHapticTrigger()
    val domain = remember(error.url) { UrlResolver.extractDisplayDomain(error.url) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.settingsBackdrop)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        LucentDialogSurface(
            modifier = Modifier.widthIn(max = 380.dp),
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
                        .background(palette.monochromeNeutralBadgeFill),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AsmoIcons.Globe,
                        contentDescription = null,
                        tint = palette.primaryText,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text(
                    text = error.title,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    color = palette.primaryText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = error.description,
                    fontFamily = GeistFontFamily,
                    fontSize = 13.5.sp,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = domain,
                        fontFamily = GeistFontFamily,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LucentCapsule(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onGoHome()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Home",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = palette.primaryText,
                        )
                    }
                    LucentCapsule(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onReload()
                        },
                        fillColorOverride = palette.accent,
                        borderColorOverride = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Reload,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Try Again",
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
}
