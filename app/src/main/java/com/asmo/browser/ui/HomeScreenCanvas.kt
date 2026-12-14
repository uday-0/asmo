package com.asmo.browser.ui

import android.view.Gravity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.engine.HomeGradientPreset
import com.asmo.browser.engine.HomeShortcut
import com.asmo.browser.engine.HomeShortcutDefaults
import com.asmo.browser.engine.UrlResolver
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.ProfileBadgeIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentHardwareBlurEnabled
import com.asmo.browser.ui.theme.LocalLucentPalette
import com.asmo.browser.ui.theme.LocalLucentPrivateMode
import com.asmo.browser.ui.theme.LocalLucentVisualConfig
import com.asmo.browser.ui.theme.LucentBlurredDialog
import com.asmo.browser.ui.theme.LucentCapsule
import com.asmo.browser.ui.theme.LucentCircleButton
import com.asmo.browser.ui.theme.LucentDialogSurface
import com.asmo.browser.ui.theme.LucentMotion
import com.asmo.browser.ui.theme.LucentSurface
import com.asmo.browser.ui.theme.rememberLucentHapticTrigger

data class HomeGradientSpec(
    val baseColors: List<Color>,
    val topBloom: Color,
    val middleBloom: Color,
    val bottomBloom: Color,
    val previewSwatch: List<Color>,
)

fun homeGradientSpecFor(
    preset: HomeGradientPreset,
    isPrivateMode: Boolean,
    isDark: Boolean,
): HomeGradientSpec {
    if (isPrivateMode) {
        return if (isDark) {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF4A5CA8), Color(0xFF6B53AE), Color(0xFF9C60A6), Color(0xFF53488C)),
                topBloom = Color(0x888EA6FF),
                middleBloom = Color(0x78D89BE8),
                bottomBloom = Color(0x6684A4FF),
                previewSwatch = listOf(Color(0xFF5E72C8), Color(0xFFA778E6)),
            )
        } else {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFFA2C4FF), Color(0xFFC5B4FF), Color(0xFFF3B8DF), Color(0xFFDCC4FF)),
                topBloom = Color(0xB8BAD2FF),
                middleBloom = Color(0xB8F8CBEF),
                bottomBloom = Color(0xA8C8D4FF),
                previewSwatch = listOf(Color(0xFFA2C4FF), Color(0xFFF3B8DF)),
            )
        }
    }

    return when (preset) {
        HomeGradientPreset.LUMINOUS_PASTEL -> if (isDark) {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF4B8FE6), Color(0xFF6BA6F8), Color(0xFFC77CAE), Color(0xFF8B639F)),
                topBloom = Color(0x9080CFFF),
                middleBloom = Color(0x80F29EC8),
                bottomBloom = Color(0x6C93BFFF),
                previewSwatch = listOf(Color(0xFF6BB5FF), Color(0xFFF09EC4)),
            )
        } else {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF8FD3FF), Color(0xFFBDE4FF), Color(0xFFFFD6E8), Color(0xFFFFB3D1)),
                topBloom = Color(0xD0B6ECFF),
                middleBloom = Color(0xCCFFE5F0),
                bottomBloom = Color(0xC0FFA8CC),
                previewSwatch = listOf(Color(0xFF8FD3FF), Color(0xFFFFB3D1)),
            )
        }

        HomeGradientPreset.MORNING_SKY -> if (isDark) {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF3E95D8), Color(0xFF65B6EC), Color(0xFF8B9BE3), Color(0xFF5D76BA)),
                topBloom = Color(0x887EE5FF),
                middleBloom = Color(0x75B2C2FF),
                bottomBloom = Color(0x667EC9FF),
                previewSwatch = listOf(Color(0xFF5EC9FF), Color(0xFFB0B8FF)),
            )
        } else {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF8BE8FF), Color(0xFFC4EBFF), Color(0xFFF3EEFF), Color(0xFFDFDCFF)),
                topBloom = Color(0xD0B8F4FF),
                middleBloom = Color(0xCCF7F3FF),
                bottomBloom = Color(0xB8C2E6FF),
                previewSwatch = listOf(Color(0xFF8BE8FF), Color(0xFFE5DEFF)),
            )
        }

        HomeGradientPreset.PEACH_BLOSSOM -> if (isDark) {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFFB8676D), Color(0xFFD17D98), Color(0xFFC99666), Color(0xFF9C697C)),
                topBloom = Color(0x88FFA296),
                middleBloom = Color(0x78FFB3D1),
                bottomBloom = Color(0x70FFCA8B),
                previewSwatch = listOf(Color(0xFFFF9B8C), Color(0xFFFFCA8B)),
            )
        } else {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFFFFB5A7), Color(0xFFFFC8DD), Color(0xFFFFE8C2), Color(0xFFFFD7BA)),
                topBloom = Color(0xD0FFC7BA),
                middleBloom = Color(0xCCFFE2EC),
                bottomBloom = Color(0xC0FFE8BE),
                previewSwatch = listOf(Color(0xFFFFB5A7), Color(0xFFFFE8C2)),
            )
        }

        HomeGradientPreset.PURE_FROST -> if (isDark) {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFF424E63), Color(0xFF58667E), Color(0xFF68758E), Color(0xFF475266)),
                topBloom = Color(0x759BB8E8),
                middleBloom = Color(0x66CBD9F0),
                bottomBloom = Color(0x608CA0C4),
                previewSwatch = listOf(Color(0xFF58667E), Color(0xFF8C9BB8)),
            )
        } else {
            HomeGradientSpec(
                baseColors = listOf(Color(0xFFF9FBFF), Color(0xFFE9EFF9), Color(0xFFDFEAFA), Color(0xFFF5F8FD)),
                topBloom = Color(0xD8FFFFFF),
                middleBloom = Color(0xC8EBF3FF),
                bottomBloom = Color(0xB8DCE8FB),
                previewSwatch = listOf(Color(0xFFF9FBFF), Color(0xFFD5E4FA)),
            )
        }
    }
}

