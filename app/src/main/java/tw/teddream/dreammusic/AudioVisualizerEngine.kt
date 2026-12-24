package tw.teddream.dreammusic

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Captures real 44.1kHz 16-bit PCM audio from DreamMusic's own UID via Android 10+
 * AudioPlaybackCaptureConfiguration (MediaProjection) and runs a zero-allocation
 * 512-point Cooley-Tukey Radix-2 FFT to drive the 5 classic WMP visualizers in real time.
 */
object AudioVisualizerEngine {
    private const val TAG = "AudioViz"
    private const val SAMPLE_RATE = 44100
    private const val FFT_SIZE = 512
    private const val BAND_COUNT = 36

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var workerJob: Job? = null
    private var mediaProjection: MediaProjection? = null
    private var audioRecord: AudioRecord? = null

    @Volatile
    var isSessionRunning: Boolean = false
        private set

    @Volatile
    var isLiveAudioActive: Boolean = false
        private set

    @Volatile
    var liveBass: Float = 0f
        private set

    @Volatile
    var liveMid: Float = 0f
        private set

    @Volatile
    var liveTreble: Float = 0f
        private set

    val liveBands = FloatArray(BAND_COUNT)

    // Precomputed Hann window and bit-reversal table for 512-pt FFT
    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos(2.0 * PI * i / (FFT_SIZE - 1)))).toFloat()
    }

    @SuppressLint("MissingPermission")
    fun startWithProjection(context: Context, projection: MediaProjection) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            projection.stop()
            return
        }
        val appCtx = context.applicationContext
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "RECORD_AUDIO not granted; cannot start AudioPlaybackCapture")
            projection.stop()
            return
        }

        stop()

        mediaProjection = projection
        isSessionRunning = true

        // Android 14+ requires registering a callback before using MediaProjection
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                Log.i(TAG, "MediaProjection stopped by system")
                stop()
            }
        }, Handler(Looper.getMainLooper()))

        workerJob = scope.launch {
            try {
                val config = AudioPlaybackCaptureConfiguration.Builder(projection)
                    .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                    .addMatchingUid(Process.myUid())
                    .build()

                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                    .build()

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(FFT_SIZE * 4)

                val record = AudioRecord.Builder()
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(minBuf * 2)
                    .setAudioPlaybackCaptureConfig(config)
                    .build()

                if (record.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "AudioRecord failed to initialize (state=${record.state})")
                    record.release()
                    stop()
                    return@launch
                }

                audioRecord = record
                record.startRecording()
                Log.i(TAG, "AudioPlaybackCapture started (uid=${Process.myUid()}, rate=$SAMPLE_RATE, buf=${minBuf * 2})")

                val pcm = ShortArray(FFT_SIZE)
                val re = FloatArray(FFT_SIZE)
                val im = FloatArray(FFT_SIZE)
                var loggedLiveOnce = false
                var silentStreak = 0
                var frameCounter = 0

                while (isActive) {
                    val read = record.read(pcm, 0, FFT_SIZE, AudioRecord.READ_BLOCKING)
                    if (read <= 0) continue

                    var sumSq = 0.0
                    for (i in 0 until FFT_SIZE) {
                        val s = if (i < read) pcm[i] / 32768.0f else 0f
                        sumSq += s * s
                        re[i] = s * hannWindow[i]
                        im[i] = 0f
                    }
                    val rms = sqrt(sumSq / FFT_SIZE).toFloat()

                    if (rms > 0.0004f) {
                        silentStreak = 0
                        fftInPlace(re, im)
                        updateBandsFromFft(re, im)
                        isLiveAudioActive = true
                        if (!loggedLiveOnce) {
                            loggedLiveOnce = true
                            Log.i(TAG, "LIVE PCM DETECTED! rms=%.4f bass=%.2f mid=%.2f treble=%.2f".format(rms, liveBass, liveMid, liveTreble))
                        } else if (++frameCounter % 250 == 0) {
                            Log.d(TAG, "LIVE PCM rms=%.4f bass=%.2f mid=%.2f treble=%.2f".format(rms, liveBass, liveMid, liveTreble))
                        }
                    } else {
                        silentStreak++
                        if (silentStreak == 120 && !loggedLiveOnce) {
                            Log.w(TAG, "AudioPlaybackCapture received ~1.4s of silence (rms=%.6f)".format(rms))
                        }
                        if (silentStreak > 8) {
                            // Decay smoothly toward zero when music is silent/paused
                            liveBass *= 0.82f
                            liveMid *= 0.82f
                            liveTreble *= 0.82f
                            for (b in 0 until BAND_COUNT) liveBands[b] *= 0.82f
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "AudioPlaybackCapture error: ${e.message}", e)
            } finally {
                cleanupResources()
            }
        }
    }

    fun stop() {
        workerJob?.cancel()
        workerJob = null
        cleanupResources()
    }

    private fun cleanupResources() {
        isSessionRunning = false
        isLiveAudioActive = false
        liveBass = 0f
        liveMid = 0f
        liveTreble = 0f
        for (i in 0 until BAND_COUNT) liveBands[i] = 0f

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        mediaProjection = null
    }

    /**
     * In-place iterative Cooley-Tukey Radix-2 FFT (N = 512).
     */
    private fun fftInPlace(re: FloatArray, im: FloatArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }

        var len = 2
        while (len <= n) {
            val ang = (-2.0 * PI / len)
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                val half = len shr 1
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun updateBandsFromFft(re: FloatArray, im: FloatArray) {
        val usableBins = FFT_SIZE / 2 // 256 bins, ~86Hz per bin at 44.1kHz
        var bassSum = 0f
        var bassN = 0
        var midSum = 0f
        var midN = 0
        var trebleSum = 0f
        var trebleN = 0

        for (band in 0 until BAND_COUNT) {
            val f0 = band.toDouble() / BAND_COUNT
            val f1 = (band + 1).toDouble() / BAND_COUNT
            // Logarithmic curve covering ~86Hz (bin 1) up to ~15kHz (bin 175)
            val startBin = (1 + (f0 * f0) * 174.0).toInt().coerceIn(1, usableBins - 1)
            val endBin = max(startBin + 1, (1 + (f1 * f1) * 174.0).toInt()).coerceAtMost(usableBins)

            var magSum = 0f
            var cnt = 0
            for (k in startBin until endBin) {
                magSum += hypot(re[k], im[k])
                cnt++
            }
            val avgMag = if (cnt > 0) magSum / cnt else 0f
            // Boosted perceptual dB scaling so bass, vocals, and high frequencies punch dynamically
            val frac = band.toFloat() / BAND_COUNT
            val boost = 1.45f + frac * 2.85f
            val rawNorm = if (avgMag > 0.03f) {
                (log10(1.0 + avgMag * 5.2 * boost) / 1.58).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            val norm = if (rawNorm > 0f) rawNorm.toDouble().pow(0.85).toFloat().coerceIn(0f, 1f) else 0f
            liveBands[band] = norm

            when {
                band < 8 -> {
                    bassSum += norm
                    bassN++
                }
                band < 22 -> {
                    midSum += norm
                    midN++
                }
                else -> {
                    trebleSum += norm
                    trebleN++
                }
            }
        }

        liveBass = if (bassN > 0) (bassSum / bassN).coerceIn(0f, 1f) else 0f
        liveMid = if (midN > 0) (midSum / midN).coerceIn(0f, 1f) else 0f
        liveTreble = if (trebleN > 0) (trebleSum / trebleN).coerceIn(0f, 1f) else 0f
    }
}
