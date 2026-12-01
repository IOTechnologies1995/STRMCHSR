package com.example.data.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class StormPhenomenon(
    val displayName: String,
    val shortLabel: String
) {
    TORNADO("Tornado", "TOR"),
    THUNDERSTORM("Thunderstorm & Supercell", "SVR"),
    HURRICANE("Hurricane & Tropical", "HUR"),
    FLASH_FLOOD("Flash Flood", "FFW"),
    WIND_HAIL("Severe Wind & Hail", "WND"),
    WINTER_STORM("Winter & Ice Storm", "WTR"),
    OTHER("Weather Advisory", "ADV");

    companion object {
        fun fromEventName(event: String): StormPhenomenon {
            val lower = event.lowercase()
            return when {
                "tornado" in lower || "funnel" in lower -> TORNADO
                "hurricane" in lower || "tropical" in lower || "typhoon" in lower || "storm surge" in lower -> HURRICANE
                "thunderstorm" in lower || "squall" in lower || "lightning" in lower || "supercell" in lower -> THUNDERSTORM
                "flood" in lower -> FLASH_FLOOD
                "wind" in lower || "hail" in lower || "dust" in lower || "gale" in lower -> WIND_HAIL
                "winter" in lower || "blizzard" in lower || "snow" in lower || "ice" in lower || "freeze" in lower || "avalanche" in lower -> WINTER_STORM
                else -> OTHER
            }
        }
    }
}

enum class AlertSeverity(val rank: Int, val label: String) {
    EXTREME(4, "EXTREME"),
    SEVERE(3, "SEVERE"),
    MODERATE(2, "MODERATE"),
    MINOR(1, "ADVISORY");

    companion object {
        fun fromNws(raw: String?): AlertSeverity = when (raw?.lowercase()) {
            "extreme" -> EXTREME
            "severe" -> SEVERE
            "moderate" -> MODERATE
            else -> MINOR
        }
    }
}

enum class AtmosphericSkyState {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    OVERCAST_FOG,
    RAIN_SQUALL,
    SEVERE_THUNDERSTORM,
    TORNADO_SUPERCELL,
    HURRICANE_CYCLONE,
    SNOW_BLIZZARD
}

enum class RadarOverlayLayer(val label: String, val subtitle: String) {
    NEXRAD_NOAA("NOAA NEXRAD", "IEM / NWS Base Reflectivity"),
    RAINVIEWER_DOPPLER("Doppler Loop", "Animated Global Precipitation"),
    GOES_SATELLITE("GOES-East IR", "NOAA Geostationary Infrared"),
    RAINVIEWER_SATELLITE("Global IR Sat", "Animated Cloud Top Infrared")
}

enum class HapticIntensity(val label: String, val multiplier: Float) {
    SUBTLE("Subtle", 0.55f),
    TACTILE("Tactile", 0.85f),
    STORM_ALERT("Storm Pulse", 1.0f)
}

enum class AppThemePreset(
    val displayName: String,
    val tagline: String
) {
    WINDOWS_AERO("Aero", "Windows Aero glossy sky-glass reflection panes"),
    Y2K_CHROME("Y2K", "Millennium liquid chrome, cyber-cyan & neon bevels"),
    RETRO_CRT("Retro Radar CRT", "Classic phosphor green NEXRAD console"),
    FIELD_CHASER("Field Chaser", "Rugged amber & gunmetal cockpit gauges"),
    CLASSIC_BROADCAST("Classic '90s", "Warm cobalt & gold weather broadcast"),
    NIGHT_VISION("Night Intercept", "Dark-adapted crimson night chase deck"),
    STORM_GLASS("Storm Glass", "Sleek translucent cyan glass panes")
}

enum class PanelShapeStyle(
    val displayName: String
) {
    CUT_CORNER("Chamfered"),
    SHARP("Sharp Box"),
    ROUNDED("Rounded"),
    SOFT_PILL("Deep Curve")
}

enum class NotificationEventType(
    val displayName: String,
    val description: String
) {
    TORNADO("Tornado", "Tornado warnings, watches & funnel alerts"),
    THUNDERSTORM("Thunderstorm", "Severe thunderstorm cells & squall lines"),
    LIGHTNING("Lightning Strikes", "Active lightning & high-CAPE convective strikes"),
    HURRICANE("Hurricane", "Hurricanes, tropical storms & storm surge"),
    RAIN("Rain", "Active rainfall, heavy downpours & flood alerts"),
    HIGH_WIND("High Wind Speed", "High wind warnings or gusts 35+ mph"),
    EXTREME_HEAT("Extreme Heat Advisory", "Heat advisories or heat index 100°F+")
}

