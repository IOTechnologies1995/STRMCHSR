package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cyclone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flood
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tornado
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StormAlert
import com.example.data.model.StormPhenomenon
import com.example.ui.StrmchsrUiState
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassPane
import com.example.ui.components.SeverityBadge
import com.example.ui.components.WeatherFormatters
import com.example.ui.components.phenomenonColor
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber

@Composable
fun StormTrackerScreen(
    state: StrmchsrUiState,
    onSelectFilter: (StormPhenomenon?) -> Unit,
    onTogglePinnedOnly: () -> Unit,
    onTogglePinAlert: (StormAlert) -> Unit,
    onLocateOnRadar: (StormAlert) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cells = state.filteredStormCells
    val useMetric = state.preferences.useMetric

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Pane
            item {
                GlassPane(
                    accentColor = SupercellAmber,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STORM CELL TRACKER",
                                style = MaterialTheme.typography.labelLarge,
                                color = SupercellAmber
                            )
                            Text(
                                text = "${cells.size} Active NOAA/NWS Cells",
                                style = MaterialTheme.typography.headlineMedium,
                                color = FrostWhite
                            )
                            Text(
                                text = "Tracking Tornadoes, Supercells, Hurricanes, Flash Floods & High Wind",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSilver
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("tracker_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_telemetry),
                                tint = FrostWhite
                            )
                        }
                    }
                }
            }

            // Phenomenon Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        GlassFilterChip(
                            label = "All (${state.allAlerts.size})",
                            selected = state.selectedPhenomenonFilter == null && !state.showPinnedOnly,
                            onClick = {
                                if (state.showPinnedOnly) onTogglePinnedOnly()
                                onSelectFilter(null)
                            },
                            accentColor = DopplerCyan,
                            modifier = Modifier.testTag("filter_all_cells")
                        )
                    }
                    item {
                        GlassFilterChip(
                            label = "Pinned",
                            selected = state.showPinnedOnly,
                            onClick = onTogglePinnedOnly,
                            accentColor = SupercellAmber,
                            leadingIcon = Icons.Default.Bookmark,
                            modifier = Modifier.testTag("filter_pinned_cells")
                        )
                    }
                    val categories = listOf(
                        StormPhenomenon.TORNADO,
                        StormPhenomenon.THUNDERSTORM,
                        StormPhenomenon.HURRICANE,
                        StormPhenomenon.FLASH_FLOOD,
                        StormPhenomenon.WIND_HAIL,
                        StormPhenomenon.WINTER_STORM
                    )
                    items(categories) { phenom ->
                        val count = state.allAlerts.count { it.phenomenon == phenom }
                        GlassFilterChip(
                            label = "${phenom.shortLabel} ($count)",
                            selected = state.selectedPhenomenonFilter == phenom,
                            onClick = {
                                onSelectFilter(if (state.selectedPhenomenonFilter == phenom) null else phenom)
                            },
                            accentColor = phenomenonColor(phenom),
                            leadingIcon = phenomenonIcon(phenom),
                            modifier = Modifier.testTag("filter_${phenom.name.lowercase()}")
                        )
                    }
                }
            }

            // Empty State
            if (cells.isEmpty()) {
                item {
                    GlassPane(
                        accentColor = HailEmerald,
                        cornerRadius = 22.dp,
                        contentPadding = 24.dp
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = HailEmerald,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Atmosphere Clear for This Filter",
                                style = MaterialTheme.typography.titleLarge,
                                color = FrostWhite
                            )
                            Text(
                                text = "No active NOAA/NWS warnings match your selected storm category right now. Background alert monitoring remains armed.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSilver
                            )
                        }
                    }
                }
            } else {
                items(cells, key = { it.id }) { alert ->
                    StormCellCard(
                        alert = alert,
                        useMetric = useMetric,
                        onTogglePin = { onTogglePinAlert(alert) },
                        onLocateOnRadar = { onLocateOnRadar(alert) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StormCellCard(
    alert: StormAlert,
    useMetric: Boolean,
    onTogglePin: () -> Unit,
    onLocateOnRadar: () -> Unit
) {
    var expanded by remember(alert.id) { mutableStateOf(alert.isLocal) }
    val accent = phenomenonColor(alert.phenomenon)

    GlassPane(
        accentColor = accent,
        elevated = alert.isLocal || alert.isPinned,
        cornerRadius = 20.dp,
        contentPadding = 16.dp,
        onClick = { expanded = !expanded },
        modifier = Modifier.testTag("storm_cell_card_${alert.phenomenon.shortLabel.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.2f))
                    .border(1.dp, accent.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = phenomenonIcon(alert.phenomenon),
                    contentDescription = alert.phenomenon.displayName,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SeverityBadge(severity = alert.severity)
                    if (alert.isLocal) {
                        Text(
                            text = "IN VICINITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = alert.event,
                    style = MaterialTheme.typography.titleLarge,
                    color = FrostWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val distText = alert.distanceMiles?.let {
                    "${WeatherFormatters.formatDistance(it, useMetric)} ${alert.bearingCompass ?: ""} • "
                } ?: ""
                Text(
                    text = "$distText${alert.areaDesc}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("pin_cell_button")
            ) {
                Icon(
                    imageVector = if (alert.isPinned) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = stringResource(R.string.cd_pin_storm_cell),
                    tint = if (alert.isPinned) SupercellAmber else MistSilver
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Collapse details" else "Expand details",
                tint = CloudMuted
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                if (alert.headline.isNotBlank()) {
                    Text(
                        text = alert.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FrostWhite,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (alert.instruction.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "SAFETY ACTION: ${alert.instruction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FrostWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (alert.description.isNotBlank()) {
                    Text(
                        text = alert.description.take(420),
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSilver
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${alert.senderName} • ${alert.urgency}/${alert.certainty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CloudMuted,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onLocateOnRadar,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent.copy(alpha = 0.25f),
                            contentColor = FrostWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("locate_cell_on_radar")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Track Radar", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

private fun phenomenonIcon(phenomenon: StormPhenomenon): ImageVector = when (phenomenon) {
    StormPhenomenon.TORNADO -> Icons.Default.Tornado
    StormPhenomenon.THUNDERSTORM -> Icons.Default.Thunderstorm
    StormPhenomenon.HURRICANE -> Icons.Default.Cyclone
    StormPhenomenon.FLASH_FLOOD -> Icons.Default.Flood
    StormPhenomenon.WIND_HAIL -> Icons.Default.Air
    StormPhenomenon.WINTER_STORM -> Icons.Default.AcUnit
    StormPhenomenon.OTHER -> Icons.Default.Warning
}
