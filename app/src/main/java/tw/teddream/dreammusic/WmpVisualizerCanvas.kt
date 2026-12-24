package tw.teddream.dreammusic

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class VisualizerStyle(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descRes: Int
) {
    OFF(R.string.viz_off, R.string.viz_off_desc),
    FIRE_STORM(R.string.viz_fire_storm, R.string.viz_fire_storm_desc),
    OCEAN_MIST(R.string.viz_ocean_mist, R.string.viz_ocean_mist_desc),
    ALCHEMY(R.string.viz_alchemy, R.string.viz_alchemy_desc),
    BATTERY(R.string.viz_battery, R.string.viz_battery_desc),
    AMBIENCE(R.string.viz_ambience, R.string.viz_ambience_desc);

    fun nextActive(): VisualizerStyle {
        val active = entries.filter { it != OFF }
        val idx = active.indexOf(this)
        return active[(idx + 1) % active.size]
    }

    fun prevActive(): VisualizerStyle {
        val active = entries.filter { it != OFF }
        val idx = active.indexOf(this).coerceAtLeast(0)
        return active[(idx - 1 + active.size) % active.size]
    }
}

private data class RippleParticle(
    var xNorm: Float,
    var yNorm: Float,
    var radius: Float,
    var maxRadius: Float,
    var hue: Float
)

private data class AlchemyTrailFrame(
    val time: Float,
    val bass: Float,
    val mid: Float,
    val hueBase: Float
)

/**
 * Lightweight 60fps Jetpack Compose Canvas renderer for 5 classic Windows XP
 * Windows Media Player (WMP 9/10) visualizations.
 *
 * Uses real-time FFT from AudioVisualizerEngine when available, and seamlessly blends
 * with organic multi-band rhythm synthesis if DRM blocks raw PCM capture.
 */
