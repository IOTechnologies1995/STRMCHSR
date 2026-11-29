package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.model.AtmosphericSkyState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class WeatherParticle(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val phase: Float
)

private data class GlassDroplet(
    val xFrac: Float,
    val yFrac: Float,
    val radius: Float,
    val dripSpeed: Float,
    val highlightAlpha: Float
)

/**
 * Full-bleed live atmospheric window canvas rendered behind translucent glass panes.
 * Dynamically reflects the active weather condition with drifting cloud decks,
 * wind-driven rain or snow, forked lightning flashes, and condensation droplets on glass.
 */
@Composable
fun AtmosphericWindowCanvas(
    skyState: AtmosphericSkyState,
    windMph: Double,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "atmospheric_window")
    val flowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flow_phase"
    )
    val precipPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "precip_phase"
    )
    val lightningClock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_clock"
    )
    val dropletPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "droplet_phase"
    )

    val particles = remember {
        val rng = Random(4207)
        List(75) {
            WeatherParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.9f,
                size = 1.4f + rng.nextFloat() * 2.8f,
                alpha = 0.25f + rng.nextFloat() * 0.55f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    val glassDroplets = remember {
        val rng = Random(9182)
        List(32) {
            GlassDroplet(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radius = 2.5f + rng.nextFloat() * 5.2f,
                dripSpeed = 0.12f + rng.nextFloat() * 0.35f,
                highlightAlpha = 0.22f + rng.nextFloat() * 0.38f
            )
        }
    }

    val stars = remember {
        val rng = Random(1337)
        List(52) {
            WeatherParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat() * 0.62f,
                speed = 0.2f,
                size = 1.1f + rng.nextFloat() * 1.9f,
                alpha = 0.3f + rng.nextFloat() * 0.65f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Dynamic Sky Gradient Backdrop
        val skyColors = when (skyState) {
            AtmosphericSkyState.TORNADO_SUPERCELL -> listOf(
                Color(0xFF0A1412),
                Color(0xFF132A24),
                Color(0xFF1A252E),
                Color(0xFF090F17)
            )
            AtmosphericSkyState.HURRICANE_CYCLONE -> listOf(
                Color(0xFF06111F),
                Color(0xFF102A42),
                Color(0xFF1D3B56),
                Color(0xFF091522)
            )
            AtmosphericSkyState.SEVERE_THUNDERSTORM -> listOf(
                Color(0xFF070D1A),
                Color(0xFF111E36),
                Color(0xFF1B2B45),
                Color(0xFF0A1220)
            )
            AtmosphericSkyState.RAIN_SQUALL -> listOf(
                Color(0xFF091524),
                Color(0xFF142B42),
                Color(0xFF1D3A52),
                Color(0xFF0B1624)
            )
            AtmosphericSkyState.SNOW_BLIZZARD -> listOf(
                Color(0xFF0B182E),
                Color(0xFF1A3254),
                Color(0xFF284870),
                Color(0xFF102038)
            )
            AtmosphericSkyState.OVERCAST_FOG -> listOf(
                Color(0xFF0E1B2B),
                Color(0xFF1E3147),
                Color(0xFF2B415A),
                Color(0xFF122030)
            )
            AtmosphericSkyState.PARTLY_CLOUDY -> listOf(
                Color(0xFF0A2242),
                Color(0xFF143C69),
                Color(0xFF1E4F7D),
                Color(0xFF0D2038)
            )
            AtmosphericSkyState.CLEAR_DAY -> listOf(
                Color(0xFF0A2A56),
                Color(0xFF154E8A),
                Color(0xFF256BA6),
                Color(0xFF0E2B4A)
            )
            AtmosphericSkyState.CLEAR_NIGHT -> listOf(
                Color(0xFF040914),
                Color(0xFF09162B),
                Color(0xFF102440),
                Color(0xFF060E1B)
            )
        }

        drawRect(
            brush = Brush.verticalGradient(colors = skyColors),
            size = size
        )

        // 2. Celestial / Atmospheric Horizon Glow
        when (skyState) {
            AtmosphericSkyState.CLEAR_DAY, AtmosphericSkyState.PARTLY_CLOUDY -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x66FDE68A),
                            Color(0x3338BDF8),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.82f, h * 0.14f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.82f, h * 0.14f)
                )
            }
            AtmosphericSkyState.CLEAR_NIGHT -> {
                stars.forEach { star ->
                    val twinkle = 0.55f + 0.45f * sin(flowPhase * 4f * PI.toFloat() + star.phase)
                    drawCircle(
                        color = Color.White.copy(alpha = star.alpha * twinkle),
                        radius = star.size,
                        center = Offset(star.xFrac * w, star.yFrac * h)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x4038BDF8), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.16f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.78f, h * 0.16f)
                )
            }
            AtmosphericSkyState.TORNADO_SUPERCELL -> {
                // Iconic eerie green-emerald supercell hail core glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x5522C55E), Color(0x2210B981), Color.Transparent),
                        center = Offset(w * 0.3f, h * 0.28f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(w * 0.3f, h * 0.28f)
                )
            }
            else -> Unit
        }

        // 3. Drifting Atmospheric Cloud Decks
        val cloudAlpha = when (skyState) {
            AtmosphericSkyState.CLEAR_DAY, AtmosphericSkyState.CLEAR_NIGHT -> 0.08f
            AtmosphericSkyState.PARTLY_CLOUDY -> 0.22f
            AtmosphericSkyState.OVERCAST_FOG -> 0.38f
            else -> 0.45f
        }
        val cloudTint = when (skyState) {
            AtmosphericSkyState.TORNADO_SUPERCELL -> Color(0xFF1F4037)
            AtmosphericSkyState.SEVERE_THUNDERSTORM -> Color(0xFF1E3252)
            AtmosphericSkyState.SNOW_BLIZZARD -> Color(0xFF6A8BB0)
            AtmosphericSkyState.CLEAR_DAY, AtmosphericSkyState.PARTLY_CLOUDY -> Color(0xFF7CB7E8)
            else -> Color(0xFF284664)
        }
        for (i in 0..4) {
            val drift = ((flowPhase + i * 0.23f) % 1f)
            val cx = (drift * 1.45f - 0.22f) * w
            val cy = h * (0.12f + i * 0.14f)
            val r = w * (0.42f + (i % 3) * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cloudTint.copy(alpha = cloudAlpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }

        // 4. Hurricane Cyclonic Spiral Bands
        if (skyState == AtmosphericSkyState.HURRICANE_CYCLONE) {
            val center = Offset(w * 0.5f, h * 0.35f)
            val baseAngle = flowPhase * 360f
            for (band in 0..3) {
                val path = Path()
                for (step in 0..36) {
                    val t = step / 36f
                    val angleRad = Math.toRadians((baseAngle + band * 90f + t * 240f).toDouble())
                    val radius = w * (0.12f + t * 0.65f)
                    val px = center.x + (cos(angleRad) * radius).toFloat()
                    val py = center.y + (sin(angleRad) * radius * 0.72f).toFloat()
                    if (step == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = Color(0x2838BDF8),
                    style = Stroke(width = 18f, cap = StrokeCap.Round)
                )
            }
        }

        // 5. Forked Lightning Flash (Thunderstorm / Tornado / Hurricane)
        val hasLightning = skyState == AtmosphericSkyState.SEVERE_THUNDERSTORM ||
            skyState == AtmosphericSkyState.TORNADO_SUPERCELL
        if (hasLightning) {
            val flashIntensity = when {
                lightningClock in 0.12f..0.15f -> 0.36f
                lightningClock in 0.16f..0.18f -> 0.22f
                lightningClock in 0.74f..0.76f -> 0.28f
                else -> 0f
            }
            if (flashIntensity > 0f) {
                drawRect(
                    color = Color(0xFFBAE6FD).copy(alpha = flashIntensity * 0.45f),
                    size = size
                )
                drawLightningBolt(
                    startX = if (lightningClock < 0.5f) w * 0.68f else w * 0.28f,
                    height = h * 0.52f,
                    alpha = flashIntensity * 2.2f
                )
            }
        }

        // 6. Precipitation Streaks (Rain / Snow)
        val windSlant = ((windMph.toFloat().coerceIn(5f, 75f)) / 60f) * w * 0.14f
        when (skyState) {
            AtmosphericSkyState.RAIN_SQUALL,
            AtmosphericSkyState.SEVERE_THUNDERSTORM,
            AtmosphericSkyState.TORNADO_SUPERCELL,
            AtmosphericSkyState.HURRICANE_CYCLONE -> {
                val streakLen = if (skyState == AtmosphericSkyState.RAIN_SQUALL) 34f else 52f
                particles.forEach { p ->
                    val progress = (p.yFrac + precipPhase * p.speed * 1.4f) % 1f
                    val x = ((p.xFrac * w) + progress * windSlant) % (w + 40f) - 20f
                    val y = progress * (h + streakLen) - streakLen
                    drawLine(
                        color = Color(0xFFBAE6FD).copy(alpha = p.alpha * 0.52f),
                        start = Offset(x, y),
                        end = Offset(x + windSlant * 0.22f, y + streakLen),
                        strokeWidth = p.size * 0.55f,
                        cap = StrokeCap.Round
                    )
                }
            }
            AtmosphericSkyState.SNOW_BLIZZARD -> {
                particles.forEach { p ->
                    val progress = (p.yFrac + precipPhase * p.speed * 0.45f) % 1f
                    val sway = sin(flowPhase * 6.28f + p.phase) * 28f
                    val x = (p.xFrac * w + sway + progress * windSlant * 0.5f + w) % w
                    val y = progress * h
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = p.alpha * 0.72f),
                        radius = p.size * 1.15f,
                        center = Offset(x, y)
                    )
                }
            }
            else -> Unit
        }

        // 7. Windowpane Rain Condensation Droplets & Refraction Streaks
        val hasWetGlass = skyState == AtmosphericSkyState.RAIN_SQUALL ||
            skyState == AtmosphericSkyState.SEVERE_THUNDERSTORM ||
            skyState == AtmosphericSkyState.TORNADO_SUPERCELL ||
            skyState == AtmosphericSkyState.HURRICANE_CYCLONE
        if (hasWetGlass) {
            glassDroplets.forEach { drop ->
                val y = ((drop.yFrac + dropletPhase * drop.dripSpeed) % 1.05f) * h
                val x = drop.xFrac * w
                // Subtle trail above bead
                drawLine(
                    color = Color.White.copy(alpha = drop.highlightAlpha * 0.22f),
                    start = Offset(x, (y - drop.radius * 5f).coerceAtLeast(0f)),
                    end = Offset(x, y),
                    strokeWidth = drop.radius * 0.45f,
                    cap = StrokeCap.Round
                )
                // Glass droplet lens body
                drawCircle(
                    color = Color(0x22081524),
                    radius = drop.radius,
                    center = Offset(x, y)
                )
                // Specular rim reflection
                drawCircle(
                    color = Color.White.copy(alpha = drop.highlightAlpha),
                    radius = drop.radius * 0.34f,
                    center = Offset(x - drop.radius * 0.28f, y - drop.radius * 0.28f)
                )
            }
        }

        // 8. Subtle Windowpane Diagonal Specular Sheen & Vignette for Foreground Legibility
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0x14E0F2FE),
                    Color.Transparent,
                    Color(0x1038BDF8),
                    Color(0x55040A12)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            size = size
        )
    }
}

private fun DrawScope.drawLightningBolt(
    startX: Float,
    height: Float,
    alpha: Float
) {
    val path = Path().apply {
        moveTo(startX, 0f)
        lineTo(startX - 24f, height * 0.24f)
        lineTo(startX + 18f, height * 0.44f)
        lineTo(startX - 34f, height * 0.72f)
        lineTo(startX + 8f, height)
    }
    val branch = Path().apply {
        moveTo(startX + 18f, height * 0.44f)
        lineTo(startX + 64f, height * 0.62f)
        lineTo(startX + 48f, height * 0.78f)
    }
    val glowAlpha = alpha.coerceIn(0f, 0.85f)
    drawPath(path, color = Color(0xFF38BDF8).copy(alpha = glowAlpha * 0.45f), style = Stroke(width = 12f, cap = StrokeCap.Round))
    drawPath(path, color = Color.White.copy(alpha = glowAlpha), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
    drawPath(branch, color = Color(0xFFBAE6FD).copy(alpha = glowAlpha * 0.75f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
}
