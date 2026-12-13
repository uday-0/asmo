package com.asmo.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class AsmoGlassPalette(
    val isDark: Boolean,
    val glassFill: Color,
    val glassElevatedFill: Color,
    val glassSegmentedTrack: Color,
    val glassSegmentedThumb: Color,
    val rimTop: Color,
    val rimBottom: Color,
    val hairlineDivider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleControlFill: Color,
    val accentBlue: Color,
    val privateAccent: Color,
    val activeCardGlow: Color,
    val backdropTop: Color,
    val backdropMiddle: Color,
    val backdropBottom: Color,
    val popoverScrim: Color,
    val shadowColor: Color,
    val destructiveRed: Color,
) {
    fun specularBorderBrush(): Brush = Brush.verticalGradient(
        colors = listOf(rimTop, rimBottom),
    )

    fun overviewBackdropBrush(): Brush = Brush.verticalGradient(
        colors = listOf(backdropTop, backdropMiddle, backdropBottom),
    )
}

private val LightGlassPalette = AsmoGlassPalette(
    isDark = false,
    glassFill = Color(0xDDF4F6FA),
    glassElevatedFill = Color(0xEFFAFBFD),
    glassSegmentedTrack = Color(0xC8E3E7F0),
    glassSegmentedThumb = Color(0xF5FFFFFF),
    rimTop = Color(0xF5FFFFFF),
    rimBottom = Color(0x458A94A8),
    hairlineDivider = Color(0x283C465A),
    primaryText = Color(0xFF101319),
    secondaryText = Color(0xFF5A6475),
    subtleControlFill = Color(0x18182234),
    accentBlue = Color(0xFF007AFF),
    privateAccent = Color(0xFF5E5CE6),
    activeCardGlow = Color(0xFF007AFF),
    backdropTop = Color(0xFFE9EFF8),
    backdropMiddle = Color(0xFFDCE5F2),
    backdropBottom = Color(0xFFD3DDEC),
    popoverScrim = Color(0x2E0B1018),
    shadowColor = Color(0x33141C2B),
    destructiveRed = Color(0xFFFF3B30),
)

private val DarkGlassPalette = AsmoGlassPalette(
    isDark = true,
    glassFill = Color(0xD41C2029),
    glassElevatedFill = Color(0xEB232834),
    glassSegmentedTrack = Color(0xCC2A303E),
    glassSegmentedThumb = Color(0xEB41495E),
    rimTop = Color(0x52FFFFFF),
    rimBottom = Color(0x18FFFFFF),
    hairlineDivider = Color(0x26FFFFFF),
    primaryText = Color(0xFFF5F7FB),
    secondaryText = Color(0xFFA2ABB9),
    subtleControlFill = Color(0x22FFFFFF),
    accentBlue = Color(0xFF0A84FF),
    privateAccent = Color(0xFF8F8CFF),
    activeCardGlow = Color(0xFF3898FF),
    backdropTop = Color(0xFF0B0E14),
    backdropMiddle = Color(0xFF121722),
    backdropBottom = Color(0xFF0A0D13),
    popoverScrim = Color(0x66000000),
    shadowColor = Color(0x88000000),
    destructiveRed = Color(0xFFFF453A),
)

val LocalAsmoGlassPalette = staticCompositionLocalOf { LightGlassPalette }

private val LightMaterialColors = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF101319),
    surfaceVariant = Color(0xFFE7ECF4),
    onSurfaceVariant = Color(0xFF5A6475),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF101319),
    error = Color(0xFFFF3B30),
)

private val DarkMaterialColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    surface = Color(0xFF1A1F28),
    onSurface = Color(0xFFF5F7FB),
    surfaceVariant = Color(0xFF282E3A),
    onSurfaceVariant = Color(0xFFA2ABB9),
    background = Color(0xFF0D1016),
    onBackground = Color(0xFFF5F7FB),
    error = Color(0xFFFF453A),
)

@Composable
fun AsmoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkGlassPalette else LightGlassPalette
    val colorScheme = if (darkTheme) DarkMaterialColors else LightMaterialColors

    CompositionLocalProvider(LocalAsmoGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
