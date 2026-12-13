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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.asmo.browser.ui.theme.GlassCapsule
import com.asmo.browser.ui.theme.GlassCircleButton
import com.asmo.browser.ui.theme.GlassMotion
import com.asmo.browser.ui.theme.LiquidGlassSurface
import com.asmo.browser.ui.theme.LocalAsmoGlassPalette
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
    val palette = LocalAsmoGlassPalette.current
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
            .background(palette.overviewBackdropBrush())
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ambientTint.copy(alpha = if (palette.isDark) 0.18f else 0.12f),
                        Color.Transparent,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Top Header Row: (•••)   [Icon Profile ⌄]   (balanced spacer)
            Box(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    GlassCircleButton(
                        onClick = { showHeaderMenu = true },
                        size = 42.dp,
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
                        containerColor = palette.glassElevatedFill,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Manage Profiles",
                                    color = palette.primaryText,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AsmoIcons.Person,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                showHeaderMenu = false
                                onOpenManageProfiles()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Check for Updates",
                                    color = palette.primaryText,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = AsmoIcons.Update,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                showHeaderMenu = false
                                onCheckUpdates()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (workspaceState.isPrivateMode) {
                                        "Close All Private Tabs"
                                    } else {
                                        "Close All Tabs"
                                    },
                                    color = if (allSpaceTabs.isNotEmpty()) {
                                        palette.destructiveRed
                                    } else {
                                        palette.secondaryText
                                    },
                                )
                            },
                            enabled = allSpaceTabs.isNotEmpty(),
                            leadingIcon = {
                                Icon(
                                    imageVector = AsmoIcons.Trash,
                                    contentDescription = null,
                                    tint = if (allSpaceTabs.isNotEmpty()) {
                                        palette.destructiveRed
                                    } else {
                                        palette.secondaryText
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            onClick = {
                                showHeaderMenu = false
                                onCloseAllTabs()
                            },
                        )
                    }
                }

                // Centered Profile Selector Pill
                ProfileSelectorPill(
                    profile = activeProfile,
                    expanded = isProfileSwitcherOpen,
                    onClick = onToggleProfileSwitcher,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Tabs Bar
            SearchTabsPill(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2-Column Tab Card Grid
            AnimatedContent(
                targetState = Triple(
                    workspaceState.isPrivateMode,
                    workspaceState.activeProfileId,
                    filteredTabs.isEmpty(),
                ),
                transitionSpec = {
                    fadeIn(GlassMotion.snappySpring()) togetherWith fadeOut(GlassMotion.snappySpring())
                },
                modifier = Modifier.weight(1f),
                label = "overviewSpaceContent",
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
                        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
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
                                    fadeInSpec = GlassMotion.snappySpring(),
                                    placementSpec = GlassMotion.snappySpring(),
                                    fadeOutSpec = GlassMotion.snappySpring(),
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Floating Glass Dock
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
    val palette = LocalAsmoGlassPalette.current
    val tint = Color(profile.accentTint)

    GlassCapsule(
        onClick = onClick,
        elevated = expanded,
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = AsmoIcons.forProfile(profile.iconKey),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = profile.name,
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
    val palette = LocalAsmoGlassPalette.current
    GlassCapsule(
        modifier = modifier.height(42.dp),
        elevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AsmoIcons.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search Tabs",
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
                        color = palette.primaryText,
                        fontSize = 14.sp,
                    ),
                    cursorBrush = SolidColor(palette.accentBlue),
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
                        .size(20.dp)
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
    val palette = LocalAsmoGlassPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val swipeOffsetX = remember(tab.id) { Animatable(0f) }

    val cardShape = RoundedCornerShape(18.dp)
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
                                val target = if (swipeOffsetX.value > 0f) dismissThresholdPx * 2.4f else -dismissThresholdPx * 2.4f
                                swipeOffsetX.animateTo(target, GlassMotion.snappySpring())
                                onClose()
                            } else {
                                swipeOffsetX.animateTo(0f, GlassMotion.snappySpring())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { swipeOffsetX.animateTo(0f, GlassMotion.snappySpring()) }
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
                    elevation = if (isActive) 16.dp else 8.dp,
                    shape = cardShape,
                    ambientColor = if (isActive) accentColor.copy(alpha = 0.45f) else palette.shadowColor,
                    spotColor = if (isActive) accentColor.copy(alpha = 0.45f) else palette.shadowColor,
                )
                .clip(cardShape)
                .background(
                    if (palette.isDark) Color(0xFF1A1F29) else Color(0xFFFDFEFF),
                )
                .then(
                    if (isActive) {
                        Modifier.border(
                            BorderStroke(2.dp, accentColor),
                            cardShape,
                        )
                    } else {
                        Modifier.border(
                            BorderStroke(0.85.dp, palette.specularBorderBrush()),
                            cardShape,
                        )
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

            // Close button pinned to top-right
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        if (palette.isDark) Color(0xCC222733) else Color(0xDDF2F4F8),
                    )
                    .border(0.75.dp, palette.specularBorderBrush(), CircleShape)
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

        Spacer(modifier = Modifier.height(7.dp))

        // Compact bottom badge + page title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            val badgeText = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeText,
                    color = accentColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = tab.title.ifBlank { tab.displayDomain },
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
    val palette = LocalAsmoGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(Color(0xFF202634), Color(0xFF141822))
                    } else {
                        listOf(Color(0xFFF6F9FE), Color(0xFFE9EFF8))
                    },
                ),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val monogram = tab.displayDomain.firstOrNull()?.uppercaseChar()?.toString() ?: "A"
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = monogram,
                color = accentColor,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tab.displayDomain,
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
    val palette = LocalAsmoGlassPalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 96.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 26.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (hasSearchQuery) AsmoIcons.Search else if (isPrivateMode) AsmoIcons.PrivateMask else AsmoIcons.Tabs,
                    contentDescription = null,
                    tint = if (isPrivateMode) palette.privateAccent else palette.accentBlue,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = when {
                        hasSearchQuery -> "No Matching Tabs"
                        isPrivateMode -> "Private Browsing"
                        else -> "No Open Tabs"
                    },
                    color = palette.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = when {
                        hasSearchQuery -> "Try a different keyword or clear the search filter."
                        isPrivateMode -> "Private tabs stay isolated from your regular tabs and vanish when closed."
                        else -> "Tap + below to open a fresh tab."
                    },
                    color = palette.secondaryText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(2.dp))
                GlassCapsule(
                    onClick = if (hasSearchQuery) onClearSearch else onCreateNewTab,
                    elevated = true,
                    modifier = Modifier.height(38.dp),
                ) {
                    Text(
                        text = if (hasSearchQuery) "Clear Search" else "New Tab",
                        color = palette.accentBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 18.dp),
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
    val palette = LocalAsmoGlassPalette.current
    val tabsLabel = "$normalTabCount ${if (normalTabCount == 1) "Tab" else "Tabs"}"

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left: + New Tab button
        GlassCircleButton(
            onClick = onCreateNewTab,
            size = 48.dp,
            elevated = true,
        ) {
            Icon(
                imageVector = AsmoIcons.Plus,
                contentDescription = "New tab",
                tint = palette.primaryText,
                modifier = Modifier.size(22.dp),
            )
        }

        // Center: Segmented [ Private | {N} Tabs ] pill with spring sliding thumb
        GlassCapsule(
            modifier = Modifier
                .width(204.dp)
                .height(48.dp),
            fillColorOverride = palette.glassSegmentedTrack,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / 2f
                val thumbOffset by animateDpAsState(
                    targetValue = if (isPrivateMode) 0.dp else segmentWidth,
                    animationSpec = GlassMotion.playfulSpring(),
                    label = "privateTabsThumb",
                )

                // Sliding thumb
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(segmentWidth)
                        .fillMaxHeight()
                        .shadow(4.dp, RoundedCornerShape(50), ambientColor = palette.shadowColor)
                        .clip(RoundedCornerShape(50))
                        .background(palette.glassSegmentedThumb),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(true) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = AsmoIcons.PrivateMask,
                                contentDescription = null,
                                tint = if (isPrivateMode) palette.privateAccent else palette.secondaryText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Private",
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
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSetPrivateMode(false) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tabsLabel,
                            color = if (!isPrivateMode) palette.primaryText else palette.secondaryText,
                            fontSize = 13.sp,
                            fontWeight = if (!isPrivateMode) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Right: Vibrant iOS-blue Checkmark Done button
        GlassCircleButton(
            onClick = onDone,
            size = 48.dp,
            fillColorOverride = palette.accentBlue,
        ) {
            Icon(
                imageVector = AsmoIcons.Check,
                contentDescription = "Done",
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}
