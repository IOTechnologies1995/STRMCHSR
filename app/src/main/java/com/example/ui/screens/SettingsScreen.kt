package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertSeverity
import com.example.data.model.AppThemePreset
import com.example.data.model.HapticIntensity
import com.example.data.model.PanelShapeStyle
import com.example.data.model.StormPhenomenon
import com.example.ui.StrmchsrUiState
import com.example.ui.components.AppearanceCustomizerPane
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassPane
import com.example.ui.components.WeatherFormatters
import com.example.ui.components.phenomenonColor
import com.example.ui.components.severityColor
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassDivider
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MesocycloneViolet
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import com.example.ui.theme.TornadoCrimson

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: StrmchsrUiState,
    onTogglePhenomenon: (StormPhenomenon) -> Unit,
    onSelectMinSeverity: (AlertSeverity) -> Unit,
    onSelectRadius: (Int) -> Unit,
    onSetUseMetric: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSelectHapticIntensity: (HapticIntensity) -> Unit,
    onTestTornadoHaptic: () -> Unit,
    onTestBarometricHaptic: () -> Unit,
    onSetBackgroundAlerts: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSendTestEmergencyAlert: () -> Unit,
    onSetOfflineModeOnly: (Boolean) -> Unit,
    onDownloadOfflineRegion: () -> Unit,
    onDeleteOfflineRegion: (String) -> Unit,
    onClearOfflineCache: () -> Unit,
    onSelectTheme: (AppThemePreset) -> Unit,
    onSelectPanelShape: (PanelShapeStyle) -> Unit,
    onPanelOpacityChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val style = LocalGlassStyle.current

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
            // Header
            item {
                GlassPane(
                    accentColor = style.primaryAccent,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "STRMCHSR CONFIGURATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = style.primaryAccent
                    )
                    Text(
                        text = "Themes, Alerts & Offline Cache",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FrostWhite
                    )
                    Text(
                        text = "Dial in your cockpit theme, panel shape, glass transparency, tracked storms, haptics, and offline radar sectors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSilver
                    )
                }
            }

            // 0. Theme, Panel Shape & Transparency Customizer
            item {
                AppearanceCustomizerPane(
                    selectedTheme = prefs.themePreset,
                    selectedShape = prefs.panelShape,
                    panelOpacity = prefs.panelOpacity,
                    onSelectTheme = onSelectTheme,
                    onSelectShape = onSelectPanelShape,
                    onOpacityChange = onPanelOpacityChange
                )
            }

            // 1. Tracked Weather Events & Alert Triggers
            item {
                GlassPane(
                    accentColor = SupercellAmber,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "TRACKED WEATHER EVENTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = SupercellAmber
                    )
                    Text(
                        text = "Select which storm systems trigger emergency alerts in your monitoring area:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistSilver
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val trackable = listOf(
                        StormPhenomenon.TORNADO,
                        StormPhenomenon.THUNDERSTORM,
                        StormPhenomenon.HURRICANE,
                        StormPhenomenon.FLASH_FLOOD,
                        StormPhenomenon.WIND_HAIL,
                        StormPhenomenon.WINTER_STORM
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        trackable.forEach { phenom ->
                            val selected = phenom in prefs.trackedPhenomena
                            GlassFilterChip(
                                label = phenom.displayName,
                                selected = selected,
                                onClick = { onTogglePhenomenon(phenom) },
                                accentColor = phenomenonColor(phenom),
                                modifier = Modifier.testTag("toggle_track_${phenom.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 14.dp))

                    Text(
                        text = "MINIMUM SEVERITY THRESHOLD",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlertSeverity.entries.forEach { sev ->
                            GlassFilterChip(
                                label = sev.label,
                                selected = prefs.minAlertSeverity == sev,
                                onClick = { onSelectMinSeverity(sev) },
                                accentColor = severityColor(sev),
                                modifier = Modifier.testTag("severity_${sev.name.lowercase()}")
                            )
                        }
                    }

                    HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 14.dp))

                    Text(
                        text = "VICINITY ALERT RADIUS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MistSilver
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25, 50, 100, 250).forEach { miles ->
                            GlassFilterChip(
                                label = "${miles} mi",
                                selected = prefs.alertRadiusMiles == miles,
                                onClick = { onSelectRadius(miles) },
                                accentColor = DopplerCyan,
                                modifier = Modifier.testTag("radius_${miles}_mi")
                            )
                        }
                    }
                }
            }

            // 2. Automated Push Notifications
            item {
                GlassPane(
                    accentColor = TornadoCrimson,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "EMERGENCY PUSH NOTIFICATIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TornadoCrimson
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Automated Background Alert Poller",
                        subtitle = "Checks NOAA/NWS every 15 min for severe weather in your sector",
                        checked = prefs.backgroundAlertsEnabled,
                        onCheckedChange = onSetBackgroundAlerts,
                        testTag = "switch_background_alerts"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!state.hasNotificationPermission) {
                        Button(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("grant_notification_permission_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TornadoCrimson,
                                contentColor = FrostWhite
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enable Emergency Alert Permission")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = onSendTestEmergencyAlert,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_test_emergency_alert_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = TornadoCrimson,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Test Emergency Alert", color = FrostWhite)
                    }
                }
            }

            // 3. Atmospheric Haptic Feedback
            item {
                GlassPane(
                    accentColor = MesocycloneViolet,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "HAPTIC TELEMETRY FEEDBACK",
                        style = MaterialTheme.typography.labelLarge,
                        color = MesocycloneViolet
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Critical Atmospheric Haptics",
                        subtitle = "Tactile waveforms for tornado alerts, barometric drops, and radar locks",
                        checked = prefs.hapticsEnabled,
                        onCheckedChange = onSetHapticsEnabled,
                        testTag = "switch_haptics"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HapticIntensity.entries.forEach { intensity ->
                            GlassFilterChip(
                                label = intensity.label,
                                selected = prefs.hapticIntensity == intensity,
                                onClick = { onSelectHapticIntensity(intensity) },
                                accentColor = MesocycloneViolet,
                                modifier = Modifier.testTag("haptic_${intensity.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTestTornadoHaptic,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_tornado_haptic_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, tint = TornadoCrimson, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tornado Pulse", color = FrostWhite, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onTestBarometricHaptic,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_barometric_haptic_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, tint = DopplerCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pressure Drop", color = FrostWhite, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 4. Offline Mapping & Satellite Cache Manager
            item {
                GlassPane(
                    accentColor = HailEmerald,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "OFFLINE MAPPING & SATELLITE CACHE",
                        style = MaterialTheme.typography.labelLarge,
                        color = HailEmerald
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Offline-First Mode",
                        subtitle = "Serve radar maps, GOES IR satellite & telemetry strictly from local device cache",
                        checked = prefs.offlineModeOnly,
                        onCheckedChange = onSetOfflineModeOnly,
                        testTag = "switch_offline_mode"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Stored Cache: ${WeatherFormatters.formatBytes(state.offlineCacheBytes)} • ${state.offlineRegions.size} region(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = HailEmerald
                    )
                    if (state.isDownloadingOfflineRegion) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { state.offlineDownloadProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = HailEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onDownloadOfflineRegion,
                            enabled = !state.isDownloadingOfflineRegion,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HailEmerald.copy(alpha = 0.24f),
                                contentColor = FrostWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_download_offline_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = HailEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cache Sector", style = MaterialTheme.typography.labelLarge)
                        }
                        if (state.offlineCacheBytes > 0L) {
                            OutlinedButton(
                                onClick = onClearOfflineCache,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("clear_offline_cache_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = TornadoCrimson, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear", color = FrostWhite)
                            }
                        }
                    }

                    if (state.offlineRegions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        state.offlineRegions.forEach { region ->
                            HorizontalDivider(color = GlassDivider, modifier = Modifier.padding(vertical = 6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = region.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = FrostWhite
                                    )
                                    Text(
                                        text = "${region.tileCount} tiles • ${WeatherFormatters.formatBytes(region.sizeBytes)} • Base + NEXRAD + GOES",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CloudMuted
                                    )
                                }
                                IconButton(onClick = { onDeleteOfflineRegion(region.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete offline region",
                                        tint = MistSilver
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Measurement Units
            item {
                GlassPane(
                    accentColor = DopplerCyan,
                    cornerRadius = 22.dp,
                    contentPadding = 16.dp
                ) {
                    Text(
                        text = "TELEMETRY UNITS",
                        style = MaterialTheme.typography.labelLarge,
                        color = DopplerCyan
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Metric Units (°C, km/h, hPa, km)",
                        subtitle = if (prefs.useMetric) "Currently Metric" else "Currently Imperial (°F, mph, inHg, mi)",
                        checked = prefs.useMetric,
                        onCheckedChange = onSetUseMetric,
                        testTag = "switch_metric_units"
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = CloudMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = FrostWhite,
                checkedTrackColor = DopplerCyan.copy(alpha = 0.7f),
                uncheckedThumbColor = MistSilver,
                uncheckedTrackColor = Color(0x551E293B)
            )
        )
    }
}
