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
import com.asmo.browser.engine.FluidMotionStyle
import com.asmo.browser.engine.LucentGlassIntensity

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
data class LucentVisualConfig(
    val glassIntensity: LucentGlassIntensity = LucentGlassIntensity.BALANCED,
    val motionStyle: FluidMotionStyle = FluidMotionStyle.BUBBLY,
    val hapticsEnabled: Boolean = true,
    val batterySaverMode: Boolean = false,
    val floatingBarLiveBlur: Boolean = false,
    val rawEngineMode: Boolean = false,
) {
    val fillAlphaMultiplier: Float
        get() = when (glassIntensity) {
            LucentGlassIntensity.SUBTLE -> 0.84f
            LucentGlassIntensity.BALANCED -> 1.0f
            LucentGlassIntensity.VIVID -> 1.12f
        }

    val blurMultiplier: Float
        get() = when (glassIntensity) {
            LucentGlassIntensity.SUBTLE -> 0.72f
            LucentGlassIntensity.BALANCED -> 1.0f
            LucentGlassIntensity.VIVID -> 1.32f
        }

    val refractionMultiplier: Float
        get() = when (glassIntensity) {
            LucentGlassIntensity.SUBTLE -> 0.55f
            LucentGlassIntensity.BALANCED -> 1.0f
            LucentGlassIntensity.VIVID -> 1.45f
        }

    val luminanceBoost: Float
        get() = when (glassIntensity) {
            LucentGlassIntensity.SUBTLE -> 0.75f
            LucentGlassIntensity.BALANCED -> 1.05f
            LucentGlassIntensity.VIVID -> 1.35f
        }
}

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
    val onAccent: Color,
    val privateAccent: Color,
    val monochromeNeutralBadgeFill: Color,
    val settingsBackdrop: Color,
    val settingsCardFill: Color,
    val settingsBorder: Color,
    val urlBarFill: Color,
    val urlBarElevatedFill: Color,
    val urlBarPrivateFill: Color,
    val urlBarPrivateElevatedFill: Color,
    val urlBarBorder: Color,
    val urlBarPrivateBorder: Color,
    val urlBarPrimaryInk: Color,
    val urlBarSecondaryInk: Color,
    val urlBarDivider: Color,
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

    fun adaptiveSurfaceFill(
        isPrivate: Boolean,
        elevated: Boolean,
        hardwareBlurActive: Boolean,
    ): Color {
        val base = surfaceFill(isPrivate, elevated)
        return if (hardwareBlurActive) {
            val targetAlpha = when {
                isPrivate && elevated -> 0.46f
                isPrivate -> 0.42f
                elevated && !isDark -> 0.48f
                elevated && isDark -> 0.44f
                !isDark -> 0.42f
                else -> 0.38f
            }
            base.copy(alpha = targetAlpha)
        } else {
            val fallbackAlpha = if (elevated) 0.80f else 0.76f
            base.copy(alpha = fallbackAlpha)
        }
    }

    fun adaptiveUrlCapsuleFill(
        isPrivate: Boolean,
        elevated: Boolean,
        hardwareBlurActive: Boolean,
    ): Color {
        val base = urlCapsuleFill(isPrivate, elevated)
        return if (hardwareBlurActive) {
            val alpha = if (elevated) 0.48f else 0.44f
            base.copy(alpha = alpha)
        } else {
            val alpha = if (elevated) 0.84f else 0.78f
            base.copy(alpha = alpha)
        }
    }

    fun hairlineBorder(isPrivate: Boolean): Color =
        if (isPrivate) privateBorder else normalBorder

    fun segmentedTrack(isPrivate: Boolean): Color =
        if (isPrivate) privateSegmentedTrack else normalSegmentedTrack

    fun segmentedThumb(isPrivate: Boolean): Color =
        if (isPrivate) privateSegmentedThumb else normalSegmentedThumb

    fun activeAccent(isPrivate: Boolean): Color =
        if (isPrivate) privateAccent else accent

    fun onActiveAccent(isPrivate: Boolean): Color =
        if (isPrivate) Color.White else onAccent

    fun overviewBackdropScrim(isPrivate: Boolean): Color =
        if (isPrivate) privateOverviewScrim else normalOverviewScrim

    fun urlCapsuleFill(isPrivate: Boolean, elevated: Boolean): Color = when {
        isPrivate && elevated -> urlBarPrivateElevatedFill
        isPrivate -> urlBarPrivateFill
        elevated -> urlBarElevatedFill
        else -> urlBarFill
    }

    fun urlCapsuleBorder(isPrivate: Boolean): Color =
        if (isPrivate) urlBarPrivateBorder else urlBarBorder
}

