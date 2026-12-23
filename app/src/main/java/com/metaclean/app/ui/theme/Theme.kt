package com.metaclean.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.ThemePreference

// Flagship Privacy Vault Palette: Obsidian Graphite + Cyber Emerald + Cool Cyan
object VaultColors {
    val EmeraldGlow = Color(0xFF00E5A3)
    val CyanAccent = Color(0xFF22D3EE)
    val SignalAmber = Color(0xFFF59E0B)
    val CrimsonAlert = Color(0xFFFF5A5F)
    val VioletAi = Color(0xFFA78BFA)
}

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF008A63),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC5F9E7),
    onPrimaryContainer = Color(0xFF002B1E),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF022C22),
    background = Color(0xFFF4F7F8),
    onBackground = Color(0xFF0B1317),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1317),
    surfaceVariant = Color(0xFFE6ECEE),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF3F4),
    surfaceContainer = Color(0xFFE6ECEE),
    surfaceContainerHigh = Color(0xFFDDE5E7),
    surfaceContainerHighest = Color(0xFFD1DCDE),
    outline = Color(0xFF8B9BA3),
    outlineVariant = Color(0xFFCBD5DA),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF00E5A3),
    onPrimary = Color(0xFF00241A),
    primaryContainer = Color(0xFF073B2D),
    onPrimaryContainer = Color(0xFF9DFCE0),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF00262E),
    secondaryContainer = Color(0xFF0C3640),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF002618),
    tertiaryContainer = Color(0xFF063B27),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = Color(0xFF070B0E),
    onBackground = Color(0xFFE8F0F2),
    surface = Color(0xFF0D1418),
    onSurface = Color(0xFFE8F0F2),
    surfaceVariant = Color(0xFF152026),
    onSurfaceVariant = Color(0xFF8CA0A8),
    surfaceContainerLowest = Color(0xFF05080A),
    surfaceContainerLow = Color(0xFF0E161B),
    surfaceContainer = Color(0xFF131D23),
    surfaceContainerHigh = Color(0xFF1A262D),
    surfaceContainerHighest = Color(0xFF213038),
    outline = Color(0xFF3E525C),
    outlineVariant = Color(0xFF223139),
    error = Color(0xFFFF6B6E),
    onError = Color(0xFF420608),
    errorContainer = Color(0xFF531315),
    onErrorContainer = Color(0xFFFFD6D7)
)

val MetaCleanTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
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
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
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

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = MetaCleanTypography,
        content = content
    )
}
