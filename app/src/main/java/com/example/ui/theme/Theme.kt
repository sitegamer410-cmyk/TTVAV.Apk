package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TtvavColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DarkInk,
    primaryContainer = StoryBlueDeep,
    onPrimaryContainer = TextPrimary,
    secondary = CreatorEmerald,
    onSecondary = DarkInk,
    secondaryContainer = VoiceGreenDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = CreatorViolet,
    onTertiary = TextPrimary,
    tertiaryContainer = VideoPurpleDeep,
    onTertiaryContainer = TextPrimary,
    background = CosmicBackground,
    onBackground = TextPrimary,
    surface = CosmicSurface,
    onSurface = TextPrimary,
    surfaceVariant = CosmicSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CosmicBackground,
    surfaceContainerLow = CosmicSurface,
    surfaceContainer = CosmicSurfaceElevated,
    surfaceContainerHigh = CosmicCard,
    surfaceContainerHighest = CosmicCardStroke,
    outline = CosmicCardStroke,
    outlineVariant = CosmicCardStroke.copy(alpha = 0.6f),
    error = CreatorCoral,
    onError = DarkInk
)

private val TtvavShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TtvavTheme(
    useBengaliFont: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TtvavColorScheme,
        typography = buildTtvavTypography(useBengali = useBengaliFont),
        shapes = TtvavShapes,
        content = content
    )
}