enum class AlertToneOption(
    val displayName: String,
    val subtitle: String,
    val rawResName: String
) {
    NOAA_SAME("NOAA SAME Tone", "Classic NWR dual-frequency attention burst", "tone_noaa_same"),
    TORNADO_SIREN("Civil Siren Sweep", "Rising & falling outdoor tornado siren", "tone_tornado_siren"),
    DOPPLER_PING("Doppler Radar Ping", "Precision dual-tone sonar sweep ping", "tone_doppler_ping"),
    THUNDER_CHIME("Storm Bell Chime", "Deep resonant atmospheric harmonic bell", "tone_thunder_chime"),
    MESO_ALARM("Mesocyclone Pulse", "Urgent 3-burst intercept cockpit klaxon", "tone_meso_alarm"),
    AERO_GLASS("Aero Crystal Chime", "Shimmering glossy glass chord arpeggio", "tone_aero_glass"),
    Y2K_SYNTH("Y2K Cyber Beep", "Retro millennium FM-synth alert chime", "tone_y2k_synth"),
    BAROMETER_DROP("Barometric Drop", "Descending atmospheric pressure sweep", "tone_barometer_drop"),
    LIGHTNING_CRACK("Electric Arc Triad", "High-energy staccato lightning warning", "tone_lightning_crack"),
    RADIO_SQUELCH("VHF Radio Squelch", "Spotter radio two-way roger tone", "tone_radio_squelch")
}

data class GeoPoint(val lat: Double, val lon: Double)

data class HourlyForecastPoint(
    val isoTime: String,
    val displayHour: String,
    val tempF: Double,
    val precipProbPct: Int,
    val windMph: Double,
    val weatherCode: Int,
    val capeJkg: Double
)

data class DailyForecastPoint(
    val dateIso: String,
    val dayLabel: String,
    val tempMaxF: Double,
    val tempMinF: Double,
    val precipProbMaxPct: Int,
    val windMaxMph: Double,
    val weatherCode: Int
)

data class AtmosphericTelemetry(
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val radarStation: String = "KTLX",
    val forecastOffice: String = "OUN",
    val tempF: Double = 68.0,
    val feelsLikeF: Double = 68.0,
    val dewPointF: Double = 56.0,
    val humidityPct: Int = 62,
    val pressureHpa: Double = 1011.2,
    val pressureDeltaHpa: Double = -0.8,
    val windMph: Double = 14.0,
    val windGustMph: Double = 23.0,
    val windDirectionDeg: Int = 195,
    val capeJkg: Double = 850.0,
    val visibilityMiles: Double = 10.0,
    val cloudCoverPct: Int = 45,
    val precipMm: Double = 0.0,
    val weatherCode: Int = 2,
    val isDay: Boolean = true,
    val conditionLabel: String = "Partly Cloudy",
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isFromCache: Boolean = false,
    val hourly: List<HourlyForecastPoint> = emptyList(),
    val daily: List<DailyForecastPoint> = emptyList()
)

data class StormAlert(
    val id: String,
    val event: String,
    val phenomenon: StormPhenomenon,
    val severity: AlertSeverity,
    val urgency: String,
    val certainty: String,
    val headline: String,
    val description: String,
    val instruction: String,
    val areaDesc: String,
    val senderName: String,
    val sentIso: String,
    val expiresIso: String,
    val centroidLat: Double?,
    val centroidLon: Double?,
    val polygon: List<GeoPoint> = emptyList(),
    val distanceMiles: Double? = null,
    val bearingCompass: String? = null,
    val isLocal: Boolean = false,
    val isPinned: Boolean = false
)

data class RadarFrame(
    val timestampSec: Long,
    val tileUrlTemplate: String,
    val isNowcast: Boolean = false,
    val isSatellite: Boolean = false
)

data class NoaaRadioStation(
    val callSign: String,
    val city: String,
    val state: String,
    val frequencyMhz: String,
    val streamUrl: String,
    val lat: Double,
    val lon: Double,
    val corridorNote: String
)

data class OfflineRegionSummary(
    val id: String,
    val name: String,
    val centerLat: Double,
    val centerLon: Double,
    val minZoom: Int,
    val maxZoom: Int,
    val tileCount: Int,
    val sizeBytes: Long,
    val downloadedAtMillis: Long,
    val includesRadar: Boolean,
    val includesSatellite: Boolean
)

