package com.metaclean.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.metaclean.app.domain.ThemePreference

/**
 * Exact design tokens from the Forensic Privacy Vault redesign.
 * Supports Obsidian Dark (default) and Crisp Alabaster Light seamlessly.
 */
@Immutable
data class VaultPalette(
    val isDark: Boolean,
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSurface2: Color,
    val bgSurface3: Color,
    val borderHairline: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentAlt: Color,
    val accentSoft: Color,
    val accentBorder: Color,
    val accentInk: Color,
    val heroBase: Color,
    val heroGlow: Color,
    val heroMid: Color,
    val sheetBg: Color,
    val statusBg: Color,
    val emerald: Color,
    val sky: Color,
    val violet: Color,
    val amber: Color,
    val rose: Color
)

val DarkVaultPalette = VaultPalette(
    isDark = true,
    bgCanvas = Color(0xFF06090C),
    bgSurface = Color(0xFF0F1419),
    bgSurface2 = Color(0xFF141B22),
    bgSurface3 = Color(0xFF1B242E),
    borderHairline = Color(0x11FFFFFF), // rgba(255,255,255,0.068)
    borderStrong = Color(0x1FFFFFFF),   // rgba(255,255,255,0.12)
    textPrimary = Color(0xFFF4F7FA),
    textSecondary = Color(0xFF8A96A3),
    textMuted = Color(0xFF5C6773),
    accent = Color(0xFF10E59B),
    accentAlt = Color(0xFF00D98B),
    accentSoft = Color(0x1F10E59B),     // rgba(16,229,155,0.12)
    accentBorder = Color(0x4710E59B),   // rgba(16,229,155,0.28)
    accentInk = Color(0xFF031C13),
    heroBase = Color(0xFF0E1517),
    heroGlow = Color(0x3310E59B),       // rgba(16,229,155,0.20)
    heroMid = Color(0xF50F1419),        // rgba(15,20,25,0.96)
    sheetBg = Color(0xFF11171D),
    statusBg = Color(0xE006090C),
    emerald = Color(0xFF34D399),
    sky = Color(0xFF38BDF8),
    violet = Color(0xFFA78BFA),
    amber = Color(0xFFFBBF24),
    rose = Color(0xFFFB7185)
)

val LightVaultPalette = VaultPalette(
    isDark = false,
    bgCanvas = Color(0xFFF4F7F6),
    bgSurface = Color(0xFFFFFFFF),
    bgSurface2 = Color(0xFFEEF3F1),
    bgSurface3 = Color(0xFFE3EBE8),
    borderHairline = Color(0xFFE2E8E5),
    borderStrong = Color(0xFFCBD5D0),
    textPrimary = Color(0xFF0D1412),
    textSecondary = Color(0xFF53615C),
    textMuted = Color(0xFF7C8B85),
    accent = Color(0xFF059669),
    accentAlt = Color(0xFF047857),
    accentSoft = Color(0x1A059669),     // rgba(5,150,105,0.10)
    accentBorder = Color(0x42059669),   // rgba(5,150,105,0.26)
    accentInk = Color(0xFFFFFFFF),
    heroBase = Color(0xFFFFFFFF),
    heroGlow = Color(0x24059669),       // rgba(5,150,105,0.14)
    heroMid = Color(0xFFFFFFFF),
    sheetBg = Color(0xFFFFFFFF),
    statusBg = Color(0xEBF4F7F6),
    emerald = Color(0xFF059669),
    sky = Color(0xFF0284C7),
    violet = Color(0xFF7C3AED),
    amber = Color(0xFFD97706),
    rose = Color(0xFFE11D48)
)

val LocalVaultPalette = staticCompositionLocalOf { DarkVaultPalette }

/** Static convenience accessors for legacy/shared contexts; prefer `VaultTheme.palette`. */
object VaultColors {
    val EmeraldGlow = Color(0xFF10E59B)
    val CyanAccent = Color(0xFF38BDF8)
    val SignalAmber = Color(0xFFFBBF24)
    val CrimsonAlert = Color(0xFFFB7185)
    val VioletAi = Color(0xFFA78BFA)
}

object VaultTheme {
    val palette: VaultPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalVaultPalette.current
}

private val LightColorScheme = lightColorScheme(
    primary = LightVaultPalette.accent,
    onPrimary = LightVaultPalette.accentInk,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF022C22),
    secondary = LightVaultPalette.sky,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF082F49),
    tertiary = LightVaultPalette.violet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF2E1065),
    background = LightVaultPalette.bgCanvas,
    onBackground = LightVaultPalette.textPrimary,
    surface = LightVaultPalette.bgSurface,
    onSurface = LightVaultPalette.textPrimary,
    surfaceVariant = LightVaultPalette.bgSurface2,
    onSurfaceVariant = LightVaultPalette.textSecondary,
    surfaceContainerLowest = LightVaultPalette.bgSurface,
    surfaceContainerLow = LightVaultPalette.bgSurface,
    surfaceContainer = LightVaultPalette.bgSurface2,
    surfaceContainerHigh = LightVaultPalette.bgSurface3,
    surfaceContainerHighest = LightVaultPalette.bgSurface3,
    outline = LightVaultPalette.borderStrong,
    outlineVariant = LightVaultPalette.borderHairline,
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkVaultPalette.accent,
    onPrimary = DarkVaultPalette.accentInk,
    primaryContainer = Color(0xFF073B2D),
    onPrimaryContainer = Color(0xFF9DFCE0),
    secondary = DarkVaultPalette.sky,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C2D40),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = DarkVaultPalette.violet,
    onTertiary = Color(0xFF1E1042),
    tertiaryContainer = Color(0xFF241B40),
    onTertiaryContainer = Color(0xFFDDD6FE),
    background = DarkVaultPalette.bgCanvas,
    onBackground = DarkVaultPalette.textPrimary,
    surface = DarkVaultPalette.bgSurface,
    onSurface = DarkVaultPalette.textPrimary,
    surfaceVariant = DarkVaultPalette.bgSurface2,
    onSurfaceVariant = DarkVaultPalette.textSecondary,
    surfaceContainerLowest = DarkVaultPalette.bgCanvas,
    surfaceContainerLow = DarkVaultPalette.bgSurface,
    surfaceContainer = DarkVaultPalette.bgSurface2,
    surfaceContainerHigh = DarkVaultPalette.bgSurface3,
    surfaceContainerHighest = DarkVaultPalette.bgSurface3,
    outline = DarkVaultPalette.borderStrong,
    outlineVariant = DarkVaultPalette.borderHairline,
    error = DarkVaultPalette.rose,
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF3E121B),
    onErrorContainer = Color(0xFFFFE4E6)
)

val MetaCleanTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 50.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.9).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 17.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun MetaCleanTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val palette = if (darkTheme) DarkVaultPalette else LightVaultPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalVaultPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = MetaCleanTypography,
            content = content
        )
    }
}
