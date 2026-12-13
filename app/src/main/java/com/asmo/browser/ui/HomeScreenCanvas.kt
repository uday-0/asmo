package com.asmo.browser.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmo.browser.engine.BrowserProfile
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.GeometricProfileIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette

@Composable
fun HomeScreenCanvas(
    isPrivateMode: Boolean,
    activeProfile: BrowserProfile,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current

    val baseColors = when {
        isPrivateMode && palette.isDark -> listOf(
            Color(0xFF1A2238),
            Color(0xFF282447),
            Color(0xFF3E2647),
            Color(0xFF171925),
        )
        isPrivateMode && !palette.isDark -> listOf(
            Color(0xFF8AB4F8),
            Color(0xFFB4A7F5),
            Color(0xFFE6A6D6),
            Color(0xFFC3B8F2),
        )
        palette.isDark -> listOf(
            Color(0xFF254D7D),
            Color(0xFF3B5A8E),
            Color(0xFF6B4B77),
            Color(0xFF423052),
        )
        else -> listOf(
            Color(0xFF7CC6FE),
            Color(0xFFA2D2FF),
            Color(0xFFFFC8DD),
            Color(0xFFFFAFCC),
        )
    }

    val topBloomColor = when {
        isPrivateMode && palette.isDark -> Color(0x664A72C4)
        isPrivateMode -> Color(0x9995A8FF)
        palette.isDark -> Color(0x706EB6F7)
        else -> Color(0xB89EE0FF)
    }

    val middleRoseBloom = when {
        isPrivateMode && palette.isDark -> Color(0x5C8E4B8A)
        isPrivateMode -> Color(0x8CDCB2F5)
        palette.isDark -> Color(0x66C96E9B)
        else -> Color(0xB8FFD6E7)
    }

    val bottomRightBloom = when {
        isPrivateMode && palette.isDark -> Color(0x454E4699)
        isPrivateMode -> Color(0x88F7B2D9)
        palette.isDark -> Color(0x597CB8FF)
        else -> Color(0xB8FF9EC2)
    }

    val wordmarkColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.88f)
    } else {
        Color(0xFF151924).copy(alpha = 0.82f)
    }
    val subtitleColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.62f)
    } else {
        Color(0xFF151924).copy(alpha = 0.56f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Multi-stop base canvas + organic radial blooms (blue + rose pink)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = baseColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.9f, size.height),
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(topBloomColor, Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.22f),
                    radius = size.maxDimension * 0.62f,
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(middleRoseBloom, Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.44f),
                    radius = size.maxDimension * 0.65f,
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(bottomRightBloom, Color.Transparent),
                    center = Offset(size.width * 0.36f, size.height * 0.80f),
                    radius = size.maxDimension * 0.58f,
                ),
            )
        }

        // Minimal centered branding with wide breathing room (no shortcuts grid)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .padding(bottom = 72.dp),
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
                        if (palette.isDark) Color.White.copy(alpha = 0.10f)
                        else Color.White.copy(alpha = 0.36f),
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isPrivateMode) {
                    Icon(
                        imageVector = AsmoIcons.PrivateMask,
                        contentDescription = null,
                        tint = subtitleColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "Private",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = subtitleColor,
                    )
                } else {
                    GeometricProfileIcon(
                        iconKey = activeProfile.iconKey,
                        tint = subtitleColor,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = activeProfile.name,
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = subtitleColor,
                    )
                }
            }
        }
    }
}