data class CitySearchResult(
    val name: String,
    val admin1: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    val displayTitle: String
        get() = listOfNotNull(name, admin1, country).distinct().joinToString(", ")
}

data class UserPreferences(
    val trackedPhenomena: Set<StormPhenomenon> = setOf(
        StormPhenomenon.TORNADO,
        StormPhenomenon.THUNDERSTORM,
        StormPhenomenon.HURRICANE,
        StormPhenomenon.FLASH_FLOOD,
        StormPhenomenon.WIND_HAIL,
        StormPhenomenon.WINTER_STORM
    ),
    val minAlertSeverity: AlertSeverity = AlertSeverity.SEVERE,
    val alertRadiusMiles: Int = 100,
    val useMetric: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.STORM_ALERT,
    val backgroundAlertsEnabled: Boolean = true,
    val offlineModeOnly: Boolean = false,
    val savedLat: Double = 35.2226,
    val savedLon: Double = -97.4395,
    val savedLocationName: String = "Norman, OK",
    val useGpsLocation: Boolean = false,
    val preferredRadarLayer: RadarOverlayLayer = RadarOverlayLayer.NEXRAD_NOAA,
    val themePreset: AppThemePreset = AppThemePreset.FIELD_CHASER,
    val panelShape: PanelShapeStyle = PanelShapeStyle.CUT_CORNER,
    val panelOpacity: Float = 0.58f,
    val enabledNotificationEvents: Set<NotificationEventType> = setOf(
        NotificationEventType.TORNADO,
        NotificationEventType.THUNDERSTORM,
        NotificationEventType.LIGHTNING,
        NotificationEventType.HURRICANE,
        NotificationEventType.HIGH_WIND,
        NotificationEventType.EXTREME_HEAT
    ),
    val selectedAlertTone: AlertToneOption = AlertToneOption.NOAA_SAME
)

object GeoMath {
    private const val EARTH_RADIUS_MILES = 3958.8

    fun distanceMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_MILES * atan2(sqrt(a), sqrt(1 - a))
    }

    fun bearingCompass(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return dirs[((deg + 22.5) / 45.0).toInt() % 8]
    }

    fun degreesToCompass(deg: Int): String {
        val dirs = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val normalized = ((deg % 360) + 360) % 360
        return dirs[((normalized + 11.25) / 22.5).toInt() % 16]
    }

    fun wmoCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast Deck"
        45, 48 -> "Dense Fog"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61 -> "Light Rain"
        63 -> "Moderate Rain"
        65 -> "Heavy Rain Squall"
        66, 67 -> "Freezing Rain"
        71, 73 -> "Snowfall"
        75, 77 -> "Heavy Snow"
        80, 81 -> "Rain Showers"
        82 -> "Violent Rain Squall"
        85, 86 -> "Snow Squall"
        95 -> "Thunderstorm"
        96 -> "Thunderstorm w/ Hail"
        99 -> "Severe Supercell Hail"
        else -> "Atmospheric"
    }

    fun resolveSkyState(
        telemetry: AtmosphericTelemetry,
        localAlerts: List<StormAlert>
    ): AtmosphericSkyState {
        if (localAlerts.any { it.phenomenon == StormPhenomenon.TORNADO }) {
            return AtmosphericSkyState.TORNADO_SUPERCELL
        }
        if (localAlerts.any { it.phenomenon == StormPhenomenon.HURRICANE }) {
            return AtmosphericSkyState.HURRICANE_CYCLONE
        }
        if (localAlerts.any { it.phenomenon == StormPhenomenon.THUNDERSTORM && it.severity.rank >= AlertSeverity.SEVERE.rank }) {
            return AtmosphericSkyState.SEVERE_THUNDERSTORM
        }
        return when (telemetry.weatherCode) {
            95, 96, 99 -> AtmosphericSkyState.SEVERE_THUNDERSTORM
            71, 73, 75, 77, 85, 86 -> AtmosphericSkyState.SNOW_BLIZZARD
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> AtmosphericSkyState.RAIN_SQUALL
            45, 48, 3 -> AtmosphericSkyState.OVERCAST_FOG
            1, 2 -> if (telemetry.isDay) AtmosphericSkyState.PARTLY_CLOUDY else AtmosphericSkyState.CLEAR_NIGHT
            else -> if (telemetry.isDay) AtmosphericSkyState.CLEAR_DAY else AtmosphericSkyState.CLEAR_NIGHT
        }
    }
}
