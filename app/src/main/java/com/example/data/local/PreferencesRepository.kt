package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlertSeverity
import com.example.data.model.AppThemePreset
import com.example.data.model.HapticIntensity
import com.example.data.model.PanelShapeStyle
import com.example.data.model.RadarOverlayLayer
import com.example.data.model.StormPhenomenon
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.strmchsrDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "strmchsr_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val TRACKED_PHENOMENA = stringSetPreferencesKey("tracked_phenomena")
        val MIN_SEVERITY = stringPreferencesKey("min_severity")
        val ALERT_RADIUS_MILES = intPreferencesKey("alert_radius_miles")
        val USE_METRIC = booleanPreferencesKey("use_metric")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val BACKGROUND_ALERTS = booleanPreferencesKey("background_alerts")
        val OFFLINE_MODE_ONLY = booleanPreferencesKey("offline_mode_only")
        val SAVED_LAT = doublePreferencesKey("saved_lat")
        val SAVED_LON = doublePreferencesKey("saved_lon")
        val SAVED_LOCATION_NAME = stringPreferencesKey("saved_location_name")
        val RADAR_LAYER = stringPreferencesKey("preferred_radar_layer")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val PANEL_SHAPE = stringPreferencesKey("panel_shape")
        val PANEL_OPACITY = floatPreferencesKey("panel_opacity")
    }

    val preferencesFlow: Flow<UserPreferences> = context.strmchsrDataStore.data.map { prefs ->
        val rawPhenomena = prefs[Keys.TRACKED_PHENOMENA]
        val phenomena = if (rawPhenomena == null) {
            UserPreferences().trackedPhenomena
        } else {
            rawPhenomena.mapNotNull { name ->
                runCatching { StormPhenomenon.valueOf(name) }.getOrNull()
            }.toSet()
        }

        val severity = prefs[Keys.MIN_SEVERITY]?.let {
            runCatching { AlertSeverity.valueOf(it) }.getOrNull()
        } ?: AlertSeverity.SEVERE

        val hapticIntensity = prefs[Keys.HAPTIC_INTENSITY]?.let {
            runCatching { HapticIntensity.valueOf(it) }.getOrNull()
        } ?: HapticIntensity.STORM_ALERT

        val radarLayer = prefs[Keys.RADAR_LAYER]?.let {
            runCatching { RadarOverlayLayer.valueOf(it) }.getOrNull()
        } ?: RadarOverlayLayer.NEXRAD_NOAA

        val themePreset = prefs[Keys.THEME_PRESET]?.let {
            runCatching { AppThemePreset.valueOf(it) }.getOrNull()
        } ?: AppThemePreset.FIELD_CHASER

        val panelShape = prefs[Keys.PANEL_SHAPE]?.let {
            runCatching { PanelShapeStyle.valueOf(it) }.getOrNull()
        } ?: PanelShapeStyle.CUT_CORNER

        val panelOpacity = (prefs[Keys.PANEL_OPACITY] ?: 0.58f).coerceIn(0.15f, 0.92f)

        UserPreferences(
            trackedPhenomena = phenomena,
            minAlertSeverity = severity,
            alertRadiusMiles = prefs[Keys.ALERT_RADIUS_MILES] ?: 100,
            useMetric = prefs[Keys.USE_METRIC] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            hapticIntensity = hapticIntensity,
            backgroundAlertsEnabled = prefs[Keys.BACKGROUND_ALERTS] ?: true,
            offlineModeOnly = prefs[Keys.OFFLINE_MODE_ONLY] ?: false,
            savedLat = prefs[Keys.SAVED_LAT] ?: 35.2226,
            savedLon = prefs[Keys.SAVED_LON] ?: -97.4395,
            savedLocationName = prefs[Keys.SAVED_LOCATION_NAME] ?: "Norman, OK",
            preferredRadarLayer = radarLayer,
            themePreset = themePreset,
            panelShape = panelShape,
            panelOpacity = panelOpacity
        )
    }

    suspend fun getCurrentPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun togglePhenomenon(phenomenon: StormPhenomenon) {
        context.strmchsrDataStore.edit { prefs ->
            val current = prefs[Keys.TRACKED_PHENOMENA]
                ?.mapNotNull { runCatching { StormPhenomenon.valueOf(it) }.getOrNull() }
                ?.toMutableSet()
                ?: UserPreferences().trackedPhenomena.toMutableSet()

            if (!current.add(phenomenon)) {
                current.remove(phenomenon)
            }
            prefs[Keys.TRACKED_PHENOMENA] = current.map { it.name }.toSet()
        }
    }

    suspend fun setMinSeverity(severity: AlertSeverity) {
        context.strmchsrDataStore.edit { it[Keys.MIN_SEVERITY] = severity.name }
    }

    suspend fun setAlertRadius(miles: Int) {
        context.strmchsrDataStore.edit { it[Keys.ALERT_RADIUS_MILES] = miles }
    }

    suspend fun setUseMetric(useMetric: Boolean) {
        context.strmchsrDataStore.edit { it[Keys.USE_METRIC] = useMetric }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.strmchsrDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHapticIntensity(intensity: HapticIntensity) {
        context.strmchsrDataStore.edit { it[Keys.HAPTIC_INTENSITY] = intensity.name }
    }

    suspend fun setBackgroundAlertsEnabled(enabled: Boolean) {
        context.strmchsrDataStore.edit { it[Keys.BACKGROUND_ALERTS] = enabled }
    }

    suspend fun setOfflineModeOnly(enabled: Boolean) {
        context.strmchsrDataStore.edit { it[Keys.OFFLINE_MODE_ONLY] = enabled }
    }

    suspend fun setSavedLocation(lat: Double, lon: Double, name: String) {
        context.strmchsrDataStore.edit { prefs ->
            prefs[Keys.SAVED_LAT] = lat
            prefs[Keys.SAVED_LON] = lon
            prefs[Keys.SAVED_LOCATION_NAME] = name
        }
    }

    suspend fun setPreferredRadarLayer(layer: RadarOverlayLayer) {
        context.strmchsrDataStore.edit { it[Keys.RADAR_LAYER] = layer.name }
    }

    suspend fun setThemePreset(preset: AppThemePreset) {
        context.strmchsrDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setPanelShape(shape: PanelShapeStyle) {
        context.strmchsrDataStore.edit { it[Keys.PANEL_SHAPE] = shape.name }
    }

    suspend fun setPanelOpacity(opacity: Float) {
        context.strmchsrDataStore.edit { it[Keys.PANEL_OPACITY] = opacity.coerceIn(0.15f, 0.92f) }
    }
}
