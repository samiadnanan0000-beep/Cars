package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val AcademyDarkColorScheme = darkColorScheme(
    primary = CyanTelemetry,
    onPrimary = CockpitObsidian,
    primaryContainer = CyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AmberSignal,
    onSecondary = CockpitObsidian,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldPass,
    onTertiary = CockpitObsidian,
    background = CockpitObsidian,
    onBackground = TextPrimary,
    surface = CockpitSlate,
    onSurface = TextPrimary,
    surfaceVariant = CockpitSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = CockpitBorder,
    error = CrimsonViolation,
    onError = TextPrimary
)

private val AcademyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun DrivingAcademyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AcademyDarkColorScheme,
        typography = AppTypography,
        shapes = AcademyShapes,
        content = content
    )
}
