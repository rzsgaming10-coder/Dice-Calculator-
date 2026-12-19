package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CubeSenseDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = ElectricCyanGlow,
    secondary = MintLock,
    onSecondary = ObsidianCanvas,
    secondaryContainer = MintLockDim,
    onSecondaryContainer = MintLock,
    tertiary = SignalAmber,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = SignalAmberDim,
    onTertiaryContainer = SignalAmber,
    error = PulseCoral,
    onError = ObsidianCanvas,
    errorContainer = PulseCoralDim,
    onErrorContainer = PulseCoral,
    background = ObsidianCanvas,
    onBackground = CoolWhite,
    surface = SlateSurface,
    onSurface = CoolWhite,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceElevated,
    surfaceContainerHigh = SlateSurfaceHighest,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = SlateSurfaceHighest,
)

private val CubeSenseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CubeSenseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CubeSenseDarkColorScheme,
        typography = CubeSenseTypography,
        shapes = CubeSenseShapes,
        content = content,
    )
}
