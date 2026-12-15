package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class IronColorPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val subtleText: Color,
    val buttonBg: Color,
    val buttonFg: Color,
    val accent: Color,
    val accentTint: Color,
    val accentBorder: Color,
    val gold: Color,
    val goldDeep: Color,
    val goldTint: Color,
    val goldBorder: Color,
    val allergyRed: Color,
    val allergyBg: Color,
    val allergyBorder: Color,
    val fatigueAmber: Color,
    val fatigueBg: Color,
    val fatigueBorder: Color
)

val LightIronPalette = IronColorPalette(
    isDark = false,
    background = IronOffWhite,
    surface = IronWhite,
    surfaceElevated = Color(0xFFF7F7F8),
    surfaceSubtle = IronSurfaceSubtle,
    border = IronBorder,
    primaryText = IronJetBlack,
    secondaryText = IronMutedText,
    subtleText = IronSubtleText,
    buttonBg = IronJetBlack,
    buttonFg = IronWhite,
    accent = IronJetBlack,
    accentTint = IronSurfaceSubtle,
    accentBorder = Color(0xFFD4D4DA),
    gold = IronGold,
    goldDeep = IronGoldDeep,
    goldTint = IronGoldTint,
    goldBorder = Color(0xFFE6CA6B),
    allergyRed = IronJetBlack,
    allergyBg = IronSurfaceSubtle,
    allergyBorder = Color(0xFFD4D4DA),
    fatigueAmber = IronCharcoal,
    fatigueBg = IronSurfaceSubtle,
    fatigueBorder = Color(0xFFD4D4DA)
)

val DarkIronPalette = IronColorPalette(
    isDark = true,
    background = Color(0xFF09090B),
    surface = Color(0xFF121215),
    surfaceElevated = Color(0xFF1A1A1F),
    surfaceSubtle = Color(0xFF232329),
    border = Color(0xFF2E2E36),
    primaryText = Color(0xFFFAFAFC),
    secondaryText = Color(0xFFA1A1AA),
    subtleText = Color(0xFF71717A),
    buttonBg = Color(0xFFFAFAFC),
    buttonFg = Color(0xFF09090B),
    accent = Color(0xFFE4E4E7),
    accentTint = Color(0xFF1E1E24),
    accentBorder = Color(0xFF3A3A44),
    gold = IronGold,
    goldDeep = IronGoldLight,
    goldTint = Color(0xFF1F1B0E),
    goldBorder = Color(0xFF5A4815),
    allergyRed = Color(0xFFE4E4E7),
    allergyBg = Color(0xFF1E1E24),
    allergyBorder = Color(0xFF3F3F46),
    fatigueAmber = Color(0xFFD4D4D8),
    fatigueBg = Color(0xFF1E1E24),
    fatigueBorder = Color(0xFF3F3F46)
)

val LocalIronColors = staticCompositionLocalOf { LightIronPalette }

private val IronLightColorScheme = lightColorScheme(
    primary = IronJetBlack,
    onPrimary = IronWhite,
    primaryContainer = IronSurfaceSubtle,
    onPrimaryContainer = IronJetBlack,
    secondary = IronCharcoal,
    onSecondary = IronWhite,
    secondaryContainer = IronOffWhite,
    onSecondaryContainer = IronJetBlack,
    tertiary = IronMutedText,
    onTertiary = IronWhite,
    background = IronOffWhite,
    onBackground = IronJetBlack,
    surface = IronWhite,
    onSurface = IronJetBlack,
    surfaceVariant = IronOffWhite,
    onSurfaceVariant = IronMutedText,
    outline = IronBorder,
    outlineVariant = IronSurfaceSubtle,
    error = IronJetBlack,
    onError = IronWhite,
    errorContainer = IronSurfaceSubtle,
    onErrorContainer = IronJetBlack
)

private val IronDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFAFAFC),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF232329),
    onPrimaryContainer = Color(0xFFFAFAFC),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF1A1A1F),
    onSecondaryContainer = Color(0xFFFAFAFC),
    tertiary = Color(0xFF3F3F46),
    onTertiary = Color(0xFFFAFAFC),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFFAFAFC),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFFAFAFC),
    surfaceVariant = Color(0xFF1A1A1F),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF2E2E36),
    outlineVariant = Color(0xFF232329),
    error = Color(0xFFE4E4E7),
    onError = Color(0xFF09090B),
    errorContainer = Color(0xFF1E1E24),
    onErrorContainer = Color(0xFFFAFAFC)
)

val IronShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IronTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkIronPalette else LightIronPalette
    val colorScheme = if (darkTheme) IronDarkColorScheme else IronLightColorScheme

    CompositionLocalProvider(LocalIronColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = IronTypography,
            shapes = IronShapes,
            content = content
        )
    }
}
