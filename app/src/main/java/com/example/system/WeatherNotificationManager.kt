package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.WeatherRepository
import com.example.data.local.OfflineTileManager
import com.example.data.local.PreferencesRepository
import com.example.data.local.StrmchsrDatabase
import com.example.data.model.AlertSeverity
import com.example.data.model.AlertToneOption
import com.example.data.model.NotificationEventType
import com.example.data.model.StormAlert
import java.util.concurrent.TimeUnit

object WeatherNotificationHelper {
    private const val WORK_NAME = "strmchsr_severe_weather_poll"

    private fun channelIdFor(tone: AlertToneOption, isExtreme: Boolean): String {
        val tier = if (isExtreme) "extreme" else "weather"
        return "strmchsr_${tier}_${tone.rawResName}"
    }

    private fun toneUri(context: Context, tone: AlertToneOption): Uri? {
        val resId = context.resources.getIdentifier(tone.rawResName, "raw", context.packageName)
        if (resId == 0) return null
        return Uri.parse("android.resource://${context.packageName}/$resId")
    }

    fun ensureChannelForTone(context: Context, tone: AlertToneOption) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val soundUri = toneUri(context, tone)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val extremeChannel = NotificationChannel(
            channelIdFor(tone, isExtreme = true),
            "${context.getString(R.string.channel_extreme_name)} (${tone.displayName})",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_extreme_desc)
            enableLights(true)
            lightColor = Color.RED
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 100, 220, 100, 360)
            if (soundUri != null) setSound(soundUri, audioAttrs)
        }

        val weatherChannel = NotificationChannel(
            channelIdFor(tone, isExtreme = false),
            "${context.getString(R.string.channel_severe_name)} (${tone.displayName})",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_severe_desc)
            enableLights(true)
            lightColor = Color.YELLOW
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 160, 90, 200)
            if (soundUri != null) setSound(soundUri, audioAttrs)
        }

        manager.createNotificationChannels(listOf(extremeChannel, weatherChannel))
    }

    fun ensureChannels(context: Context, tone: AlertToneOption = AlertToneOption.NOAA_SAME) {
        ensureChannelForTone(context, tone)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postWeatherAlertNotification(
        context: Context,
        alert: StormAlert,
        tone: AlertToneOption = AlertToneOption.NOAA_SAME
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannelForTone(context, tone)

        val isExtreme = alert.severity == AlertSeverity.EXTREME
        val channelId = channelIdFor(tone, isExtreme)
        val soundUri = toneUri(context, tone)

        val accentArgb = when (alert.severity) {
            AlertSeverity.EXTREME -> 0xFFF43F5E.toInt()
            AlertSeverity.SEVERE -> 0xFFF59E0B.toInt()
            else -> 0xFF38BDF8.toInt()
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val distanceSnippet = alert.distanceMiles?.let { dist ->
            val bearing = alert.bearingCompass?.let { " $it" } ?: ""
            " (${dist.toInt()} mi$bearing)"
        } ?: ""

        val title = "${alert.severity.label}: ${alert.event}$distanceSnippet"
        val body = alert.headline.ifBlank { alert.areaDesc }
        val expanded = buildString {
            append(body)
            if (alert.instruction.isNotBlank()) {
                append("\n\nAction: ")
                append(alert.instruction.take(260))
            }
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expanded))
            .setColor(accentArgb)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (soundUri != null) {
            builder.setSound(soundUri)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), builder.build())
        }
    }

    fun postWeatherEventNotification(
        context: Context,
        eventType: NotificationEventType,
        locationName: String,
        detail: String,
        tone: AlertToneOption
    ) {
        val severity = when (eventType) {
            NotificationEventType.TORNADO, NotificationEventType.HURRICANE -> AlertSeverity.EXTREME
            NotificationEventType.THUNDERSTORM, NotificationEventType.LIGHTNING, NotificationEventType.EXTREME_HEAT -> AlertSeverity.SEVERE
            NotificationEventType.HIGH_WIND, NotificationEventType.RAIN -> AlertSeverity.MODERATE
        }
        val syntheticAlert = StormAlert(
            id = "event_${eventType.name}_${System.currentTimeMillis() / 900_000L}",
            event = "${eventType.displayName} Alert",
            phenomenon = com.example.data.model.StormPhenomenon.fromEventName(eventType.displayName),
            severity = severity,
            urgency = "Immediate",
            certainty = "Observed",
            headline = "$locationName — $detail",
            description = detail,
            instruction = "Stay weather aware and check STRMCHSR live Doppler radar.",
            areaDesc = locationName,
            senderName = "STRMCHSR Live Telemetry",
            sentIso = "",
            expiresIso = "",
            centroidLat = null,
            centroidLon = null,
            isLocal = true
        )
        postWeatherAlertNotification(context, syntheticAlert, tone)
    }

    fun syncBackgroundMonitoring(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SevereWeatherAlertWorker>(
            15,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

/**
 * Periodic WorkManager job that polls NOAA/NWS active alerts AND live atmospheric telemetry
 * for the user's saved monitoring sector, honoring per-event notification toggles and custom alert tone.
 */
class SevereWeatherAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsRepo = PreferencesRepository(applicationContext)
        val prefs = prefsRepo.getCurrentPreferences()
        if (!prefs.backgroundAlertsEnabled || prefs.offlineModeOnly) {
            return Result.success()
        }

        val db = StrmchsrDatabase.getInstance(applicationContext)
        val tileManager = OfflineTileManager(applicationContext)
        val repository = WeatherRepository(db.dao(), tileManager)

        return runCatching {
            val result = repository.refreshAll(
                lat = prefs.savedLat,
                lon = prefs.savedLon,
                locationName = prefs.savedLocationName,
                prefs = prefs
            )
            result.newlyDetectedSevereAlerts.forEach { alert ->
                WeatherNotificationHelper.postWeatherAlertNotification(
                    applicationContext,
                    alert,
                    prefs.selectedAlertTone
                )
            }
            result.triggeredTelemetryEvents.forEach { (eventType, detail) ->
                WeatherNotificationHelper.postWeatherEventNotification(
                    applicationContext,
                    eventType,
                    prefs.savedLocationName,
                    detail,
                    prefs.selectedAlertTone
                )
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
