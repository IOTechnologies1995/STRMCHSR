package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.OfflineTileManager
import com.example.data.model.RadarOverlayLayer
import com.example.data.model.StormAlert
import com.example.ui.StrmchsrUiState
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassPane
import com.example.ui.components.InteractiveRadarMapCanvas
import com.example.ui.components.SeverityBadge
import com.example.ui.components.WeatherFormatters
import com.example.ui.components.severityColor
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.MesocycloneViolet
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import com.example.ui.theme.TornadoCrimson
import java.util.Locale

@Composable
fun RadarScreen(
    state: StrmchsrUiState,
    tileManager: OfflineTileManager,
    onSelectLayer: (RadarOverlayLayer) -> Unit,
    onToggleLoop: () -> Unit,
    onSelectFrameIndex: (Int) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onTogglePolygons: () -> Unit,
    onViewportChanged: (Double, Double, Int) -> Unit,
    onCenterOnUser: () -> Unit,
    onSelectAlert: (StormAlert?) -> Unit,
    onDownloadOfflineRegion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val frames = state.activeFramesForLayer
    val currentFrame = frames.getOrNull(state.activeFrameIndex)
    val useMetric = state.preferences.useMetric

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Full-bleed Interactive Multi-Layer Radar & Satellite Map
        InteractiveRadarMapCanvas(
            centerLat = state.radarCenterLat,
            centerLon = state.radarCenterLon,
            zoom = state.radarZoom,
            userLat = state.telemetry.latitude,
            userLon = state.telemetry.longitude,
            activeLayer = state.activeRadarLayer,
            activeFrame = currentFrame,
            overlayOpacity = state.radarOverlayOpacity,
            showStormPolygons = state.showStormPolygonsOnRadar,
            offlineOnly = state.preferences.offlineModeOnly,
            alerts = state.allAlerts,
            selectedAlert = state.selectedRadarAlert,
            tileManager = tileManager,
            onViewportChanged = onViewportChanged,
            onAlertTapped = onSelectAlert,
            modifier = Modifier
                .fillMaxSize()
                .testTag("interactive_radar_map")
        )

        // 2. Top Floating Glass Layer Switcher & Telemetry HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassPane(
                accentColor = DopplerCyan,
                elevated = true,
                cornerRadius = 18.dp,
                contentPadding = 10.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${state.activeRadarLayer.label.uppercase()} • ${state.telemetry.radarStation}",
                            style = MaterialTheme.typography.labelLarge,
                            color = DopplerCyan
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.2f°, %.2f°", state.radarCenterLat, state.radarCenterLon)} • Z${state.radarZoom}" +
                                if (state.preferences.offlineModeOnly) " • OFFLINE CACHE" else " • DATA MAY BE DELAYED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                    // dBZ / Reflectivity Micro Legend
                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            modifier = Modifier
                                .width(104.dp)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF22C55E),
                                            Color(0xFFEAB308),
                                            Color(0xFFF97316),
                                            Color(0xFFEF4444),
                                            Color(0xFFC026D3)
                                        )
                                    )
                                )
                        )
                        Text(
                            text = "20  40  55  70 dBZ",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudMuted
                        )
                    }
                }
            }

            Text("© OpenStreetMap contributors, © CARTO • Radar: Iowa Environmental Mesonet", style = MaterialTheme.typography.labelSmall, color = MistSilver)
            Text("Experimental radar • Verify severe weather with official NWS alerts", style = MaterialTheme.typography.labelSmall, color = MistSilver)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(RadarOverlayLayer.entries.filter { it == RadarOverlayLayer.NEXRAD_NOAA || it == RadarOverlayLayer.GOES_SATELLITE }) { layer ->
                    val isSat = layer == RadarOverlayLayer.GOES_SATELLITE || layer == RadarOverlayLayer.RAINVIEWER_SATELLITE
                    GlassFilterChip(
                        label = layer.label,
                        selected = state.activeRadarLayer == layer,
                        onClick = { onSelectLayer(layer) },
                        accentColor = if (isSat) MesocycloneViolet else DopplerCyan,
                        leadingIcon = if (isSat) Icons.Default.SatelliteAlt else Icons.Default.Layers,
                        modifier = Modifier.testTag("radar_layer_${layer.name.lowercase()}")
                    )
                }
                item {
                    GlassFilterChip(
                        label = if (state.showStormPolygonsOnRadar) "Polygons ON" else "Polygons OFF",
                        selected = state.showStormPolygonsOnRadar,
                        onClick = onTogglePolygons,
                        accentColor = SupercellAmber,
                        leadingIcon = Icons.Default.Warning,
                        modifier = Modifier.testTag("radar_toggle_polygons")
                    )
                }
            }

            AnimatedVisibility(visible = state.isDownloadingOfflineRegion) {
                GlassPane(
                    accentColor = HailEmerald,
                    elevated = true,
                    cornerRadius = 14.dp,
                    contentPadding = 10.dp
                ) {
                    Text(
                        text = "Caching Offline Base Map + NEXRAD + GOES Satellite (${(state.offlineDownloadProgress * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { state.offlineDownloadProgress },
                        modifier = Modifier.fillMaxWidth(),
                        color = HailEmerald,
                        trackColor = Color(0x44FFFFFF)
                    )
                }
            }
        }

        // 3. Right-Edge Tactical Glass Zoom, GPS & Offline Download Stack
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadarCircleGlassButton(
                icon = Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_zoom_in),
                onClick = { onViewportChanged(state.radarCenterLat, state.radarCenterLon, state.radarZoom + 1) },
                testTag = "radar_zoom_in"
            )
            RadarCircleGlassButton(
                icon = Icons.Default.Remove,
                contentDescription = stringResource(R.string.cd_zoom_out),
                onClick = { onViewportChanged(state.radarCenterLat, state.radarCenterLon, state.radarZoom - 1) },
                testTag = "radar_zoom_out"
            )
            RadarCircleGlassButton(
                icon = Icons.Default.MyLocation,
                contentDescription = stringResource(R.string.cd_locate_me),
                tint = DopplerCyan,
                onClick = onCenterOnUser,
                testTag = "radar_center_user"
            )
            RadarCircleGlassButton(
                icon = if (state.preferences.offlineModeOnly) Icons.Default.CloudOff else Icons.Default.CloudDownload,
                contentDescription = stringResource(R.string.cd_download_offline),
                tint = HailEmerald,
                onClick = onDownloadOfflineRegion,
                testTag = "radar_download_offline"
            )
        }

        // 4. Bottom Floating Glass Controls (Selected Alert Popup + Radar Loop Scrubber)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val picked = state.selectedRadarAlert
            AnimatedVisibility(visible = picked != null) {
                if (picked != null) {
                    val color = severityColor(picked.severity)
                    GlassPane(
                        accentColor = color,
                        elevated = true,
                        cornerRadius = 18.dp,
                        contentPadding = 12.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SeverityBadge(severity = picked.severity)
                                    picked.distanceMiles?.let { dist ->
                                        Text(
                                            text = "${WeatherFormatters.formatDistance(dist, useMetric)} ${picked.bearingCompass ?: ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MistSilver
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = picked.event,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FrostWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = picked.headline.ifBlank { picked.areaDesc },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistSilver,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onSelectAlert(null) }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close storm cell info",
                                    tint = MistSilver
                                )
                            }
                        }
                    }
                }
            }

            // Radar Playback Scrubber + Overlay Opacity Pane
            GlassPane(
                accentColor = DopplerCyan,
                elevated = true,
                cornerRadius = 20.dp,
                contentPadding = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onToggleLoop,
                        enabled = frames.size > 1,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DopplerCyan.copy(alpha = 0.22f))
                            .border(1.dp, DopplerCyan.copy(alpha = 0.8f), CircleShape)
                            .testTag("radar_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (state.isRadarLoopPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_radar_play_pause),
                            tint = FrostWhite
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when {
                                    currentFrame != null -> {
                                        val tag = "ARCHIVE TIME"
                                        "$tag • ${WeatherFormatters.formatRadarTimestamp(currentFrame.timestampSec)}"
                                    }
                                    state.activeRadarLayer == RadarOverlayLayer.GOES_SATELLITE -> "GOES-EAST IR • SNAPSHOT ONLY"
                                    else -> "NOAA NEXRAD • HISTORY UNAVAILABLE"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = FrostWhite
                            )
                            Text(
                                text = "${(state.radarOverlayOpacity * 100).toInt()}% OPACITY",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudMuted
                            )
                        }

                        if (frames.size > 1) {
                            Slider(
                                value = state.activeFrameIndex.toFloat(),
                                onValueChange = { onSelectFrameIndex(it.toInt()) },
                                valueRange = 0f..(frames.lastIndex).toFloat(),
                                steps = (frames.size - 2).coerceAtLeast(0),
                                colors = SliderDefaults.colors(
                                    thumbColor = DopplerCyan,
                                    activeTrackColor = DopplerCyan,
                                    inactiveTrackColor = Color(0x44FFFFFF)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            )
                        } else {
                            Slider(
                                value = state.radarOverlayOpacity,
                                onValueChange = onOpacityChange,
                                valueRange = 0.2f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = DopplerCyan,
                                    activeTrackColor = DopplerCyan,
                                    inactiveTrackColor = Color(0x44FFFFFF)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RadarCircleGlassButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    tint: Color = FrostWhite
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xC00B1726))
            .border(1.dp, GlassBorderSubtle, CircleShape)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
    }
}
