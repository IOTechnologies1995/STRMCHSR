package com.example.data

import com.example.data.local.CachedAlertEntity
import com.example.data.local.CachedTelemetryEntity
import com.example.data.local.OfflineRegionEntity
import com.example.data.local.OfflineTileManager
import com.example.data.local.StrmchsrDao
import com.example.data.model.AlertSeverity
import com.example.data.model.AtmosphericTelemetry
import com.example.data.model.CitySearchResult
import com.example.data.model.DailyForecastPoint
import com.example.data.model.GeoMath
import com.example.data.model.GeoPoint
import com.example.data.model.HourlyForecastPoint
import com.example.data.model.NotificationEventType
import com.example.data.model.OfflineRegionSummary
import com.example.data.model.RadarFrame
import com.example.data.model.StormAlert
import com.example.data.model.StormPhenomenon
import com.example.data.model.UserPreferences
import com.example.data.remote.WeatherNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

data class RadarLoopBundle(
    val dopplerFrames: List<RadarFrame>,
    val satelliteFrames: List<RadarFrame>
)

data class TelemetryRefreshResult(
    val telemetry: AtmosphericTelemetry,
    val alerts: List<StormAlert>,
    val newlyDetectedSevereAlerts: List<StormAlert>,
    val triggeredTelemetryEvents: List<Pair<NotificationEventType, String>> = emptyList(),
    val rapidPressureDropDetected: Boolean,
    val radarBundle: RadarLoopBundle?
)

