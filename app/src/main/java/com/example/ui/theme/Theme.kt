package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NovaStateDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OnNeonCyan,
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = NeonCyan,
    secondary = AdminGold,
    onSecondary = OnAdminGold,
    secondaryContainer = DeepGoldContainer,
    onSecondaryContainer = AdminGold,
    tertiary = EmeraldCash,
    onTertiary = AsphaltObsidian,
    tertiaryContainer = DeepEmeraldContainer,
    onTertiaryContainer = EmeraldCash,
    background = AsphaltObsidian,
    onBackground = TextPrimary,
    surface = DeepSlate,
    onSurface = TextPrimary,
    surfaceVariant = CardSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AsphaltObsidian,
    surfaceContainerLow = DeepSlate,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = CardSlate,
    surfaceContainerHighest = SurfaceStroke,
    outline = SurfaceStroke,
    outlineVariant = ElevatedSlate,
    error = CrimsonWanted,
    onError = AsphaltObsidian,
    errorContainer = DeepCrimsonContainer,
    onErrorContainer = CrimsonWanted
)

val NovaStateShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NovaStateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaStateDarkColorScheme,
        typography = AppTypography,
        shapes = NovaStateShapes,
        content = content
    )
}
