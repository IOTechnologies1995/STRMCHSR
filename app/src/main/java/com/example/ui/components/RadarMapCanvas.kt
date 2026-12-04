package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflineTileManager
import com.example.data.local.SlippyTileMath
import com.example.data.model.RadarFrame
import com.example.data.model.RadarOverlayLayer
import com.example.data.model.StormAlert
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Interactive multi-layer meteorological slippy-tile radar & satellite map.
 * Composites CartoDB Dark base maps + NOAA NEXRAD / RainViewer Doppler / GOES-East IR
 * with real offline disk-cache support, NWS severe alert polygons, storm cell markers,
 * and Doppler range rings.
 */
@Composable
fun InteractiveRadarMapCanvas(
    centerLat: Double,
    centerLon: Double,
    zoom: Int,
    userLat: Double,
    userLon: Double,
    activeLayer: RadarOverlayLayer,
    activeFrame: RadarFrame?,
    overlayOpacity: Float,
    showStormPolygons: Boolean,
    offlineOnly: Boolean,
    alerts: List<StormAlert>,
    selectedAlert: StormAlert?,
    tileManager: OfflineTileManager,
    onViewportChanged: (Double, Double, Int) -> Unit,
    onAlertTapped: (StormAlert?) -> Unit,
    modifier: Modifier = Modifier
) {
    val baseTiles = remember { mutableStateMapOf<String, Bitmap>() }
    val overlayTiles = remember { mutableStateMapOf<String, Bitmap>() }

    val latestLat by rememberUpdatedState(centerLat)
    val latestLon by rememberUpdatedState(centerLon)
    val latestZoom by rememberUpdatedState(zoom)
    val latestAlerts by rememberUpdatedState(alerts)

    var accumScale by remember { mutableStateOf(1f) }

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val tileSizePx = with(density) { 210.dp.toPx() }

        val (centerTileX, centerTileY) = SlippyTileMath.latLonToTileDouble(centerLat, centerLon, zoom)
        val halfCols = (widthPx / (2f * tileSizePx)).toInt() + 1
        val halfRows = (heightPx / (2f * tileSizePx)).toInt() + 1
        val baseX = floor(centerTileX).toInt()
        val baseY = floor(centerTileY).toInt()
        val maxTileIndex = (1 shl zoom) - 1

        val overlayKeyPrefix = when (activeLayer) {
            RadarOverlayLayer.NEXRAD_NOAA -> activeFrame?.let { "nexrad_archive_${it.timestampSec}" } ?: OfflineTileManager.LAYER_NEXRAD
            RadarOverlayLayer.GOES_SATELLITE -> OfflineTileManager.LAYER_GOES_IR
            RadarOverlayLayer.RAINVIEWER_DOPPLER -> "rv_rad_${activeFrame?.timestampSec ?: 0}"
            RadarOverlayLayer.RAINVIEWER_SATELLITE -> "rv_sat_${activeFrame?.timestampSec ?: 0}"
        }

        // Load visible base & meteorological overlay tiles asynchronously
        LaunchedEffect(baseX, baseY, zoom, overlayKeyPrefix, offlineOnly) {
            val visibleCoords = buildList {
                for (dx in -halfCols..halfCols) {
                    for (dy in -halfRows..halfRows) {
                        val ty = baseY + dy
                        if (ty in 0..maxTileIndex) {
                            val tx = SlippyTileMath.wrapTileX(baseX + dx, zoom)
                            add(tx to ty)
                        }
                    }
                }
            }

            visibleCoords.forEach { (tx, ty) ->
                val baseKey = "${OfflineTileManager.LAYER_BASE}/$zoom/$tx/$ty"
                if (!baseTiles.containsKey(baseKey)) {
                    launch {
                        val bmp = tileManager.loadTile(
                            layerKey = OfflineTileManager.LAYER_BASE,
                            url = OfflineTileManager.baseMapUrl(zoom, tx, ty),
                            z = zoom,
                            x = tx,
                            y = ty,
                            offlineOnly = offlineOnly,
                            persistToDisk = true
                        )
                        if (bmp != null) baseTiles[baseKey] = bmp
                    }
                }

                val ovKey = "$overlayKeyPrefix/$zoom/$tx/$ty"
                if (!overlayTiles.containsKey(ovKey)) {
                    launch {
                        val overlayUrl = when (activeLayer) {
                            RadarOverlayLayer.NEXRAD_NOAA -> activeFrame?.tileUrlTemplate?.replace("{z}", zoom.toString())?.replace("{x}", tx.toString())?.replace("{y}", ty.toString()) ?: OfflineTileManager.noaaNexradUrl(zoom, tx, ty)
                            RadarOverlayLayer.GOES_SATELLITE -> OfflineTileManager.noaaGoesIrUrl(zoom, tx, ty)
                            RadarOverlayLayer.RAINVIEWER_DOPPLER,
                            RadarOverlayLayer.RAINVIEWER_SATELLITE -> {
                                activeFrame?.tileUrlTemplate
                                    ?.replace("{z}", zoom.toString())
                                    ?.replace("{x}", tx.toString())
                                    ?.replace("{y}", ty.toString())
                                    ?: OfflineTileManager.noaaNexradUrl(zoom, tx, ty)
                            }
                        }
                        val persist = activeFrame == null && (activeLayer == RadarOverlayLayer.NEXRAD_NOAA ||
                            activeLayer == RadarOverlayLayer.GOES_SATELLITE)
                        val diskLayer = when (activeLayer) {
                            RadarOverlayLayer.NEXRAD_NOAA -> overlayKeyPrefix
                            RadarOverlayLayer.GOES_SATELLITE -> OfflineTileManager.LAYER_GOES_IR
                            else -> overlayKeyPrefix
                        }
                        val bmp = tileManager.loadTile(
                            layerKey = diskLayer,
                            url = overlayUrl,
                            z = zoom,
                            x = tx,
                            y = ty,
                            offlineOnly = offlineOnly,
                            persistToDisk = persist
                        )
                        if (bmp != null) overlayTiles[ovKey] = bmp
                    }
                }
            }

            // Trim memory maps so Compose state stays snappy
            if (overlayTiles.size > 90) {
                val keysToDrop = overlayTiles.keys.filter { !it.startsWith(overlayKeyPrefix) }.take(45)
                keysToDrop.forEach { overlayTiles.remove(it) }
            }
        }

        fun latLonToScreen(lat: Double, lon: Double, cLat: Double, cLon: Double, z: Int): Offset {
            val (cx, cy) = SlippyTileMath.latLonToTileDouble(cLat, cLon, z)
            val (px, py) = SlippyTileMath.latLonToTileDouble(lat, lon, z)
            val sx = widthPx / 2f + ((px - cx) * tileSizePx).toFloat()
            val sy = heightPx / 2f + ((py - cy) * tileSizePx).toFloat()
            return Offset(sx, sy)
        }

        val missingOverlay = ( -halfCols..halfCols ).any { dx ->
            (-halfRows..halfRows).any { dy ->
                val ty = baseY + dy
                val tx = SlippyTileMath.wrapTileX(baseX + dx, zoom)
                ty in 0..maxTileIndex && !overlayTiles.containsKey("$overlayKeyPrefix/$zoom/$tx/$ty")
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        val (cx, cy) = SlippyTileMath.latLonToTileDouble(latestLat, latestLon, latestZoom)
                        val newTileX = cx - (pan.x / tileSizePx)
                        val newTileY = cy - (pan.y / tileSizePx)
                        val (newLat, newLon) = SlippyTileMath.tileToLatLon(newTileX, newTileY, latestZoom)

                        accumScale *= zoomChange
                        var nextZoom = latestZoom
                        if (accumScale > 1.38f && latestZoom < 11) {
                            nextZoom = latestZoom + 1
                            accumScale = 1f
                        } else if (accumScale < 0.72f && latestZoom > 3) {
                            nextZoom = latestZoom - 1
                            accumScale = 1f
                        }
                        onViewportChanged(newLat, newLon, nextZoom)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val tapped = latestAlerts.firstOrNull { alert ->
                            val lat = alert.centroidLat ?: return@firstOrNull false
                            val lon = alert.centroidLon ?: return@firstOrNull false
                            val pos = latLonToScreen(lat, lon, latestLat, latestLon, latestZoom)
                            hypot(tapOffset.x - pos.x, tapOffset.y - pos.y) <= 44f
                        }
                        onAlertTapped(tapped)
                    }
                }
        ) {
            // Deep oceanic dark slate backdrop while tiles stream in
            drawRect(color = Color(0xFF07111D), size = size)

            // 1. Subtle coordinate graticule grid (ensures radar still looks sharp even if fully offline with uncached tiles)
            val gridStep = tileSizePx / 2f
            var gx = (size.width / 2f) % gridStep
            while (gx < size.width) {
                drawLine(Color(0x1638BDF8), Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += gridStep
            }
            var gy = (size.height / 2f) % gridStep
            while (gy < size.height) {
                drawLine(Color(0x1638BDF8), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += gridStep
            }

            // 2. Render Slippy Base Tiles + Active Radar / Satellite Overlay Tiles
            for (dx in -halfCols..halfCols) {
                for (dy in -halfRows..halfRows) {
                    val ty = baseY + dy
                    if (ty !in 0..maxTileIndex) continue
                    val tx = SlippyTileMath.wrapTileX(baseX + dx, zoom)
                    val screenLeft = (size.width / 2f + ((baseX + dx - centerTileX) * tileSizePx)).roundToInt()
                    val screenTop = (size.height / 2f + ((ty - centerTileY) * tileSizePx)).roundToInt()
                    val dstSize = IntSize(tileSizePx.roundToInt() + 1, tileSizePx.roundToInt() + 1)

                    val baseKey = "${OfflineTileManager.LAYER_BASE}/$zoom/$tx/$ty"
                    baseTiles[baseKey]?.let { bmp ->
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(screenLeft, screenTop),
                            dstSize = dstSize
                        )
                    }

                    val ovKey = "$overlayKeyPrefix/$zoom/$tx/$ty"
                    overlayTiles[ovKey]?.let { bmp ->
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(screenLeft, screenTop),
                            dstSize = dstSize,
                            alpha = overlayOpacity
                        )
                    }
                }
            }

            // 3. Doppler Range Rings around User Location (25 mi & 50 mi)
            val userScreen = latLonToScreen(userLat, userLon, centerLat, centerLon, zoom)
            val metersPerPixel = (156543.03392 * cos(Math.toRadians(userLat)) / 2.0.pow(zoom)) * (256.0 / tileSizePx)
            val ring25Px = ((25.0 * 1609.34) / metersPerPixel).toFloat()
            val ring50Px = ((50.0 * 1609.34) / metersPerPixel).toFloat()

            if (ring25Px in 16f..size.maxDimension * 1.4f) {
                drawCircle(
                    color = DopplerCyan.copy(alpha = 0.35f),
                    radius = ring25Px,
                    center = userScreen,
                    style = Stroke(
                        width = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                )
            }
            if (ring50Px in 24f..size.maxDimension * 1.6f) {
                drawCircle(
                    color = DopplerCyan.copy(alpha = 0.22f),
                    radius = ring50Px,
                    center = userScreen,
                    style = Stroke(
                        width = 1.4f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )
            }

            // 4. NWS Severe Alert Polygons & Tracked Storm Cell Markers
            if (showStormPolygons) {
                alerts.forEach { alert ->
                    val color = phenomenonColor(alert.phenomenon)
                    val isSelected = selectedAlert?.id == alert.id

                    if (alert.polygon.size >= 3) {
                        val polyPath = Path()
                        alert.polygon.forEachIndexed { idx, pt ->
                            val pos = latLonToScreen(pt.lat, pt.lon, centerLat, centerLon, zoom)
                            if (idx == 0) polyPath.moveTo(pos.x, pos.y) else polyPath.lineTo(pos.x, pos.y)
                        }
                        polyPath.close()
                        drawPath(
                            path = polyPath,
                            color = color.copy(alpha = if (isSelected) 0.34f else 0.18f)
                        )
                        drawPath(
                            path = polyPath,
                            color = color.copy(alpha = if (isSelected) 1f else 0.78f),
                            style = Stroke(width = if (isSelected) 3.5f else 2f)
                        )
                    }

                    val cLat = alert.centroidLat
                    val cLon = alert.centroidLon
                    if (cLat != null && cLon != null) {
                        val pos = latLonToScreen(cLat, cLon, centerLat, centerLon, zoom)
                        if (pos.x in -60f..(size.width + 60f) && pos.y in -60f..(size.height + 60f)) {
                            // Outer storm halo
                            drawCircle(
                                color = color.copy(alpha = if (isSelected) 0.42f else 0.24f),
                                radius = if (isSelected) 22f else 15f,
                                center = pos
                            )
                            // Core storm cell dot
                            drawCircle(
                                color = color,
                                radius = if (isSelected) 9f else 6.5f,
                                center = pos
                            )
                            drawCircle(
                                color = FrostWhite,
                                radius = if (isSelected) 3.5f else 2.5f,
                                center = pos
                            )
                        }
                    }
                }
            }

            // 5. User GPS Position Reticle
            drawCircle(
                color = DopplerCyan.copy(alpha = 0.28f),
                radius = 18f,
                center = userScreen
            )
            drawCircle(
                color = DopplerCyan,
                radius = 7.5f,
                center = userScreen
            )
            drawCircle(
                color = FrostWhite,
                radius = 3.2f,
                center = userScreen
            )
        }
        if (missingOverlay) {
            Text("Radar tiles loading or unavailable", color = FrostWhite, modifier = Modifier.align(Alignment.Center))
        }
    }
}
