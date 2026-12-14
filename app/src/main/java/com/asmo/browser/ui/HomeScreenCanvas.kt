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
import com.asmo.browser.engine.HomeGradientPreset
import com.asmo.browser.ui.components.AsmoIcons
import com.asmo.browser.ui.components.ProfileBadgeIcon
import com.asmo.browser.ui.theme.GeistFontFamily
import com.asmo.browser.ui.theme.LocalLucentPalette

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
    modifier: Modifier = Modifier,
) {
    val palette = LocalLucentPalette.current
    val spec = homeGradientSpecFor(
        preset = gradientPreset,
        isPrivateMode = isPrivateMode,
        isDark = palette.isDark,
    )

    val wordmarkColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.94f)
    } else {
        Color(0xFF131824).copy(alpha = 0.84f)
    }
    val subtitleColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.78f)
    } else {
        Color(0xFF151924).copy(alpha = 0.68f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = spec.baseColors,
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.92f, size.height),
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.topBloom, Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.20f),
                    radius = size.maxDimension * 0.64f,
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.middleBloom, Color.Transparent),
                    center = Offset(size.width * 0.84f, size.height * 0.42f),
                    radius = size.maxDimension * 0.66f,
                ),
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(spec.bottomBloom, Color.Transparent),
                    center = Offset(size.width * 0.36f, size.height * 0.80f),
                    radius = size.maxDimension * 0.60f,
                ),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "asmo",
                fontFamily = GeistFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 38.sp,
                letterSpacing = (-1.2).sp,
                color = wordmarkColor,
            )

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (palette.isDark) Color.White.copy(alpha = 0.16f)
                        else Color.White.copy(alpha = 0.48f),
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
    }
}
