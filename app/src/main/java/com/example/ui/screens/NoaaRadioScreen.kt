package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GeoMath
import com.example.data.model.NoaaRadioStation
import com.example.system.NoaaRadioDirectory
import com.example.system.RadioConnectionState
import com.example.system.RadioPlaybackMode
import com.example.ui.StrmchsrUiState
import com.example.ui.components.GlassFilterChip
import com.example.ui.components.GlassPane
import com.example.ui.components.WeatherFormatters
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HailEmerald
import com.example.ui.theme.MistSilver
import com.example.ui.theme.SupercellAmber
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun NoaaRadioScreen(
    state: StrmchsrUiState,
    onTogglePlayback: () -> Unit,
    onSelectStation: (NoaaRadioStation) -> Unit,
    onSelectMode: (RadioPlaybackMode) -> Unit,
    onAutoTuneNearest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val radio = state.radioState
    val tel = state.telemetry
    val useMetric = state.preferences.useMetric

    val sortedStations = remember(tel.latitude, tel.longitude) {
        NoaaRadioDirectory.stations.sortedBy {
            GeoMath.distanceMiles(tel.latitude, tel.longitude, it.lat, it.lon)
        }
    }

    val isLive = radio.isPlaying
    val accentColor = when (radio.connectionState) {
        RadioConnectionState.LIVE_STREAMING, RadioConnectionState.SPEAKING_BRIEF -> HailEmerald
        RadioConnectionState.CONNECTING -> SupercellAmber
        else -> DopplerCyan
    }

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
            // 1. Main NOAA Weather Radio VHF Glass Receiver Console
            item {
                GlassPane(
                    accentColor = accentColor,
                    elevated = true,
                    cornerRadius = 24.dp,
                    contentPadding = 20.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NOAA WEATHER RADIO • ALL HAZARDS",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor
                            )
                            Text(
                                text = radio.selectedStation.frequencyMhz,
                                style = MaterialTheme.typography.displayMedium,
                                color = FrostWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${radio.selectedStation.callSign} • ${radio.selectedStation.city}, ${radio.selectedStation.state}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MistSilver
                            )
                        }

                        IconButton(
                            onClick = onTogglePlayback,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f))
                                .border(2.dp, accentColor, CircleShape)
                                .testTag("radio_main_play_stop_button")
                        ) {
                            Icon(
                                imageVector = if (isLive) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = stringResource(R.string.cd_radio_play_pause),
                                tint = FrostWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live RF Signal Spectrum Visualizer
                    RfSpectrumVisualizer(
                        active = isLive,
                        color = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = radio.statusDetail,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLive) HailEmerald else MistSilver
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Mode Switcher: Live VHF NWR Stream vs NWS Synthesized Voice Brief
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassFilterChip(
                            label = "Live NWR Stream",
                            selected = radio.mode == RadioPlaybackMode.LIVE_NWR_STREAM,
                            onClick = { onSelectMode(RadioPlaybackMode.LIVE_NWR_STREAM) },
                            accentColor = DopplerCyan,
                            leadingIcon = Icons.Default.Radio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("radio_mode_live_stream")
                        )
                        GlassFilterChip(
                            label = "NWS Voice Brief",
                            selected = radio.mode == RadioPlaybackMode.NWS_SYNTH_BRIEF,
                            onClick = { onSelectMode(RadioPlaybackMode.NWS_SYNTH_BRIEF) },
                            accentColor = HailEmerald,
                            leadingIcon = Icons.Default.RecordVoiceOver,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("radio_mode_voice_brief")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onAutoTuneNearest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("radio_autotune_nearest_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DopplerCyan.copy(alpha = 0.2f),
                            contentColor = FrostWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = DopplerCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Auto-Tune Nearest Station (${tel.locationName})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Active Voice Transcript Pane (shown when NWS Voice Brief is active)
            if (radio.activeTranscript.isNotBlank() && radio.connectionState == RadioConnectionState.SPEAKING_BRIEF) {
                item {
                    GlassPane(
                        accentColor = HailEmerald,
                        cornerRadius = 18.dp,
                        contentPadding = 14.dp
                    ) {
                        Text(
                            text = "LIVE BROADCAST TRANSCRIPT",
                            style = MaterialTheme.typography.labelMedium,
                            color = HailEmerald
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = radio.activeTranscript,
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSilver
                        )
                    }
                }
            }

            // 2. NWR Station Directory Header
            item {
                Text(
                    text = "STORM CORRIDOR NWR TRANSMITTERS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MistSilver,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(sortedStations, key = { it.callSign }) { station ->
                val isSelected = station.callSign == radio.selectedStation.callSign
                val dist = GeoMath.distanceMiles(tel.latitude, tel.longitude, station.lat, station.lon)
                GlassPane(
                    accentColor = if (isSelected) accentColor else DopplerCyan,
                    elevated = isSelected,
                    cornerRadius = 18.dp,
                    contentPadding = 14.dp,
                    onClick = { onSelectStation(station) },
                    modifier = Modifier.testTag("radio_station_${station.callSign.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background((if (isSelected) accentColor else DopplerCyan).copy(alpha = 0.2f))
                                .border(1.dp, (if (isSelected) accentColor else DopplerCyan).copy(alpha = 0.7f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected && isLive) Icons.Default.GraphicEq else Icons.Default.Radio,
                                contentDescription = null,
                                tint = if (isSelected) accentColor else DopplerCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = station.callSign,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FrostWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = station.frequencyMhz,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DopplerCyan
                                )
                            }
                            Text(
                                text = "${station.city}, ${station.state}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = station.corridorNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = CloudMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = WeatherFormatters.formatDistance(dist, useMetric),
                            style = MaterialTheme.typography.labelSmall,
                            color = MistSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RfSpectrumVisualizer(
    active: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "rf_spectrum")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rf_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 30
        val gap = 6f
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / barCount
            val wave = if (active) {
                val env = sin(norm * Math.PI).toFloat()
                val mod = abs(sin(phase + i * 0.55f) * 0.65f + sin(phase * 1.7f - i * 0.35f) * 0.35f)
                (0.18f + env * mod * 0.82f).coerceIn(0.14f, 1f)
            } else {
                0.12f
            }
            val barH = size.height * wave
            val left = i * (barWidth + gap)
            drawRoundRect(
                color = color.copy(alpha = if (active) 0.45f + wave * 0.55f else 0.25f),
                topLeft = Offset(left, centerY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
