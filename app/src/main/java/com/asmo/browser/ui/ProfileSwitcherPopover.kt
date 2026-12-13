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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.theme.GlassMotion
import com.asmo.browser.ui.theme.LiquidGlassSurface
import com.asmo.browser.ui.theme.LocalAsmoGlassPalette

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
    val palette = LocalAsmoGlassPalette.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(GlassMotion.snappySpring()),
        exit = fadeOut(GlassMotion.snappySpring()),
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
                enter = fadeIn(GlassMotion.snappySpring()) +
                    scaleIn(
                        animationSpec = GlassMotion.snappySpring(),
                        initialScale = 0.86f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ),
                exit = fadeOut(GlassMotion.snappySpring()) +
                    scaleOut(
                        animationSpec = GlassMotion.snappySpring(),
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 56.dp, start = 24.dp, end = 24.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    LiquidGlassSurface(
                        elevated = true,
                        shape = RoundedCornerShape(22.dp),
                        elevation = 22.dp,
                        modifier = Modifier.widthIn(min = 240.dp, max = 290.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                        ) {
                            Text(
                                text = "PROFILES",
                                color = palette.secondaryText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )

                            profiles.forEach { profile ->
                                val isSelected = profile.id == activeProfileId
                                val tint = Color(profile.accentTint)
                                val count = profileTabCounts[profile.id] ?: 0

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelectProfile(profile.id)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.width(20.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = AsmoIcons.Check,
                                                contentDescription = "Active profile",
                                                tint = palette.accentBlue,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(tint.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = AsmoIcons.forProfile(profile.iconKey),
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Text(
                                        text = profile.name,
                                        color = palette.primaryText,
                                        fontSize = 15.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = count.toString(),
                                        color = palette.secondaryText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .height(0.75.dp)
                                    .background(palette.hairlineDivider),
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onCreateProfileClick()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Plus,
                                    contentDescription = null,
                                    tint = palette.accentBlue,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "New Profile",
                                    color = palette.accentBlue,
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
