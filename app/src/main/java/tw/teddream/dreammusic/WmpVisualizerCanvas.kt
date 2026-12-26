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
import androidx.compose.runtime.rememberUpdatedState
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
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.flow.StateFlow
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
 * Lightweight ~30fps Jetpack Compose Canvas renderer for 5 classic Windows XP
 * Windows Media Player (WMP 9/10) visualizations.
 *
 * Syncs energy, pulse onsets, cadence speed, and interlude calm states directly to
 * Apple Music's TTML synced lyrics timeline when available, and gracefully falls back
 * to organic multi-band rhythm synthesis for instrumental tracks.
 */
@Composable
fun WmpVisualizerCanvas(
    style: VisualizerStyle,
    isPlaying: Boolean,
    playbackTimeSecFlow: StateFlow<Double>,
    lyricsLines: List<LyricLine> = emptyList(),
    modifier: Modifier = Modifier
) {
    if (style == VisualizerStyle.OFF) return

    val latestLyrics by rememberUpdatedState(lyricsLines)
    val barCount = 36
    val smoothedBands = remember { FloatArray(barCount) }
    val peakCaps = remember { FloatArray(barCount) }
    val ripples = remember { mutableListOf<RippleParticle>() }
    val alchemyTrails = remember { ArrayDeque<AlchemyTrailFrame>() }
    val reusablePath = remember { Path() }
    val stateHolder = remember {
        object {
            var animTime = 0f
            var colorShift = 0f
            var lastRippleTime = 0f
            var lastLyricIndex = -1
            var smoothedBass = 0f
            var smoothedMid = 0f
            var smoothedTreble = 0f
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(style, isPlaying) {
        if (style == VisualizerStyle.ALCHEMY) {
            alchemyTrails.clear()
        }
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

                val lines = latestLyrics
                val hasSyncedLyrics = lines.isNotEmpty() && lines.any { it.startTimeSec > 0.0 || it.endTimeSec > 0.0 }
                val timeSec = playbackTimeSecFlow.value

                var onsetPulse = 0f
                var vocalPresence = 0.65f
                var cadence = 0.5f
                var syllableWave = 0f
                var lyricLineJustChanged = false

                if (isPlaying && hasSyncedLyrics) {
                    val activeIdx = lines.indexOfLast { timeSec >= it.startTimeSec - 0.15 }
                    if (activeIdx != stateHolder.lastLyricIndex && activeIdx >= 0) {
                        lyricLineJustChanged = true
                        stateHolder.lastLyricIndex = activeIdx
                    } else if (activeIdx < 0) {
                        stateHolder.lastLyricIndex = -1
                    }

                    if (activeIdx >= 0) {
                        val line = lines[activeIdx]
                        val start = line.startTimeSec
                        val nextStart = lines.getOrNull(activeIdx + 1)?.startTimeSec
                        val end = when {
                            line.endTimeSec > start -> line.endTimeSec
                            nextStart != null && nextStart > start -> min(nextStart, start + 4.5)
                            else -> start + 4.0
                        }
                        val elapsed = (timeSec - start).coerceAtLeast(0.0)
                        val duration = (end - start).coerceIn(0.4, 8.0)
                        val charCount = line.text.trim().length.coerceIn(1, 60)
                        val charsPerSec = charCount / duration
                        cadence = ((charsPerSec - 1.4) / 6.5).toFloat().coerceIn(0.18f, 1.0f)

                        if (elapsed < 0.70) {
                            onsetPulse = (1.0 - elapsed / 0.70).pow(2.0).toFloat()
                        }

                        if (timeSec <= end + 0.15) {
                            // Actively singing this lyric line
                            val phrasePos = (elapsed / duration).toFloat().coerceIn(0f, 1f)
                            val phraseArch = 0.72f + 0.28f * sin(phrasePos * PI).toFloat()
                            vocalPresence = ((0.48f + 0.52f * cadence) * phraseArch).coerceIn(0.35f, 1.0f)
                            val sylFreq = 4.2f + cadence * 6.5f
                            syllableWave = (0.5f + 0.5f * sin((elapsed * sylFreq).toFloat())) * vocalPresence
                        } else {
                            // Interlude / instrumental pause between lyric lines
                            val gapElapsed = (timeSec - end).toFloat().coerceAtLeast(0f)
                            val decay = (1f - gapElapsed / 1.4f).coerceIn(0f, 1f)
                            vocalPresence = 0.22f + 0.30f * decay
                            cadence = 0.22f
                            syllableWave = 0.12f * (0.5f + 0.5f * sin(stateHolder.animTime * 2.2f))
                        }
                    } else {
                        // Intro before first lyric line
                        vocalPresence = 0.26f
                        cadence = 0.25f
                        syllableWave = 0.14f * (0.5f + 0.5f * sin(stateHolder.animTime * 2.4f))
                    }
                }

                if (isPlaying) {
                    val speedMul = if (hasSyncedLyrics) {
                        0.52f + 0.88f * vocalPresence + 0.35f * onsetPulse
                    } else {
                        1.0f
                    }
                    stateHolder.animTime += dt * speedMul
                } else {
                    stateHolder.animTime += dt * 0.12f
                }

                val hasLiveFft = isPlaying && AudioVisualizerEngine.isLiveAudioActive
                val t = stateHolder.animTime
                val phase = (t * 2.02f) % 1f
                val synthBeat = max(0f, 1f - phase * 2.7f).toDouble().pow(2.2).toFloat()

                val targetBass = when {
                    !isPlaying -> 0.04f
                    hasLiveFft -> AudioVisualizerEngine.liveBass.coerceIn(0.05f, 1f)
                    hasSyncedLyrics -> (0.16f + 0.44f * vocalPresence + 0.46f * onsetPulse + 0.14f * synthBeat * vocalPresence).coerceIn(0.08f, 1.0f)
                    else -> 0.35f + synthBeat * 0.65f
                }
                val targetMid = when {
                    !isPlaying -> 0.04f
                    hasLiveFft -> AudioVisualizerEngine.liveMid.coerceIn(0.05f, 1f)
                    hasSyncedLyrics -> (0.16f + 0.50f * vocalPresence + 0.34f * syllableWave).coerceIn(0.08f, 1.0f)
                    else -> 0.45f + 0.35f * sin(t * 2.7f)
                }
                val targetTreble = when {
                    !isPlaying -> 0.04f
                    hasLiveFft -> AudioVisualizerEngine.liveTreble.coerceIn(0.05f, 1f)
                    hasSyncedLyrics -> (0.12f + 0.46f * cadence * vocalPresence + 0.32f * onsetPulse).coerceIn(0.06f, 1.0f)
                    else -> 0.35f + 0.3f * cos(t * 4.3f)
                }

                stateHolder.smoothedBass += (targetBass - stateHolder.smoothedBass) * (if (hasLiveFft) 0.50f else 0.25f)
                stateHolder.smoothedMid += (targetMid - stateHolder.smoothedMid) * (if (hasLiveFft) 0.45f else 0.22f)
                stateHolder.smoothedTreble += (targetTreble - stateHolder.smoothedTreble) * (if (hasLiveFft) 0.45f else 0.22f)

                // Continuous color hue cycling that accelerates on strong bass beats & treble sparkles
                val colorSpeed = if (isPlaying) {
                    18f + stateHolder.smoothedBass * 68f + stateHolder.smoothedTreble * 42f
                } else {
                    4f
                }
                stateHolder.colorShift = (stateHolder.colorShift + dt * colorSpeed) % 360f

                for (i in 0 until barCount) {
                    val target = if (!isPlaying) {
                        0.03f
                    } else if (hasLiveFft) {
                        AudioVisualizerEngine.liveBands[i].coerceIn(0.03f, 1f)
                    } else if (hasSyncedLyrics) {
                        val norm = i.toFloat() / barCount
                        val bassPart = (1f - norm) * (0.22f + 0.50f * stateHolder.smoothedBass + 0.38f * onsetPulse)
                        val midCenter = 1f - kotlin.math.abs(norm - 0.48f) * 1.6f
                        val midPart = midCenter.coerceAtLeast(0f) * (0.35f * stateHolder.smoothedMid + 0.32f * syllableWave) *
                            (0.65f + 0.35f * sin(t * (3.2f + cadence * 3.0f) + i * 0.48f))
                        val highPart = norm * (0.28f * stateHolder.smoothedTreble + 0.22f * onsetPulse) *
                            (0.6f + 0.4f * cos(t * 6.4f + i * 0.9f))
                        (bassPart * 0.62f + midPart * 0.72f + highPart * 0.55f + 0.06f * vocalPresence).coerceIn(0.04f, 1f)
                    } else {
                        val norm = i.toFloat() / barCount
                        val bassPart = (1f - norm) * (0.42f + 0.58f * synthBeat)
                        val midPart = sin(t * 3.1f + i * 0.42f) * 0.26f + cos(t * 5.2f - i * 0.28f) * 0.19f
                        val highPart = sin(t * 7.6f + i * 1.1f) * 0.15f * norm
                        (bassPart * 0.64f + 0.32f + midPart * 0.55f + highPart).coerceIn(0.04f, 1f)
                    }
                    smoothedBands[i] += (target - smoothedBands[i]) * (if (hasLiveFft) 0.45f else 0.28f)
                    if (smoothedBands[i] > peakCaps[i]) {
                        peakCaps[i] = smoothedBands[i]
                    } else {
                        peakCaps[i] = max(smoothedBands[i], peakCaps[i] - dt * 0.52f)
                    }
                }

                // Update Alchemy ribbon trail ring buffer (7 trails = lush afterimage at 1/12th GPU cost)
                if (style == VisualizerStyle.ALCHEMY) {
                    alchemyTrails.addLast(
                        AlchemyTrailFrame(
                            time = t,
                            bass = stateHolder.smoothedBass,
                            mid = stateHolder.smoothedMid,
                            hueBase = stateHolder.colorShift
                        )
                    )
                    while (alchemyTrails.size > 7) {
                        alchemyTrails.removeFirst()
                    }
                }

                // Update Ambience ripples
                if (style == VisualizerStyle.AMBIENCE) {
                    val beatBurst = hasLiveFft && stateHolder.smoothedBass > 0.58f && (t - stateHolder.lastRippleTime > 0.20f)
                    val shouldSpawn = isPlaying && (
                        beatBurst ||
                            lyricLineJustChanged ||
                            (t - stateHolder.lastRippleTime > (if (hasSyncedLyrics) (0.95f - vocalPresence * 0.45f) else 0.55f)) ||
                            (stateHolder.smoothedBass > 0.65f && t - stateHolder.lastRippleTime > 0.26f)
                        )
                    if (shouldSpawn && ripples.size < 24) {
                        stateHolder.lastRippleTime = t
                        ripples.add(
                            RippleParticle(
                                xNorm = 0.14f + Random.nextFloat() * 0.72f,
                                yNorm = 0.14f + Random.nextFloat() * 0.66f,
                                radius = 14f,
                                maxRadius = 180f + Random.nextFloat() * 220f + stateHolder.smoothedBass * 150f + onsetPulse * 55f,
                                hue = (stateHolder.colorShift + Random.nextFloat() * 95f) % 360f
                            )
                        )
                    }
                    val speed = if (isPlaying) (135f + 95f * stateHolder.smoothedBass + 45f * vocalPresence) * dt else 25f * dt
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
        // Read frameTick so Compose invalidates draw phase
        val unusedTick = frameTick
        if (unusedTick < 0L) return@Canvas

        val t = stateHolder.animTime
        val hueShift = stateHolder.colorShift
        val bass = stateHolder.smoothedBass
        val mid = stateHolder.smoothedMid

        when (style) {
            VisualizerStyle.FIRE_STORM -> drawFireStorm(smoothedBands, peakCaps, hueShift)
            VisualizerStyle.OCEAN_MIST -> drawOceanMist(t, hueShift, bass, mid, smoothedBands, isPlaying)
            VisualizerStyle.ALCHEMY -> drawAlchemy(alchemyTrails, reusablePath)
            VisualizerStyle.BATTERY -> drawBattery(t, hueShift, bass, smoothedBands, isPlaying)
            VisualizerStyle.AMBIENCE -> drawAmbience(ripples)
            VisualizerStyle.OFF -> Unit
        }
    }
}

private fun DrawScope.drawFireStorm(bands: FloatArray, peaks: FloatArray, hueShift: Float) {
    val count = bands.size
    val padX = size.width * 0.04f
    val baseY = size.height * 0.84f
    val maxH = size.height * 0.72f
    val step = (size.width - padX * 2f) / count
    val barW = max(6f, step * 0.70f)

    // Dynamic beat-shifting neon spectrum gradient (cycles smoothly through fire, sunset, aurora & cyber palettes)
    val topColor = Color.hsv((352f + hueShift) % 360f, 0.92f, 1.0f)
    val upperMidColor = Color.hsv((38f + hueShift) % 360f, 0.95f, 1.0f)
    val lowerMidColor = Color.hsv((128f + hueShift) % 360f, 0.88f, 0.95f)
    val bottomColor = Color.hsv((186f + hueShift) % 360f, 0.90f, 0.88f)
    val reflectColor = bottomColor.copy(alpha = 0.22f)

    val barBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0.00f to topColor,
            0.34f to upperMidColor,
            0.68f to lowerMidColor,
            1.00f to bottomColor
        ),
        startY = baseY - maxH,
        endY = baseY
    )

    for (i in 0 until count) {
        val x = padX + i * step
        val bh = (bands[i] * maxH).coerceAtLeast(5f)
        drawRoundRect(
            brush = barBrush,
            topLeft = Offset(x, baseY - bh),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Peak cap
        val peakY = baseY - (peaks[i] * maxH).coerceAtLeast(5f) - 7f
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(x, peakY),
            size = Size(barW, 4f),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Soft floor reflection
        drawRect(
            color = reflectColor,
            topLeft = Offset(x, baseY + 5f),
            size = Size(barW, bh * 0.22f)
        )
    }
}

private fun DrawScope.drawOceanMist(
    t: Float,
    hueShift: Float,
    bass: Float,
    mid: Float,
    bands: FloatArray,
    isPlaying: Boolean
) {
    val cy = size.height * 0.50f
    val w = size.width
    val layers = listOf(
        Triple(Color.hsv((192f + hueShift) % 360f, 0.92f, 1.0f, alpha = 0.92f), 5.4f, 1.15f),
        Triple(Color.hsv((228f + hueShift) % 360f, 0.86f, 1.0f, alpha = 0.72f), 3.8f, 0.86f),
        Triple(Color.hsv((160f + hueShift) % 360f, 0.82f, 1.0f, alpha = 0.54f), 2.6f, 0.62f),
        Triple(Color.hsv((265f + hueShift) % 360f, 0.88f, 1.0f, alpha = 0.34f), 9.0f, 1.05f)
    )

    layers.forEachIndexed { idx, (color, strokeW, ampMul) ->
        val path = Path()
        val steps = 72
        val speed = when (idx) {
            0 -> 3.6f
            1 -> -2.5f
            2 -> 5.0f
            else -> 3.6f
        }
        val freq = 0.014f + idx * 0.006f
        for (s in 0..steps) {
            val frac = s.toFloat() / steps
            val x = frac * w
            val env = sin(frac * PI).toFloat()
            val bandIdx = (frac * (bands.size - 1)).toInt().coerceIn(0, bands.lastIndex)
            val bandBoost = 0.42f + bands[bandIdx] * 1.55f
            val wave = sin(x * freq + t * speed) * 0.62f +
                cos(x * freq * 2.05f - t * speed * 0.7f + idx) * 0.38f
            val baseAmp = if (isPlaying) size.height * 0.25f * (0.50f + bass * 1.15f + mid * 0.40f) else 12f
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

private fun safeHue(h: Float): Float {
    val mod = ((h % 360f) + 360f) % 360f
    return if (mod >= 360f || mod.isNaN()) 0f else mod
}

private fun DrawScope.drawAlchemy(
    trails: ArrayDeque<AlchemyTrailFrame>,
    path: Path
) {
    if (trails.isEmpty()) return
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = min(size.width, size.height) * 0.48f
    val symmetry = 6

    // Only 7 batched drawPath calls total (zero per-frame Path allocations, zero canvas rotate push/pop)
    trails.forEachIndexed { frameIdx, frame ->
        val ageAlpha = ((frameIdx + 1).toFloat() / trails.size).pow(1.45f)
        val pulse = 0.62f + frame.bass * 0.85f + frame.mid * 0.35f
        val t = frame.time

        val baseAngle = (t * 0.42f)
        val r1 = maxR * (0.28f + 0.24f * sin(t * 1.8f)) * pulse
        val r2 = maxR * (0.58f + 0.32f * cos(t * 1.2f)) * pulse
        val a1 = sin(t * 2.2f) * 1.15f
        val a2 = cos(t * 1.5f) * 1.45f
        val endX0 = cos(t * 0.9f) * maxR * 0.92f * pulse
        val endY0 = sin(t * 1.3f) * maxR * 0.58f * pulse
        val c1x0 = cos(a1) * r1
        val c1y0 = sin(a1) * r1
        val c2x0 = cos(a2) * r2
        val c2y0 = sin(a2) * r2

        path.reset()
        for (s in 0 until symmetry) {
            val theta = baseAngle + (s * (PI.toFloat() * 2f / symmetry))
            val cs = cos(theta)
            val sn = sin(theta)
            path.moveTo(cx, cy)
            path.cubicTo(
                cx + c1x0 * cs - c1y0 * sn,
                cy + c1x0 * sn + c1y0 * cs,
                cx + c2x0 * cs - c2y0 * sn,
                cy + c2x0 * sn + c2y0 * cs,
                cx + endX0 * cs - endY0 * sn,
                cy + endX0 * sn + endY0 * cs
            )
        }

        val hue = safeHue(frame.hueBase + frameIdx * 24f)
        drawPath(
            path = path,
            color = Color.hsv(hue, 0.94f, 1.0f, alpha = ageAlpha * 0.72f),
            style = Stroke(width = 2.8f + frame.bass * 4.0f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawBattery(
    t: Float,
    hueShift: Float,
    bass: Float,
    bands: FloatArray,
    isPlaying: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val baseR = min(size.width, size.height) * 0.22f
    val rings = 5

    translate(left = cx, top = cy) {
        for (r in 0 until rings) {
            val radius = baseR * (0.40f + r * 0.38f) * (if (isPlaying) (0.78f + bass * 0.55f) else 0.72f)
            val hue = (hueShift + r * 62f) % 360f
            val path = Path()
            val steps = 84
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (PI * 2.0).toFloat()
                val bandIdx = (i % bands.size)
                val bandAmp = if (isPlaying) bands[bandIdx] * 62f else 4f
                val wobble = sin(theta * (5 + r * 2) + t * (2.6f + r * 0.60f)) * (16f + bass * 42f) +
                    cos(theta * 3f - t * 1.9f) * 12f + bandAmp
                val rad = radius + (if (isPlaying) wobble else wobble * 0.2f)
                val x = cos(theta) * rad
                val y = sin(theta) * rad
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                color = Color.hsv(hue, 0.96f, 1.0f, alpha = 0.82f - r * 0.08f),
                style = Stroke(width = 3.5f + bass * 1.8f, cap = StrokeCap.Round),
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
    playback: PlaybackUiState,
    playbackTimeSecFlow: StateFlow<Double>,
    lyricsLines: List<LyricLine> = emptyList()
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
            playbackTimeSecFlow = playbackTimeSecFlow,
            lyricsLines = lyricsLines,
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
                        backgroundColor = Color(0xFF121216),
                        tint = HazeTint(Color(0x6616161C)),
                        blurRadius = 12.dp,
                        noiseFactor = 0f
                    )
                ) {
                    inputScale = HazeInputScale.Fixed(0.25f)
                }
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
