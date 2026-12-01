package com.example.ui.components

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.theme.CloudMuted
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class SplashRainDrop(
    val x: Float,
    val y: Float,
    val speed: Float,
    val length: Float,
    val alpha: Float
)

/**
 * Full-screen startup splash animation:
 * A raging animated thunderstorm (rolling storm clouds, wind-sheared rain, and bright
 * forked lightning bolts) plays directly behind completely transparent "STRMCHSR" cutout
 * letters punched through an obsidian curtain via PorterDuff.Mode.CLEAR.
 */
@Composable
fun StrmchsrSplashScreen(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.orbitron) }.getOrNull()
            ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val transition = rememberInfiniteTransition(label = "splash_thunderstorm")
    val stormClock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "storm_clock"
    )
    val rainClock by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_clock"
    )
    val cloudDrift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cloud_drift"
    )

    val rainDrops = remember {
        val rng = Random(7741)
        List(110) {
            SplashRainDrop(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                speed = 0.8f + rng.nextFloat() * 1.1f,
                length = 28f + rng.nextFloat() * 44f,
                alpha = 0.35f + rng.nextFloat() * 0.55f
            )
        }
    }

    val flashStrength = when {
        stormClock in 0.08f..0.12f -> 0.95f
        stormClock in 0.14f..0.17f -> 0.65f
        stormClock in 0.42f..0.46f -> 1.0f
        stormClock in 0.48f..0.50f -> 0.55f
        stormClock in 0.78f..0.82f -> 0.88f
        else -> 0.08f + 0.06f * sin(stormClock * 2f * PI.toFloat()).coerceAtLeast(0f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("strmchsr_splash_screen")
    ) {
        // LAYER 1: Intense Live Animated Thunderstorm Behind the Cutout Letters
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Charged tempest sky backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A162E),
                        Color(0xFF172D52),
                        Color(0xFF1D3E63),
                        Color(0xFF0A1424)
                    )
                ),
                size = size
            )

            // Rolling turbulent supercell cloud cells concentrated across the center letter band
            for (i in 0..5) {
                val shift = ((cloudDrift + i * 0.19f) % 1f)
                val cx = (shift * 1.4f - 0.2f) * w
                val cy = h * (0.36f + (i % 3) * 0.10f)
                val radius = w * (0.34f + (i % 2) * 0.16f)
                val cloudCore = if (flashStrength > 0.4f) Color(0xFF7DD3FC) else Color(0xFF38BDF8)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            cloudCore.copy(alpha = 0.30f + flashStrength * 0.42f),
                            Color(0xFF1E3A5F).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(cx, cy)
                )
            }

            // Sheet lightning illumination burst across the letter window
            if (flashStrength > 0.2f) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE).copy(alpha = flashStrength * 0.78f),
                            Color(0xFF38BDF8).copy(alpha = flashStrength * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(
                            x = w * (if (stormClock < 0.35f) 0.32f else if (stormClock < 0.65f) 0.54f else 0.72f),
                            y = h * 0.46f
                        ),
                        radius = w * 0.68f
                    ),
                    size = size
                )
            }

            // Slanted torrential rain streaks visible right through the transparent letters
            val slant = w * 0.11f
            rainDrops.forEach { d ->
                val p = (d.y + rainClock * d.speed) % 1f
                val x = (d.x * w + p * slant) % (w + 30f) - 15f
                val y = p * (h + d.length) - d.length
                drawLine(
                    color = Color(0xFFE0F2FE).copy(alpha = d.alpha * (0.55f + flashStrength * 0.45f)),
                    start = Offset(x, y),
                    end = Offset(x + slant * 0.22f, y + d.length),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }

            // Crisp forked lightning bolts slicing directly across the STRMCHSR letter zone
            if (flashStrength > 0.35f) {
                val boltX = when {
                    stormClock < 0.30f -> w * 0.28f
                    stormClock < 0.60f -> w * 0.52f
                    else -> w * 0.73f
                }
                drawSplashLightning(
                    startX = boltX,
                    topY = h * 0.26f,
                    bottomY = h * 0.68f,
                    intensity = flashStrength
                )
                drawSplashLightning(
                    startX = (boltX + w * 0.26f) % (w * 0.85f) + w * 0.08f,
                    topY = h * 0.30f,
                    bottomY = h * 0.62f,
                    intensity = flashStrength * 0.7f
                )
            }
        }

        // LAYER 2: Matte Obsidian Curtain with Completely Transparent "STRMCHSR" Knockout Cutout
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            val w = size.width
            val h = size.height

            // Solid dark curtain covering everything except the punched-out letters
            drawRect(
                color = Color(0xFF040810),
                size = size
            )

            // Dynamically fit giant bold staggered two-line futuristic wordmark:
            //   STRM
            //     CHSR
            val targetLineWidth = w * 0.72f
            val baseTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(customTypeface, Typeface.BOLD)
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
                textSize = 180f
            }
            val widestLine = maxOf(
                baseTextPaint.measureText("STRM"),
                baseTextPaint.measureText("CHSR")
            ).coerceAtLeast(1f)
            val fittedSize = (180f * (targetLineWidth / widestLine)).coerceIn(64f, 290f)
            baseTextPaint.textSize = fittedSize

            val fm = baseTextPaint.fontMetrics
            val lineHeight = (fm.descent - fm.ascent) * 0.96f
            val centerY = h * 0.46f
            val topBaselineY = centerY - lineHeight * 0.52f - (fm.ascent + fm.descent) / 2f
            val bottomBaselineY = centerY + lineHeight * 0.52f - (fm.ascent + fm.descent) / 2f

            val topX = w * 0.44f
            val bottomX = w * 0.56f

            // Punch completely transparent holes in the shape of STRM / CHSR!
            val clearPaint = Paint(baseTextPaint).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            }
            drawContext.canvas.nativeCanvas.drawText("STRM", topX, topBaselineY, clearPaint)
            drawContext.canvas.nativeCanvas.drawText("CHSR", bottomX, bottomBaselineY, clearPaint)

            // Crisp luminous glass-edge hairline outline framing the transparent cutout letters
            val rimPaint = Paint(baseTextPaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.2f
                color = android.graphics.Color.argb(
                    (125 + (flashStrength * 130).toInt()).coerceIn(100, 255),
                    165,
                    235,
                    255
                )
            }
            drawContext.canvas.nativeCanvas.drawText("STRM", topX, topBaselineY, rimPaint)
            drawContext.canvas.nativeCanvas.drawText("CHSR", bottomX, bottomBaselineY, rimPaint)
        }

        // LAYER 3: Subtle Telemetry Boot Status & "Developed by IO TechTronix" Footer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "INITIALIZING DOPPLER & ATMOSPHERIC TELEMETRY",
                style = MaterialTheme.typography.labelSmall,
                color = CloudMuted,
                letterSpacing = 1.6.sp
            )
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .width(200.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = DopplerCyan,
                trackColor = Color(0x3338BDF8)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Developed by IO TechTronix",
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite.copy(alpha = 0.9f),
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                modifier = Modifier.testTag("splash_developer_credit")
            )
        }
    }
}

private fun DrawScope.drawSplashLightning(
    startX: Float,
    topY: Float,
    bottomY: Float,
    intensity: Float
) {
    val span = bottomY - topY
    val bolt = Path().apply {
        moveTo(startX, topY)
        lineTo(startX - 28f, topY + span * 0.24f)
        lineTo(startX + 24f, topY + span * 0.45f)
        lineTo(startX - 36f, topY + span * 0.72f)
        lineTo(startX + 12f, bottomY)
    }
    val fork = Path().apply {
        moveTo(startX + 24f, topY + span * 0.45f)
        lineTo(startX + 78f, topY + span * 0.64f)
        lineTo(startX + 52f, topY + span * 0.82f)
    }
    val a = intensity.coerceIn(0f, 1f)
    drawPath(bolt, color = Color(0xFF38BDF8).copy(alpha = a * 0.55f), style = Stroke(width = 18f, cap = StrokeCap.Round))
    drawPath(bolt, color = Color.White.copy(alpha = a), style = Stroke(width = 4.5f, cap = StrokeCap.Round))
    drawPath(fork, color = Color(0xFFBAE6FD).copy(alpha = a * 0.85f), style = Stroke(width = 2.8f, cap = StrokeCap.Round))
}
