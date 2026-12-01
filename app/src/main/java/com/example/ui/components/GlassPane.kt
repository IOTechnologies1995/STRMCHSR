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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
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
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.IceBlue
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MesocycloneViolet
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import com.example.ui.theme.TornadoCrimson

/**
 * Theme-adaptive translucent panel that respects the user's selected theme preset,
 * panel shape (Chamfered, Sharp Box, Rounded, Deep Curve), and panel transparency
 * so live weather always breathes through behind it.
 */
@Composable
fun GlassPane(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    elevated: Boolean = false,
    cornerRadius: Dp = 22.dp,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalGlassStyle.current
    val resolvedAccent = accentColor ?: style.primaryAccent
    val scale = (cornerRadius.value / 22f).coerceIn(0.65f, 1.25f)
    val shape: Shape = style.panelShape(scale)

    val effectiveAlpha = (style.panelOpacity + if (elevated) 0.14f else 0f).coerceIn(0.15f, 0.95f)
    val bottomAlpha = (effectiveAlpha + 0.10f).coerceIn(0.18f, 0.96f)

    val baseFill = style.panelBaseColor.copy(alpha = effectiveAlpha)
    val bottomFill = style.panelBottomColor.copy(alpha = bottomAlpha)
    val topTint = resolvedAccent.copy(alpha = if (elevated) 0.14f else 0.08f).compositeOver(baseFill)

    val fillBrush = Brush.verticalGradient(
        colors = listOf(topTint, baseFill, bottomFill)
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            resolvedAccent.copy(alpha = 0.72f),
            style.borderHighlight,
            style.borderSubtle,
            resolvedAccent.copy(alpha = 0.22f)
        )
    )

    val textureModifier = if (
        style.showRetroScanlines ||
        style.showCornerTicks ||
        style.showAeroGloss ||
        style.showY2kChromeGrid
    ) {
        Modifier.drawWithContent {
            // Render background sheen layers behind foreground text for crisp legibility
            if (style.showAeroGloss) {
                // Iconic Windows Vista/7 Aero curved top specular glass reflection band
                val glossHeight = size.height * 0.44f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color(0xFFCFFAFE).copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.03f)
                        ),
                        startY = 0f,
                        endY = glossHeight
                    ),
                    size = androidx.compose.ui.geometry.Size(size.width, glossHeight)
                )
                // Crisp horizontal glass horizon reflection line
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, glossHeight),
                    end = Offset(size.width, glossHeight),
                    strokeWidth = 1.2f
                )
                // Subtle luminous bottom aqua glow
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            style.primaryAccent.copy(alpha = 0.16f)
                        ),
                        startY = size.height * 0.68f,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, size.height * 0.68f),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.32f)
                )
            }

            if (style.showY2kChromeGrid) {
                // Y2K metallic diagonal sheen + millennium micro-grid matrix
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0x28FFFFFF),
                            Color(0x1600F0FF),
                            Color.Transparent,
                            Color(0x22FF4FD8)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    size = size
                )
                val gridStep = 14.dp.toPx()
                var gx = gridStep
                while (gx < size.width) {
                    drawLine(
                        color = style.primaryAccent.copy(alpha = 0.06f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = 1f
                    )
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < size.height) {
                    drawLine(
                        color = style.secondaryAccent.copy(alpha = 0.055f),
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = 1f
                    )
                    gy += gridStep
                }
            }

            drawContent()

            if (style.showRetroScanlines) {
                var y = 0f
                val step = 6.dp.toPx()
                while (y < size.height) {
                    drawLine(
                        color = resolvedAccent.copy(alpha = 0.055f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
            }
            if (style.showCornerTicks) {
                val tick = 9.dp.toPx()
                val pad = 5.dp.toPx()
                val tickColor = resolvedAccent.copy(alpha = 0.55f)
                drawLine(tickColor, Offset(pad, pad), Offset(pad + tick, pad), strokeWidth = 2f)
                drawLine(tickColor, Offset(pad, pad), Offset(pad, pad + tick), strokeWidth = 2f)
                drawLine(
                    tickColor,
                    Offset(size.width - pad, size.height - pad),
                    Offset(size.width - pad - tick, size.height - pad),
                    strokeWidth = 2f
                )
                drawLine(
                    tickColor,
                    Offset(size.width - pad, size.height - pad),
                    Offset(size.width - pad, size.height - pad - tick),
                    strokeWidth = 2f
                )
            }
        }
    } else {
        Modifier
    }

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
            .then(textureModifier)
            .border(width = style.borderWidth, brush = rimBrush, shape = shape)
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
    accentColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val style = LocalGlassStyle.current
    val resolvedAccent = accentColor ?: style.primaryAccent
    val shape = style.chipShape()
    val chipAlpha = (style.panelOpacity + 0.08f).coerceIn(0.24f, 0.90f)
    val containerColor = if (selected) {
        resolvedAccent.copy(alpha = 0.28f)
    } else {
        style.panelBaseColor.copy(alpha = chipAlpha)
    }
    val borderColor = if (selected) resolvedAccent.copy(alpha = 0.9f) else style.borderSubtle

    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 40.dp),
        shape = shape,
        color = containerColor,
        border = BorderStroke(style.borderWidth, borderColor)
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
                    tint = if (selected) resolvedAccent else MistSilver,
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
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val style = LocalGlassStyle.current
    val resolvedAccent = accentColor ?: style.primaryAccent
    GlassPane(
        modifier = modifier,
        accentColor = resolvedAccent,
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
                tint = resolvedAccent,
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
            color = resolvedAccent.copy(alpha = 0.94f),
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
    val style = LocalGlassStyle.current
    val color = severityColor(severity)
    val badgeShape = style.chipShape()
    Box(
        modifier = modifier
            .clip(badgeShape)
            .background(color.copy(alpha = 0.24f))
            .border(1.dp, color.copy(alpha = 0.85f), badgeShape)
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
