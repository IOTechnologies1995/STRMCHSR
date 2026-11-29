package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertSeverity
import com.example.data.model.StormPhenomenon
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBaseDark
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MesocycloneViolet
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import com.example.ui.theme.TornadoCrimson

/**
 * Translucent architectural glass pane with top-left specular refraction rim
 * and contrast-calibrated inner tint so the live atmosphere breathes through
 * while keeping meteorological metrics ultra-sharp.
 */
@Composable
fun GlassPane(
    modifier: Modifier = Modifier,
    accentColor: Color = DopplerCyan,
    elevated: Boolean = false,
    cornerRadius: Dp = 22.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val baseFill = if (elevated) Color(0xB80E1E31) else GlassBaseDark
    val fillBrush = Brush.verticalGradient(
        colors = listOf(
            accentColor.copy(alpha = if (elevated) 0.14f else 0.08f).compositeOver(baseFill),
            baseFill,
            Color(0xC4081320)
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            accentColor.copy(alpha = 0.55f),
            GlassBorderHighlight,
            GlassBorderSubtle,
            Color(0x14FFFFFF)
        )
    )

    val clickMod = if (onClick != null) {
        Modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        Modifier.clip(shape)
    }

    Column(
        modifier = modifier
            .then(clickMod)
            .background(fillBrush, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

private fun Color.compositeOver(background: Color): Color {
    val a = this.alpha
    val bgA = background.alpha
    val outA = a + bgA * (1f - a)
    if (outA <= 0f) return Color.Transparent
    return Color(
        red = (this.red * a + background.red * bgA * (1f - a)) / outA,
        green = (this.green * a + background.green * bgA * (1f - a)) / outA,
        blue = (this.blue * a + background.blue * bgA * (1f - a)) / outA,
        alpha = outA
    )
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = DopplerCyan,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val containerColor = if (selected) accentColor.copy(alpha = 0.24f) else Color(0x880B1828)
    val borderColor = if (selected) accentColor.copy(alpha = 0.85f) else GlassBorderSubtle

    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) accentColor else MistSilver,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) FrostWhite else MistSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TelemetryMetricTile(
    label: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    GlassPane(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MistSilver,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = FrostWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = accentColor.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SeverityBadge(
    severity: AlertSeverity,
    modifier: Modifier = Modifier
) {
    val color = severityColor(severity)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.22f))
            .border(1.dp, color.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = severity.label,
                style = MaterialTheme.typography.labelSmall,
                color = FrostWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun severityColor(severity: AlertSeverity): Color = when (severity) {
    AlertSeverity.EXTREME -> TornadoCrimson
    AlertSeverity.SEVERE -> SupercellAmber
    AlertSeverity.MODERATE -> DopplerCyan
    AlertSeverity.MINOR -> IceBlue
}

fun phenomenonColor(phenomenon: StormPhenomenon): Color = when (phenomenon) {
    StormPhenomenon.TORNADO -> TornadoCrimson
    StormPhenomenon.HURRICANE -> MesocycloneViolet
    StormPhenomenon.THUNDERSTORM -> SupercellAmber
    StormPhenomenon.FLASH_FLOOD -> HailEmerald
    StormPhenomenon.WIND_HAIL -> DopplerCyan
    StormPhenomenon.WINTER_STORM -> IceBlue
    StormPhenomenon.OTHER -> MistSilver
}
