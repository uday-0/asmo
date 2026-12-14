package com.asmo.browser.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.ProfileBadgeIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

@Composable
fun ProfileSwitcherPopover(
    visible: Boolean,
    profiles: List<BrowserProfile>,
    activeProfileId: String,
    profileTabCounts: Map<String, Int>,
    onSelectProfile: (String) -> Unit,
    onCreateProfileClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val haptics = rememberLucentHapticTrigger()

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)),
        exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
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
            contentAlignment = Alignment.TopCenter,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleIn(
                        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
                        initialScale = 0.84f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ),
                exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)) +
                    scaleOut(
                        animationSpec = LucentMotion.snappySpring(visualConfig.motionStyle),
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 60.dp, start = 24.dp, end = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    LucentDialogSurface(
                        modifier = Modifier.widthIn(min = 258.dp, max = 312.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                text = "PROFILES",
                                fontFamily = GeistFontFamily,
                                color = palette.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            )

                            profiles.forEachIndexed { index, profile ->
                                val isSelected = profile.id == activeProfileId
                                val monochromeAccent = palette.accent
                                val count = profileTabCounts[profile.id] ?: 0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onSelectProfile(profile.id)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.width(22.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        androidx.compose.animation.AnimatedVisibility(
                                            visible = isSelected,
                                            enter = fadeIn() + scaleIn(initialScale = 0.6f),
                                            exit = fadeOut(),
                                        ) {
                                            Icon(
                                                imageVector = AsmoIcons.Check,
                                                contentDescription = "Active profile",
                                                tint = monochromeAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    ProfileBadgeIcon(
                                        iconKey = profile.iconKey,
                                        accentTint = profile.accentTint,
                                        badgeSize = 30.dp,
                                        iconSize = 16.dp,
                                    )

                                    Spacer(modifier = Modifier.width(11.dp))

                                    Text(
                                        text = profile.name,
                                        fontFamily = GeistFontFamily,
                                        color = palette.primaryText,
                                        fontSize = 15.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) palette.accent.copy(alpha = 0.14f)
                                                else palette.subtleControlFill,
                                            )
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            style = TextStyle(
                                                fontFamily = GeistFontFamily,
                                                fontFeatureSettings = "tnum",
                                                color = if (isSelected) monochromeAccent else palette.secondaryText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }

                                if (index < profiles.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 60.dp, end = 16.dp)
                                            .height(0.65.dp)
                                            .background(palette.hairlineDivider),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .height(0.75.dp)
                                    .background(palette.hairlineDivider),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        onDismiss()
                                        onCreateProfileClick()
                                    }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Plus,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "New Profile",
                                    fontFamily = GeistFontFamily,
                                    color = palette.accent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
