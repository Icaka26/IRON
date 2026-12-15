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
    background = IronWhite,
    surface = IronWhite,
    surfaceElevated = IronOffWhite,
    surfaceSubtle = IronSurfaceSubtle,
    border = IronBorder,
    primaryText = IronJetBlack,
    secondaryText = IronMutedText,
    subtleText = IronSubtleText,
    buttonBg = IronJetBlack,
    buttonFg = IronWhite,
    gold = IronGold,
    goldDeep = IronGoldDeep,
    goldTint = IronGoldTint,
    goldBorder = Color(0xFFE6CA6B),
    allergyRed = IronAllergyRed,
    allergyBg = IronAllergyRedBg,
    allergyBorder = IronAllergyRedBorder,
    fatigueAmber = IronFatigueAmber,
    fatigueBg = IronFatigueAmberBg,
    fatigueBorder = IronFatigueAmberBorder
)

val DarkIronPalette = IronColorPalette(
    isDark = true,
    background = Color(0xFF0A0A0B),
    surface = Color(0xFF121215),
    surfaceElevated = Color(0xFF19191D),
    surfaceSubtle = Color(0xFF222228),
    border = Color(0xFF2A2A32),
    primaryText = Color(0xFFF6F6F7),
    secondaryText = Color(0xFFA0A0A8),
    subtleText = Color(0xFF707078),
    buttonBg = Color(0xFFF6F6F7),
    buttonFg = Color(0xFF0A0A0B),
    gold = IronGold,
    goldDeep = IronGoldLight,
    goldTint = Color(0xFF1F1B0E),
    goldBorder = Color(0xFF5A4815),
    allergyRed = Color(0xFFFCA5A5),
    allergyBg = Color(0xFF2B1214),
    allergyBorder = Color(0xFF6B2226),
    fatigueAmber = Color(0xFFFCD34D),
    fatigueBg = Color(0xFF291F0C),
    fatigueBorder = Color(0xFF664C14)
)

val LocalIronColors = staticCompositionLocalOf { LightIronPalette }

private val IronLightColorScheme = lightColorScheme(
    primary = IronJetBlack,
    onPrimary = IronWhite,
    primaryContainer = IronSurfaceSubtle,
    onPrimaryContainer = IronJetBlack,
    secondary = IronGold,
    onSecondary = IronJetBlack,
    secondaryContainer = IronGoldTint,
    onSecondaryContainer = IronGoldDeep,
    tertiary = IronCharcoal,
    onTertiary = IronWhite,
    background = IronWhite,
    onBackground = IronJetBlack,
    surface = IronWhite,
    onSurface = IronJetBlack,
    surfaceVariant = IronOffWhite,
    onSurfaceVariant = IronMutedText,
    outline = IronBorder,
    outlineVariant = IronSurfaceSubtle,
    error = IronAllergyRed,
    onError = IronWhite,
    errorContainer = IronAllergyRedBg,
    onErrorContainer = IronAllergyRed
)

private val IronDarkColorScheme = darkColorScheme(
    primary = Color(0xFFF6F6F7),
    onPrimary = Color(0xFF0A0A0B),
    primaryContainer = Color(0xFF222228),
    onPrimaryContainer = Color(0xFFF6F6F7),
    secondary = IronGold,
    onSecondary = Color(0xFF0A0A0B),
    secondaryContainer = Color(0xFF1F1B0E),
    onSecondaryContainer = IronGoldLight,
    tertiary = Color(0xFF2A2A32),
    onTertiary = Color(0xFFF6F6F7),
    background = Color(0xFF0A0A0B),
    onBackground = Color(0xFFF6F6F7),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFF6F6F7),
    surfaceVariant = Color(0xFF19191D),
    onSurfaceVariant = Color(0xFFA0A0A8),
    outline = Color(0xFF2A2A32),
    outlineVariant = Color(0xFF222228),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF0A0A0B),
    errorContainer = Color(0xFF2B1214),
    onErrorContainer = Color(0xFFFCA5A5)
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
