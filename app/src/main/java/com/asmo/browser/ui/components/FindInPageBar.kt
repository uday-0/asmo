package com.asmo.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentPressTarget
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

@Composable
fun FindInPageBar(
    query: String,
    activeIndexZeroBased: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val haptics = rememberLucentHapticTrigger()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        LucentCapsule(
            elevated = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = AsmoIcons.FindInPage,
                    contentDescription = null,
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Find on page",
                            fontFamily = GeistFontFamily,
                            fontSize = 14.5.sp,
                            color = palette.secondaryText.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        maxLines = 1,
                        textStyle = TextStyle(
                            fontFamily = GeistFontFamily,
                            fontSize = 14.5.sp,
                            color = palette.primaryText,
                        ),
                        cursorBrush = SolidColor(activeAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onFindNext() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }

                if (query.isNotBlank()) {
                    val countLabel = if (totalMatches > 0) {
                        "${activeIndexZeroBased + 1}/$totalMatches"
                    } else {
                        "0/0"
                    }
                    Text(
                        text = countLabel,
                        style = TextStyle(
                            fontFamily = GeistFontFamily,
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = if (totalMatches > 0) palette.primaryText else palette.secondaryText,
                        ),
                    )
                }

                LucentPressTarget(
                    enabled = totalMatches > 0,
                    onClick = {
                        haptics(HapticFeedbackType.TextHandleMove)
                        onFindPrev()
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = AsmoIcons.ChevronDown,
                        contentDescription = "Previous match",
                        tint = palette.primaryText.copy(alpha = if (totalMatches > 0) 1f else 0.30f),
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(180f),
                    )
                }

                LucentPressTarget(
                    enabled = totalMatches > 0,
                    onClick = {
                        haptics(HapticFeedbackType.TextHandleMove)
                        onFindNext()
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = AsmoIcons.ChevronDown,
                        contentDescription = "Next match",
                        tint = palette.primaryText.copy(alpha = if (totalMatches > 0) 1f else 0.30f),
                        modifier = Modifier.size(18.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .clickable {
                            keyboardController?.hide()
                            onClose()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = AsmoIcons.Close,
                        contentDescription = "Close find bar",
                        tint = palette.primaryText,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
