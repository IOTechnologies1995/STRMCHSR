package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WeatherRepository
import com.example.data.local.OfflineTileManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.StrmchsrDatabase
import com.example.data.model.AlertToneOption
import com.example.data.model.AlertSeverity
import com.example.data.model.AppThemePreset
import com.example.data.model.AtmosphericSkyState
import com.example.data.model.AtmosphericTelemetry
import com.example.data.model.CitySearchResult
import com.example.data.model.GeoMath
import com.example.data.model.HapticIntensity
import com.example.data.model.NotificationEventType
import com.example.data.model.NoaaRadioStation
import com.example.data.model.OfflineRegionSummary
import com.example.data.model.PanelShapeStyle
import com.example.data.model.RadarFrame
import com.example.data.model.RadarOverlayLayer
import com.example.data.model.StormAlert
import com.example.data.model.StormPhenomenon
import com.example.data.model.UserPreferences
import com.example.system.AlertTonePlayer
import com.example.system.AtmosphericHaptics
import com.example.system.DeviceLocationProvider
import com.example.system.NoaaRadioDirectory
import com.example.system.NoaaRadioPlayer
import com.example.system.RadioPlaybackMode
import com.example.system.RadioPlayerState
import com.example.system.WeatherNotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StrmchsrUiState(
    val telemetry: AtmosphericTelemetry = AtmosphericTelemetry(
        locationName = "Norman, OK",
        latitude = 35.2226,
        longitude = -97.4395
    ),
    val allAlerts: List<StormAlert> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val dopplerFrames: List<RadarFrame> = emptyList(),
    val satelliteFrames: List<RadarFrame> = emptyList(),
    val activeRadarLayer: RadarOverlayLayer = RadarOverlayLayer.NEXRAD_NOAA,
    val activeFrameIndex: Int = 0,
    val isRadarLoopPlaying: Boolean = false,
    val radarOverlayOpacity: Float = 0.76f,
    val showStormPolygonsOnRadar: Boolean = true,
    val radarCenterLat: Double = 35.2226,
    val radarCenterLon: Double = -97.4395,
    val radarZoom: Int = 6,
    val selectedRadarAlert: StormAlert? = null,
    val selectedPhenomenonFilter: StormPhenomenon? = null,
    val showPinnedOnly: Boolean = false,
    val isRefreshing: Boolean = false,
    val statusBanner: String? = null,
    val citySearchQuery: String = "",
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCity: Boolean = false,
    val offlineRegions: List<OfflineRegionSummary> = emptyList(),
    val offlineCacheBytes: Long = 0L,
    val isDownloadingOfflineRegion: Boolean = false,
    val offlineDownloadProgress: Float = 0f,
    val radioState: RadioPlayerState = RadioPlayerState(),
    val hasNotificationPermission: Boolean = true,
    val isSplashFinished: Boolean = false,
    val splashProgress: Float = 0f,
    val hasLocationPermission: Boolean = false
) {
    val localAlerts: List<StormAlert>
        get() = allAlerts.filter { it.isLocal }

    val skyState: AtmosphericSkyState
        get() = GeoMath.resolveSkyState(telemetry, localAlerts)

    val activeFramesForLayer: List<RadarFrame>
        get() = when (activeRadarLayer) {
            RadarOverlayLayer.NEXRAD_NOAA -> dopplerFrames
            RadarOverlayLayer.GOES_SATELLITE -> satelliteFrames
            else -> emptyList()
        }

    val filteredStormCells: List<StormAlert>
        get() = allAlerts.filter { alert ->
            val matchesPinned = !showPinnedOnly || alert.isPinned
            val matchesPhenom = selectedPhenomenonFilter == null || alert.phenomenon == selectedPhenomenonFilter
            matchesPinned && matchesPhenom
        }
}

class StrmchsrViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = StrmchsrDatabase.getInstance(appContext)
    val tileManager = OfflineTileManager(appContext)
    private val repository = WeatherRepository(database.dao(), tileManager)
    private val prefsRepository = PreferencesRepository(appContext)
    private val haptics = AtmosphericHaptics(appContext)
    private val locationProvider = DeviceLocationProvider(appContext)
    private val alertTonePlayer = AlertTonePlayer(appContext)
    private val radioPlayer = NoaaRadioPlayer(appContext)

    private val _uiState = MutableStateFlow(
        StrmchsrUiState(
            hasNotificationPermission = WeatherNotificationHelper.hasNotificationPermission(appContext),
            hasLocationPermission = locationProvider.hasLocationPermission()
        )
    )
    val uiState: StateFlow<StrmchsrUiState> = _uiState.asStateFlow()

    private var radarLoopJob: Job? = null
    private var searchJob: Job? = null

    init {
        WeatherNotificationHelper.ensureChannels(appContext)
        observePreferences()
        observeOfflineRegions()
        observeRadioState()
        initialLoad()
        viewModelScope.launch {
            delay(3500L)
            _uiState.update { it.copy(isSplashFinished = true, splashProgress = 1f) }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        preferences = prefs,
                        activeRadarLayer = if (prefs.preferredRadarLayer == RadarOverlayLayer.GOES_SATELLITE) RadarOverlayLayer.GOES_SATELLITE else RadarOverlayLayer.NEXRAD_NOAA
                    )
                }
                WeatherNotificationHelper.syncBackgroundMonitoring(
                    appContext,
                    prefs.backgroundAlertsEnabled && !prefs.offlineModeOnly
                )
            }
        }
    }

    private fun observeOfflineRegions() {
        viewModelScope.launch {
            repository.observeOfflineRegions().collect { regions ->
                val totalBytes = tileManager.getTotalCacheBytes()
                _uiState.update {
                    it.copy(
                        offlineRegions = regions,
                        offlineCacheBytes = totalBytes
                    )
                }
            }
        }
    }

    private fun observeRadioState() {
        viewModelScope.launch {
            radioPlayer.state.collect { rState ->
                _uiState.update { it.copy(radioState = rState) }
            }
        }
    }

    private fun initialLoad() {
        viewModelScope.launch {
            val prefs = prefsRepository.getCurrentPreferences()
            _uiState.update {
                it.copy(
                    splashProgress = 0.35f,
                    radarCenterLat = prefs.savedLat,
                    radarCenterLon = prefs.savedLon,
                    activeRadarLayer = if (prefs.preferredRadarLayer == RadarOverlayLayer.GOES_SATELLITE) RadarOverlayLayer.GOES_SATELLITE else RadarOverlayLayer.NEXRAD_NOAA
                )
            }
            val nearestStation = NoaaRadioDirectory.nearestStation(prefs.savedLat, prefs.savedLon)
            radioPlayer.selectStation(nearestStation, autoPlay = false)

            if (prefs.useGpsLocation && locationProvider.hasLocationPermission() && !prefs.offlineModeOnly) {
                val gps = locationProvider.fetchCurrentLocation()
                if (gps != null) {
                    prefsRepository.setSavedLocation(gps.latitude, gps.longitude, gps.label, useGps = true)
                    _uiState.update { it.copy(radarCenterLat = gps.latitude, radarCenterLon = gps.longitude) }
                    radioPlayer.selectStation(NoaaRadioDirectory.nearestStation(gps.latitude, gps.longitude), autoPlay = false)
                    refreshTelemetry(gps.latitude, gps.longitude, gps.label)
                    return@launch
                }
            }
            refreshTelemetry(prefs.savedLat, prefs.savedLon, prefs.savedLocationName)
        }
    }

    fun onPermissionStatusChanged() {
        _uiState.update {
            it.copy(
                hasNotificationPermission = WeatherNotificationHelper.hasNotificationPermission(appContext),
                hasLocationPermission = locationProvider.hasLocationPermission()
            )
        }
    }

    fun requestCurrentGpsAndRefresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, statusBanner = "Acquiring GPS lock...") }
            val resolved = locationProvider.fetchCurrentLocation()
            if (resolved != null) {
                triggerTickHaptic()
                prefsRepository.setSavedLocation(resolved.latitude, resolved.longitude, resolved.label, useGps = true)
                val nearest = NoaaRadioDirectory.nearestStation(resolved.latitude, resolved.longitude)
                radioPlayer.selectStation(nearest, autoPlay = false)
                _uiState.update {
                    it.copy(
                        radarCenterLat = resolved.latitude,
                        radarCenterLon = resolved.longitude
                    )
                }
                refreshTelemetry(resolved.latitude, resolved.longitude, resolved.label)
            } else {
                val prefs = _uiState.value.preferences
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        statusBanner = "GPS unavailable — tracking ${prefs.savedLocationName}"
                    )
                }
            }
        }
    }

    fun refreshTelemetry(
        lat: Double = _uiState.value.telemetry.latitude,
        lon: Double = _uiState.value.telemetry.longitude,
        locationName: String = _uiState.value.telemetry.locationName
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val prefs = prefsRepository.getCurrentPreferences()
            val result = repository.refreshAll(lat, lon, locationName, prefs)

            val doppler = if (prefs.offlineModeOnly) emptyList() else result.radarBundle?.dopplerFrames.orEmpty()
            val sat = result.radarBundle?.satelliteFrames.orEmpty()
            radarLoopJob?.cancel()

            _uiState.update { state ->
                val nextFrames = when (state.activeRadarLayer) {
                    RadarOverlayLayer.NEXRAD_NOAA -> doppler
                    RadarOverlayLayer.GOES_SATELLITE -> sat
                    else -> emptyList()
                }
                state.copy(
                    telemetry = result.telemetry,
                    allAlerts = result.alerts,
                    dopplerFrames = doppler,
                    satelliteFrames = sat,
                    activeFrameIndex = (nextFrames.size - 1).coerceAtLeast(0),
                    isRadarLoopPlaying = false,
                    isRefreshing = false,
                    isSplashFinished = true,
                    splashProgress = 1f,
                    statusBanner = when {
                        prefs.offlineModeOnly -> "Offline Mode active — displaying cached telemetry & tiles"
                        result.telemetry.isFromCache -> "Connection limited — loaded cached atmospheric snapshot"
                        result.newlyDetectedSevereAlerts.isNotEmpty() ->
                            "ALERT: ${result.newlyDetectedSevereAlerts.first().event} detected in sector"
                        else -> null
                    }
                )
            }

            radioPlayer.updateLiveContext(result.telemetry, result.alerts.filter { it.isLocal })

            // Trigger critical atmospheric haptics & emergency notifications
            when {
                result.newlyDetectedSevereAlerts.any { it.phenomenon == StormPhenomenon.TORNADO || it.severity == AlertSeverity.EXTREME } -> {
                    haptics.triggerTornadoEmergency(prefs.hapticsEnabled, prefs.hapticIntensity)
                }
                result.newlyDetectedSevereAlerts.isNotEmpty() -> {
                    haptics.triggerSevereStormAlert(prefs.hapticsEnabled, prefs.hapticIntensity)
                }
                result.rapidPressureDropDetected -> {
                    haptics.triggerBarometricShift(prefs.hapticsEnabled, prefs.hapticIntensity)
                }
            }

            result.newlyDetectedSevereAlerts.forEach { alert ->
                WeatherNotificationHelper.postWeatherAlertNotification(appContext, alert, prefs.selectedAlertTone)
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    // --- City Search & Sector Jumping ---

    fun onCitySearchQueryChanged(query: String) {
        _uiState.update { it.copy(citySearchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(citySearchResults = emptyList(), isSearchingCity = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(320)
            _uiState.update { it.copy(isSearchingCity = true) }
            val results = repository.searchCities(query.substringBefore(',').trim())
            _uiState.update { it.copy(citySearchResults = results, isSearchingCity = false) }
        }
    }

    fun selectCity(city: CitySearchResult) {
        viewModelScope.launch {
            triggerTickHaptic()
            val label = listOfNotNull(city.name, city.admin1).joinToString(", ").ifBlank { city.displayTitle }
            prefsRepository.setSavedLocation(city.latitude, city.longitude, label, useGps = false)
            val nearest = NoaaRadioDirectory.nearestStation(city.latitude, city.longitude)
            radioPlayer.selectStation(nearest, autoPlay = false)
            _uiState.update {
                it.copy(
                    citySearchQuery = "",
                    citySearchResults = emptyList(),
                    radarCenterLat = city.latitude,
                    radarCenterLon = city.longitude,
                    radarZoom = 7
                )
            }
            refreshTelemetry(city.latitude, city.longitude, label)
        }
    }

    // --- Radar Controls ---

    fun selectRadarLayer(layer: RadarOverlayLayer) {
        if (layer != RadarOverlayLayer.NEXRAD_NOAA && layer != RadarOverlayLayer.GOES_SATELLITE) return
        triggerTickHaptic()
        viewModelScope.launch {
            prefsRepository.setPreferredRadarLayer(layer)
        }
        _uiState.update { state ->
            radarLoopJob?.cancel()
            val frames = when (layer) {
                RadarOverlayLayer.NEXRAD_NOAA -> state.dopplerFrames
                RadarOverlayLayer.GOES_SATELLITE -> state.satelliteFrames
                else -> emptyList()
            }
            state.copy(
                activeRadarLayer = layer,
                activeFrameIndex = (frames.size - 1).coerceAtLeast(0),
                isRadarLoopPlaying = false
            )
        }
    }

    fun toggleRadarLoop() {
        val current = _uiState.value
        val frames = current.activeFramesForLayer
        if (frames.size < 2) {
            _uiState.update { it.copy(statusBanner = "Historical imagery unavailable for this layer") }
            return
        }
        val shouldPlay = !_uiState.value.isRadarLoopPlaying
        _uiState.update { it.copy(isRadarLoopPlaying = shouldPlay) }
        radarLoopJob?.cancel()
        if (shouldPlay) {
            radarLoopJob = viewModelScope.launch {
                while (isActive) {
                    delay(1800L)
                    val list = _uiState.value.activeFramesForLayer
                    if (list.isNotEmpty()) {
                        _uiState.update { st ->
                            st.copy(activeFrameIndex = (st.activeFrameIndex + 1) % list.size)
                        }
                    }
                }
            }
        }
    }

    fun setRadarFrameIndex(index: Int) {
        val frames = _uiState.value.activeFramesForLayer
        if (frames.isEmpty()) return
        triggerTickHaptic()
        _uiState.update { it.copy(activeFrameIndex = index.coerceIn(0, frames.lastIndex)) }
    }

    fun setRadarOpacity(opacity: Float) {
        _uiState.update { it.copy(radarOverlayOpacity = opacity.coerceIn(0.15f, 1f)) }
    }

    fun toggleStormPolygonsOnRadar() {
        triggerTickHaptic()
        _uiState.update { it.copy(showStormPolygonsOnRadar = !it.showStormPolygonsOnRadar) }
    }

    fun updateRadarViewport(lat: Double, lon: Double, zoom: Int) {
        _uiState.update {
            it.copy(
                radarCenterLat = lat.coerceIn(-75.0, 75.0),
                radarCenterLon = ((lon + 540.0) % 360.0) - 180.0,
                radarZoom = zoom.coerceIn(3, 11)
            )
        }
    }

    fun centerRadarOnUser() {
        triggerTickHaptic()
        val tel = _uiState.value.telemetry
        _uiState.update {
            it.copy(
                radarCenterLat = tel.latitude,
                radarCenterLon = tel.longitude,
                radarZoom = 7,
                selectedRadarAlert = null
            )
        }
    }

    fun focusAlertOnRadar(alert: StormAlert) {
        triggerTickHaptic()
        val lat = alert.centroidLat ?: _uiState.value.telemetry.latitude
        val lon = alert.centroidLon ?: _uiState.value.telemetry.longitude
        _uiState.update {
            it.copy(
                radarCenterLat = lat,
                radarCenterLon = lon,
                radarZoom = 8,
                selectedRadarAlert = alert
            )
        }
    }

    fun selectRadarAlert(alert: StormAlert?) {
        if (alert != null) triggerTickHaptic()
        _uiState.update { it.copy(selectedRadarAlert = alert) }
    }

    // --- Offline Map & Satellite Cache ---

    fun downloadCurrentRadarRegionOffline() {
        if (_uiState.value.isDownloadingOfflineRegion) return
        val state = _uiState.value
        val centerLat = state.radarCenterLat
        val centerLon = state.radarCenterLon
        val minZ = (state.radarZoom - 1).coerceIn(4, 7)
        val maxZ = (state.radarZoom + 1).coerceIn(minZ + 1, 9)
        val label = "${state.telemetry.locationName} (Z$minZ-Z$maxZ)"

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingOfflineRegion = true,
                    offlineDownloadProgress = 0.02f,
                    statusBanner = "Caching base map, NOAA NEXRAD & GOES IR tiles..."
                )
            }
            val summary = repository.downloadOfflineRegion(
                name = label,
                centerLat = centerLat,
                centerLon = centerLon,
                minZoom = minZ,
                maxZoom = maxZ,
                includeRadar = true,
                includeSatellite = true,
                onProgress = { progress ->
                    _uiState.update { it.copy(offlineDownloadProgress = progress) }
                }
            )
            val totalBytes = tileManager.getTotalCacheBytes()
            triggerBarometricHaptic()
            _uiState.update {
                it.copy(
                    isDownloadingOfflineRegion = false,
                    offlineDownloadProgress = 1f,
                    offlineCacheBytes = totalBytes,
                    statusBanner = "Cached ${summary.tileCount} offline tiles for ${summary.name}"
                )
            }
        }
    }

    fun deleteOfflineRegion(regionId: String) {
        viewModelScope.launch {
            repository.deleteOfflineRegion(regionId)
            val totalBytes = tileManager.getTotalCacheBytes()
            _uiState.update { it.copy(offlineCacheBytes = totalBytes) }
        }
    }

    fun clearAllOfflineCache() {
        viewModelScope.launch {
            repository.clearAllOfflineCache()
            _uiState.update {
                it.copy(
                    offlineCacheBytes = 0L,
                    statusBanner = "Cleared all offline map & satellite tile caches"
                )
            }
        }
    }

    // --- Storm Cell Tracker ---

    fun setPhenomenonFilter(phenomenon: StormPhenomenon?) {
        triggerTickHaptic()
        _uiState.update { it.copy(selectedPhenomenonFilter = phenomenon) }
    }

    fun togglePinnedOnly() {
        triggerTickHaptic()
        _uiState.update { it.copy(showPinnedOnly = !it.showPinnedOnly) }
    }

    fun togglePinAlert(alert: StormAlert) {
        triggerTickHaptic()
        val newPinned = !alert.isPinned
        viewModelScope.launch {
            repository.setAlertPinned(alert.id, newPinned)
            _uiState.update { state ->
                state.copy(
                    allAlerts = state.allAlerts.map {
                        if (it.id == alert.id) it.copy(isPinned = newPinned) else it
                    }
                )
            }
        }
    }

    // --- NOAA Weather Radio ---

    fun selectRadioStation(station: NoaaRadioStation) {
        triggerTickHaptic()
        radioPlayer.selectStation(station, autoPlay = true)
    }

    fun setRadioMode(mode: RadioPlaybackMode) {
        triggerTickHaptic()
        radioPlayer.setMode(mode)
    }

    fun toggleRadioPlayback() {
        triggerTickHaptic()
        val state = _uiState.value
        radioPlayer.togglePlayback(state.telemetry, state.localAlerts)
    }

    fun autoTuneNearestRadioStation() {
        triggerTickHaptic()
        val tel = _uiState.value.telemetry
        val nearest = NoaaRadioDirectory.nearestStation(tel.latitude, tel.longitude)
        radioPlayer.selectStation(nearest, autoPlay = true)
    }

    // --- Preferences & Haptics / Alert Testing ---

    fun toggleTrackedPhenomenon(phenomenon: StormPhenomenon) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.togglePhenomenon(phenomenon) }
    }

    fun setMinAlertSeverity(severity: AlertSeverity) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setMinSeverity(severity) }
    }

    fun setAlertRadiusMiles(miles: Int) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setAlertRadius(miles) }
    }

    fun setUseMetric(useMetric: Boolean) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setUseMetric(useMetric) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticsEnabled(enabled) }
        if (enabled) {
            haptics.triggerTelemetryTick(true, _uiState.value.preferences.hapticIntensity)
        }
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        viewModelScope.launch { prefsRepository.setHapticIntensity(intensity) }
        haptics.triggerBarometricShift(true, intensity)
    }

    fun setNotificationEventEnabled(eventType: NotificationEventType, enabled: Boolean) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setNotificationEventEnabled(eventType, enabled) }
    }

    fun selectAlertTone(tone: AlertToneOption) {
        viewModelScope.launch {
            prefsRepository.setSelectedAlertTone(tone)
            WeatherNotificationHelper.ensureChannelForTone(appContext, tone)
        }
    }

    fun previewAlertTone(tone: AlertToneOption) {
        alertTonePlayer.previewTone(tone)
    }

    fun setBackgroundAlertsEnabled(enabled: Boolean) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setBackgroundAlertsEnabled(enabled) }
    }

    fun setOfflineModeOnly(enabled: Boolean) {
        triggerTickHaptic()
        viewModelScope.launch {
            prefsRepository.setOfflineModeOnly(enabled)
            refreshTelemetry()
        }
    }

    fun setThemePreset(preset: AppThemePreset) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setThemePreset(preset) }
    }

    fun setPanelShape(shape: PanelShapeStyle) {
        triggerTickHaptic()
        viewModelScope.launch { prefsRepository.setPanelShape(shape) }
    }

    fun setPanelOpacity(opacity: Float) {
        viewModelScope.launch { prefsRepository.setPanelOpacity(opacity) }
    }

    fun triggerTestTornadoHaptic() {
        val prefs = _uiState.value.preferences
        haptics.triggerTornadoEmergency(true, prefs.hapticIntensity)
        _uiState.update { it.copy(statusBanner = "Haptic test: Tornado Emergency double-burst waveform") }
    }

    fun triggerTestBarometricHaptic() {
        val prefs = _uiState.value.preferences
        haptics.triggerBarometricShift(true, prefs.hapticIntensity)
        _uiState.update { it.copy(statusBanner = "Haptic test: Rapid Barometric Pressure Drop pulse") }
    }

    fun sendTestEmergencyNotification() {
        val state = _uiState.value
        val tel = state.telemetry
        haptics.triggerTornadoEmergency(state.preferences.hapticsEnabled, state.preferences.hapticIntensity)
        val testAlert = StormAlert(
            id = "test_emergency_${System.currentTimeMillis()}",
            event = "Tornado Warning (Test Alert)",
            phenomenon = StormPhenomenon.TORNADO,
            severity = AlertSeverity.EXTREME,
            urgency = "Immediate",
            certainty = "Observed",
            headline = "STRMCHSR Emergency Alert Verification for ${tel.locationName} (${tel.radarStation})",
            description = "This is a local test verifying your automated severe weather emergency alert channel and tactile haptic alarm.",
            instruction = "No real threat — your STRMCHSR emergency alert channel is active and armed.",
            areaDesc = tel.locationName,
            senderName = "STRMCHSR Alert Diagnostics",
            sentIso = "",
            expiresIso = "",
            centroidLat = tel.latitude,
            centroidLon = tel.longitude,
            distanceMiles = 0.0,
            bearingCompass = "LOCAL",
            isLocal = true
        )
        WeatherNotificationHelper.postWeatherAlertNotification(appContext, testAlert, state.preferences.selectedAlertTone)
        _uiState.update {
            it.copy(
                statusBanner = if (WeatherNotificationHelper.hasNotificationPermission(appContext)) {
                    "Dispatched test emergency push notification & haptic burst"
                } else {
                    "Grant Notification permission to see system alert banners"
                }
            )
        }
    }

    private fun triggerTickHaptic() {
        val prefs = _uiState.value.preferences
        haptics.triggerTelemetryTick(prefs.hapticsEnabled, prefs.hapticIntensity)
    }

    private fun triggerBarometricHaptic() {
        val prefs = _uiState.value.preferences
        haptics.triggerBarometricShift(prefs.hapticsEnabled, prefs.hapticIntensity)
    }

    override fun onCleared() {
        super.onCleared()
        radarLoopJob?.cancel()
        searchJob?.cancel()
        alertTonePlayer.stop()
        radioPlayer.release()
    }
}
