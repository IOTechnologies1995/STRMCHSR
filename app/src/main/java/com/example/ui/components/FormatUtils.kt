package com.example.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object WeatherFormatters {
    fun formatTemp(tempF: Double, useMetric: Boolean): String {
        return if (useMetric) {
            val c = (tempF - 32.0) * 5.0 / 9.0
            "${c.roundToInt()}°C"
        } else {
            "${tempF.roundToInt()}°F"
        }
    }

    fun formatTempShort(tempF: Double, useMetric: Boolean): String {
        return if (useMetric) {
            val c = (tempF - 32.0) * 5.0 / 9.0
            "${c.roundToInt()}°"
        } else {
            "${tempF.roundToInt()}°"
        }
    }

    fun formatWind(mph: Double, useMetric: Boolean): String {
        return if (useMetric) {
            "${(mph * 1.60934).roundToInt()} km/h"
        } else {
            "${mph.roundToInt()} mph"
        }
    }

    fun formatPressure(hpa: Double, useMetric: Boolean): String {
        return if (useMetric) {
            String.format(Locale.US, "%.1f hPa", hpa)
        } else {
            val inHg = hpa * 0.029529983
            String.format(Locale.US, "%.2f inHg", inHg)
        }
    }

    fun formatPressureDelta(deltaHpa: Double, useMetric: Boolean): String {
        val trend = when {
            deltaHpa <= -2.0 -> "Rapid Drop"
            deltaHpa <= -0.5 -> "Falling"
            deltaHpa >= 1.5 -> "Rising Fast"
            deltaHpa >= 0.5 -> "Rising"
            else -> "Steady"
        }
        val sign = if (deltaHpa >= 0) "+" else ""
        return if (useMetric) {
            "$trend (${sign}${String.format(Locale.US, "%.1f", deltaHpa)} hPa)"
        } else {
            val dInHg = deltaHpa * 0.029529983
            "$trend (${sign}${String.format(Locale.US, "%.2f", dInHg)})"
        }
    }

    fun formatVisibility(miles: Double, useMetric: Boolean): String {
        return if (useMetric) {
            String.format(Locale.US, "%.1f km", miles * 1.60934)
        } else {
            String.format(Locale.US, "%.1f mi", miles)
        }
    }

    fun formatDistance(miles: Double, useMetric: Boolean): String {
        return if (useMetric) {
            "${(miles * 1.60934).roundToInt()} km"
        } else {
            "${miles.roundToInt()} mi"
        }
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun formatEpochTime(epochMillis: Long): String {
        return SimpleDateFormat("h:mm a", Locale.US).format(Date(epochMillis))
    }

    fun formatRadarTimestamp(epochSec: Long): String {
        return SimpleDateFormat("h:mm a", Locale.US).format(Date(epochSec * 1000L))
    }

    fun capeCategory(capeJkg: Double): String = when {
        capeJkg >= 3000.0 -> "Extreme Instability"
        capeJkg >= 1800.0 -> "Strong Supercell Fuel"
        capeJkg >= 800.0 -> "Moderate Convective"
        capeJkg >= 200.0 -> "Marginal Buoyancy"
        else -> "Stable Air Mass"
    }
}
