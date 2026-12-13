package com.asmo.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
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
    val normalSurfaceFill: Color,
    val normalElevatedFill: Color,
    val normalSegmentedTrack: Color,
    val normalSegmentedThumb: Color,
    val normalBorder: Color,
    val privateSurfaceFill: Color,
    val privateElevatedFill: Color,
    val privateSegmentedTrack: Color,
    val privateSegmentedThumb: Color,
    val privateBorder: Color,
    val innerFrostLuminance: Color,
    val activeGlowColor: Color,
    val hairlineDivider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleControlFill: Color,
    val accent: Color,
    val privateAccent: Color,
    val normalOverviewScrim: Color,
    val privateOverviewScrim: Color,
    val popoverScrim: Color,
    val shadowColor: Color,
    val destructiveRed: Color,
) {
    fun surfaceFill(isPrivate: Boolean, elevated: Boolean): Color = when {
        isPrivate && elevated -> privateElevatedFill
        isPrivate -> privateSurfaceFill
        elevated -> normalElevatedFill
        else -> normalSurfaceFill
    }

    fun hairlineBorder(isPrivate: Boolean): Color =
        if (isPrivate) privateBorder else normalBorder

    fun segmentedTrack(isPrivate: Boolean): Color =
        if (isPrivate) privateSegmentedTrack else normalSegmentedTrack

    fun segmentedThumb(isPrivate: Boolean): Color =
        if (isPrivate) privateSegmentedThumb else normalSegmentedThumb

    fun activeAccent(isPrivate: Boolean): Color =
        if (isPrivate) privateAccent else accent

    fun overviewBackdropScrim(isPrivate: Boolean): Color =
        if (isPrivate) privateOverviewScrim else normalOverviewScrim
}

private val LightLucentPalette = LucentPalette(
    isDark = false,
    normalSurfaceFill = Color(0x75F2F4F8),
    normalElevatedFill = Color(0x8CF6F8FC),
    normalSegmentedTrack = Color(0x6CE1E5EE),
    normalSegmentedThumb = Color(0xEEFFFFFF),
    normalBorder = Color.Black.copy(alpha = 0.085f),
    privateSurfaceFill = Color(0x7EDBD2FA),
    privateElevatedFill = Color(0x94E6DFFD),
    privateSegmentedTrack = Color(0x78CFC2F5),
    privateSegmentedThumb = Color(0xF2FAF8FF),
    privateBorder = Color(0x2E4A3594),
    innerFrostLuminance = Color.White.copy(alpha = 0.18f),
    activeGlowColor = Color.White.copy(alpha = 0.34f),
    hairlineDivider = Color.Black.copy(alpha = 0.08f),
    primaryText = Color(0xFF14161A),
    secondaryText = Color(0xFF565E6C),
    subtleControlFill = Color.Black.copy(alpha = 0.06f),
    accent = Color(0xFF2563EB),
    privateAccent = Color(0xFF6352F5),
    normalOverviewScrim = Color(0x8AE8ECF3),
    privateOverviewScrim = Color(0x94DCD3F7),
    popoverScrim = Color(0x420B1018),
    shadowColor = Color(0x24121620),
    destructiveRed = Color(0xFFE53935),
)

private val DarkLucentPalette = LucentPalette(
    isDark = true,
    normalSurfaceFill = Color(0x611E2026),
    normalElevatedFill = Color(0x751A1C22),
    normalSegmentedTrack = Color(0x5717191F),
    normalSegmentedThumb = Color(0xA6363A45),
    normalBorder = Color.White.copy(alpha = 0.13f),
    privateSurfaceFill = Color(0x6E32244D),
    privateElevatedFill = Color(0x852B1E44),
    privateSegmentedTrack = Color(0x6624193A),
    privateSegmentedThumb = Color(0xB8624D96),
    privateBorder = Color(0x36D7C7FF),
    innerFrostLuminance = Color.White.copy(alpha = 0.055f),
    activeGlowColor = Color.White.copy(alpha = 0.22f),
    hairlineDivider = Color.White.copy(alpha = 0.09f),
    primaryText = Color(0xFFF3F4F6),
    secondaryText = Color(0xFFA2A8B4),
    subtleControlFill = Color.White.copy(alpha = 0.08f),
    accent = Color(0xFF4C8DFF),
    privateAccent = Color(0xFFA799FF),
    normalOverviewScrim = Color(0x88101217),
    privateOverviewScrim = Color(0x961D152E),
    popoverScrim = Color(0x75000000),
    shadowColor = Color(0x5C000000),
    destructiveRed = Color(0xFFFF5A52),
)

val LocalLucentPalette = staticCompositionLocalOf { LightLucentPalette }
val LocalLucentPrivateMode = compositionLocalOf { false }
val LocalLucentBackdropState = staticCompositionLocalOf<LucentBackdropState?> { null }

private val LightMaterialColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    surface = Color(0xFFF5F7FA),
    onSurface = Color(0xFF14161A),
    surfaceVariant = Color(0xFFE8ECF2),
    onSurfaceVariant = Color(0xFF565E6C),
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
    onSurfaceVariant = Color(0xFFA2A8B4),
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
