package com.example.data.local

import android.content.Context
import com.example.BuildConfig
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.data.remote.WeatherNetworkClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

object SlippyTileMath {
    fun latLonToTileDouble(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val n = 2.0.pow(zoom)
        val x = (lon + 180.0) / 360.0 * n
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - asinh(tan(latRad)) / PI) / 2.0 * n
        return x to y
    }

    fun tileToLatLon(x: Double, y: Double, zoom: Int): Pair<Double, Double> {
        val n = 2.0.pow(zoom)
        val lon = x / n * 360.0 - 180.0
        val latRad = atan(sinh(PI * (1.0 - 2.0 * y / n)))
        val lat = Math.toDegrees(latRad)
        return lat.coerceIn(-85.0, 85.0) to ((lon + 540.0) % 360.0 - 180.0)
    }

    fun wrapTileX(x: Int, zoom: Int): Int {
        val max = 1 shl zoom
        return ((x % max) + max) % max
    }
}

/**
 * Manages real base map, NOAA NEXRAD radar, and GOES IR satellite tile fetching
 * and persistent offline disk caching inside app-private storage (zero storage permissions required).
 */
class OfflineTileManager(context: Context) {

    private val rootDir = File(context.filesDir, "offline_tiles").apply { mkdirs(); File(this, "base_dark").deleteRecursively() }
    private val client = WeatherNetworkClient.tileOkHttpClient

    private val memoryCache = object : LruCache<String, Bitmap>(72) {}

    companion object {
        const val LAYER_BASE = "base_dark_authenticated_v2"
        const val LAYER_NEXRAD = "nexrad_noaa"
        const val LAYER_GOES_IR = "goes_ir"

        fun baseMapUrl(z: Int, x: Int, y: Int): String {
            val sub = listOf("a", "b", "c", "d")[((x + y) and 3)]
            return "https://$sub.basemaps.cartocdn.com/dark_all/$z/$x/$y.png?key=${BuildConfig.CARTO_TILE_KEY}"
        }

        fun noaaNexradUrl(z: Int, x: Int, y: Int): String =
            "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/nexrad-n0q-900913/$z/$x/$y.png"

        fun noaaGoesIrUrl(z: Int, x: Int, y: Int): String =
            "https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/goes-east-ir-13-900913/$z/$x/$y.png"
    }

    private fun tileFile(layerKey: String, z: Int, x: Int, y: Int): File {
        val safeLayer = layerKey.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dir = File(rootDir, "$safeLayer/$z/$x")
        return File(dir, "$y.png")
    }

    suspend fun loadTile(
        layerKey: String,
        url: String,
        z: Int,
        x: Int,
        y: Int,
        offlineOnly: Boolean,
        persistToDisk: Boolean = true
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$layerKey/$z/$x/$y"
        memoryCache.get(cacheKey)?.let { return@withContext it }

        val file = tileFile(layerKey, z, x, y)
        val shouldPreferDisk = offlineOnly || layerKey == LAYER_BASE

        if (shouldPreferDisk && file.exists() && file.length() > 0) {
            BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                memoryCache.put(cacheKey, bmp)
                return@withContext bmp
            }
        }

        if (offlineOnly) {
            // Even for live radar layers, fall back to last cached snapshot when offline
            if (file.exists() && file.length() > 0) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                    memoryCache.put(cacheKey, bmp)
                    return@withContext bmp
                }
            }
            return@withContext null
        }

        // Fetch live tile over HTTPS
        val fetched = runCatching {
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@use null
                if (persistToDisk) {
                    file.parentFile?.mkdirs()
                    FileOutputStream(file).use { it.write(bytes) }
                }
                bitmap
            }
        }.getOrNull()

        if (fetched != null) {
            memoryCache.put(cacheKey, fetched)
            return@withContext fetched
        }

        // Network fallback to disk cache if available
        if (file.exists() && file.length() > 0) {
            BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                memoryCache.put(cacheKey, bmp)
                return@withContext bmp
            }
        }
        null
    }

    data class RegionDownloadResult(
        val tileCount: Int,
        val sizeBytes: Long
    )

    /**
     * Pre-downloads base dark cartography + latest NOAA NEXRAD + GOES IR satellite tiles
     * around the given center across zoom levels for true offline storm chasing.
     */
    suspend fun downloadOfflineRegion(
        centerLat: Double,
        centerLon: Double,
        minZoom: Int,
        maxZoom: Int,
        includeRadar: Boolean,
        includeSatellite: Boolean,
        onProgress: (Float) -> Unit
    ): RegionDownloadResult = withContext(Dispatchers.IO) {
        val jobs = mutableListOf<Triple<String, String, Triple<Int, Int, Int>>>()

        for (z in minZoom..maxZoom) {
            val (cx, cy) = SlippyTileMath.latLonToTileDouble(centerLat, centerLon, z)
            val centerX = floor(cx).toInt()
            val centerY = floor(cy).toInt()
            val radius = if (z == maxZoom) 2 else 1
            val maxTile = (1 shl z) - 1

            for (dx in -radius..radius) {
                for (dy in -radius..radius) {
                    val tx = SlippyTileMath.wrapTileX(centerX + dx, z)
                    val ty = (centerY + dy).coerceIn(0, maxTile)
                    jobs.add(Triple(LAYER_BASE, baseMapUrl(z, tx, ty), Triple(z, tx, ty)))
                    if (includeRadar) {
                        jobs.add(Triple(LAYER_NEXRAD, noaaNexradUrl(z, tx, ty), Triple(z, tx, ty)))
                    }
                    if (includeSatellite) {
                        jobs.add(Triple(LAYER_GOES_IR, noaaGoesIrUrl(z, tx, ty), Triple(z, tx, ty)))
                    }
                }
            }
        }

        var downloadedCount = 0
        var totalBytes = 0L
        val totalJobs = jobs.size.coerceAtLeast(1)

        jobs.forEachIndexed { idx, (layer, url, coords) ->
            val (z, tx, ty) = coords
            val file = tileFile(layer, z, tx, ty)
            val bytesWritten = runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use 0L
                    val bytes = resp.body?.bytes() ?: return@use 0L
                    file.parentFile?.mkdirs()
                    FileOutputStream(file).use { it.write(bytes) }
                    bytes.size.toLong()
                }
            }.getOrDefault(0L)

            if (bytesWritten > 0L) {
                downloadedCount++
                totalBytes += bytesWritten
            }
            onProgress((idx + 1).toFloat() / totalJobs.toFloat())
        }

        RegionDownloadResult(tileCount = downloadedCount, sizeBytes = totalBytes)
    }

    suspend fun getTotalCacheBytes(): Long = withContext(Dispatchers.IO) {
        rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearAllTiles() = withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        rootDir.deleteRecursively()
        rootDir.mkdirs()
    }
}
