package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CrosslineDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = OcheObsidian,
    primaryContainer = BrassGoldDim,
    onPrimaryContainer = BrassGoldBright,
    secondary = EmeraldHit,
    onSecondary = OcheObsidian,
    secondaryContainer = EmeraldHitDeep,
    onSecondaryContainer = EmeraldHit,
    tertiary = CrimsonMiss,
    onTertiary = ChalkIvory,
    tertiaryContainer = CrimsonMissDeep,
    onTertiaryContainer = CrimsonMiss,
    background = OcheObsidian,
    onBackground = ChalkIvory,
    surface = OcheSlate,
    onSurface = ChalkIvory,
    surfaceVariant = OcheSurface,
    onSurfaceVariant = PewterMuted,
    surfaceContainerLowest = OcheObsidian,
    surfaceContainerLow = OcheSlate,
    surfaceContainer = OcheSurface,
    surfaceContainerHigh = OcheElevated,
    outline = OcheBorder,
    outlineVariant = PewterDim,
    error = CrimsonMiss,
    onError = ChalkIvory
)

val CrosslineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CrosslineDartsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CrosslineDarkColorScheme,
        typography = CrosslineTypography,
        shapes = CrosslineShapes,
        content = content
    )
}
