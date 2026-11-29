package com.example.system

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.AtmosphericTelemetry
import com.example.data.model.GeoMath
import com.example.data.model.NoaaRadioStation
import com.example.data.model.StormAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt

enum class RadioPlaybackMode {
    LIVE_NWR_STREAM,
    NWS_SYNTH_BRIEF
}

enum class RadioConnectionState {
    IDLE,
    CONNECTING,
    LIVE_STREAMING,
    SPEAKING_BRIEF,
    STREAM_UNAVAILABLE_FALLBACK
}

data class RadioPlayerState(
    val selectedStation: NoaaRadioStation = NoaaRadioDirectory.stations.first(),
    val mode: RadioPlaybackMode = RadioPlaybackMode.LIVE_NWR_STREAM,
    val connectionState: RadioConnectionState = RadioConnectionState.IDLE,
    val isPlaying: Boolean = false,
    val statusDetail: String = "Standby — Tuned to 162.400 MHz",
    val activeTranscript: String = ""
)

/**
 * Curated directory of public NOAA Weather Radio (NWR) All Hazards VHF stream relays
 * across major US storm corridors (Tornado Alley, Hurricane Coast, Midwest, Plains, West).
 */
object NoaaRadioDirectory {
    val stations: List<NoaaRadioStation> = listOf(
        NoaaRadioStation(
            callSign = "WXK85",
            city = "Oklahoma City / Norman",
            state = "OK",
            frequencyMhz = "162.400 MHz",
            streamUrl = "https://wxradio.org/OK-OklahomaCity-WXK85",
            lat = 35.4676,
            lon = -97.5164,
            corridorNote = "Tornado Alley / SPC Corridor"
        ),
        NoaaRadioStation(
            callSign = "KEC56",
            city = "Dallas / Fort Worth",
            state = "TX",
            frequencyMhz = "162.400 MHz",
            streamUrl = "https://wxradio.org/TX-Dallas-KEC56",
            lat = 32.7767,
            lon = -96.7970,
            corridorNote = "North Texas Supercell Belt"
        ),
        NoaaRadioStation(
            callSign = "KEC59",
            city = "Wichita",
            state = "KS",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/KS-Wichita-KEC59",
            lat = 37.6872,
            lon = -97.3301,
            corridorNote = "Central Plains Dryline"
        ),
        NoaaRadioStation(
            callSign = "KID77",
            city = "Kansas City",
            state = "MO",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/MO-KansasCity-KID77",
            lat = 39.0997,
            lon = -94.5786,
            corridorNote = "Midwest Squall Corridor"
        ),
        NoaaRadioStation(
            callSign = "KHB34",
            city = "Miami",
            state = "FL",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/FL-Miami-KHB34",
            lat = 25.7617,
            lon = -80.1918,
            corridorNote = "Atlantic Hurricane & Surge Zone"
        ),
        NoaaRadioStation(
            callSign = "KGG68",
            city = "Houston / Galveston",
            state = "TX",
            frequencyMhz = "162.400 MHz",
            streamUrl = "https://wxradio.org/TX-Houston-KGG68",
            lat = 29.7604,
            lon = -95.3698,
            corridorNote = "Gulf Coast Tropical & Flood"
        ),
        NoaaRadioStation(
            callSign = "KWO39",
            city = "Chicago",
            state = "IL",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/IL-Chicago-KWO39",
            lat = 41.8781,
            lon = -87.6298,
            corridorNote = "Great Lakes Derecho & Blizzard"
        ),
        NoaaRadioStation(
            callSign = "KWO35",
            city = "New York City",
            state = "NY",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/NY-NewYorkCity-KWO35",
            lat = 40.7128,
            lon = -74.0060,
            corridorNote = "Northeast Nor'easter & Coastal"
        ),
        NoaaRadioStation(
            callSign = "KEC76",
            city = "Denver / Boulder",
            state = "CO",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/CO-Denver-KEC76",
            lat = 39.7392,
            lon = -104.9903,
            corridorNote = "High Plains Hail & Front Range"
        ),
        NoaaRadioStation(
            callSign = "KHB60",
            city = "Seattle / Puget Sound",
            state = "WA",
            frequencyMhz = "162.550 MHz",
            streamUrl = "https://wxradio.org/WA-Seattle-KHB60",
            lat = 47.6062,
            lon = -122.3321,
            corridorNote = "Pacific Northwest Atmospheric River"
        )
    )

