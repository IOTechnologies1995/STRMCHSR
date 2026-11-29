package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePreset
import com.example.data.model.PanelShapeStyle
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MistSilver
import com.example.ui.theme.glassStyleFor
import kotlin.math.roundToInt

/**
 * Interactive visual customizer allowing users to switch meteorological console themes,
 * customize panel geometry (Chamfered, Sharp Box, Rounded, Deep Curve), and dial in
 * panel transparency while watching the live weather window breathe behind every panel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceCustomizerPane(
    selectedTheme: AppThemePreset,
    selectedShape: PanelShapeStyle,
    panelOpacity: Float,
    onSelectTheme: (AppThemePreset) -> Unit,
    onSelectShape: (PanelShapeStyle) -> Unit,
    onOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "THEME, PANEL SHAPE & GLASS CLARITY"
) {
    val style = LocalGlassStyle.current
    val transparencyPct = ((1f - panelOpacity) * 100f).roundToInt().coerceIn(8, 85)

    GlassPane(
        modifier = modifier,
        accentColor = style.primaryAccent,
        cornerRadius = 22.dp,
        contentPadding = 16.dp
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = style.primaryAccent
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${selectedTheme.displayName} — ${selectedTheme.tagline}",
            style = MaterialTheme.typography.bodySmall,
            color = MistSilver
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 1. Theme Presets with live color swatch indicators
        Text(
            text = "CONSOLE THEME",
            style = MaterialTheme.typography.labelMedium,
            color = CloudMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppThemePreset.entries.forEach { preset ->
                val preview = glassStyleFor(preset, selectedShape, panelOpacity)
                val isSelected = preset == selectedTheme
                Surface(
                    onClick = { onSelectTheme(preset) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 42.dp)
                        .testTag("theme_preset_${preset.name.lowercase()}"),
                    shape = style.chipShape(),
                    color = if (isSelected) {
                        preview.primaryAccent.copy(alpha = 0.24f)
                    } else {
                        preview.panelBaseColor.copy(alpha = 0.72f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.6.dp else 1.dp,
                        color = if (isSelected) preview.primaryAccent else preview.borderSubtle
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(preview.primaryAccent)
                                .border(1.dp, FrostWhite.copy(alpha = 0.7f), CircleShape)
                        )
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) FrostWhite else MistSilver,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 14.dp))

        // 2. Panel Shape Selector with miniature visual shape icons
        Text(
            text = "PANEL SHAPE",
            style = MaterialTheme.typography.labelMedium,
            color = CloudMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PanelShapeStyle.entries.forEach { shapeOption ->
                val isSelected = shapeOption == selectedShape
                val previewShape = when (shapeOption) {
                    PanelShapeStyle.CUT_CORNER -> CutCornerShape(6.dp)
                    PanelShapeStyle.SHARP -> RoundedCornerShape(1.dp)
                    PanelShapeStyle.ROUNDED -> RoundedCornerShape(8.dp)
                    PanelShapeStyle.SOFT_PILL -> RoundedCornerShape(14.dp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 58.dp)
                        .clip(style.chipShape())
                        .background(
                            if (isSelected) style.primaryAccent.copy(alpha = 0.24f)
                            else style.panelBaseColor.copy(alpha = 0.55f)
                        )
                        .border(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) style.primaryAccent else style.borderSubtle,
                            shape = style.chipShape()
                        )
                        .clickable { onSelectShape(shapeOption) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("panel_shape_${shapeOption.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(16.dp)
                            .clip(previewShape)
                            .background(style.primaryAccent.copy(alpha = if (isSelected) 0.42f else 0.16f))
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) style.primaryAccent else MistSilver,
                                shape = previewShape
                            )
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = shapeOption.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) FrostWhite else MistSilver,
                        maxLines = 1
                    )
                }
            }
        }

        HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 14.dp))

        // 3. Panel Transparency Slider + Quick Presets
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PANEL TRANSPARENCY",
                style = MaterialTheme.typography.labelMedium,
                color = CloudMuted
            )
            Text(
                text = "$transparencyPct% Clear • ${(panelOpacity * 100).roundToInt()}% Tint",
                style = MaterialTheme.typography.labelMedium,
                color = style.primaryAccent
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = panelOpacity,
            onValueChange = onOpacityChange,
            valueRange = 0.15f..0.92f,
            colors = SliderDefaults.colors(
                thumbColor = style.primaryAccent,
                activeTrackColor = style.primaryAccent,
                inactiveTrackColor = Color(0x44FFFFFF)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("panel_opacity_slider")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Window Clear" to 0.24f,
                "Balanced Glass" to 0.55f,
                "Smoked Deck" to 0.82f
            ).forEach { (label, targetOpacity) ->
                val isClose = kotlin.math.abs(panelOpacity - targetOpacity) < 0.08f
                GlassFilterChip(
                    label = label,
                    selected = isClose,
                    onClick = { onOpacityChange(targetOpacity) },
                    accentColor = style.primaryAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
