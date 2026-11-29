package com.example.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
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
import com.example.data.model.StormAlert
import java.util.concurrent.TimeUnit

object WeatherNotificationHelper {
    const val CHANNEL_EXTREME = "strmchsr_alerts_extreme"
    const val CHANNEL_SEVERE = "strmchsr_alerts_severe"
    const val CHANNEL_ADVISORY = "strmchsr_alerts_advisory"
    private const val WORK_NAME = "strmchsr_severe_weather_poll"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val extreme = NotificationChannel(
            CHANNEL_EXTREME,
            context.getString(R.string.channel_extreme_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_extreme_desc)
            enableLights(true)
            lightColor = Color.RED
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 100, 220, 100, 360)
        }

        val severe = NotificationChannel(
            CHANNEL_SEVERE,
            context.getString(R.string.channel_severe_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_severe_desc)
            enableLights(true)
            lightColor = Color.YELLOW
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 160, 90, 200)
        }

        val advisory = NotificationChannel(
            CHANNEL_ADVISORY,
            context.getString(R.string.channel_advisory_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_advisory_desc)
        }

        manager.createNotificationChannels(listOf(extreme, severe, advisory))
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

    fun postWeatherAlertNotification(context: Context, alert: StormAlert) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val channelId = when (alert.severity) {
            AlertSeverity.EXTREME -> CHANNEL_EXTREME
            AlertSeverity.SEVERE -> CHANNEL_SEVERE
            else -> CHANNEL_ADVISORY
        }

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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expanded))
            .setColor(accentArgb)
            .setPriority(
                if (alert.severity.rank >= AlertSeverity.SEVERE.rank) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(alert.id.hashCode(), notification)
        }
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
 * Periodic WorkManager job that polls NOAA/NWS active severe weather alerts for the user's
 * saved monitoring sector and dispatches emergency notifications based on their customized filters.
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
            val freshAlerts = repository.refreshAlertsForBackground(
                lat = prefs.savedLat,
                lon = prefs.savedLon,
                prefs = prefs
            )
            freshAlerts.forEach { alert ->
                WeatherNotificationHelper.postWeatherAlertNotification(applicationContext, alert)
                db.dao().markAlertNotified(alert.id)
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
