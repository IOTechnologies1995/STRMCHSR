package com.example.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePreset
import com.example.data.model.PanelShapeStyle

@Immutable
data class GlassStyleSpec(
    val preset: AppThemePreset = AppThemePreset.FIELD_CHASER,
    val shapeStyle: PanelShapeStyle = PanelShapeStyle.CUT_CORNER,
    val panelOpacity: Float = 0.58f,
    val panelBaseColor: Color = Color(0xFF13181E),
    val panelBottomColor: Color = Color(0xFF0A0E12),
    val primaryAccent: Color = SupercellAmber,
    val secondaryAccent: Color = Color(0xFF84CC16),
    val borderHighlight: Color = Color(0x88F59E0B),
    val borderSubtle: Color = Color(0x40A8A29E),
    val borderWidth: Dp = 1.4.dp,
    val showRetroScanlines: Boolean = false,
    val showCornerTicks: Boolean = true,
    val showAeroGloss: Boolean = false,
    val showY2kChromeGrid: Boolean = false
) {
    fun panelShape(scale: Float = 1f): CornerBasedShape = when (shapeStyle) {
        PanelShapeStyle.CUT_CORNER -> CutCornerShape((16f * scale).dp)
        PanelShapeStyle.SHARP -> RoundedCornerShape((3f * scale).dp)
        PanelShapeStyle.ROUNDED -> RoundedCornerShape((22f * scale).dp)
        PanelShapeStyle.SOFT_PILL -> RoundedCornerShape((30f * scale).dp)
    }

    fun chipShape(): CornerBasedShape = when (shapeStyle) {
        PanelShapeStyle.CUT_CORNER -> CutCornerShape(9.dp)
        PanelShapeStyle.SHARP -> RoundedCornerShape(3.dp)
        PanelShapeStyle.ROUNDED -> RoundedCornerShape(14.dp)
        PanelShapeStyle.SOFT_PILL -> RoundedCornerShape(22.dp)
    }
}

val LocalGlassStyle = staticCompositionLocalOf { GlassStyleSpec() }

fun glassStyleFor(
    preset: AppThemePreset,
    shapeStyle: PanelShapeStyle,
    panelOpacity: Float
): GlassStyleSpec {
    val clamped = panelOpacity.coerceIn(0.15f, 0.92f)
    return when (preset) {
        AppThemePreset.WINDOWS_AERO -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF15426B),
            panelBottomColor = Color(0xFF0B2542),
            primaryAccent = Color(0xFF5CE1FF),
            secondaryAccent = Color(0xFF4ADE80),
            borderHighlight = Color(0xE0E0F7FF),
            borderSubtle = Color(0x7899E6FF),
            borderWidth = 1.6.dp,
            showRetroScanlines = false,
            showCornerTicks = false,
            showAeroGloss = true,
            showY2kChromeGrid = false
        )
        AppThemePreset.Y2K_CHROME -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF1A1B3A),
            panelBottomColor = Color(0xFF0E0D24),
            primaryAccent = Color(0xFF00F0FF),
            secondaryAccent = Color(0xFFFF4FD8),
            borderHighlight = Color(0xE6E2E8F0),
            borderSubtle = Color(0x88A855F7),
            borderWidth = 1.8.dp,
            showRetroScanlines = false,
            showCornerTicks = true,
            showAeroGloss = false,
            showY2kChromeGrid = true
        )
        AppThemePreset.RETRO_CRT -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF041A0E),
            panelBottomColor = Color(0xFF020F07),
            primaryAccent = Color(0xFF39FF14),
            secondaryAccent = Color(0xFFFFB000),
            borderHighlight = Color(0xAA39FF14),
            borderSubtle = Color(0x4522C55E),
            borderWidth = 1.4.dp,
            showRetroScanlines = true,
            showCornerTicks = true
        )
        AppThemePreset.FIELD_CHASER -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF15191F),
            panelBottomColor = Color(0xFF0B0E12),
            primaryAccent = Color(0xFFF59E0B),
            secondaryAccent = Color(0xFF38BDF8),
            borderHighlight = Color(0x99F59E0B),
            borderSubtle = Color(0x44CBD5E1),
            borderWidth = 1.5.dp,
            showRetroScanlines = false,
            showCornerTicks = true
        )
        AppThemePreset.CLASSIC_BROADCAST -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF102A5C),
            panelBottomColor = Color(0xFF091A3B),
            primaryAccent = Color(0xFFFBBF24),
            secondaryAccent = Color(0xFF60A5FA),
            borderHighlight = Color(0xAAFBBF24),
            borderSubtle = Color(0x5593C5FD),
            borderWidth = 1.6.dp,
            showRetroScanlines = false,
            showCornerTicks = false
        )
        AppThemePreset.NIGHT_VISION -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF1A070A),
            panelBottomColor = Color(0xFF0D0305),
            primaryAccent = Color(0xFFF87171),
            secondaryAccent = Color(0xFFFB923C),
            borderHighlight = Color(0x99F87171),
            borderSubtle = Color(0x44991B1B),
            borderWidth = 1.3.dp,
            showRetroScanlines = true,
            showCornerTicks = true
        )
        AppThemePreset.STORM_GLASS -> GlassStyleSpec(
            preset = preset,
            shapeStyle = shapeStyle,
            panelOpacity = clamped,
            panelBaseColor = Color(0xFF0D1B2A),
            panelBottomColor = Color(0xFF081320),
            primaryAccent = DopplerCyan,
            secondaryAccent = SupercellAmber,
            borderHighlight = GlassBorderHighlight,
            borderSubtle = GlassBorderSubtle,
            borderWidth = 1.dp,
            showRetroScanlines = false,
            showCornerTicks = false
        )
    }
}

private fun colorSchemeFor(style: GlassStyleSpec): ColorScheme = darkColorScheme(
    primary = style.primaryAccent,
    onPrimary = Color(0xFF071118),
    primaryContainer = style.panelBaseColor,
    onPrimaryContainer = FrostWhite,
    secondary = style.secondaryAccent,
    onSecondary = Color(0xFF0B1117),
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
    surface = style.panelBaseColor,
    onSurface = FrostWhite,
    surfaceVariant = StormSlate,
    onSurfaceVariant = MistSilver,
    outline = style.borderSubtle,
    outlineVariant = GlassDivider
)

@Composable
fun StrmchsrTheme(
    themePreset: AppThemePreset = AppThemePreset.FIELD_CHASER,
    panelShape: PanelShapeStyle = PanelShapeStyle.CUT_CORNER,
    panelOpacity: Float = 0.58f,
    content: @Composable () -> Unit
) {
    val style = glassStyleFor(themePreset, panelShape, panelOpacity)
    val shapes = Shapes(
        small = style.chipShape(),
        medium = style.panelShape(0.85f),
        large = style.panelShape(1f),
        extraLarge = style.panelShape(1.15f)
    )

    CompositionLocalProvider(LocalGlassStyle provides style) {
        MaterialTheme(
            colorScheme = colorSchemeFor(style),
            typography = StrmchsrTypography,
            shapes = shapes,
            content = content
        )
    }
}
