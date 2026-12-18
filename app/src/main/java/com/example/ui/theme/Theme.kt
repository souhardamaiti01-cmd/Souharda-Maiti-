package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CarromColorScheme = darkColorScheme(
    primary = TournamentGold,
    onPrimary = DeepGoldText,
    primaryContainer = GoldContainer,
    onPrimaryContainer = SoftGold,
    secondary = EmeraldFelt,
    onSecondary = WarmIvoryText,
    secondaryContainer = WalnutElevated,
    onSecondaryContainer = EmeraldGlow,
    tertiary = RubyQueen,
    onTertiary = WarmIvoryText,
    tertiaryContainer = WalnutContainer,
    onTertiaryContainer = RubyLight,
    background = EspressoDark,
    onBackground = WarmIvoryText,
    surface = MahoganySurface,
    onSurface = WarmIvoryText,
    surfaceVariant = WalnutContainer,
    onSurfaceVariant = MutedSandText,
    surfaceContainerLow = MahoganySurface,
    surfaceContainer = WalnutContainer,
    surfaceContainerHigh = WalnutElevated,
    outline = SubtleWoodOutline
)

private val CarromShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CarromClubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CarromColorScheme,
        typography = CarromTypography,
        shapes = CarromShapes,
        content = content
    )
}
