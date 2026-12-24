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

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = OnTealPrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = PlumTertiary,
    onTertiary = Color.White,
    tertiaryContainer = PlumContainer,
    onTertiaryContainer = OnPlumContainer,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftTintSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = IvoryBackground,
    surfaceContainer = SoftTintSurface,
    surfaceContainerHigh = SoftTintSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = SubtleOutline,
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = AlertContainer,
    onErrorContainer = AlertCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = Color(0xFFD5E9EE),
    secondary = NightSecondary,
    onSecondary = Color(0xFF3E1C0E),
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = Color(0xFFF5E4DC),
    tertiary = NightTertiary,
    onTertiary = Color(0xFF34182B),
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = Color(0xFFF0DFEA),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceVariant,
    surfaceContainerHigh = Color(0xFF273A43),
    outline = NightOutline,
    outlineVariant = Color(0xFF253740),
    error = Color(0xFFF28B82),
    onError = Color(0xFF5E1616),
    errorContainer = Color(0xFF4A1B1B),
    onErrorContainer = Color(0xFFFBE6E6)
)

val MindFormShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MindFormTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MindFormShapes,
        content = content
    )
}
