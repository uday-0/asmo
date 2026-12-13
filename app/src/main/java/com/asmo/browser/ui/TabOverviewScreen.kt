package com.asmo.browser.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.BrowserTab
import com.asmo.browser.engine.BrowserWorkspaceState
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.GeometricProfileIcon
import com.asmo.browser.ui.components.MenuRowItem
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun TabOverviewScreen(
    workspaceState: BrowserWorkspaceState,
    isProfileSwitcherOpen: Boolean,
    onToggleProfileSwitcher: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAllTabs: () -> Unit,
    onCreateNewTab: () -> Unit,
    onSetPrivateMode: (Boolean) -> Unit,
    onDone: () -> Unit,
    onOpenManageProfiles: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var showHeaderMenu by remember { mutableStateOf(false) }

    val activeProfile = workspaceState.activeProfile
    val allSpaceTabs = workspaceState.currentSpaceTabs
    val filteredTabs = remember(allSpaceTabs, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            allSpaceTabs
        } else {
            allSpaceTabs.filter { tab ->
                tab.title.contains(query, ignoreCase = true) ||
                    tab.url.contains(query, ignoreCase = true) ||
                    tab.displayDomain.contains(query, ignoreCase = true)
            }
        }
    }

    val ambientTint = if (workspaceState.isPrivateMode) {
        palette.privateAccent
    } else {
        Color(activeProfile.accentTint)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.overviewBackdropBrush()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top Header Row: (•••)   [Geometric Icon Profile ⌄]
            Box(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    LucentCircleButton(
                        onClick = { showHeaderMenu = true },
                        size = 44.dp,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.MoreHoriz,
                            contentDescription = "Overview menu",
                            tint = palette.primaryText,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    DropdownMenu(
                        expanded = showHeaderMenu,
                        onDismissRequest = { showHeaderMenu = false },
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp,
                    ) {
                        LucentDialogSurface(
                            modifier = Modifier.widthIn(min = 216.dp),
                            elevation = 16.dp,
                        ) {
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                MenuRowItem(
                                    icon = AsmoIcons.ProfilesGrid,
                                    label = "Manage Profiles",
                                    onClick = {
                                        showHeaderMenu = false
                                        onOpenManageProfiles()
                                    },
                                )
                                MenuRowItem(
                                    icon = AsmoIcons.Update,
                                    label = "Check for Updates",
                                    onClick = {
                                        showHeaderMenu = false
                                        onCheckUpdates()
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .height(0.75.dp)
                                        .background(palette.hairlineDivider),
                                )
                                MenuRowItem(
                                    icon = AsmoIcons.Trash,
                                    label = if (workspaceState.isPrivateMode) {
                                        "Close All Private Tabs"
                                    } else {
                                        "Close All Tabs"
                                    },
                                    tint = palette.destructiveRed,
                                    enabled = allSpaceTabs.isNotEmpty(),
                                    onClick = {
                                        showHeaderMenu = false
                                        onCloseAllTabs()
                                    },
                                )
                            }
                        }
                    }
                }

                // Centered Geometric Profile Selector Pill
                ProfileSelectorPill(
                    profile = activeProfile,
                    expanded = isProfileSwitcherOpen,
                    onClick = onToggleProfileSwitcher,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Full-width Search Tabs Stadium Pill
            SearchTabsPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Tab Grid
            AnimatedContent(
                targetState = Triple(
                    workspaceState.isPrivateMode,
                    workspaceState.activeProfileId,
                    filteredTabs.isEmpty(),
                ),
                transitionSpec = {
                    fadeIn(LucentMotion.snappySpring()) togetherWith fadeOut(LucentMotion.snappySpring())
                },
                modifier = Modifier.weight(1f),
                label = "lucentOverviewContent",
            ) { (isPrivate, _, isEmpty) ->
                if (isEmpty) {
                    OverviewEmptyState(
                        isPrivateMode = isPrivate,
                        hasSearchQuery = searchQuery.isNotBlank(),
                        onClearSearch = { searchQuery = "" },
                        onCreateNewTab = onCreateNewTab,
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 116.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = filteredTabs,
                            key = { it.id },
                        ) { tab ->
                            val isActive = tab.id == workspaceState.activeTabId
                            TabPreviewCard(
                                tab = tab,
                                isActive = isActive,
                                accentColor = ambientTint,
                                onSelect = { onSelectTab(tab.id) },
                                onClose = { onCloseTab(tab.id) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = LucentMotion.snappySpring(),
                                    placementSpec = LucentMotion.snappySpring(),
                                    fadeOutSpec = LucentMotion.snappySpring(),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Symmetrical Bottom Dock
        OverviewBottomDock(
            isPrivateMode = workspaceState.isPrivateMode,
            normalTabCount = workspaceState.activeProfileTabCount,
            onCreateNewTab = onCreateNewTab,
            onSetPrivateMode = onSetPrivateMode,
            onDone = onDone,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ProfileSelectorPill(
    profile: BrowserProfile,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val tint = Color(profile.accentTint)

    LucentCapsule(
        onClick = onClick,
        elevated = expanded,
        modifier = modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                GeometricProfileIcon(
                    iconKey = profile.iconKey,
                    tint = tint,
                    modifier = Modifier.size(12.dp),
                )
            }
            Text(
                text = profile.name,
                fontFamily = GeistFontFamily,
                color = palette.primaryText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = AsmoIcons.ChevronDown,
                contentDescription = "Switch profile",
                tint = palette.secondaryText,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        rotationX = if (expanded) 180f else 0f
                    },
            )
        }
    }
}

@Composable
private fun SearchTabsPill(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    LucentCapsule(
        modifier = modifier.height(46.dp),
        elevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AsmoIcons.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search Tabs",
                        fontFamily = GeistFontFamily,
                        color = palette.secondaryText.copy(alpha = 0.78f),
                        fontSize = 14.sp,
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
                        color = palette.primaryText,
                        fontSize = 14.sp,
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(palette.subtleControlFill)
                        .clickable { onQueryChange("") },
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
}

@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    isActive: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val swipeOffsetX = remember(tab.id) { Animatable(0f) }

    val cardShape = RoundedCornerShape(24.dp)
    val imageBitmap = remember(tab.previewBitmap) {
        tab.previewBitmap?.asImageBitmap()
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                translationX = swipeOffsetX.value
                alpha = (1f - abs(swipeOffsetX.value) / (dismissThresholdPx * 1.4f)).coerceIn(0.35f, 1f)
            }
            .pointerInput(tab.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(swipeOffsetX.value) >= dismissThresholdPx) {
                                val target = if (swipeOffsetX.value > 0f) {
                                    dismissThresholdPx * 2.4f
                                } else {
                                    -dismissThresholdPx * 2.4f
                                }
                                swipeOffsetX.animateTo(target, LucentMotion.snappySpring())
                                onClose()
                            } else {
                                swipeOffsetX.animateTo(0f, LucentMotion.snappySpring())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeOffsetX.animateTo(0f, LucentMotion.snappySpring()) }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            swipeOffsetX.snapTo(swipeOffsetX.value + dragAmount)
                        }
                    },
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .shadow(
                    elevation = if (isActive) 14.dp else 8.dp,
                    shape = cardShape,
                    ambientColor = palette.shadowColor,
                    spotColor = palette.shadowColor,
                )
                .clip(cardShape)
                .background(palette.elevatedFill)
                .then(
                    if (isActive) {
                        Modifier.border(BorderStroke(1.8.dp, accentColor), cardShape)
                    } else {
                        Modifier.border(BorderStroke(0.75.dp, palette.hairlineBorder), cardShape)
                    },
                )
                .clickable(onClick = onSelect),
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = tab.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                FallbackTabPreview(
                    tab = tab,
                    accentColor = accentColor,
                )
            }

            // Close pill pinned top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceFill)
                    .border(0.75.dp, palette.hairlineBorder, CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AsmoIcons.Close,
                    contentDescription = "Close tab",
                    tint = palette.primaryText,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            val badgeText = if (tab.isHomeScreen) {
                "A"
            } else {
                tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    fontFamily = GeistFontFamily,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = tab.title.ifBlank { tab.displayDomain },
                fontFamily = GeistFontFamily,
                color = palette.primaryText,
                fontSize = 12.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FallbackTabPreview(
    tab: BrowserTab,
    accentColor: Color,
) {
    val palette = LocalLucentPalette.current

    if (tab.isHomeScreen) {
        val colors = if (palette.isDark) {
            listOf(Color(0xFF254D7D), Color(0xFF3B5A8E), Color(0xFF6B4B77))
        } else {
            listOf(Color(0xFF7CC6FE), Color(0xFFA2D2FF), Color(0xFFFFC8DD))
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = colors,
                        start = Offset.Zero,
                        end = Offset(400f, 600f),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "asmo",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.85f) else Color(0xFF151924).copy(alpha = 0.78f),
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.elevatedFill)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val monogram = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                fontFamily = GeistFontFamily,
                color = accentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tab.displayDomain,
            fontFamily = GeistFontFamily,
            color = palette.primaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (tab.title.isNotBlank() && tab.title != tab.displayDomain) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tab.title,
                fontFamily = GeistFontFamily,
                color = palette.secondaryText,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OverviewEmptyState(
    isPrivateMode: Boolean,
    hasSearchQuery: Boolean,
    onClearSearch: () -> Unit,
    onCreateNewTab: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 104.dp),
        contentAlignment = Alignment.Center,
    ) {
        LucentDialogSurface(
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (hasSearchQuery) AsmoIcons.Search else if (isPrivateMode) AsmoIcons.PrivateMask else AsmoIcons.Tabs,
                    contentDescription = null,
                    tint = if (isPrivateMode) palette.privateAccent else palette.accent,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = when {
                        hasSearchQuery -> "No Matching Tabs"
                        isPrivateMode -> "Private Browsing"
                        else -> "No Open Tabs"
                    },
                    fontFamily = GeistFontFamily,
                    color = palette.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        hasSearchQuery -> "Try another search phrase or clear your filter."
                        isPrivateMode -> "Private tabs stay separate from your profile tabs and clear when closed."
                        else -> "Tap + below to open a fresh Home tab."
                    },
                    fontFamily = GeistFontFamily,
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(2.dp))
                LucentCapsule(
                    onClick = if (hasSearchQuery) onClearSearch else onCreateNewTab,
                    elevated = true,
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(
                        text = if (hasSearchQuery) "Clear Search" else "New Tab",
                        fontFamily = GeistFontFamily,
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OverviewBottomDock(
    isPrivateMode: Boolean,
    normalTabCount: Int,
    onCreateNewTab: () -> Unit,
    onSetPrivateMode: (Boolean) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val tabsLabel = "$normalTabCount ${if (normalTabCount == 1) "Tab" else "Tabs"}"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        LucentCircleButton(
            onClick = onCreateNewTab,
            size = 56.dp,
        ) {
            Icon(
                imageVector = AsmoIcons.Plus,
                contentDescription = "New tab",
                tint = palette.primaryText,
                modifier = Modifier.size(22.dp),
            )
        }

        LucentCapsule(
            modifier = Modifier
                .width(210.dp)
                .height(52.dp),
            fillColorOverride = palette.segmentedTrack,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / 2f
                val thumbOffset by animateDpAsState(
                    targetValue = if (isPrivateMode) 0.dp else segmentWidth,
                    animationSpec = LucentMotion.playfulSpring(),
                    label = "lucentPrivateTabsThumb",
                )

                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .shadow(4.dp, CircleShape, ambientColor = palette.shadowColor)
                        .clip(CircleShape)
                        .background(palette.segmentedThumb),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(true) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.PrivateMask,
                                contentDescription = null,
                                tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Private",
                                fontFamily = GeistFontFamily,
                                color = if (isPrivateMode) palette.primaryText else palette.secondaryText,
                                fontSize = 13.sp,
                                fontWeight = if (isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(false) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tabsLabel,
                            fontFamily = GeistFontFamily,
                            color = if (!isPrivateMode) palette.primaryText else palette.secondaryText,
                            fontSize = 13.sp,
                            fontWeight = if (!isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        LucentCircleButton(
            onClick = onDone,
            size = 56.dp,
            fillColorOverride = palette.accent,
            borderColorOverride = Color.Transparent,
        ) {
            Icon(
                imageVector = AsmoIcons.Check,
                contentDescription = "Done",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