private val LightLucentPalette = LucentPalette(
    isDark = false,
    normalSurfaceFill = Color(0x66F5F8FF),
    normalElevatedFill = Color(0x8EFAFCFF),
    normalSegmentedTrack = Color(0x5CE6ECF7),
    normalSegmentedThumb = Color(0xF4FFFFFF),
    normalBorder = Color.Black.copy(alpha = 0.085f),
    privateSurfaceFill = Color(0x6EDFD5FF),
    privateElevatedFill = Color(0x94EAE3FF),
    privateSegmentedTrack = Color(0x66D5C9FB),
    privateSegmentedThumb = Color(0xF6FAF8FF),
    privateBorder = Color(0x34523BA3),
    innerFrostLuminance = Color.White.copy(alpha = 0.34f),
    activeGlowColor = Color.White.copy(alpha = 0.44f),
    hairlineDivider = Color.Black.copy(alpha = 0.085f),
    primaryText = Color(0xFF12151C),
    secondaryText = Color(0xFF535C6B),
    subtleControlFill = Color.Black.copy(alpha = 0.055f),
    accent = Color(0xFF14161A),
    onAccent = Color.White,
    privateAccent = Color(0xFF705CF6),
    monochromeNeutralBadgeFill = Color(0xFFE7EBF2),
    settingsBackdrop = Color(0xFFF1F4F9),
    settingsCardFill = Color(0xEBFFFFFF),
    settingsBorder = Color.Black.copy(alpha = 0.08f),
    urlBarFill = Color(0xC2171A22),
    urlBarElevatedFill = Color(0xDF181B24),
    urlBarPrivateFill = Color(0xC62D1E47),
    urlBarPrivateElevatedFill = Color(0xE2322250),
    urlBarBorder = Color.White.copy(alpha = 0.24f),
    urlBarPrivateBorder = Color(0x6EE2D1FF),
    urlBarPrimaryInk = Color(0xFFF7F9FC),
    urlBarSecondaryInk = Color(0xFFC0C9D9),
    urlBarDivider = Color.White.copy(alpha = 0.16f),
    normalOverviewScrim = Color(0x6CF1F5FC),
    privateOverviewScrim = Color(0x78E5DDFD),
    popoverScrim = Color(0x400B1018),
    shadowColor = Color(0x20121826),
    destructiveRed = Color(0xFFE53935),
)

private val DarkLucentPalette = LucentPalette(
    isDark = true,
    normalSurfaceFill = Color(0x58252A38),
    normalElevatedFill = Color(0x7C232834),
    normalSegmentedTrack = Color(0x521F232F),
    normalSegmentedThumb = Color(0xA8464D5E),
    normalBorder = Color.White.copy(alpha = 0.20f),
    privateSurfaceFill = Color(0x663C295B),
    privateElevatedFill = Color(0x8C372654),
    privateSegmentedTrack = Color(0x5E2C1E46),
    privateSegmentedThumb = Color(0xB8735AAD),
    privateBorder = Color(0x4EE4D7FF),
    innerFrostLuminance = Color.White.copy(alpha = 0.115f),
    activeGlowColor = Color.White.copy(alpha = 0.30f),
    hairlineDivider = Color.White.copy(alpha = 0.12f),
    primaryText = Color(0xFFF6F8FC),
    secondaryText = Color(0xFFB3BCCB),
    subtleControlFill = Color.White.copy(alpha = 0.095f),
    accent = Color(0xFFF2F4F8),
    onAccent = Color(0xFF12151C),
    privateAccent = Color(0xFFB7AAFF),
    monochromeNeutralBadgeFill = Color(0xFF232732),
    settingsBackdrop = Color(0xFF090A0D),
    settingsCardFill = Color(0xE015181F),
    settingsBorder = Color.White.copy(alpha = 0.08f),
    urlBarFill = Color(0xC4161920),
    urlBarElevatedFill = Color(0xE0181B24),
    urlBarPrivateFill = Color(0xC82C1E45),
    urlBarPrivateElevatedFill = Color(0xE331214D),
    urlBarBorder = Color.White.copy(alpha = 0.25f),
    urlBarPrivateBorder = Color(0x70E5D7FF),
    urlBarPrimaryInk = Color(0xFFF7F9FC),
    urlBarSecondaryInk = Color(0xFFC2CBD9),
    urlBarDivider = Color.White.copy(alpha = 0.16f),
    normalOverviewScrim = Color(0x68141822),
    privateOverviewScrim = Color(0x78231A38),
    popoverScrim = Color(0x6C000000),
    shadowColor = Color(0x52000000),
    destructiveRed = Color(0xFFFF6259),
)

val LocalLucentPalette = staticCompositionLocalOf { LightLucentPalette }
val LocalLucentPrivateMode = compositionLocalOf { false }
val LocalLucentBackdropState = staticCompositionLocalOf<LucentBackdropState?> { null }
val LocalLucentVisualConfig = compositionLocalOf { LucentVisualConfig() }

private val LightMaterialColors = lightColorScheme(
    primary = Color(0xFF14161A),
    onPrimary = Color.White,
    surface = Color(0xFFF5F7FA),
    onSurface = Color(0xFF14161A),
    surfaceVariant = Color(0xFFE8ECF2),
    onSurfaceVariant = Color(0xFF565E6C),
    background = Color(0xFFF1F4F9),
    onBackground = Color(0xFF14161A),
    error = Color(0xFFE53935),
)

private val DarkMaterialColors = darkColorScheme(
    primary = Color(0xFFF2F4F8),
    onPrimary = Color(0xFF12151C),
    surface = Color(0xFF15181F),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF232732),
    onSurfaceVariant = Color(0xFFB0B8C8),
    background = Color(0xFF090A0D),
    onBackground = Color(0xFFF3F4F6),
    error = Color(0xFFFF6259),
)

@Composable
fun AsmoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    visualConfig: LucentVisualConfig = LucentVisualConfig(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkLucentPalette else LightLucentPalette
    val colorScheme = if (darkTheme) DarkMaterialColors else LightMaterialColors
    val crossWindowBlurEnabled = rememberCrossWindowBlurEnabled()
    val blurRadiusPx = if (visualConfig.rawEngineMode) {
        0
    } else {
        LucentWindowBlurDefaults.resolveBlurRadiusPx(
            intensity = visualConfig.glassIntensity,
            crossWindowBlurEnabled = crossWindowBlurEnabled,
            batterySaverMode = visualConfig.batterySaverMode,
        )
    }
    val hardwareBlurActive = blurRadiusPx > 0

    CompositionLocalProvider(
        LocalLucentPalette provides palette,
        LocalLucentVisualConfig provides visualConfig,
        LocalLucentHardwareBlurEnabled provides hardwareBlurActive,
        LocalLucentWindowBlurRadiusPx provides blurRadiusPx,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GeistTypography,
            content = content,
        )
    }
}
