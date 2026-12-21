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
import androidx.compose.ui.unit.dp

@Immutable
data class SemanticCardColors(
    val accent: Color,
    val container: Color,
    val border: Color,
    val onContainer: Color,
    val gradStart: Color,
    val gradEnd: Color
)

@Immutable
data class LedgerPalette(
    val expected: SemanticCardColors,
    val received: SemanticCardColors,
    val delayed: SemanticCardColors,
    val critical: SemanticCardColors,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val whatsapp: Color,
    val gold: Color,
    val teal: Color,
    val violet: Color,
    val mutedText: Color,
    val subtleDivider: Color,
    val classJewels: List<Color>
)

private val LightLedgerPalette = LedgerPalette(
    expected = SemanticCardColors(ExpectedAccent, ExpectedContainer, ExpectedBorder, ExpectedOnContainer, ExpectedGradStart, ExpectedGradEnd),
    received = SemanticCardColors(ReceivedAccent, ReceivedContainer, ReceivedBorder, ReceivedOnContainer, ReceivedGradStart, ReceivedGradEnd),
    delayed = SemanticCardColors(DelayedAccent, DelayedContainer, DelayedBorder, DelayedOnContainer, DelayedGradStart, DelayedGradEnd),
    critical = SemanticCardColors(CriticalAccent, CriticalContainer, CriticalBorder, CriticalOnContainer, CriticalGradStart, CriticalGradEnd),
    heroStart = BrandNavyDeep,
    heroMid = BrandNavy,
    heroEnd = BrandIndigo,
    whatsapp = WhatsAppGreen,
    gold = BrandGold,
    teal = BrandTeal,
    violet = BrandViolet,
    mutedText = LightOnSurfaceMuted,
    subtleDivider = LightOutlineVariant,
    classJewels = ClassJewelColors
)

private val DarkLedgerPalette = LedgerPalette(
    expected = SemanticCardColors(ExpectedAccentDark, ExpectedContainerDark, ExpectedBorderDark, ExpectedAccentDark, ExpectedGradStart, ExpectedGradEnd),
    received = SemanticCardColors(ReceivedAccentDark, ReceivedContainerDark, ReceivedBorderDark, ReceivedAccentDark, ReceivedGradStart, ReceivedGradEnd),
    delayed = SemanticCardColors(DelayedAccentDark, DelayedContainerDark, DelayedBorderDark, DelayedAccentDark, DelayedGradStart, DelayedGradEnd),
    critical = SemanticCardColors(CriticalAccentDark, CriticalContainerDark, CriticalBorderDark, CriticalAccentDark, CriticalGradStart, CriticalGradEnd),
    heroStart = Color(0xFF0A193A),
    heroMid = Color(0xFF172F6E),
    heroEnd = Color(0xFF312E81),
    whatsapp = WhatsAppGreenBright,
    gold = BrandGold,
    teal = Color(0xFF2DD4BF),
    violet = Color(0xFFA78BFA),
    mutedText = DarkOnSurfaceMuted,
    subtleDivider = DarkOutlineVariant,
    classJewels = listOf(
        Color(0xFF60A5FA),
        Color(0xFF34D399),
        Color(0xFFA78BFA),
        Color(0xFFFBBF24),
        Color(0xFF2DD4BF),
        Color(0xFFFB7185),
        Color(0xFF818CF8),
        Color(0xFF38BDF8)
    )
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }

private val LightColors = lightColorScheme(
    primary = BrandNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = BrandNavyDeep,
    secondary = BrandGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = BrandGoldSoft,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = BrandTeal,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF134E4A),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = CriticalAccent,
    errorContainer = CriticalContainer,
    onErrorContainer = CriticalOnContainer
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0B1F4E),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF3B2100),
    secondaryContainer = Color(0xFF5C3A06),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = CriticalAccentDark,
    errorContainer = CriticalContainerDark,
    onErrorContainer = CriticalAccentDark
)

private val FeeLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FeeLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val palette = if (darkTheme) DarkLedgerPalette else LightLedgerPalette

    CompositionLocalProvider(LocalLedgerPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FeeLedgerTypography,
            shapes = FeeLedgerShapes,
            content = content
        )
    }
}
