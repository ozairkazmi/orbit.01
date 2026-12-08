package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val OrbitDarkColorScheme = darkColorScheme(
    primary = OrbitElectricBlueBright,
    onPrimary = OrbitNavyDeep,
    primaryContainer = OrbitElectricBlue.copy(alpha = 0.22f),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = OrbitVioletSoft,
    onSecondary = OrbitNavyDeep,
    secondaryContainer = OrbitViolet.copy(alpha = 0.25f),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = OrbitMint,
    onTertiary = OrbitNavyDeep,
    background = OrbitNavyDeep,
    onBackground = OrbitInkLight,
    surface = OrbitNavySurface,
    onSurface = OrbitInkLight,
    surfaceVariant = OrbitNavyElevated,
    onSurfaceVariant = OrbitInkMutedDark,
    outline = OrbitNavyOutline,
    error = OrbitCoral,
    onError = Color.White
)

private val OrbitLightColorScheme = lightColorScheme(
    primary = OrbitElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = OrbitViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = OrbitMint,
    onTertiary = Color.White,
    background = OrbitOffWhite,
    onBackground = OrbitInkDark,
    surface = OrbitPureWhite,
    onSurface = OrbitInkDark,
    surfaceVariant = OrbitLightSurfaceVariant,
    onSurfaceVariant = OrbitInkMutedLight,
    outline = OrbitLightOutline,
    error = OrbitCoral,
    onError = Color.White
)

val OrbitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OrbitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) OrbitDarkColorScheme else OrbitLightColorScheme,
        typography = OrbitTypography,
        shapes = OrbitShapes,
        content = content
    )
}
