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
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AlertSeverity
import com.example.data.model.AppThemePreset
import com.example.data.model.CitySearchResult
import com.example.data.model.GeoMath
import com.example.data.model.PanelShapeStyle
import com.example.data.model.StormAlert
import com.example.ui.StrmchsrUiState
import com.example.ui.components.AppearanceCustomizerPane
import com.example.ui.components.GlassPane
import com.example.ui.components.SeverityBadge
import com.example.ui.components.TelemetryMetricTile
import com.example.ui.components.WeatherFormatters
import com.example.ui.components.phenomenonColor
import com.example.ui.components.severityColor
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.IceBlue
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MesocycloneViolet
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import com.example.ui.theme.TornadoCrimson
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    state: StrmchsrUiState,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onOpenRadar: () -> Unit,
    onOpenStormCells: () -> Unit,
    onOpenRadio: () -> Unit,
    onToggleRadioPlayback: () -> Unit,
    onInspectAlertOnRadar: (StormAlert) -> Unit,
    onDismissBanner: () -> Unit,
    onSelectTheme: (AppThemePreset) -> Unit,
    onSelectPanelShape: (PanelShapeStyle) -> Unit,
    onPanelOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var stylePanelExpanded by remember { mutableStateOf(false) }
    val tel = state.telemetry
    val useMetric = state.preferences.useMetric
    val style = LocalGlassStyle.current
    val primaryAccent = style.primaryAccent

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Sector Command Bar (Location, Radar ID, Style, Search, GPS, Refresh)
            item {
                GlassPane(
                    accentColor = primaryAccent,
                    cornerRadius = 20.dp,
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(primaryAccent.copy(alpha = 0.18f))
                                .border(1.dp, primaryAccent.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tel.locationName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.preferences.offlineModeOnly || tel.isFromCache) {
                                    Icon(
                                        imageVector = Icons.Default.CloudOff,
                                        contentDescription = "Offline cached telemetry",
                                        tint = SupercellAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (state.preferences.useGpsLocation) "GPS • last saved: ${state.preferences.savedLocationName}" else "HOME • ${state.preferences.savedLocationName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryAccent
                            )
                            Text(
                                text = "NEXRAD ${tel.radarStation} • ${String.format(Locale.US, "%.2f°, %.2f°", tel.latitude, tel.longitude)} • ${WeatherFormatters.formatEpochTime(tel.updatedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CloudMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = {
                                stylePanelExpanded = !stylePanelExpanded
                                if (stylePanelExpanded) searchExpanded = false
                            },
                            modifier = Modifier.testTag("toggle_quick_style_button")
                        ) {
                            Icon(
                                imageVector = if (stylePanelExpanded) Icons.Default.Close else Icons.Default.Palette,
                                contentDescription = "Customize theme, panel shape and transparency",
                                tint = if (stylePanelExpanded) primaryAccent else FrostWhite
                            )
                        }

                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (searchExpanded) stylePanelExpanded = false
                            },
                            modifier = Modifier.testTag("toggle_city_search_button")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "Set fixed home location",
                                tint = FrostWhite
                            )
                        }

                        IconButton(
                            onClick = onRequestLocation,
                            modifier = Modifier.testTag("gps_locate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = stringResource(R.string.cd_locate_me),
                                tint = primaryAccent
                            )
                        }

                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("refresh_telemetry_button")
                        ) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = primaryAccent,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_telemetry),
                                    tint = FrostWhite
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = searchExpanded) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            OutlinedTextField(
                                value = state.citySearchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        "Search home city (e.g. Seymour)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CloudMuted
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("city_search_input"),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DopplerCyan,
                                    unfocusedBorderColor = GlassBorderSubtle,
                                    focusedTextColor = FrostWhite,
                                    unfocusedTextColor = FrostWhite,
                                    cursorColor = DopplerCyan
                                )
                            )
                            if (state.isSearchingCity) {
                                Text("Searching cities...", color = MistSilver)
                            } else if (state.citySearchQuery.trim().length >= 2 && state.citySearchResults.isEmpty()) {
                                Text("No matching cities yet. Try the city name only.", color = MistSilver)
                            }
                            if (state.citySearchResults.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                state.citySearchResults.take(5).forEach { city ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onSelectCity(city)
                                                searchExpanded = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = DopplerCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Set home: ${city.displayTitle}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FrostWhite,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Inline Live Appearance Studio (when Palette icon toggled on Dashboard)
            if (stylePanelExpanded) {
                item {
                    AppearanceCustomizerPane(
                        selectedTheme = state.preferences.themePreset,
                        selectedShape = state.preferences.panelShape,
                        panelOpacity = state.preferences.panelOpacity,
                        onSelectTheme = onSelectTheme,
                        onSelectShape = onSelectPanelShape,
                        onOpacityChange = onPanelOpacityChange,
                        title = "LIVE WINDOW THEME & PANEL STUDIO"
                    )
                }
            }

            // Optional Status Banner
            if (state.statusBanner != null) {
                item {
                    GlassPane(
                        accentColor = SupercellAmber,
                        cornerRadius = 16.dp,
                        contentPadding = 12.dp,
                        onClick = onDismissBanner
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.bodyMedium,
                                color = FrostWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss notice",
                                tint = MistSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 2. Hero Atmospheric Glass Window Readout (Leaves sky breathing through!)
            item {
                GlassPane(
                    accentColor = if (state.localAlerts.any { it.severity == AlertSeverity.EXTREME }) TornadoCrimson else primaryAccent,
                    elevated = false,
                    cornerRadius = 26.dp,
                    contentPadding = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STRMCHSR LIVE WINDOW",
                                style = MaterialTheme.typography.labelMedium,
                                color = primaryAccent
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = WeatherFormatters.formatTemp(tel.tempF, useMetric),
                                style = MaterialTheme.typography.displayLarge,
                                color = FrostWhite
                            )
                            Text(
                                text = tel.conditionLabel,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MistSilver
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Feels like ${WeatherFormatters.formatTemp(tel.feelsLikeF, useMetric)} • Dew Pt ${WeatherFormatters.formatTemp(tel.dewPointF, useMetric)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CloudMuted
                            )
                        }

                        // Compact Storm Threat Status Dial
                        val threatColor = when {
                            state.localAlerts.any { it.severity == AlertSeverity.EXTREME } -> TornadoCrimson
                            state.localAlerts.any { it.severity == AlertSeverity.SEVERE } -> SupercellAmber
                            tel.capeJkg >= 1800.0 -> SupercellAmber
                            else -> HailEmerald
                        }
                        val threatLabel = when {
                            state.localAlerts.any { it.severity == AlertSeverity.EXTREME } -> "EXTREME"
                            state.localAlerts.any { it.severity == AlertSeverity.SEVERE } -> "SEVERE"
                            tel.capeJkg >= 1800.0 -> "UNSTABLE"
                            else -> "MONITOR"
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(style.chipShape())
                                    .background(threatColor.copy(alpha = 0.2f))
                                    .border(style.borderWidth, threatColor.copy(alpha = 0.8f), style.chipShape())
                                    .clickable(onClick = onOpenStormCells)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("threat_status_pill")
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = threatLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FrostWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${state.localAlerts.size} LOCAL / ${state.allAlerts.size} US",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = threatColor
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .clip(style.chipShape())
                                    .background(primaryAccent.copy(alpha = 0.18f))
                                    .border(style.borderWidth, primaryAccent.copy(alpha = 0.65f), style.chipShape())
                                    .clickable(onClick = onOpenRadar)
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                    .testTag("hero_open_radar_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Radar,
                                    contentDescription = null,
                                    tint = primaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "LIVE RADAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FrostWhite
                                )
                            }
                        }
                    }
                }
            }

            // 3. Active Local Emergency Alert Glass Pane (when local NWS warnings exist)
            if (state.localAlerts.isNotEmpty()) {
                item {
                    val primary = state.localAlerts.first()
                    val alertColor = severityColor(primary.severity)
                    GlassPane(
                        accentColor = alertColor,
                        elevated = true,
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp,
                        onClick = { onInspectAlertOnRadar(primary) },
                        modifier = Modifier.testTag("local_emergency_alert_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Active severe weather alert",
                                    tint = alertColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = primary.event,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            SeverityBadge(severity = primary.severity)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = primary.headline.ifBlank { primary.areaDesc },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSilver,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (primary.instruction.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = primary.instruction,
                                style = MaterialTheme.typography.bodySmall,
                                color = alertColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap to intercept on Doppler Radar • ${state.localAlerts.size} alert(s) in vicinity",
                            style = MaterialTheme.typography.labelSmall,
                            color = CloudMuted
                        )
                    }
                }
            }

            // 4. Quick NOAA Weather Radio Mini Glass Deck
            item {
                val radio = state.radioState
                GlassPane(
                    accentColor = if (radio.isPlaying) HailEmerald else primaryAccent,
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                    onClick = onOpenRadio,
                    modifier = Modifier.testTag("dashboard_radio_deck")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radio,
                            contentDescription = null,
                            tint = if (radio.isPlaying) HailEmerald else primaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NOAA WEATHER RADIO • ${radio.selectedStation.callSign} (${radio.selectedStation.frequencyMhz})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (radio.isPlaying) HailEmerald else primaryAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = radio.statusDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onToggleRadioPlayback,
                            modifier = Modifier.testTag("dashboard_radio_toggle")
                        ) {
                            Icon(
                                imageVector = if (radio.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.cd_radio_play_pause),
                                tint = FrostWhite
                            )
                        }
                    }
                }
            }

            // 5. Storm Chaser 6-Pane Atmospheric Telemetry Matrix
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryMetricTile(
                            label = "Barometer",
                            value = WeatherFormatters.formatPressure(tel.pressureHpa, useMetric),
                            subtitle = WeatherFormatters.formatPressureDelta(tel.pressureDeltaHpa, useMetric),
                            icon = Icons.Default.Compress,
                            accentColor = if (tel.pressureDeltaHpa <= -2.0) TornadoCrimson else primaryAccent,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            label = "CAPE Energy",
                            value = "${tel.capeJkg.roundToInt()} J/kg",
                            subtitle = WeatherFormatters.capeCategory(tel.capeJkg),
                            icon = Icons.Default.Bolt,
                            accentColor = when {
                                tel.capeJkg >= 2500 -> TornadoCrimson
                                tel.capeJkg >= 1000 -> SupercellAmber
                                else -> HailEmerald
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryMetricTile(
                            label = "Wind & Gusts",
                            value = "${WeatherFormatters.formatWind(tel.windMph, useMetric)} ${GeoMath.degreesToCompass(tel.windDirectionDeg)}",
                            subtitle = "Gusts ${WeatherFormatters.formatWind(tel.windGustMph, useMetric)}",
                            icon = Icons.Default.Air,
                            accentColor = if (tel.windGustMph >= 45) SupercellAmber else DopplerCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            label = "Moisture",
                            value = "${tel.humidityPct}% RH",
                            subtitle = "Dew Pt ${WeatherFormatters.formatTemp(tel.dewPointF, useMetric)}",
                            icon = Icons.Default.WaterDrop,
                            accentColor = IceBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TelemetryMetricTile(
                            label = "Visibility",
                            value = WeatherFormatters.formatVisibility(tel.visibilityMiles, useMetric),
                            subtitle = "Cloud Deck ${tel.cloudCoverPct}%",
                            icon = Icons.Default.Visibility,
                            accentColor = MistSilver,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryMetricTile(
                            label = "Active Cells",
                            value = "${state.allAlerts.size} US",
                            subtitle = "${state.allAlerts.count { it.severity.rank >= AlertSeverity.SEVERE.rank }} Severe+",
                            icon = Icons.Default.Cloud,
                            accentColor = MesocycloneViolet,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenStormCells
                        )
                    }
                }
            }

            // 6. Hourly Atmospheric Timeline Glass Pane
            if (tel.hourly.isNotEmpty()) {
                item {
                    GlassPane(
                        accentColor = DopplerCyan,
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp
                    ) {
                        Text(
                            text = "HOURLY CONVECTIVE TIMELINE",
                            style = MaterialTheme.typography.labelLarge,
                            color = DopplerCyan
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(tel.hourly) { pt ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0x55091523))
                                        .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = pt.displayHour,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MistSilver
                                    )
                                    Text(
                                        text = WeatherFormatters.formatTempShort(pt.tempF, useMetric),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = FrostWhite
                                    )
                                    Text(
                                        text = "${pt.precipProbPct}% rain",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pt.precipProbPct >= 50) DopplerCyan else CloudMuted
                                    )
                                    Text(
                                        text = if (pt.capeJkg >= 500) "${pt.capeJkg.roundToInt()} CAPE" else WeatherFormatters.formatWind(pt.windMph, useMetric),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pt.capeJkg >= 1000) SupercellAmber else CloudMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. 5-Day Outlook Glass Pane (Everyday Usability)
            if (tel.daily.isNotEmpty()) {
                item {
                    GlassPane(
                        accentColor = IceBlue,
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp
                    ) {
                        Text(
                            text = "5-DAY ATMOSPHERIC OUTLOOK",
                            style = MaterialTheme.typography.labelLarge,
                            color = IceBlue
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        tel.daily.forEachIndexed { index, day ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = GlassDivider,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FrostWhite,
                                    modifier = Modifier.width(64.dp)
                                )
                                Text(
                                    text = GeoMath.wmoCodeToLabel(day.weatherCode),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MistSilver,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${day.precipProbMaxPct}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (day.precipProbMaxPct >= 45) DopplerCyan else CloudMuted,
                                    modifier = Modifier.width(42.dp)
                                )
                                Text(
                                    text = "${WeatherFormatters.formatTempShort(day.tempMinF, useMetric)} / ${WeatherFormatters.formatTempShort(day.tempMaxF, useMetric)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = FrostWhite
                                )
                            }
                        }
                    }
                }
            }

            // 8. Nearest Tracked Severe Storm Cells Preview
            if (state.allAlerts.isNotEmpty()) {
                item {
                    GlassPane(
                        accentColor = SupercellAmber,
                        cornerRadius = 22.dp,
                        contentPadding = 16.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ACTIVE SEVERE CELLS (NOAA/NWS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = SupercellAmber
                            )
                            Text(
                                text = "VIEW ALL",
                                style = MaterialTheme.typography.labelMedium,
                                color = DopplerCyan,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenStormCells)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        state.allAlerts.take(3).forEachIndexed { idx, alert ->
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = GlassDivider,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onInspectAlertOnRadar(alert) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(phenomenonColor(alert.phenomenon))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = alert.event,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FrostWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = alert.areaDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CloudMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                alert.distanceMiles?.let { dist ->
                                    Text(
                                        text = "${WeatherFormatters.formatDistance(dist, useMetric)} ${alert.bearingCompass ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MistSilver
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
