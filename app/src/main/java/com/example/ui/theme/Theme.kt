package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.IslandAccent

val OrbitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun OrbitIslandTheme(
    accent: IslandAccent = IslandAccent.CYAN,
    content: @Composable () -> Unit,
) {
    val primary = accent.primaryColor
    val secondary = accent.glowColor
    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = VoidBlack,
        primaryContainer = primary.copy(alpha = 0.16f),
        onPrimaryContainer = primary,
        secondary = secondary,
        onSecondary = TextPrimary,
        secondaryContainer = SurfaceGlassHigh,
        onSecondaryContainer = TextPrimary,
        tertiary = AccentEmerald,
        onTertiary = VoidBlack,
        background = BackgroundObsidian,
        onBackground = TextPrimary,
        surface = BackgroundObsidian,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceGlass,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = VoidBlack,
        surfaceContainerLow = BackgroundObsidian,
        surfaceContainer = SurfaceGlass,
        surfaceContainerHigh = SurfaceGlassHigh,
        surfaceContainerHighest = SurfaceGlassHighest,
        outline = OutlineHairline,
        outlineVariant = OutlineSubtle,
        error = CallDeclineRed,
        onError = TextPrimary,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = OrbitTypography,
        shapes = OrbitShapes,
        content = content,
    )
}
