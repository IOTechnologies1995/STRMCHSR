package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val StrmchsrDarkColorScheme = darkColorScheme(
    primary = DopplerCyan,
    onPrimary = Color(0xFF041D2E),
    primaryContainer = DopplerCyanContainer,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = SupercellAmber,
    onSecondary = Color(0xFF2E1A00),
    secondaryContainer = SupercellAmberContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = MesocycloneViolet,
    onTertiary = Color(0xFF280B3D),
    tertiaryContainer = Color(0xFF3E1860),
    onTertiaryContainer = Color(0xFFE9D5FF),
    error = TornadoCrimson,
    onError = Color(0xFF3A0412),
    errorContainer = TornadoCrimsonContainer,
    onErrorContainer = Color(0xFFFFD5DC),
    background = StormObsidian,
    onBackground = FrostWhite,
    surface = StormDeepNavy,
    onSurface = FrostWhite,
    surfaceVariant = StormSlate,
    onSurfaceVariant = MistSilver,
    outline = GlassBorderSubtle,
    outlineVariant = GlassDivider
)

val StrmchsrShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StrmchsrTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StrmchsrDarkColorScheme,
        typography = StrmchsrTypography,
        shapes = StrmchsrShapes,
        content = content
    )
}