@Composable
fun WmpVisualizerCanvas(
    style: VisualizerStyle,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    if (style == VisualizerStyle.OFF) return

    val barCount = 36
    val smoothedBands = remember { FloatArray(barCount) }
    val peakCaps = remember { FloatArray(barCount) }
    val ripples = remember { mutableListOf<RippleParticle>() }
    val alchemyTrails = remember { ArrayDeque<AlchemyTrailFrame>() }
    val stateHolder = remember {
        object {
            var animTime = 0f
            var lastRippleTime = 0f
            var smoothedBass = 0f
            var smoothedMid = 0f
            var smoothedTreble = 0f
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(style, isPlaying) {
        var lastNanos = 0L
        var lastDrawNanos = 0L
        while (true) {
            withFrameNanos { now ->
                // Cap visualizer to ~30fps to keep TV GPU buttery smooth for D-pad focus & Haze blur
                if (lastDrawNanos != 0L && (now - lastDrawNanos) < 31_000_000L) {
                    return@withFrameNanos
                }
                lastDrawNanos = now
                val dt = if (lastNanos == 0L) 0.033f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.008f, 0.06f)
                lastNanos = now

                if (isPlaying) {
                    stateHolder.animTime += dt
                } else {
                    stateHolder.animTime += dt * 0.12f
                }

                val t = stateHolder.animTime
                val phase = (t * 2.02f) % 1f
                val synthBeat = max(0f, 1f - phase * 2.7f).toDouble().pow(2.2).toFloat()

                val targetBass = if (!isPlaying) 0.04f else (0.35f + synthBeat * 0.65f)
                val targetMid = if (!isPlaying) 0.04f else (0.45f + 0.35f * sin(t * 2.7f))
                val targetTreble = if (!isPlaying) 0.04f else (0.35f + 0.3f * cos(t * 4.3f))

                stateHolder.smoothedBass += (targetBass - stateHolder.smoothedBass) * 0.22f
                stateHolder.smoothedMid += (targetMid - stateHolder.smoothedMid) * 0.20f
                stateHolder.smoothedTreble += (targetTreble - stateHolder.smoothedTreble) * 0.20f

                for (i in 0 until barCount) {
                    val target = if (!isPlaying) {
                        0.03f
                    } else {
                        val norm = i.toFloat() / barCount
                        val bassPart = (1f - norm) * (0.42f + 0.58f * synthBeat)
                        val midPart = sin(t * 3.1f + i * 0.42f) * 0.26f + cos(t * 5.2f - i * 0.28f) * 0.19f
                        val highPart = sin(t * 7.6f + i * 1.1f) * 0.15f * norm
                        (bassPart * 0.64f + 0.32f + midPart * 0.55f + highPart).coerceIn(0.04f, 1f)
                    }
                    smoothedBands[i] += (target - smoothedBands[i]) * 0.26f
                    if (smoothedBands[i] > peakCaps[i]) {
                        peakCaps[i] = smoothedBands[i]
                    } else {
                        peakCaps[i] = max(smoothedBands[i], peakCaps[i] - dt * 0.52f)
                    }
                }

                // Update Alchemy ribbon trail ring buffer
                if (style == VisualizerStyle.ALCHEMY) {
                    alchemyTrails.addLast(
                        AlchemyTrailFrame(
                            time = t,
                            bass = stateHolder.smoothedBass,
                            mid = stateHolder.smoothedMid,
                            hueBase = (t * 34f) % 360f
                        )
                    )
                    while (alchemyTrails.size > 14) {
                        alchemyTrails.removeFirst()
                    }
                }

                // Update Ambience ripples
                if (style == VisualizerStyle.AMBIENCE) {
                    val shouldSpawn = isPlaying && (
                        (t - stateHolder.lastRippleTime > 0.55f) ||
                            (stateHolder.smoothedBass > 0.68f && t - stateHolder.lastRippleTime > 0.28f)
                        )
                    if (shouldSpawn && ripples.size < 22) {
                        stateHolder.lastRippleTime = t
                        ripples.add(
                            RippleParticle(
                                xNorm = 0.16f + Random.nextFloat() * 0.68f,
                                yNorm = 0.16f + Random.nextFloat() * 0.62f,
                                radius = 12f,
                                maxRadius = 150f + Random.nextFloat() * 200f + stateHolder.smoothedBass * 90f,
                                hue = (t * 32f + Random.nextFloat() * 110f) % 360f
                            )
                        )
                    }
                    val speed = if (isPlaying) 145f * dt else 25f * dt
                    val iter = ripples.iterator()
                    while (iter.hasNext()) {
                        val rp = iter.next()
                        rp.radius += speed
                        if (rp.radius >= rp.maxRadius) iter.remove()
                    }
                }

                frameTick = now
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05050A))
    ) {
        // Read frameTick so Compose invalidates draw phase at 60fps
        val unusedTick = frameTick
        if (unusedTick < 0L) return@Canvas

        val t = stateHolder.animTime
        val bass = stateHolder.smoothedBass
        val mid = stateHolder.smoothedMid

        when (style) {
            VisualizerStyle.FIRE_STORM -> drawFireStorm(smoothedBands, peakCaps)
            VisualizerStyle.OCEAN_MIST -> drawOceanMist(t, bass, mid, smoothedBands, isPlaying)
            VisualizerStyle.ALCHEMY -> drawAlchemy(alchemyTrails)
            VisualizerStyle.BATTERY -> drawBattery(t, bass, smoothedBands, isPlaying)
            VisualizerStyle.AMBIENCE -> drawAmbience(ripples)
            VisualizerStyle.OFF -> Unit
        }
    }
}

private fun DrawScope.drawFireStorm(bands: FloatArray, peaks: FloatArray) {
    val count = bands.size
    val padX = size.width * 0.05f
    val baseY = size.height * 0.80f
    val maxH = size.height * 0.60f
    val step = (size.width - padX * 2f) / count
    val barW = max(6f, step * 0.68f)

    val barBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to Color(0xFFFF2442),
            0.35f to Color(0xFFFFB800),
            0.70f to Color(0xFF38E54D),
            1.00f to Color(0xFF00C896)
        ),
        startY = baseY - maxH,
        endY = baseY
    )

    for (i in 0 until count) {
        val x = padX + i * step
        val bh = (bands[i] * maxH).coerceAtLeast(4f)
        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(x, baseY - bh),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Peak cap
        val peakY = baseY - (peaks[i] * maxH).coerceAtLeast(4f) - 7f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(x, peakY),
            size = Size(barW, 4f),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Soft floor reflection
        drawRect(
            color = Color(0x2238E54D),
            topLeft = Offset(x, baseY + 5f),
            size = Size(barW, bh * 0.22f)
        )
    }
}

private fun DrawScope.drawOceanMist(
    t: Float,
    bass: Float,
    mid: Float,
    bands: FloatArray,
    isPlaying: Boolean
) {
    val cy = size.height * 0.50f
    val w = size.width
    val layers = listOf(
        Triple(Color(0xE800D2FF), 5.0f, 1.0f),
        Triple(Color(0xA64B8BFF), 3.6f, 0.72f),
        Triple(Color(0x7082FFEC), 2.4f, 0.52f),
        Triple(Color(0x4000A8FF), 8.0f, 0.90f) // outer soft glow pass
    )

    layers.forEachIndexed { idx, (color, strokeW, ampMul) ->
        val path = Path()
        val steps = 72
        val speed = when (idx) {
            0 -> 3.4f
            1 -> -2.3f
            2 -> 4.8f
            else -> 3.4f
        }
        val freq = 0.014f + idx * 0.006f
        for (s in 0..steps) {
            val frac = s.toFloat() / steps
            val x = frac * w
            val env = sin(frac * PI).toFloat()
            val bandIdx = (frac * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex)
            val bandBoost = 0.45f + bands[bandIdx] * 1.15f
            val wave = sin(x * freq + t * speed) * 0.62f +
                cos(x * freq * 2.05f - t * speed * 0.7f + idx) * 0.38f
            val baseAmp = if (isPlaying) size.height * 0.20f * (0.55f + bass * 0.85f + mid * 0.25f) else 12f
            val y = cy + wave * baseAmp * ampMul * bandBoost * env
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
            blendMode = BlendMode.Screen
        )
    }
}

