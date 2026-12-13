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
import com.asmo.browser.ui.theme.GlassCapsule
import com.asmo.browser.ui.theme.LiquidGlassSurface
import com.asmo.browser.ui.theme.LocalAsmoGlassPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateProfileDialog(
    onCreate: (name: String, iconKey: ProfileIconKey, accentTint: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalAsmoGlassPalette.current
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf(ProfileIconKey.BRIEFCASE) }
    var selectedTint by remember { mutableLongStateOf(BrowserProfile.ACCENT_OPTIONS.first()) }
    val trimmedName = name.trim()

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            elevated = true,
            shape = RoundedCornerShape(26.dp),
            elevation = 24.dp,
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
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                // Name field
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.subtleControlFill)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "Profile Name (e.g. Work, Study)",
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
                            color = palette.primaryText,
                            fontSize = 15.sp,
                        ),
                        cursorBrush = SolidColor(palette.accentBlue),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Icon Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ICON",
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
                                        if (isSelected) accentColor.copy(alpha = 0.22f)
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
                                Icon(
                                    imageVector = AsmoIcons.forProfile(iconKey),
                                    contentDescription = iconKey.label,
                                    tint = if (isSelected) accentColor else palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Color Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ACCENT COLOR",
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
                    GlassCapsule(
                        onClick = onDismiss,
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text(
                            text = "Cancel",
                            color = palette.secondaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    GlassCapsule(
                        onClick = {
                            if (trimmedName.isNotEmpty()) {
                                onCreate(trimmedName, selectedIcon, selectedTint)
                            }
                        },
                        enabled = trimmedName.isNotEmpty(),
                        fillColorOverride = if (trimmedName.isNotEmpty()) {
                            palette.accentBlue
                        } else {
                            palette.subtleControlFill
                        },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text(
                            text = "Create",
                            color = if (trimmedName.isNotEmpty()) Color.White else palette.secondaryText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp),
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
    val palette = LocalAsmoGlassPalette.current

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassSurface(
            elevated = true,
            shape = RoundedCornerShape(26.dp),
            elevation = 24.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Manage Profiles",
                    color = palette.primaryText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.subtleControlFill),
                ) {
                    profiles.forEachIndexed { index, profile ->
                        val tint = Color(profile.accentTint)
                        val tabCount = profileTabCounts[profile.id] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.forProfile(profile.iconKey),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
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
                    GlassCapsule(
                        onClick = {
                            onDismiss()
                            onCreateProfileClick()
                        },
                        modifier = Modifier.height(40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Plus,
                                contentDescription = null,
                                tint = palette.accentBlue,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "New Profile",
                                color = palette.accentBlue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    GlassCapsule(
                        onClick = onDismiss,
                        fillColorOverride = palette.accentBlue,
                        modifier = Modifier.height(40.dp),
                    ) {
                        Text(
                            text = "Done",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                    }
                }
            }
        }
    }
}
