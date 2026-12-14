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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BookmarkEntry
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.OneUiPullTitleSpacer
import com.asmo.browser.ui.components.rememberOneUiHeaderController
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentSettingsCardSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger
import kotlinx.coroutines.launch

@Composable
fun BookmarksOverlay(
    bookmarks: List<BookmarkEntry>,
    onOpenBookmark: (BookmarkEntry) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val visualConfig = LocalLucentVisualConfig.current
    val activeAccent = palette.activeAccent(isPrivateMode)
    val haptics = rememberLucentHapticTrigger()
    val scope = rememberCoroutineScope()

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
                text = "Bookmarks",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 21.sp,
                color = palette.primaryText.copy(alpha = (1f - headerFraction * 1.4f).coerceIn(0f, 1f)),
            )
        }

        OneUiPullTitleSpacer(
            title = "Bookmarks",
            controller = headerController,
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (bookmarks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                LucentDialogSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = AsmoIcons.StarFilled,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Text(
                            text = "No Bookmarks Yet",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = palette.primaryText,
                        )
                        Text(
                            text = "Tap ••• → Bookmark while browsing to save your favorite pages here.",
                            fontFamily = GeistFontFamily,
                            fontSize = 14.sp,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(
                    items = bookmarks,
                    key = { _, item -> item.id },
                ) { _, bookmark ->
                    val domain = UrlResolver.extractDisplayDomain(bookmark.url)
                    LucentSettingsCardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = 8.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics(HapticFeedbackType.TextHandleMove)
                                    onOpenBookmark(bookmark)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = domain.firstOrNull()?.uppercaseChar()?.toString() ?: "B",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = activeAccent,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bookmark.title.ifBlank { domain },
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = domain,
                                    fontFamily = GeistFontFamily,
                                    fontSize = 12.sp,
                                    color = palette.secondaryText,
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
                                        onDeleteBookmark(bookmark.id)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = AsmoIcons.Trash,
                                    contentDescription = "Delete bookmark",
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
