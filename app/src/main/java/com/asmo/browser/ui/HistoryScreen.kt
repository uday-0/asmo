package com.asmo.browser.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.history.HistoryEntry
import com.asmo.browser.history.HistoryGrouping
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentSettingsCardSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    onOpenEntry: (HistoryEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val haptics = rememberLucentHapticTrigger()
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }

    val filtered = remember(entries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            entries
        } else {
            entries.filter { entry ->
                entry.title.contains(q, ignoreCase = true) ||
                    entry.url.contains(q, ignoreCase = true) ||
                    entry.domain.contains(q, ignoreCase = true)
            }
        }
    }
    val sections = remember(filtered) {
        HistoryGrouping.groupEntries(filtered)
    }

    val headerController = rememberOneUiHeaderController(expandFractionOfScreen = 0.26f)
    val headerFraction = headerController.expandFraction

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
                    text = "History",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    color = palette.primaryText.copy(alpha = (1f - headerFraction * 1.4f).coerceIn(0f, 1f)),
                    modifier = Modifier.weight(1f),
                )
                if (entries.isNotEmpty()) {
                    LucentCapsule(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier.height(38.dp),
                    ) {
                        Text(
                            text = "Clear",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.destructiveRed,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }

            OneUiPullTitleSpacer(
                title = "History",
                controller = headerController,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Search Bar Pill
            LucentSettingsCardSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                elevation = 4.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = AsmoIcons.Search,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search browsing history",
                                fontFamily = GeistFontFamily,
                                fontSize = 14.sp,
                                color = palette.secondaryText.copy(alpha = 0.72f),
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            maxLines = 1,
                            textStyle = TextStyle(
                                fontFamily = GeistFontFamily,
                                fontSize = 14.sp,
                                color = palette.primaryText,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(palette.subtleControlFill)
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.Close,
                                contentDescription = "Clear search",
                                tint = palette.secondaryText,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (sections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LucentSettingsCardSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 30.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(palette.monochromeNeutralBadgeFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.History,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = if (entries.isEmpty()) "No History Yet" else "No Matches Found",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = palette.primaryText,
                            )
                            Text(
                                text = if (entries.isEmpty()) {
                                    "Webpages visited in normal profiles appear here automatically. Secret Mode visits are never recorded."
                                } else {
                                    "Try another keyword or clear your search filter."
                                },
                                fontFamily = GeistFontFamily,
                                fontSize = 13.5.sp,
                                color = palette.secondaryText,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                val timeFormatter = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 30.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    sections.forEach { (group, sectionEntries) ->
                        item(key = "section_${group.name}") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = group.label.uppercase(),
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.7.sp,
                                    color = palette.secondaryText,
                                    modifier = Modifier.padding(start = 10.dp),
                                )
                                LucentSettingsCardSurface(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                    ) {
                                        sectionEntries.forEachIndexed { idx, entry ->
                                            val formattedTime = remember(entry.visitedAtMs) {
                                                timeFormatter.format(Date(entry.visitedAtMs))
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        haptics(HapticFeedbackType.TextHandleMove)
                                                        onOpenEntry(entry)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(palette.monochromeNeutralBadgeFill),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = entry.domain.firstOrNull()?.uppercaseChar()?.toString() ?: "W",
                                                        fontFamily = GeistFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = palette.primaryText,
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = entry.title.ifBlank { entry.domain },
                                                        fontFamily = GeistFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.5.sp,
                                                        color = palette.primaryText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${entry.domain} · $formattedTime",
                                                        style = TextStyle(
                                                            fontFamily = GeistFontFamily,
                                                            fontFeatureSettings = "tnum",
                                                            fontSize = 12.sp,
                                                            color = palette.secondaryText,
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            haptics(HapticFeedbackType.TextHandleMove)
                                                            onDeleteEntry(entry.id)
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        imageVector = AsmoIcons.Close,
                                                        contentDescription = "Delete history entry",
                                                        tint = palette.secondaryText,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                }
                                            }
                                            if (idx < sectionEntries.lastIndex) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 60.dp, end = 14.dp)
                                                        .height(0.75.dp)
                                                        .background(palette.hairlineDivider),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showClearConfirm,
            enter = fadeIn(LucentMotion.snappySpring(visualConfig.motionStyle)),
            exit = fadeOut(LucentMotion.snappySpring(visualConfig.motionStyle)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.popoverScrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showClearConfirm = false },
                    )
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                LucentDialogSurface(
                    modifier = Modifier
                        .widthIn(max = 360.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Clear Browsing History?",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = palette.primaryText,
                        )
                        Text(
                            text = "All ${entries.size} visited page records will be removed from this device.",
                            fontFamily = GeistFontFamily,
                            fontSize = 13.5.sp,
                            color = palette.secondaryText,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LucentCapsule(
                                onClick = { showClearConfirm = false },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Text(
                                    text = "Cancel",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                )
                            }
                            LucentCapsule(
                                onClick = {
                                    showClearConfirm = false
                                    haptics(HapticFeedbackType.LongPress)
                                    onClearAll()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Text(
                                    text = "Clear History",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = palette.destructiveRed,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
