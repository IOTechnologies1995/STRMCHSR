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
import com.example.data.model.AlertToneOption
import com.example.data.model.AppThemePreset
import com.example.data.model.HapticIntensity
import com.example.data.model.NotificationEventType
import com.example.data.model.PanelShapeStyle
import com.example.data.model.RadarOverlayLayer
import com.example.data.model.StormPhenomenon
import com.example.data.model.UserPreferences
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.strmchsrDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "strmchsr_preferences"
)

class PreferencesRepository(context: Context) {

    // Always bind DataStore to applicationContext so every component shares one persistent store
    private val appContext = context.applicationContext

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
        val USE_GPS_LOCATION = booleanPreferencesKey("use_gps_location")
        val RADAR_LAYER = stringPreferencesKey("preferred_radar_layer")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val PANEL_SHAPE = stringPreferencesKey("panel_shape")
        val PANEL_OPACITY = floatPreferencesKey("panel_opacity")
        val ENABLED_NOTIFICATION_EVENTS = stringSetPreferencesKey("enabled_notification_events")
        val SELECTED_ALERT_TONE = stringPreferencesKey("selected_alert_tone")
    }

    val preferencesFlow: Flow<UserPreferences> = appContext.strmchsrDataStore.data.map { prefs ->
        val rawPhenomena = prefs[Keys.TRACKED_PHENOMENA]
        val phenomena = if (rawPhenomena == null) {
            UserPreferences().trackedPhenomena
        } else {
            rawPhenomena.mapNotNull { name ->
                runCatching { StormPhenomenon.valueOf(name) }.getOrNull()
            }.toSet()
        }

        val rawNotifEvents = prefs[Keys.ENABLED_NOTIFICATION_EVENTS]
        val notifEvents = if (rawNotifEvents == null) {
            UserPreferences().enabledNotificationEvents
        } else {
            rawNotifEvents.mapNotNull { name ->
                runCatching { NotificationEventType.valueOf(name) }.getOrNull()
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

        val alertTone = prefs[Keys.SELECTED_ALERT_TONE]?.let {
            runCatching { AlertToneOption.valueOf(it) }.getOrNull()
        } ?: AlertToneOption.NOAA_SAME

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
            useGpsLocation = prefs[Keys.USE_GPS_LOCATION] ?: false,
            preferredRadarLayer = radarLayer,
            themePreset = themePreset,
            panelShape = panelShape,
            panelOpacity = panelOpacity,
            enabledNotificationEvents = notifEvents,
            selectedAlertTone = alertTone
        )
    }

    suspend fun getCurrentPreferences(): UserPreferences = preferencesFlow.first()

    private suspend fun commitEdit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        withContext(NonCancellable) {
            appContext.strmchsrDataStore.edit(block)
        }
    }

    suspend fun togglePhenomenon(phenomenon: StormPhenomenon) {
        commitEdit { prefs ->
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

    suspend fun setNotificationEventEnabled(eventType: NotificationEventType, enabled: Boolean) {
        commitEdit { prefs ->
            val current = prefs[Keys.ENABLED_NOTIFICATION_EVENTS]
                ?.mapNotNull { runCatching { NotificationEventType.valueOf(it) }.getOrNull() }
                ?.toMutableSet()
                ?: UserPreferences().enabledNotificationEvents.toMutableSet()

            if (enabled) current.add(eventType) else current.remove(eventType)
            prefs[Keys.ENABLED_NOTIFICATION_EVENTS] = current.map { it.name }.toSet()
        }
    }

    suspend fun setSelectedAlertTone(tone: AlertToneOption) {
        commitEdit { it[Keys.SELECTED_ALERT_TONE] = tone.name }
    }

    suspend fun setMinSeverity(severity: AlertSeverity) {
        commitEdit { it[Keys.MIN_SEVERITY] = severity.name }
    }

    suspend fun setAlertRadius(miles: Int) {
        commitEdit { it[Keys.ALERT_RADIUS_MILES] = miles }
    }

    suspend fun setUseMetric(useMetric: Boolean) {
        commitEdit { it[Keys.USE_METRIC] = useMetric }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        commitEdit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHapticIntensity(intensity: HapticIntensity) {
        commitEdit { it[Keys.HAPTIC_INTENSITY] = intensity.name }
    }

    suspend fun setBackgroundAlertsEnabled(enabled: Boolean) {
        commitEdit { it[Keys.BACKGROUND_ALERTS] = enabled }
    }

    suspend fun setOfflineModeOnly(enabled: Boolean) {
        commitEdit { it[Keys.OFFLINE_MODE_ONLY] = enabled }
    }

    suspend fun setSavedLocation(lat: Double, lon: Double, name: String, useGps: Boolean) {
        commitEdit { prefs ->
            prefs[Keys.SAVED_LAT] = lat
            prefs[Keys.SAVED_LON] = lon
            prefs[Keys.SAVED_LOCATION_NAME] = name
            prefs[Keys.USE_GPS_LOCATION] = useGps
        }
    }

    suspend fun setPreferredRadarLayer(layer: RadarOverlayLayer) {
        commitEdit { it[Keys.RADAR_LAYER] = layer.name }
    }

    suspend fun setThemePreset(preset: AppThemePreset) {
        commitEdit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setPanelShape(shape: PanelShapeStyle) {
        commitEdit { it[Keys.PANEL_SHAPE] = shape.name }
    }

    suspend fun setPanelOpacity(opacity: Float) {
        commitEdit { it[Keys.PANEL_OPACITY] = opacity.coerceIn(0.15f, 0.92f) }
    }
}