class WeatherRepository(
    private val dao: StrmchsrDao,
    val tileManager: OfflineTileManager
) {

    fun observeCachedTelemetry(): Flow<AtmosphericTelemetry?> =
        dao.observeTelemetry().map { it?.toDomain() }

    fun observeCachedAlerts(userLat: Double, userLon: Double): Flow<List<StormAlert>> =
        dao.observeAlerts().map { list ->
            list.map { it.toDomain(userLat, userLon) }
        }

    fun observeOfflineRegions(): Flow<List<OfflineRegionSummary>> =
        dao.observeOfflineRegions().map { list ->
            list.map {
                OfflineRegionSummary(
                    id = it.id,
                    name = it.name,
                    centerLat = it.centerLat,
                    centerLon = it.centerLon,
                    minZoom = it.minZoom,
                    maxZoom = it.maxZoom,
                    tileCount = it.tileCount,
                    sizeBytes = it.sizeBytes,
                    downloadedAtMillis = it.downloadedAtMillis,
                    includesRadar = it.includesRadar,
                    includesSatellite = it.includesSatellite
                )
            }
        }

    suspend fun setAlertPinned(alertId: String, pinned: Boolean) {
        dao.setAlertPinned(alertId, pinned)
    }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        runCatching {
            val resp = WeatherNetworkClient.geocoding.searchCity(query.trim())
            resp.results.orEmpty().mapNotNull { item ->
                val name = item.name ?: return@mapNotNull null
                val lat = item.latitude ?: return@mapNotNull null
                val lon = item.longitude ?: return@mapNotNull null
                CitySearchResult(
                    name = name,
                    admin1 = item.admin1,
                    country = item.country,
                    latitude = lat,
                    longitude = lon
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun refreshAll(
        lat: Double,
        lon: Double,
        locationName: String,
        prefs: UserPreferences
    ): TelemetryRefreshResult = withContext(Dispatchers.IO) {
        val previousTelemetry = dao.getTelemetryOnce()
        val pinnedIds = dao.getPinnedAlertIds().toSet()
        val notifiedIds = dao.getNotifiedAlertIds().toSet()

        if (prefs.offlineModeOnly) {
            val cachedTel = previousTelemetry?.toDomain()?.copy(isFromCache = true)
                ?: AtmosphericTelemetry(locationName = locationName, latitude = lat, longitude = lon, isFromCache = true)
            val cachedAlerts = dao.getAllAlertsOnce().map { it.toDomain(lat, lon) }
            return@withContext TelemetryRefreshResult(
                telemetry = cachedTel,
                alerts = cachedAlerts,
                newlyDetectedSevereAlerts = emptyList(),
                rapidPressureDropDetected = false,
                radarBundle = null
            )
        }

        coroutineScope {
            val forecastDeferred = async {
                runCatching { WeatherNetworkClient.openMeteo.getForecast(lat, lon) }.getOrNull()
            }
            val nwsMetaDeferred = async {
                runCatching { fetchNwsStationMetadata(lat, lon) }.getOrNull()
            }
            val localAlertsDeferred = async {
                runCatching { fetchNwsLocalAlerts(lat, lon) }.getOrDefault(emptyList())
            }
            val nationalAlertsDeferred = async {
                runCatching { fetchNwsNationalSevereAlerts() }.getOrDefault(emptyList())
            }
            val rainViewerDeferred = async {
                runCatching { fetchRainViewerFrames() }.getOrNull()
            }

            val forecastResp = forecastDeferred.await()
            val nwsMeta = nwsMetaDeferred.await()
            val localAlertsRaw = localAlertsDeferred.await()
            val nationalAlertsRaw = nationalAlertsDeferred.await()
            val radarBundle = rainViewerDeferred.await()

            val telemetry = if (forecastResp != null) {
                buildTelemetry(
                    resp = forecastResp,
                    lat = lat,
                    lon = lon,
                    locationName = locationName,
                    radarStation = nwsMeta?.first ?: previousTelemetry?.radarStation ?: "NEXRAD",
                    forecastOffice = nwsMeta?.second ?: previousTelemetry?.forecastOffice ?: "NWS"
                ).also { dao.saveTelemetry(it.toEntity()) }
            } else {
                previousTelemetry?.toDomain()?.copy(isFromCache = true)
                    ?: AtmosphericTelemetry(
                        locationName = locationName,
                        latitude = lat,
                        longitude = lon,
                        isFromCache = true
                    )
            }

            val mergedById = LinkedHashMap<String, StormAlert>()
            localAlertsRaw.forEach { alert ->
                mergedById[alert.id] = enrichAlertGeo(alert.copy(isLocal = true), lat, lon, pinnedIds)
            }
            nationalAlertsRaw.forEach { alert ->
                if (!mergedById.containsKey(alert.id)) {
                    val enriched = enrichAlertGeo(alert, lat, lon, pinnedIds)
                    val withinRadius = enriched.distanceMiles != null && enriched.distanceMiles <= prefs.alertRadiusMiles
                    mergedById[alert.id] = enriched.copy(isLocal = withinRadius)
                }
            }

            val allAlerts = mergedById.values.sortedWith(
                compareByDescending<StormAlert> { it.isPinned }
                    .thenByDescending { it.isLocal }
                    .thenByDescending { it.severity.rank }
                    .thenBy { it.distanceMiles ?: Double.MAX_VALUE }
            )

            val now = System.currentTimeMillis()
            if (allAlerts.isNotEmpty()) {
                dao.upsertAlerts(allAlerts.map { it.toEntity(wasNotified = it.id in notifiedIds, now = now) })
                dao.pruneStaleUnpinnedAlerts(now - 2 * 60 * 60 * 1000L)
            }

            val qualifyingNewAlerts = allAlerts.filter { alert ->
                alert.isLocal &&
                    alert.id !in notifiedIds &&
                    alertMatchesEnabledNotifications(alert, prefs.enabledNotificationEvents) &&
                    alert.severity.rank >= prefs.minAlertSeverity.rank
            }

            qualifyingNewAlerts.forEach { dao.markAlertNotified(it.id) }

            val triggeredEvents = evaluateTelemetryEvents(telemetry, prefs.enabledNotificationEvents)

            val pressureDrop = previousTelemetry != null &&
                abs(telemetry.pressureHpa - previousTelemetry.pressureHpa) >= 2.0 &&
                telemetry.pressureHpa < previousTelemetry.pressureHpa

            TelemetryRefreshResult(
                telemetry = telemetry,
                alerts = if (allAlerts.isNotEmpty()) allAlerts else dao.getAllAlertsOnce().map { it.toDomain(lat, lon) },
                newlyDetectedSevereAlerts = qualifyingNewAlerts,
                triggeredTelemetryEvents = triggeredEvents,
                rapidPressureDropDetected = pressureDrop || telemetry.pressureDeltaHpa <= -2.5,
                radarBundle = radarBundle
            )
        }
    }

    private fun alertMatchesEnabledNotifications(
        alert: StormAlert,
        enabled: Set<NotificationEventType>
    ): Boolean {
        val lower = alert.event.lowercase()
        return when {
            alert.phenomenon == StormPhenomenon.TORNADO -> NotificationEventType.TORNADO in enabled
            alert.phenomenon == StormPhenomenon.HURRICANE -> NotificationEventType.HURRICANE in enabled
            alert.phenomenon == StormPhenomenon.THUNDERSTORM ->
                NotificationEventType.THUNDERSTORM in enabled || NotificationEventType.LIGHTNING in enabled
            alert.phenomenon == StormPhenomenon.FLASH_FLOOD || "rain" in lower ->
                NotificationEventType.RAIN in enabled
            alert.phenomenon == StormPhenomenon.WIND_HAIL || "wind" in lower ->
                NotificationEventType.HIGH_WIND in enabled
            "heat" in lower -> NotificationEventType.EXTREME_HEAT in enabled
            else -> false
        }
    }

    private fun evaluateTelemetryEvents(
        tel: AtmosphericTelemetry,
        enabled: Set<NotificationEventType>
    ): List<Pair<NotificationEventType, String>> {
        val triggered = mutableListOf<Pair<NotificationEventType, String>>()
        if (NotificationEventType.THUNDERSTORM in enabled && tel.weatherCode in listOf(95, 96, 99)) {
            triggered += NotificationEventType.THUNDERSTORM to "${tel.conditionLabel} detected overhead (CAPE ${tel.capeJkg.toInt()} J/kg)."
        }
        if (NotificationEventType.LIGHTNING in enabled && (tel.weatherCode in listOf(95, 96, 99) || tel.capeJkg >= 1800.0)) {
            triggered += NotificationEventType.LIGHTNING to "High lightning risk — convective CAPE at ${tel.capeJkg.toInt()} J/kg."
        }
        if (NotificationEventType.RAIN in enabled && (tel.precipMm >= 0.4 || tel.weatherCode in listOf(51, 53, 55, 61, 63, 65, 80, 81, 82))) {
            triggered += NotificationEventType.RAIN to "${tel.conditionLabel} active (${String.format(Locale.US, "%.1f", tel.precipMm)} mm/h)."
        }
        if (NotificationEventType.HIGH_WIND in enabled && (tel.windGustMph >= 35.0 || tel.windMph >= 25.0)) {
            triggered += NotificationEventType.HIGH_WIND to "Sustained ${tel.windMph.toInt()} mph with gusts to ${tel.windGustMph.toInt()} mph."
        }
        if (NotificationEventType.EXTREME_HEAT in enabled && (tel.feelsLikeF >= 100.0 || tel.tempF >= 100.0)) {
            triggered += NotificationEventType.EXTREME_HEAT to "Heat index reached ${tel.feelsLikeF.toInt()}°F — limit outdoor exposure."
        }
        return triggered
    }

    suspend fun refreshAlertsForBackground(
        lat: Double,
        lon: Double,
        prefs: UserPreferences
    ): List<StormAlert> = withContext(Dispatchers.IO) {
        val notifiedIds = dao.getNotifiedAlertIds().toSet()
        val pinnedIds = dao.getPinnedAlertIds().toSet()
        val localRaw = runCatching { fetchNwsLocalAlerts(lat, lon) }.getOrDefault(emptyList())
        val enriched = localRaw.map { enrichAlertGeo(it.copy(isLocal = true), lat, lon, pinnedIds) }
        val now = System.currentTimeMillis()
        if (enriched.isNotEmpty()) {
            dao.upsertAlerts(enriched.map { it.toEntity(wasNotified = it.id in notifiedIds, now = now) })
        }
        enriched.filter { alert ->
            alert.id !in notifiedIds &&
                alert.phenomenon in prefs.trackedPhenomena &&
                alert.severity.rank >= prefs.minAlertSeverity.rank
        }
    }

    suspend fun downloadOfflineRegion(
        name: String,
        centerLat: Double,
        centerLon: Double,
        minZoom: Int,
        maxZoom: Int,
        includeRadar: Boolean,
        includeSatellite: Boolean,
        onProgress: (Float) -> Unit
    ): OfflineRegionSummary {
        val res = tileManager.downloadOfflineRegion(
            centerLat = centerLat,
            centerLon = centerLon,
            minZoom = minZoom,
            maxZoom = maxZoom,
            includeRadar = includeRadar,
            includeSatellite = includeSatellite,
            onProgress = onProgress
        )
        val id = "region_${System.currentTimeMillis()}"
        val entity = OfflineRegionEntity(
            id = id,
            name = name,
            centerLat = centerLat,
            centerLon = centerLon,
            minZoom = minZoom,
            maxZoom = maxZoom,
            tileCount = res.tileCount,
            sizeBytes = res.sizeBytes,
            downloadedAtMillis = System.currentTimeMillis(),
            includesRadar = includeRadar,
            includesSatellite = includeSatellite
        )
        dao.upsertOfflineRegion(entity)
        return OfflineRegionSummary(
            id = entity.id,
            name = entity.name,
            centerLat = entity.centerLat,
            centerLon = entity.centerLon,
            minZoom = entity.minZoom,
            maxZoom = entity.maxZoom,
            tileCount = entity.tileCount,
            sizeBytes = entity.sizeBytes,
            downloadedAtMillis = entity.downloadedAtMillis,
            includesRadar = entity.includesRadar,
            includesSatellite = entity.includesSatellite
        )
    }

    suspend fun deleteOfflineRegion(regionId: String) {
        dao.deleteOfflineRegion(regionId)
    }

    suspend fun clearAllOfflineCache() {
        tileManager.clearAllTiles()
        dao.clearAllOfflineRegions()
    }

    private suspend fun fetchNwsStationMetadata(lat: Double, lon: Double): Pair<String, String>? {
        val latStr = String.format(Locale.US, "%.4f", lat)
        val lonStr = String.format(Locale.US, "%.4f", lon)
        val raw = WeatherNetworkClient.nws.getPointMetadata(latStr, lonStr).string()
        val props = JSONObject(raw).optJSONObject("properties") ?: return null
        val radarStation = props.optString("radarStation", "").ifBlank { "NEXRAD" }
        val cwa = props.optString("cwa", "").ifBlank { "NWS" }
        return radarStation to cwa
    }

    private suspend fun fetchNwsLocalAlerts(lat: Double, lon: Double): List<StormAlert> {
        val point = String.format(Locale.US, "%.4f,%.4f", lat, lon)
        val raw = WeatherNetworkClient.nws.getLocalAlerts(point).string()
        return parseNwsAlertsGeoJson(raw)
    }

    private suspend fun fetchNwsNationalSevereAlerts(): List<StormAlert> {
        val raw = WeatherNetworkClient.nws.getNationalSevereAlerts().string()
        return parseNwsAlertsGeoJson(raw)
    }

    private suspend fun fetchRainViewerFrames(): RadarLoopBundle {
        val resp = WeatherNetworkClient.rainViewer.getWeatherMaps()
        val host = resp.host?.trimEnd('/') ?: "https://tilecache.rainviewer.com"
        val doppler = mutableListOf<RadarFrame>()
        resp.radar?.past.orEmpty().takeLast(8).forEach { dto ->
            val path = dto.path ?: return@forEach
            val time = dto.time ?: return@forEach
            doppler.add(
                RadarFrame(
                    timestampSec = time,
                    tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/4/1_1.png",
                    isNowcast = false,
                    isSatellite = false
                )
            )
        }
        resp.radar?.nowcast.orEmpty().take(3).forEach { dto ->
            val path = dto.path ?: return@forEach
            val time = dto.time ?: return@forEach
            doppler.add(
                RadarFrame(
                    timestampSec = time,
                    tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/4/1_1.png",
                    isNowcast = true,
                    isSatellite = false
                )
            )
        }
        val satellite = resp.satellite?.infrared.orEmpty().takeLast(8).mapNotNull { dto ->
            val path = dto.path ?: return@mapNotNull null
            val time = dto.time ?: return@mapNotNull null
            RadarFrame(
                timestampSec = time,
                tileUrlTemplate = "$host$path/256/{z}/{x}/{y}/0/0_0.png",
                isNowcast = false,
                isSatellite = true
            )
        }
        return RadarLoopBundle(dopplerFrames = doppler, satelliteFrames = satellite)
    }

    private fun parseNwsAlertsGeoJson(rawJson: String): List<StormAlert> {
        val root = JSONObject(rawJson)
        val features = root.optJSONArray("features") ?: return emptyList()
        val results = mutableListOf<StormAlert>()

        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val props = feature.optJSONObject("properties") ?: continue
            val id = props.optString("id", "").ifBlank { feature.optString("id", "alert_$i") }
            val event = props.optString("event", "Weather Alert")
            val phenomenon = StormPhenomenon.fromEventName(event)
            val severity = AlertSeverity.fromNws(props.optString("severity"))
            val polygon = extractPolygonPoints(feature.optJSONObject("geometry"))
            val centroid = computeCentroid(polygon)

            results.add(
                StormAlert(
                    id = id,
                    event = event,
                    phenomenon = phenomenon,
                    severity = severity,
                    urgency = props.optString("urgency", "Expected"),
                    certainty = props.optString("certainty", "Likely"),
                    headline = props.optString("headline", event),
                    description = props.optString("description", "").trim(),
                    instruction = props.optString("instruction", "").trim(),
                    areaDesc = props.optString("areaDesc", "United States"),
                    senderName = props.optString("senderName", "National Weather Service"),
                    sentIso = props.optString("sent", ""),
                    expiresIso = props.optString("expires", ""),
                    centroidLat = centroid?.lat,
                    centroidLon = centroid?.lon,
                    polygon = polygon
                )
            )
        }
        return results
    }

    private fun extractPolygonPoints(geometry: JSONObject?): List<GeoPoint> {
        if (geometry == null) return emptyList()
        val type = geometry.optString("type", "")
        val coords = geometry.optJSONArray("coordinates") ?: return emptyList()
        val ring: JSONArray? = when (type) {
            "Polygon" -> coords.optJSONArray(0)
            "MultiPolygon" -> coords.optJSONArray(0)?.optJSONArray(0)
            else -> null
        }
        if (ring == null) return emptyList()
        val points = mutableListOf<GeoPoint>()
        for (i in 0 until ring.length()) {
            val pair = ring.optJSONArray(i) ?: continue
            if (pair.length() >= 2) {
                val lon = pair.optDouble(0, Double.NaN)
                val lat = pair.optDouble(1, Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) {
                    points.add(GeoPoint(lat, lon))
                }
            }
        }
        return points
    }

    private fun computeCentroid(points: List<GeoPoint>): GeoPoint? {
        if (points.isEmpty()) return null
        val avgLat = points.map { it.lat }.average()
        val avgLon = points.map { it.lon }.average()
        return GeoPoint(avgLat, avgLon)
    }

    private fun enrichAlertGeo(
        alert: StormAlert,
        userLat: Double,
        userLon: Double,
        pinnedIds: Set<String>
    ): StormAlert {
        val dist = if (alert.centroidLat != null && alert.centroidLon != null) {
            GeoMath.distanceMiles(userLat, userLon, alert.centroidLat, alert.centroidLon)
        } else null
        val bearing = if (alert.centroidLat != null && alert.centroidLon != null) {
            GeoMath.bearingCompass(userLat, userLon, alert.centroidLat, alert.centroidLon)
        } else null
        return alert.copy(
            distanceMiles = dist,
            bearingCompass = bearing,
            isPinned = alert.id in pinnedIds
        )
    }

    private fun buildTelemetry(
        resp: com.example.data.remote.OpenMeteoResponse,
        lat: Double,
        lon: Double,
        locationName: String,
        radarStation: String,
        forecastOffice: String
    ): AtmosphericTelemetry {
        val cur = resp.current
        val hourly = resp.hourly
        val daily = resp.daily

        val curTime = cur?.time ?: ""
        val hourlyTimes = hourly?.time.orEmpty()
        val currentIdx = hourlyTimes.indexOfFirst { it >= curTime }.coerceAtLeast(0)

        val currentDew = hourly?.dewPoint2m?.getOrNull(currentIdx) ?: ((cur?.temperature2m ?: 65.0) - 10.0)
        val currentCape = hourly?.cape?.getOrNull(currentIdx) ?: 0.0
        val currentVisMeters = hourly?.visibility?.getOrNull(currentIdx) ?: 16093.0
        val currentPressure = cur?.pressureMsl ?: hourly?.pressureMsl?.getOrNull(currentIdx) ?: 1013.2
        val pastPressure = hourly?.pressureMsl?.getOrNull((currentIdx - 3).coerceAtLeast(0)) ?: currentPressure
        val pressureDelta = currentPressure - pastPressure

        val hourlyList = (currentIdx until (currentIdx + 18).coerceAtMost(hourlyTimes.size)).map { idx ->
            val iso = hourlyTimes[idx]
            HourlyForecastPoint(
                isoTime = iso,
                displayHour = formatIsoHour(iso),
                tempF = hourly?.temperature2m?.getOrNull(idx) ?: 65.0,
                precipProbPct = hourly?.precipitationProbability?.getOrNull(idx) ?: 0,
                windMph = hourly?.windSpeed10m?.getOrNull(idx) ?: 5.0,
                weatherCode = hourly?.weatherCode?.getOrNull(idx) ?: 0,
                capeJkg = hourly?.cape?.getOrNull(idx) ?: 0.0
            )
        }

        val dailyTimes = daily?.time.orEmpty()
        val dailyList = dailyTimes.indices.map { idx ->
            val iso = dailyTimes[idx]
            DailyForecastPoint(
                dateIso = iso,
                dayLabel = if (idx == 0) "Today" else formatIsoDay(iso),
                tempMaxF = daily?.temperature2mMax?.getOrNull(idx) ?: 72.0,
                tempMinF = daily?.temperature2mMin?.getOrNull(idx) ?: 52.0,
                precipProbMaxPct = daily?.precipitationProbabilityMax?.getOrNull(idx) ?: 0,
                windMaxMph = daily?.windSpeed10mMax?.getOrNull(idx) ?: 10.0,
                weatherCode = daily?.weatherCode?.getOrNull(idx) ?: 0
            )
        }

        val wmo = cur?.weatherCode ?: 0
        return AtmosphericTelemetry(
            locationName = locationName,
            latitude = lat,
            longitude = lon,
            radarStation = radarStation,
            forecastOffice = forecastOffice,
            tempF = cur?.temperature2m ?: 68.0,
            feelsLikeF = cur?.apparentTemperature ?: cur?.temperature2m ?: 68.0,
            dewPointF = currentDew,
            humidityPct = cur?.relativeHumidity2m ?: 55,
            pressureHpa = currentPressure,
            pressureDeltaHpa = pressureDelta,
            windMph = cur?.windSpeed10m ?: 8.0,
            windGustMph = cur?.windGusts10m ?: cur?.windSpeed10m ?: 12.0,
            windDirectionDeg = cur?.windDirection10m ?: 180,
            capeJkg = currentCape,
            visibilityMiles = (currentVisMeters / 1609.34).coerceIn(0.1, 25.0),
            cloudCoverPct = cur?.cloudCover ?: 20,
            precipMm = cur?.precipitation ?: 0.0,
            weatherCode = wmo,
            isDay = (cur?.isDay ?: 1) == 1,
            conditionLabel = GeoMath.wmoCodeToLabel(wmo),
            updatedAtMillis = System.currentTimeMillis(),
            isFromCache = false,
            hourly = hourlyList,
            daily = dailyList
        )
    }

    private fun formatIsoHour(iso: String): String {
        return runCatching {
            val hour = iso.substringAfter("T").substringBefore(":").toInt()
            when {
                hour == 0 -> "12a"
                hour < 12 -> "${hour}a"
                hour == 12 -> "12p"
                else -> "${hour - 12}p"
            }
        }.getOrDefault("--")
    }

    private fun formatIsoDay(iso: String): String {
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val formatter = SimpleDateFormat("EEE", Locale.US)
            val date = parser.parse(iso)
            if (date != null) formatter.format(date) else iso.takeLast(5)
        }.getOrDefault(iso.takeLast(5))
    }

    private fun AtmosphericTelemetry.toEntity() = CachedTelemetryEntity(
        id = 1,
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        radarStation = radarStation,
        forecastOffice = forecastOffice,
        tempF = tempF,
        feelsLikeF = feelsLikeF,
        dewPointF = dewPointF,
        humidityPct = humidityPct,
        pressureHpa = pressureHpa,
        pressureDeltaHpa = pressureDeltaHpa,
        windMph = windMph,
        windGustMph = windGustMph,
        windDirectionDeg = windDirectionDeg,
        capeJkg = capeJkg,
        visibilityMiles = visibilityMiles,
        cloudCoverPct = cloudCoverPct,
        precipMm = precipMm,
        weatherCode = weatherCode,
        isDay = isDay,
        conditionLabel = conditionLabel,
        updatedAtMillis = updatedAtMillis
    )

    private fun CachedTelemetryEntity.toDomain() = AtmosphericTelemetry(
        locationName = locationName,
        latitude = latitude,
        longitude = longitude,
        radarStation = radarStation,
        forecastOffice = forecastOffice,
        tempF = tempF,
        feelsLikeF = feelsLikeF,
        dewPointF = dewPointF,
        humidityPct = humidityPct,
        pressureHpa = pressureHpa,
        pressureDeltaHpa = pressureDeltaHpa,
        windMph = windMph,
        windGustMph = windGustMph,
        windDirectionDeg = windDirectionDeg,
        capeJkg = capeJkg,
        visibilityMiles = visibilityMiles,
        cloudCoverPct = cloudCoverPct,
        precipMm = precipMm,
        weatherCode = weatherCode,
        isDay = isDay,
        conditionLabel = conditionLabel,
        updatedAtMillis = updatedAtMillis,
        isFromCache = true
    )

    private fun StormAlert.toEntity(wasNotified: Boolean, now: Long) = CachedAlertEntity(
        id = id,
        event = event,
        phenomenonName = phenomenon.name,
        severityName = severity.name,
        urgency = urgency,
        certainty = certainty,
        headline = headline,
        description = description,
        instruction = instruction,
        areaDesc = areaDesc,
        senderName = senderName,
        sentIso = sentIso,
        expiresIso = expiresIso,
        centroidLat = centroidLat,
        centroidLon = centroidLon,
        polygonEncoded = polygon.joinToString(";") { "${it.lat},${it.lon}" },
        isLocal = isLocal,
        isPinned = isPinned,
        wasNotified = wasNotified,
        cachedAtMillis = now
    )

    private fun CachedAlertEntity.toDomain(userLat: Double, userLon: Double): StormAlert {
        val poly = if (polygonEncoded.isBlank()) {
            emptyList()
        } else {
            polygonEncoded.split(";").mapNotNull { pair ->
                val parts = pair.split(",")
                if (parts.size == 2) {
                    val lat = parts[0].toDoubleOrNull()
                    val lon = parts[1].toDoubleOrNull()
                    if (lat != null && lon != null) GeoPoint(lat, lon) else null
                } else null
            }
        }
        val dist = if (centroidLat != null && centroidLon != null) {
            GeoMath.distanceMiles(userLat, userLon, centroidLat, centroidLon)
        } else null
        val bearing = if (centroidLat != null && centroidLon != null) {
            GeoMath.bearingCompass(userLat, userLon, centroidLat, centroidLon)
        } else null

        return StormAlert(
            id = id,
            event = event,
            phenomenon = runCatching { StormPhenomenon.valueOf(phenomenonName) }.getOrDefault(StormPhenomenon.OTHER),
            severity = runCatching { AlertSeverity.valueOf(severityName) }.getOrDefault(AlertSeverity.MINOR),
            urgency = urgency,
            certainty = certainty,
            headline = headline,
            description = description,
            instruction = instruction,
            areaDesc = areaDesc,
            senderName = senderName,
            sentIso = sentIso,
            expiresIso = expiresIso,
            centroidLat = centroidLat,
            centroidLon = centroidLon,
            polygon = poly,
            distanceMiles = dist,
            bearingCompass = bearing,
            isLocal = isLocal,
            isPinned = isPinned
        )
    }
}