    fun nearestStation(lat: Double, lon: Double): NoaaRadioStation {
        return stations.minByOrNull { GeoMath.distanceMiles(lat, lon, it.lat, it.lon) }
            ?: stations.first()
    }
}

/**
 * Built-in NOAA Weather Radio player combining Media3 ExoPlayer live VHF relay streaming
 * with an automatic / on-demand NWS Synthesized Voice Broadcast (Android TTS) so users
 * always have uninterrupted severe weather audio even offline or if a volunteer relay drops.
 */
class NoaaRadioPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(RadioPlayerState())
    val state: StateFlow<RadioPlayerState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingTtsScript: String? = null
    private var lastTelemetrySnapshot: AtmosphericTelemetry? = null
    private var lastLocalAlerts: List<StormAlert> = emptyList()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(0.96f)
                tts?.setPitch(0.92f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isPlaying = true,
                            connectionState = RadioConnectionState.SPEAKING_BRIEF
                        )
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            connectionState = RadioConnectionState.IDLE,
                            statusDetail = "NWS Voice Broadcast complete — Tap Play to repeat"
                        )
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.value = _state.value.copy(
                            isPlaying = false,
                            connectionState = RadioConnectionState.IDLE,
                            statusDetail = "Voice broadcast interrupted"
                        )
                    }
                })
                ttsReady = true
                pendingTtsScript?.let { script ->
                    pendingTtsScript = null
                    speakScript(script)
                }
            }
        }
    }

    private fun getOrCreateExoPlayer(): ExoPlayer {
        return exoPlayer ?: ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    val station = _state.value.selectedStation
                    when (playbackState) {
                        Player.STATE_BUFFERING -> {
                            _state.value = _state.value.copy(
                                connectionState = RadioConnectionState.CONNECTING,
                                statusDetail = "Tuning ${station.callSign} (${station.frequencyMhz})..."
                            )
                        }
                        Player.STATE_READY -> {
                            if (playWhenReady) {
                                _state.value = _state.value.copy(
                                    isPlaying = true,
                                    connectionState = RadioConnectionState.LIVE_STREAMING,
                                    statusDetail = "ON AIR • ${station.callSign} ${station.frequencyMhz} Live NWR"
                                )
                            }
                        }
                        Player.STATE_ENDED -> {
                            _state.value = _state.value.copy(
                                isPlaying = false,
                                connectionState = RadioConnectionState.IDLE,
                                statusDetail = "Stream ended — Tap Play to reconnect"
                            )
                        }
                        else -> Unit
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    // Volunteer relay unreachable or offline -> seamlessly switch to live NWS Voice Broadcast!
                    val station = _state.value.selectedStation
                    _state.value = _state.value.copy(
                        connectionState = RadioConnectionState.STREAM_UNAVAILABLE_FALLBACK,
                        statusDetail = "${station.callSign} relay offline — Broadcasting live NWS Voice Brief"
                    )
                    playSynthesizedBrief(lastTelemetrySnapshot, lastLocalAlerts)
                }
            })
            exoPlayer = this
        }
    }

    fun updateLiveContext(telemetry: AtmosphericTelemetry?, localAlerts: List<StormAlert>) {
        lastTelemetrySnapshot = telemetry
        lastLocalAlerts = localAlerts
    }

    fun selectStation(station: NoaaRadioStation, autoPlay: Boolean = false) {
        val wasPlaying = _state.value.isPlaying
        stop()
        _state.value = _state.value.copy(
            selectedStation = station,
            statusDetail = "Tuned to ${station.callSign} • ${station.frequencyMhz} (${station.city}, ${station.state})"
        )
        if (autoPlay || wasPlaying) {
            play(lastTelemetrySnapshot, lastLocalAlerts)
        }
    }

    fun setMode(mode: RadioPlaybackMode) {
        val wasPlaying = _state.value.isPlaying
        stop()
        _state.value = _state.value.copy(
            mode = mode,
            statusDetail = if (mode == RadioPlaybackMode.LIVE_NWR_STREAM) {
                "Live NWR VHF Stream ready — ${_state.value.selectedStation.callSign}"
            } else {
                "NWS Live Synthesized Voice Brief ready (Offline capable)"
            }
        )
        if (wasPlaying) {
            play(lastTelemetrySnapshot, lastLocalAlerts)
        }
    }

    fun togglePlayback(telemetry: AtmosphericTelemetry?, localAlerts: List<StormAlert>) {
        updateLiveContext(telemetry, localAlerts)
        if (_state.value.isPlaying || _state.value.connectionState == RadioConnectionState.CONNECTING) {
            stop()
        } else {
            play(telemetry, localAlerts)
        }
    }

    fun play(telemetry: AtmosphericTelemetry?, localAlerts: List<StormAlert>) {
        updateLiveContext(telemetry, localAlerts)
        if (_state.value.mode == RadioPlaybackMode.NWS_SYNTH_BRIEF) {
            playSynthesizedBrief(telemetry, localAlerts)
            return
        }
        tts?.stop()
        val station = _state.value.selectedStation
        _state.value = _state.value.copy(
            isPlaying = true,
            connectionState = RadioConnectionState.CONNECTING,
            statusDetail = "Connecting to ${station.callSign} (${station.frequencyMhz})..."
        )
        runCatching {
            val player = getOrCreateExoPlayer()
            player.stop()
            player.clearMediaItems()
            player.setMediaItem(MediaItem.fromUri(station.streamUrl))
            player.prepare()
            player.playWhenReady = true
        }.onFailure {
            playSynthesizedBrief(telemetry, localAlerts)
        }
    }

    fun playSynthesizedBrief(telemetry: AtmosphericTelemetry?, localAlerts: List<StormAlert>) {
        exoPlayer?.stop()
        val station = _state.value.selectedStation
        val script = buildNwsBroadcastScript(station, telemetry, localAlerts)
        _state.value = _state.value.copy(
            isPlaying = true,
            connectionState = RadioConnectionState.SPEAKING_BRIEF,
            statusDetail = "NWS Voice Broadcast • ${station.callSign} (${station.frequencyMhz})",
            activeTranscript = script
        )
        if (ttsReady) {
            speakScript(script)
        } else {
            pendingTtsScript = script
        }
    }

    private fun speakScript(script: String) {
        tts?.speak(script, TextToSpeech.QUEUE_FLUSH, null, "nwr_brief_${System.currentTimeMillis()}")
    }

    fun stop() {
        exoPlayer?.stop()
        tts?.stop()
        val station = _state.value.selectedStation
        _state.value = _state.value.copy(
            isPlaying = false,
            connectionState = RadioConnectionState.IDLE,
            statusDetail = "Standby — ${station.callSign} ${station.frequencyMhz}"
        )
    }

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun buildNwsBroadcastScript(
        station: NoaaRadioStation,
        telemetry: AtmosphericTelemetry?,
        localAlerts: List<StormAlert>
    ): String = buildString {
        append("This is NOAA Weather Radio All Hazards station ${station.callSign}, operating on a frequency of ${station.frequencyMhz} for ${station.city}, ${station.state}. ")
        if (localAlerts.isNotEmpty()) {
            append("Attention. There are ${localAlerts.size} active National Weather Service alerts in your monitoring sector. ")
            localAlerts.take(2).forEach { alert ->
                append("${alert.severity.label} alert: ${alert.event}. ")
                if (alert.headline.isNotBlank()) {
                    append("${alert.headline}. ")
                }
                if (alert.instruction.isNotBlank()) {
                    append("Safety instruction: ${alert.instruction.take(180)}. ")
                }
            }
        } else {
            append("There are currently no severe weather warnings in effect for your immediate sector. ")
        }
        if (telemetry != null) {
            val compass = GeoMath.degreesToCompass(telemetry.windDirectionDeg)
            append("Current atmospheric observation for ${telemetry.locationName}, radar site ${telemetry.radarStation}: ")
            append("${telemetry.conditionLabel}. Temperature ${telemetry.tempF.roundToInt()} degrees Fahrenheit. ")
            append("Dew point ${telemetry.dewPointF.roundToInt()} degrees. Relative humidity ${telemetry.humidityPct} percent. ")
            append("Wind from the $compass at ${telemetry.windMph.roundToInt()} miles per hour, gusting to ${telemetry.windGustMph.roundToInt()}. ")
            append("Barometric pressure ${String.format(Locale.US, "%.1f", telemetry.pressureHpa)} hectopascals. ")
            append("Convective available potential energy is ${telemetry.capeJkg.roundToInt()} joules per kilogram. ")
        }
        append("End of NOAA Weather Radio transmission.")
    }
}