@Composable
fun HomeScreenCanvas(
    isPrivateMode: Boolean,
    activeProfile: BrowserProfile,
    gradientPreset: HomeGradientPreset = HomeGradientPreset.LUMINOUS_PASTEL,
    shortcuts: List<HomeShortcut> = HomeShortcutDefaults.LIST,
    showInteractiveControls: Boolean = false,
    onOpenShortcut: (String) -> Unit = {},
    onOpenEditShortcuts: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val haptics = rememberLucentHapticTrigger()
    val spec = homeGradientSpecFor(
        preset = gradientPreset,
        isPrivateMode = isPrivateMode,
        isDark = palette.isDark,
    )

    val wordmarkColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.94f)
    } else {
        Color(0xFF131824).copy(alpha = 0.86f)
    }
    val subtitleColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.80f)
    } else {
        Color(0xFF151924).copy(alpha = 0.72f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width < 1f || size.height < 1f) return@Canvas
            drawRect(
                brush = Brush.linearGradient(
                    colors = spec.baseColors,
                    start = Offset(0f, 0f),
                    end = Offset((size.width * 0.92f).coerceAtLeast(1f), size.height.coerceAtLeast(1f)),
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.topBloom, Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.20f),
                    radius = (size.maxDimension * 0.64f).coerceAtLeast(1f),
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.middleBloom, Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.42f),
                    radius = (size.maxDimension * 0.66f).coerceAtLeast(1f),
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.bottomBloom, Color.Transparent),
                    center = Offset(size.width * 0.36f, size.height * 0.80f),
                    radius = (size.maxDimension * 0.60f).coerceAtLeast(1f),
                ),
            )
        }

        if (showInteractiveControls) {
            LucentCircleButton(
                onClick = {
                    haptics(HapticFeedbackType.TextHandleMove)
                    onOpenEditShortcuts()
                },
                size = 42.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 16.dp),
            ) {
                Icon(
                    imageVector = AsmoIcons.Pencil,
                    contentDescription = "Edit shortcuts",
                    tint = palette.primaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Ergonomic one-hand lower-middle thumb zone (airy open gradient sky above!)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "asmo",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 36.sp,
                    letterSpacing = (-1.1).sp,
                    color = wordmarkColor,
                )

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.16f)
                            else Color.White.copy(alpha = 0.50f),
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (isPrivateMode) {
                        Icon(
                            imageVector = AsmoIcons.PrivateMask,
                            contentDescription = null,
                            tint = subtitleColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Secret Mode",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = subtitleColor,
                        )
                    } else {
                        ProfileBadgeIcon(
                            iconKey = activeProfile.iconKey,
                            accentTint = activeProfile.accentTint,
                            badgeSize = 18.dp,
                            iconSize = 11.dp,
                        )
                        Text(
                            text = activeProfile.name,
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = subtitleColor,
                        )
                    }
                }
            }

            if (showInteractiveControls && shortcuts.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    shortcuts.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.Top,
                        ) {
                            rowItems.forEach { shortcut ->
                                HomeShortcutTile(
                                    shortcut = shortcut,
                                    isPrivateMode = isPrivateMode,
                                    onTap = {
                                        haptics(HapticFeedbackType.TextHandleMove)
                                        onOpenShortcut(shortcut.url)
                                    },
                                    onLongPress = {
                                        haptics(HapticFeedbackType.LongPress)
                                        onOpenEditShortcuts()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeShortcutTile(
    shortcut: HomeShortcut,
    isPrivateMode: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    val palette = LocalLucentPalette.current
    val visualConfig = LocalLucentVisualConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = LucentMotion.bubblySpring(visualConfig.motionStyle),
        label = "shortcutTileScale",
    )

    Column(
        modifier = Modifier
            .width(72.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
                onLongClick = onLongPress,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        LucentSurface(
            modifier = Modifier.size(60.dp),
            shape = RoundedCornerShape(20.dp),
            cornerRadiusDp = 20.dp,
            isCapsule = false,
            elevated = true,
            blurRadius = 22.dp,
            elevation = 8.dp,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPrivateMode) {
                            palette.privateAccent.copy(alpha = 0.24f)
                        } else {
                            palette.monochromeNeutralBadgeFill
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = shortcut.monogram,
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isPrivateMode) palette.privateAccent else palette.primaryText,
                )
            }
        }

        Text(
            text = shortcut.title,
            fontFamily = GeistFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun HomeShortcutsEditSheet(
    shortcuts: List<HomeShortcut>,
    onAddShortcut: (title: String, rawUrl: String) -> Boolean,
    onRemoveShortcut: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val isPrivateMode = LocalLucentPrivateMode.current
    val hwBlurActive = LocalLucentHardwareBlurEnabled.current
    val haptics = rememberLucentHapticTrigger()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val sheetWidth = (screenWidthDp.dp - 32.dp).coerceIn(280.dp, 440.dp)
    var titleInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }

    fun submitAdd() {
        val cleanUrl = urlInput.trim()
        if (cleanUrl.isNotEmpty() && onAddShortcut(titleInput.trim(), cleanUrl)) {
            haptics(HapticFeedbackType.TextHandleMove)
            titleInput = ""
            urlInput = ""
        }
    }

    LucentBlurredDialog(
        onDismissRequest = onDismiss,
        cornerRadiusDp = 28.dp,
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        yOffsetDp = 14.dp,
        adjustIme = true,
        useBlurBehind = true,
        dimAmount = 0.28f,
    ) {
        LucentDialogSurface(
            fillColorOverride = palette.adaptiveSurfaceFill(
                isPrivate = isPrivateMode,
                elevated = true,
                hardwareBlurActive = hwBlurActive,
            ),
            modifier = modifier.width(sheetWidth),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Home Shortcuts",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = palette.primaryText,
                        modifier = Modifier.weight(1f),
                    )
                    LucentCapsule(
                        onClick = {
                            haptics(HapticFeedbackType.TextHandleMove)
                            onRestoreDefaults()
                        },
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text(
                            text = "Restore Defaults",
                            fontFamily = GeistFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = palette.primaryText,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(palette.subtleControlFill)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AsmoIcons.Close,
                            contentDescription = "Close",
                            tint = palette.primaryText,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                if (shortcuts.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 188.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        shortcuts.forEach { item ->
                            val domain = remember(item.url) { UrlResolver.extractDisplayDomain(item.url) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.subtleControlFill)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(palette.monochromeNeutralBadgeFill),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = item.monogram,
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = palette.primaryText,
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontFamily = GeistFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = palette.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = domain,
                                        fontFamily = GeistFontFamily,
                                        fontSize = 11.5.sp,
                                        color = palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics(HapticFeedbackType.TextHandleMove)
                                            onRemoveShortcut(item.id)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = AsmoIcons.Close,
                                        contentDescription = "Remove ${item.title}",
                                        tint = palette.secondaryText,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No shortcuts pinned yet. Add a website below or restore defaults.",
                        fontFamily = GeistFontFamily,
                        fontSize = 13.sp,
                        color = palette.secondaryText,
                    )
                }

                // Add Shortcut inputs in bottom thumb zone
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(palette.subtleControlFill)
                            .border(0.75.dp, palette.hairlineBorder(false), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (titleInput.isEmpty()) {
                            Text(
                                text = "Title (optional, e.g. Reddit)",
                                fontFamily = GeistFontFamily,
                                fontSize = 14.sp,
                                color = palette.secondaryText.copy(alpha = 0.72f),
                            )
                        }
                        BasicTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it.take(24) },
                            singleLine = true,
                            maxLines = 1,
                            textStyle = TextStyle(
                                fontFamily = GeistFontFamily,
                                fontSize = 14.sp,
                                color = palette.primaryText,
                            ),
                            cursorBrush = SolidColor(palette.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(palette.subtleControlFill)
                                .border(0.75.dp, palette.hairlineBorder(false), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (urlInput.isEmpty()) {
                                Text(
                                    text = "URL or domain (e.g. reddit.com)",
                                    fontFamily = GeistFontFamily,
                                    fontSize = 14.sp,
                                    color = palette.secondaryText.copy(alpha = 0.72f),
                                )
                            }
                            BasicTextField(
                                value = urlInput,
                                onValueChange = { urlInput = it },
                                singleLine = true,
                                maxLines = 1,
                                textStyle = TextStyle(
                                    fontFamily = GeistFontFamily,
                                    fontSize = 14.sp,
                                    color = palette.primaryText,
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                keyboardOptions = KeyboardOptions(
                                    imeAction = ImeAction.Done,
                                    keyboardType = KeyboardType.Uri,
                                ),
                                keyboardActions = KeyboardActions(onDone = { submitAdd() }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        LucentCapsule(
                            onClick = { submitAdd() },
                            enabled = urlInput.isNotBlank(),
                            fillColorOverride = if (urlInput.isNotBlank()) palette.accent else palette.subtleControlFill,
                            borderColorOverride = Color.Transparent,
                            modifier = Modifier.height(42.dp),
                        ) {
                            Text(
                                text = "Add",
                                fontFamily = GeistFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = if (urlInput.isNotBlank()) palette.onAccent else palette.secondaryText,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
