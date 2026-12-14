package com.asmo.browser.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.PageLoadError
import com.asmo.browser.engine.PendingWebContextMenu
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.MenuRowItem
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

@Composable
fun LinkContextMenuSheet(
    menu: PendingWebContextMenu,
    onOpenNewTab: (String) -> Unit,
    onOpenBackgroundTab: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onDownloadUrl: (String) -> Unit,
    onShareUrl: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val haptics = rememberLucentHapticTrigger()
    val linkUrl = menu.linkUrl
    val imageUrl = menu.imageUrl
    val headerUrl = linkUrl ?: imageUrl.orEmpty()
    val headerDomain = remember(headerUrl) { UrlResolver.extractDisplayDomain(headerUrl) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.popoverScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 22.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LucentDialogSurface(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = headerUrl,
                        fontFamily = GeistFontFamily,
                        fontSize = 12.sp,
                        color = palette.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.subtleControlFill),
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
                                    .background(palette.hairlineDivider),
                            )
                        }
                        needsDivider = true
                    }

                    if (linkUrl != null) {
                        rowDividerIfNeeded()
                        MenuRowItem(
                            icon = AsmoIcons.OpenInNewTab,
                            label = "Open in New Tab",
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenNewTab(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        MenuRowItem(
                            icon = AsmoIcons.Tabs,
                            label = "Open in Background Tab",
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onOpenBackgroundTab(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        MenuRowItem(
                            icon = AsmoIcons.CopyLink,
                            label = "Copy Link Address",
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onCopyUrl(linkUrl)
                            },
                        )
                        rowDividerIfNeeded()
                        MenuRowItem(
                            icon = AsmoIcons.Share,
                            label = "Share Link",
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onShareUrl(linkUrl, menu.text.ifBlank { headerDomain })
                            },
                        )
                    }

                    if (imageUrl != null) {
                        rowDividerIfNeeded()
                        MenuRowItem(
                            icon = AsmoIcons.Download,
                            label = "Download Image",
                            onClick = {
                                haptics(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                                onDownloadUrl(imageUrl)
                            },
                        )
                        if (imageUrl != linkUrl) {
                            rowDividerIfNeeded()
                            MenuRowItem(
                                icon = AsmoIcons.CopyLink,
                                label = "Copy Image Link",
                                onClick = {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                    onCopyUrl(imageUrl)
                                },
                            )
                        }
                    }
                }

                LucentCapsule(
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
                        color = palette.primaryText,
                    )
                }
            }
        }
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