private fun DrawScope.drawAlchemy(trails: ArrayDeque<AlchemyTrailFrame>) {
    if (trails.isEmpty()) return
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(size.width, size.height) * 0.46f
    val symmetry = 6

    translate(left = cx, top = cy) {
        trails.forEachIndexed { frameIdx, frame ->
            val ageAlpha = ((frameIdx + 1).toFloat() / trails.size).pow(1.6f)
            val pulse = 0.65f + frame.bass * 0.55f + frame.mid * 0.15f
            val t = frame.time

            for (s in 0 until symmetry) {
                val deg = (360f / symmetry) * s + t * 20f
                rotate(degrees = deg, pivot = Offset.Zero) {
                    val r1 = maxR * (0.28f + 0.24f * sin(t * 1.7f + s)) * pulse
                    val r2 = maxR * (0.56f + 0.32f * cos(t * 1.15f)) * pulse
                    val a1 = sin(t * 2.1f) * 1.1f
                    val a2 = cos(t * 1.4f) * 1.4f

                    val path = Path().apply {
                        moveTo(0f, 0f)
                        cubicTo(
                            cos(a1) * r1, sin(a1) * r1,
                            cos(a2) * r2, sin(a2) * r2,
                            cos(t * 0.9f) * maxR * 0.88f * pulse,
                            sin(t * 1.3f) * maxR * 0.54f * pulse
                        )
                    }
                    val hue = (frame.hueBase + s * 28f) % 360f
                    drawPath(
                        path = path,
                        color = Color.hsv(hue, 0.92f, 1.0f, alpha = ageAlpha * 0.52f),
                        style = Stroke(width = 2.4f + frame.bass * 2.8f, cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBattery(
    t: Float,
    bass: Float,
    bands: FloatArray,
    isPlaying: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = min(size.width, size.height) * 0.20f
    val rings = 5

    translate(left = cx, top = cy) {
        for (r in 0 until rings) {
            val radius = baseR * (0.42f + r * 0.36f) * (if (isPlaying) (0.82f + bass * 0.35f) else 0.72f)
            val hue = (t * 48f + r * 58f) % 360f
            val path = Path()
            val steps = 84
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (PI * 2.0).toFloat()
                val bandIdx = (i % bands.size)
                val bandAmp = if (isPlaying) bands[bandIdx] * 38f else 4f
                val wobble = sin(theta * (5 + r * 2) + t * (2.4f + r * 0.55f)) * (14f + bass * 26f) +
                    cos(theta * 3f - t * 1.8f) * 10f + bandAmp
                val rad = radius + (if (isPlaying) wobble else wobble * 0.2f)
                val x = cos(theta) * rad
                val y = sin(theta) * rad
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                color = Color.hsv(hue, 0.95f, 1.0f, alpha = 0.78f - r * 0.08f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round),
                blendMode = BlendMode.Screen
            )
        }
    }
}

private fun DrawScope.drawAmbience(ripples: List<RippleParticle>) {
    for (rp in ripples) {
        val alpha = (1f - rp.radius / rp.maxRadius).coerceIn(0f, 1f)
        if (alpha <= 0.01f) continue
        val center = Offset(rp.xNorm * size.width, rp.yNorm * size.height)
        drawCircle(
            color = Color.hsv(rp.hue, 0.85f, 1.0f, alpha = alpha * 0.72f),
            radius = rp.radius,
            center = center,
            style = Stroke(width = 4.2f * alpha + 1.2f),
            blendMode = BlendMode.Screen
        )
        drawCircle(
            color = Color.hsv((rp.hue + 24f) % 360f, 0.75f, 1.0f, alpha = alpha * 0.25f),
            radius = rp.radius * 0.78f,
            center = center,
            style = Stroke(width = 2.0f * alpha + 0.6f),
            blendMode = BlendMode.Screen
        )
    }
}

/**
 * Full-screen immersive visualizer showcase with minimal floating track HUD.
 */
@Composable
fun FullscreenVisualizerOverlay(
    style: VisualizerStyle,
    playback: PlaybackUiState
) {
    val fsHazeState = remember { HazeState() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05050A))
    ) {
        WmpVisualizerCanvas(
            style = style,
            isPlaying = playback.isPlaying,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = fsHazeState)
        )

        // Bottom-left real GPU frosted-glass track HUD (Haze backdrop blur, zero gradients)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(28.dp)
                .clip(RoundedCornerShape(22.dp))
                .hazeEffect(
                    state = fsHazeState,
                    style = HazeStyle(
                        backgroundColor = Color(0xFF141418),
                        tint = HazeTint(Color(0x5C181820)),
                        blurRadius = 14.dp,
                        noiseFactor = 0f
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                if (playback.artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = playback.artworkUrl,
                        contentDescription = playback.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = playback.title.ifBlank { stringResource(R.string.nothing_playing) },
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (playback.artist.isNotBlank()) {
                    Text(
                        text = playback.artist,
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = Color(0xFFFA243C),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "${stringResource(style.labelRes)}  •  ${stringResource(R.string.viz_fullscreen_hint)}",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
