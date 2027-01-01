package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = HarvestGold,
    onSecondary = OnHarvestGold,
    secondaryContainer = HarvestContainer,
    onSecondaryContainer = OnHarvestContainer,
    error = TerracottaOverdue,
    onError = OnTerracotta,
    errorContainer = TerracottaContainer,
    onErrorContainer = OnTerracottaContainer,
    background = CreamPaper,
    onBackground = InkPrimary,
    surface = LedgerWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftLinen,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = LedgerWhite,
    surfaceContainerLow = CreamPaper,
    surfaceContainer = SoftLinen,
    surfaceContainerHigh = SoftLinenHigh,
    outline = OutlineWarm,
    outlineVariant = OutlineSubtle,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkHarvestGold,
    onSecondary = DarkOnHarvestGold,
    secondaryContainer = DarkHarvestContainer,
    onSecondaryContainer = DarkOnHarvestContainer,
    error = DarkTerracotta,
    onError = DarkOnTerracotta,
    errorContainer = DarkTerracottaContainer,
    onErrorContainer = DarkOnTerracottaContainer,
    background = DarkLedgerBg,
    onBackground = DarkInkPrimary,
    surface = DarkLedgerSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkLedgerSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkLedgerBg,
    surfaceContainerLow = DarkLedgerSurface,
    surfaceContainer = DarkLedgerSurfaceHigh,
    surfaceContainerHigh = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkLedgerSurfaceHigh,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DeniBookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Use our intentional warm duka ledger palette rather than generic dynamic colors
    // so overdue alerts and emerald totals stay crisp and instantly recognizable.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
