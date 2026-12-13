package com.asmo.browser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.ProfileIconKey
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.GeometricProfileIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentDialogSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProfileDialog(
    onCreate: (name: String, iconKey: ProfileIconKey, accentTint: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf(ProfileIconKey.RING) }
    var selectedTint by remember { mutableLongStateOf(BrowserProfile.ACCENT_OPTIONS.first()) }
    val trimmedName = name.trim()

    Dialog(onDismissRequest = onDismiss) {
        LucentDialogSurface(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = "New Profile",
                    fontFamily = GeistFontFamily,
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .border(0.75.dp, palette.hairlineBorder(isPrivateMode), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "Profile Name (e.g. Work, Study)",
                            fontFamily = GeistFontFamily,
                            color = palette.secondaryText.copy(alpha = 0.72f),
                            fontSize = 15.sp,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it.take(28) },
                        singleLine = true,
                        maxLines = 1,
                        textStyle = TextStyle(
                            fontFamily = GeistFontFamily,
                            color = palette.primaryText,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 8 Geometric Shape Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MARK",
                        fontFamily = GeistFontFamily,
                        color = palette.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val accentColor = Color(selectedTint)
                        ProfileIconKey.entries.forEach { iconKey ->
                            val isSelected = iconKey == selectedIcon
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) accentColor.copy(alpha = 0.20f)
                                        else palette.subtleControlFill,
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(BorderStroke(1.5.dp, accentColor), CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { selectedIcon = iconKey },
                                contentAlignment = Alignment.Center,
                            ) {
                                GeometricProfileIcon(
                                    iconKey = iconKey,
                                    tint = if (isSelected) accentColor else palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Accent Tint Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TINT",
                        fontFamily = GeistFontFamily,
                        color = palette.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BrowserProfile.ACCENT_OPTIONS.forEach { tintOption ->
                            val color = Color(tintOption)
                            val isSelected = tintOption == selectedTint
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.5.dp, Color.White, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { selectedTint = tintOption },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = AsmoIcons.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucentCapsule(
                        onClick = onDismiss,
                        modifier = Modifier.height(42.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            fontFamily = GeistFontFamily,
                            color = palette.secondaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    LucentCapsule(
                        onClick = {
                            if (trimmedName.isNotEmpty()) {
                                onCreate(trimmedName, selectedIcon, selectedTint)
                            }
                        },
                        enabled = trimmedName.isNotEmpty(),
                        fillColorOverride = if (trimmedName.isNotEmpty()) {
                            palette.accent
                        } else {
                            palette.subtleControlFill
                        },
                        borderColorOverride = Color.Transparent,
                        modifier = Modifier.height(42.dp),
                    ) {
                        Text(
                            text = "Create",
                            fontFamily = GeistFontFamily,
                            color = if (trimmedName.isNotEmpty()) Color.White else palette.secondaryText,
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

@Composable
fun ManageProfilesDialog(
    profiles: List<BrowserProfile>,
    activeProfileId: String,
    profileTabCounts: Map<String, Int>,
    onCreateProfileClick: () -> Unit,
    onDeleteProfile: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalLucentPalette.current

    Dialog(onDismissRequest = onDismiss) {
        LucentDialogSurface(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Manage Profiles",
                    fontFamily = GeistFontFamily,
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.subtleControlFill),
                ) {
                    profiles.forEachIndexed { index, profile ->
                        val tint = Color(profile.accentTint)
                        val tabCount = profileTabCounts[profile.id] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                GeometricProfileIcon(
                                    iconKey = profile.iconKey,
                                    tint = tint,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    fontFamily = GeistFontFamily,
                                    color = palette.primaryText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append("$tabCount ${if (tabCount == 1) "tab" else "tabs"}")
                                        if (profile.id == activeProfileId) append(" • Active")
                                        if (profile.isDefault) append(" • Default")
                                    },
                                    fontFamily = GeistFontFamily,
                                    color = palette.secondaryText,
                                    fontSize = 12.sp,
                                )
                            }
                            if (!profile.isDefault) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { onDeleteProfile(profile.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AsmoIcons.Trash,
                                        contentDescription = "Delete ${profile.name}",
                                        tint = palette.destructiveRed,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                        }
                        if (index < profiles.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 56.dp)
                                    .height(0.75.dp)
                                    .background(palette.hairlineDivider),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucentCapsule(
                        onClick = {
                            onDismiss()
                            onCreateProfileClick()
                        },
                        modifier = Modifier.height(42.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Plus,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "New Profile",
                                fontFamily = GeistFontFamily,
                                color = palette.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    LucentCapsule(
                        onClick = onDismiss,
                        fillColorOverride = palette.accent,
                        borderColorOverride = Color.Transparent,
                        modifier = Modifier.height(42.dp),
                    ) {
                        Text(
                            text = "Done",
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
