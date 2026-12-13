package com.asmo.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.asmo.browser.R

val GeistFontFamily: FontFamily = try {
    FontFamily(
        Font(R.font.geist_regular, FontWeight.Normal),
        Font(R.font.geist_medium, FontWeight.Medium),
        Font(R.font.geist_semibold, FontWeight.SemiBold),
        Font(R.font.geist_bold, FontWeight.Bold),
    )
} catch (_: Throwable) {
    FontFamily.Default
}

val GeistTypography = Typography(
    displayLarge = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = (-0.1).sp),
    bodyLarge = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = GeistFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.6.sp),
)

@Immutable
data class LucentPalette(
    val isDark: Boolean,
    val surfaceFill: Color,
    val elevatedFill: Color,
    val segmentedTrack: Color,
    val segmentedThumb: Color,
    val hairlineBorder: Color,
    val hairlineDivider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleControlFill: Color,
    val accent: Color,
    val privateAccent: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val popoverScrim: Color,
    val shadowColor: Color,
    val destructiveRed: Color,
) {
    fun overviewBackdropBrush(): Brush = Brush.verticalGradient(
        colors = listOf(backdropTop, backdropBottom),
    )
}

private val LightLucentPalette = LucentPalette(
    isDark = false,
    surfaceFill = Color(0xD9EEF0F4),
    elevatedFill = Color(0xE6F5F7FA),
    segmentedTrack = Color(0xD4DFE3EB),
    segmentedThumb = Color(0xFAFFFFFF),
    hairlineBorder = Color.Black.copy(alpha = 0.08f),
    hairlineDivider = Color.Black.copy(alpha = 0.08f),
    primaryText = Color(0xFF14161A),
    secondaryText = Color(0xFF5D6472),
    subtleControlFill = Color.Black.copy(alpha = 0.06f),
    accent = Color(0xFF2563EB),
    privateAccent = Color(0xFF635BFF),
    backdropTop = Color(0xFFEDF0F5),
    backdropBottom = Color(0xFFE3E7EE),
    popoverScrim = Color(0x3D0B1018),
    shadowColor = Color(0x26121620),
    destructiveRed = Color(0xFFE53935),
)

private val DarkLucentPalette = LucentPalette(
    isDark = true,
    surfaceFill = Color(0xCC24262B),
    elevatedFill = Color(0xD91E2024),
    segmentedTrack = Color(0xCC191B1F),
    segmentedThumb = Color(0xEC343841),
    hairlineBorder = Color.White.copy(alpha = 0.10f),
    hairlineDivider = Color.White.copy(alpha = 0.09f),
    primaryText = Color(0xFFF3F4F6),
    secondaryText = Color(0xFF9EA4B0),
    subtleControlFill = Color.White.copy(alpha = 0.08f),
    accent = Color(0xFF4C8DFF),
    privateAccent = Color(0xFF9F96FF),
    backdropTop = Color(0xFF121316),
    backdropBottom = Color(0xFF1A1C21),
    popoverScrim = Color(0x73000000),
    shadowColor = Color(0x66000000),
    destructiveRed = Color(0xFFFF5A52),
)

val LocalLucentPalette = staticCompositionLocalOf { LightLucentPalette }

private val LightMaterialColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    surface = Color(0xFFF5F7FA),
    onSurface = Color(0xFF14161A),
    surfaceVariant = Color(0xFFE8ECF2),
    onSurfaceVariant = Color(0xFF5D6472),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF14161A),
    error = Color(0xFFE53935),
)

private val DarkMaterialColors = darkColorScheme(
    primary = Color(0xFF4C8DFF),
    onPrimary = Color.White,
    surface = Color(0xFF1E2024),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF292C32),
    onSurfaceVariant = Color(0xFF9EA4B0),
    background = Color(0xFF121316),
    onBackground = Color(0xFFF3F4F6),
    error = Color(0xFFFF5A52),
)

@Composable
fun AsmoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkLucentPalette else LightLucentPalette
    val colorScheme = if (darkTheme) DarkMaterialColors else LightMaterialColors

    CompositionLocalProvider(LocalLucentPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GeistTypography,
            content = content,
        )
    }
}
