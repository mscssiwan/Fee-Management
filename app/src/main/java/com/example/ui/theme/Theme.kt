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
    val onContainer: Color
)

@Immutable
data class LedgerPalette(
    val expected: SemanticCardColors,
    val received: SemanticCardColors,
    val delayed: SemanticCardColors,
    val critical: SemanticCardColors,
    val whatsapp: Color,
    val gold: Color,
    val mutedText: Color,
    val subtleDivider: Color
)

private val LightLedgerPalette = LedgerPalette(
    expected = SemanticCardColors(ExpectedAccent, ExpectedContainer, ExpectedBorder, ExpectedOnContainer),
    received = SemanticCardColors(ReceivedAccent, ReceivedContainer, ReceivedBorder, ReceivedOnContainer),
    delayed = SemanticCardColors(DelayedAccent, DelayedContainer, DelayedBorder, DelayedOnContainer),
    critical = SemanticCardColors(CriticalAccent, CriticalContainer, CriticalBorder, CriticalOnContainer),
    whatsapp = WhatsAppGreen,
    gold = BrandGold,
    mutedText = LightOnSurfaceMuted,
    subtleDivider = LightOutlineVariant
)

private val DarkLedgerPalette = LedgerPalette(
    expected = SemanticCardColors(ExpectedAccentDark, ExpectedContainerDark, ExpectedBorderDark, ExpectedAccentDark),
    received = SemanticCardColors(ReceivedAccentDark, ReceivedContainerDark, ReceivedBorderDark, ReceivedAccentDark),
    delayed = SemanticCardColors(DelayedAccentDark, DelayedContainerDark, DelayedBorderDark, DelayedAccentDark),
    critical = SemanticCardColors(CriticalAccentDark, CriticalContainerDark, CriticalBorderDark, CriticalAccentDark),
    whatsapp = WhatsAppGreenBright,
    gold = BrandGold,
    mutedText = DarkOnSurfaceMuted,
    subtleDivider = DarkOutlineVariant
)

val LocalLedgerPalette = staticCompositionLocalOf { LightLedgerPalette }

private val LightColors = lightColorScheme(
    primary = BrandNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE7F4),
    onPrimaryContainer = BrandNavy,
    secondary = BrandGold,
    onSecondary = Color(0xFF2B1F00),
    secondaryContainer = BrandGoldSoft,
    onSecondaryContainer = Color(0xFF4D3800),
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
    primary = Color(0xFF8FB7E8),
    onPrimary = Color(0xFF0A2444),
    primaryContainer = BrandNavy,
    onPrimaryContainer = Color(0xFFDCE9F8),
    secondary = Color(0xFFE6C255),
    onSecondary = Color(0xFF332600),
    secondaryContainer = Color(0xFF4D3A00),
    onSecondaryContainer = Color(0xFFFFE599),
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
    small = RoundedCornerShape(8.dp),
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
