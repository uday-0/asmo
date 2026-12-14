package com.asmo.browser.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.downloads.DownloadRecord
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentSettingsCardSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlinx.coroutines.launch

@Composable
fun DownloadsScreen(
    records: List<DownloadRecord>,
    onRefreshStatuses: () -> Unit,
    onOpenDownload: (DownloadRecord) -> Unit,
    onDeleteDownload: (DownloadRecord) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val haptics = rememberLucentHapticTrigger()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        onRefreshStatuses()
    }

    val headerController = rememberOneUiHeaderController(expandFractionOfScreen = 0.26f)
    val headerFraction = headerController.expandFraction

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.settingsBackdrop)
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
                text = "Downloads",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = palette.primaryText.copy(alpha = (1f - headerFraction * 1.4f).coerceIn(0f, 1f)),
                modifier = Modifier.weight(1f),
            )
            LucentCircleButton(
                onClick = {
                    haptics(HapticFeedbackType.TextHandleMove)
                    onRefreshStatuses()
                },
                size = 42.dp,
            ) {
                Icon(
                    imageVector = AsmoIcons.Reload,
                    contentDescription = "Refresh downloads",
                    tint = palette.primaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        OneUiPullTitleSpacer(
            title = "Downloads",
            controller = headerController,
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (records.isEmpty()) {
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
                                imageVector = AsmoIcons.Download,
                                contentDescription = null,
                                tint = palette.primaryText,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = "No Downloads Yet",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = palette.primaryText,
                        )
                        Text(
                            text = "Downloadable files and long-pressed images saved via Asmo appear here cleanly.",
                            fontFamily = GeistFontFamily,
                            fontSize = 13.5.sp,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(
                    items = records,
                    key = { it.id },
                ) { record ->
                    val domain = remember(record.url) { UrlResolver.extractDisplayDomain(record.url) }
                    val isFailed = record.statusLabel.equals("Failed", ignoreCase = true)
                    LucentSettingsCardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onOpenDownload(record)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.monochromeNeutralBadgeFill),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Download,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = record.fileName,
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$domain · ${record.statusLabel}",
                                    style = TextStyle(
                                        fontFamily = GeistFontFamily,
                                        fontFeatureSettings = "tnum",
                                        fontSize = 12.sp,
                                        color = if (isFailed) {
                                            palette.destructiveRed
                                        } else {
                                            palette.secondaryText
                                        },
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        onDeleteDownload(record)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Trash,
                                    contentDescription = "Delete download",
                                    tint = palette.destructiveRed,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
