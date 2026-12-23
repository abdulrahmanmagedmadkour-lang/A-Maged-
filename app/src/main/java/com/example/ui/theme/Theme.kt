package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class KhatibSemanticColors(
    val quranBg: Color,
    val quranBorder: Color,
    val hadithBg: Color,
    val hadithBorder: Color,
    val noteBg: Color,
    val noteBorder: Color,
    val goldAccent: Color,
    val timerWarning: Color,
    val timerCritical: Color,
    val timerCriticalBg: Color
)

private val LightSemanticColors = KhatibSemanticColors(
    quranBg = QuranTintLight,
    quranBorder = QuranBorderLight,
    hadithBg = HadithTintLight,
    hadithBorder = HadithBorderLight,
    noteBg = NoteTintLight,
    noteBorder = NoteBorderLight,
    goldAccent = MutedGold,
    timerWarning = MutedGold,
    timerCritical = StatusDangerLight,
    timerCriticalBg = StatusDangerContainerLight
)

private val DarkSemanticColors = KhatibSemanticColors(
    quranBg = QuranTintDark,
    quranBorder = QuranBorderDark,
    hadithBg = HadithTintDark,
    hadithBorder = HadithBorderDark,
    noteBg = NoteTintDark,
    noteBorder = NoteBorderDark,
    goldAccent = NightGold,
    timerWarning = NightGold,
    timerCritical = StatusDangerDark,
    timerCriticalBg = StatusDangerContainerDark
)

val LocalKhatibColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = MutedGold,
    onSecondary = MutedGoldOnSecondary,
    secondaryContainer = MutedGoldContainer,
    onSecondaryContainer = MutedGoldOnContainer,
    tertiary = TerracottaAccent,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaContainer,
    onTertiaryContainer = TerracottaOnContainer,
    background = WarmPaperBackground,
    onBackground = WarmInk,
    surface = WarmPaperSurface,
    onSurface = WarmInk,
    surfaceVariant = WarmPaperSurfaceVariant,
    onSurfaceVariant = WarmInkMuted,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = StatusDangerLight,
    errorContainer = StatusDangerContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = NightEmeraldPrimary,
    onPrimary = NightEmeraldOnPrimary,
    primaryContainer = NightEmeraldContainer,
    onPrimaryContainer = NightEmeraldOnContainer,
    secondary = NightGold,
    onSecondary = NightGoldOnSecondary,
    secondaryContainer = NightGoldContainer,
    onSecondaryContainer = NightGoldOnContainer,
    tertiary = NightTerracotta,
    onTertiary = Color(0xFF421A0E),
    tertiaryContainer = NightTerracottaContainer,
    onTertiaryContainer = NightTerracottaOnContainer,
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = StatusDangerDark,
    errorContainer = StatusDangerContainerDark
)

private val KhatibShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AlKhatibTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalKhatibColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KhatibTypography,
            shapes = KhatibShapes,
            content = content
        )
    }
}

object KhatibTheme {
    val colors: KhatibSemanticColors
        @Composable get() = LocalKhatibColors.current
}
