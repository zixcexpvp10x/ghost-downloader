package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GhostDarkColorScheme = darkColorScheme(
    primary = NeonViolet,
    onPrimary = GhostVoid,
    primaryContainer = NeonVioletDeep,
    onPrimaryContainer = NeonLavender,
    secondary = CyberCyan,
    onSecondary = GhostVoid,
    secondaryContainer = CyberCyanDark,
    onSecondaryContainer = CyberCyan,
    tertiary = NeonPurpleBright,
    onTertiary = GhostVoid,
    tertiaryContainer = GhostSurfaceHighest,
    onTertiaryContainer = GhostTextPrimary,
    background = GhostVoid,
    onBackground = GhostTextPrimary,
    surface = GhostObsidian,
    onSurface = GhostTextPrimary,
    surfaceVariant = GhostSurface,
    onSurfaceVariant = GhostTextSecondary,
    surfaceContainerLowest = GhostVoid,
    surfaceContainerLow = GhostObsidian,
    surfaceContainer = GhostSurface,
    surfaceContainerHigh = GhostSurfaceHigh,
    surfaceContainerHighest = GhostSurfaceHighest,
    outline = GhostBorder,
    outlineVariant = GhostBorderGlow.copy(alpha = 0.35f),
    error = NeonRose,
    onError = GhostTextPrimary,
    errorContainer = NeonRoseDark,
    onErrorContainer = NeonRose
)

val GhostShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GhostDownloaderTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GhostDarkColorScheme,
        typography = GhostTypography,
        shapes = GhostShapes,
        content = content
    )
}
