package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_alerts")
data class CachedAlertEntity(
    @PrimaryKey val id: String,
    val event: String,
    val phenomenonName: String,
    val severityName: String,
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
    val polygonEncoded: String,
    val isLocal: Boolean,
    val isPinned: Boolean,
    val wasNotified: Boolean,
    val cachedAtMillis: Long
)

@Entity(tableName = "cached_telemetry")
data class CachedTelemetryEntity(
    @PrimaryKey val id: Int = 1,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val radarStation: String,
    val forecastOffice: String,
    val tempF: Double,
    val feelsLikeF: Double,
    val dewPointF: Double,
    val humidityPct: Int,
    val pressureHpa: Double,
    val pressureDeltaHpa: Double,
    val windMph: Double,
    val windGustMph: Double,
    val windDirectionDeg: Int,
    val capeJkg: Double,
    val visibilityMiles: Double,
    val cloudCoverPct: Int,
    val precipMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val conditionLabel: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "offline_regions")
data class OfflineRegionEntity(
    @PrimaryKey val id: String,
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

@Dao
interface StrmchsrDao {
    @Query("SELECT * FROM cached_alerts ORDER BY isPinned DESC, isLocal DESC, cachedAtMillis DESC")
    fun observeAlerts(): Flow<List<CachedAlertEntity>>

    @Query("SELECT * FROM cached_alerts")
    suspend fun getAllAlertsOnce(): List<CachedAlertEntity>

    @Query("SELECT id FROM cached_alerts WHERE isPinned = 1")
    suspend fun getPinnedAlertIds(): List<String>

    @Query("SELECT id FROM cached_alerts WHERE wasNotified = 1")
    suspend fun getNotifiedAlertIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlerts(alerts: List<CachedAlertEntity>)

    @Query("DELETE FROM cached_alerts WHERE isPinned = 0 AND cachedAtMillis < :cutoffMillis")
    suspend fun pruneStaleUnpinnedAlerts(cutoffMillis: Long)

    @Query("UPDATE cached_alerts SET isPinned = :pinned WHERE id = :alertId")
    suspend fun setAlertPinned(alertId: String, pinned: Boolean)

    @Query("UPDATE cached_alerts SET wasNotified = 1 WHERE id = :alertId")
    suspend fun markAlertNotified(alertId: String)

    @Query("SELECT * FROM cached_telemetry WHERE id = 1")
    fun observeTelemetry(): Flow<CachedTelemetryEntity?>

    @Query("SELECT * FROM cached_telemetry WHERE id = 1")
    suspend fun getTelemetryOnce(): CachedTelemetryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTelemetry(entity: CachedTelemetryEntity)

    @Query("SELECT * FROM offline_regions ORDER BY downloadedAtMillis DESC")
    fun observeOfflineRegions(): Flow<List<OfflineRegionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOfflineRegion(region: OfflineRegionEntity)

    @Query("DELETE FROM offline_regions WHERE id = :regionId")
    suspend fun deleteOfflineRegion(regionId: String)

    @Query("DELETE FROM offline_regions")
    suspend fun clearAllOfflineRegions()
}

@Database(
    entities = [
        CachedAlertEntity::class,
        CachedTelemetryEntity::class,
        OfflineRegionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StrmchsrDatabase : RoomDatabase() {
    abstract fun dao(): StrmchsrDao

    companion object {
        @Volatile
        private var INSTANCE: StrmchsrDatabase? = null

        fun getInstance(context: Context): StrmchsrDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrmchsrDatabase::class.java,
                    "strmchsr_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
