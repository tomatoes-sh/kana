package app.kana.learn.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class FoleySound {
    TICK,
    GLINT,
    CARD_FLICK,
    PAID,
    BUMP,
    HANKO,
    CLACK,
    LANDED,
}

private enum class WaveShape {
    SINE,
    TRIANGLE,
}

/**
 * Pure Kotlin 44.1kHz 16-bit mono PCM foley synthesizer matching exact Bencho acoustic profiles.
 * Pre-renders all 8 tactile sounds into static AudioTrack buffers for zero-latency playback
 * with organic micro-detune on rapid taps.
 */
class BenchoFoleySynthesizer {

    private val lock = Any()
    private val tracks = HashMap<FoleySound, AudioTrack>(FoleySound.entries.size)
    private var prepared = false
    private var released = false

    private val sonificationAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    /**
     * Pre-renders all 8 Bencho PCM AudioTrack buffers once. Safe to call from a background thread.
     */
    fun prepare() {
        synchronized(lock) {
            if (prepared || released) return
            prepared = true
            if (isRobolectricRuntime()) return
            for (sound in FoleySound.entries) {
                val pcm = renderPcmBuffer(sound)
                buildStaticTrack(pcm)?.let { tracks[sound] = it }
            }
        }
    }

    /**
     * Plays a pre-rendered tactile foley buffer with optional micro-detune (+/- 2% on TICK/GLINT).
     */
    fun play(
        sound: FoleySound,
        enabled: Boolean = true,
    ) {
        if (!enabled || released || isRobolectricRuntime()) return
        if (!prepared) {
            prepare()
        }
        synchronized(lock) {
            val track = tracks[sound] ?: return
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.stop()
                track.reloadStaticData()
                val detune = when (sound) {
                    FoleySound.TICK -> 1f + (Random.nextFloat() * 2f - 1f) * 0.025f
                    FoleySound.GLINT -> 1f + (Random.nextFloat() * 2f - 1f) * 0.02f
                    else -> 1f
                }
                track.playbackRate = (SAMPLE_RATE * detune).roundToInt()
                track.play()
            }
        }
    }

    fun release() {
        synchronized(lock) {
            released = true
            for (track in tracks.values) {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
            tracks.clear()
        }
    }

    /**
     * Renders a single 44.1kHz 16-bit mono PCM sound buffer matching the Bencho acoustic spec.
     */
    fun renderPcmBuffer(sound: FoleySound): ShortArray {
        val totalSec = when (sound) {
            FoleySound.TICK -> 0.055
            FoleySound.GLINT -> 0.070
            FoleySound.CARD_FLICK -> 0.110
            FoleySound.PAID -> 0.290
            FoleySound.BUMP -> 0.160
            FoleySound.HANKO -> 0.115
            FoleySound.CLACK -> 0.130
            FoleySound.LANDED -> 0.580
        }
        val mix = DoubleArray((totalSec * SAMPLE_RATE).roundToInt())

        when (sound) {
            FoleySound.TICK -> {
                addTone(mix, WaveShape.SINE, 240.0, 184.0, 0.0, 0.042, 0.28, 0.0015)
                addTone(mix, WaveShape.TRIANGLE, 480.0, 290.0, 0.0, 0.016, 0.08, 0.001)
            }

            FoleySound.GLINT -> {
                addTone(mix, WaveShape.SINE, 2280.0, 2120.0, 0.0, 0.032, 0.12, 0.001)
                addTone(mix, WaveShape.SINE, 270.0, 232.0, 0.0, 0.055, 0.22, 0.0015)
            }

            FoleySound.CARD_FLICK -> {
                addBandpassNoise(mix, 0.0, 0.068, 1180.0, 2650.0, 1.5, 0.24, seed = 101)
                addBandpassNoise(mix, 0.022, 0.072, 2900.0, 1650.0, 1.8, 0.14, seed = 202)
                addTone(mix, WaveShape.SINE, 195.0, 145.0, 0.004, 0.036, 0.09, 0.002)
            }

            FoleySound.PAID -> {
                addTone(mix, WaveShape.SINE, 587.33, 587.33, 0.0, 0.14, 0.22, 0.003)
                addTone(mix, WaveShape.SINE, 880.0, 880.0, 0.058, 0.21, 0.26, 0.003)
                addTone(mix, WaveShape.SINE, 1760.0, 1760.0, 0.062, 0.16, 0.055, 0.004)
            }

            FoleySound.BUMP -> {
                addTone(mix, WaveShape.SINE, 252.0, 198.0, 0.0, 0.068, 0.24, 0.002)
                addTone(mix, WaveShape.SINE, 206.0, 168.0, 0.052, 0.088, 0.20, 0.0025)
                addTone(mix, WaveShape.TRIANGLE, 124.0, 96.0, 0.052, 0.075, 0.07, 0.002)
            }

            FoleySound.HANKO -> {
                addTone(mix, WaveShape.SINE, 112.0, 64.0, 0.0, 0.095, 0.34, 0.0015)
                addBandpassNoise(mix, 0.0, 0.022, 1850.0, 1200.0, 1.3, 0.19, seed = 303)
                addTone(mix, WaveShape.SINE, 240.0, 175.0, 0.006, 0.050, 0.11, 0.002)
            }

            FoleySound.CLACK -> {
                addTone(mix, WaveShape.SINE, 88.0, 68.0, 0.0, 0.110, 0.28, 0.0015)
                addBandpassNoise(mix, 0.0, 0.016, 2550.0, 1800.0, 2.0, 0.18, seed = 404)
                addTone(mix, WaveShape.SINE, 2480.0, 2150.0, 0.0, 0.024, 0.10, 0.001)
                addBandpassNoise(mix, 0.044, 0.018, 2750.0, 2000.0, 2.0, 0.20, seed = 505)
                addTone(mix, WaveShape.SINE, 2680.0, 2320.0, 0.044, 0.028, 0.12, 0.001)
            }

            FoleySound.LANDED -> {
                addTone(mix, WaveShape.SINE, 164.81, 164.81, 0.0, 0.28, 0.18, 0.004)
                addTone(mix, WaveShape.SINE, 329.63, 329.63, 0.015, 0.38, 0.20, 0.005)
                addTone(mix, WaveShape.SINE, 493.88, 493.88, 0.075, 0.40, 0.18, 0.005)
                addTone(mix, WaveShape.SINE, 659.25, 659.25, 0.135, 0.42, 0.17, 0.006)
                addTone(mix, WaveShape.SINE, 1318.5, 1318.5, 0.140, 0.28, 0.04, 0.008)
            }
        }

        // Convert to 16-bit PCM with warm soft-clip headroom
        return ShortArray(mix.size) { i ->
            val shaped = tanh(mix[i] * MASTER_GAIN)
            (shaped * 31000.0).roundToInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun addTone(
        buffer: DoubleArray,
        shape: WaveShape,
        startFreq: Double,
        endFreq: Double,
        delaySec: Double,
        durationSec: Double,
        peakGain: Double,
        attackSec: Double,
    ) {
        val startIdx = (delaySec * SAMPLE_RATE).roundToInt().coerceAtLeast(0)
        val len = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val attackSamples = (attackSec * SAMPLE_RATE).coerceAtLeast(1.0)
        val decaySamples = (len - attackSamples).coerceAtLeast(1.0)
        val freqRatio = if (startFreq > 0.0) endFreq / startFreq else 1.0

        var phase = 0.0
        for (n in 0 until len) {
            val idx = startIdx + n
            if (idx >= buffer.size) break
            val frac = n.toDouble() / len.toDouble()
            val freq = if (freqRatio == 1.0) startFreq else startFreq * freqRatio.pow(frac)
            phase += TWO_PI * freq / SAMPLE_RATE

            val env = if (n < attackSamples) {
                n / attackSamples
            } else {
                val u = (n - attackSamples) / decaySamples
                exp(-7.6 * u)
            }

            val sample = when (shape) {
                WaveShape.SINE -> sin(phase)
                WaveShape.TRIANGLE -> (2.0 / PI) * asin(sin(phase))
            }
            buffer[idx] += sample * env * peakGain
        }
    }

    private fun addBandpassNoise(
        buffer: DoubleArray,
        delaySec: Double,
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        q: Double,
        peakGain: Double,
        seed: Int,
    ) {
        val startIdx = (delaySec * SAMPLE_RATE).roundToInt().coerceAtLeast(0)
        val len = (durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
        val attackSec = min(0.005, durationSec * 0.2)
        val attackSamples = (attackSec * SAMPLE_RATE).coerceAtLeast(1.0)
        val decaySamples = (len - attackSamples).coerceAtLeast(1.0)
        val freqRatio = if (startFreq > 0.0) endFreq / startFreq else 1.0
        val rng = Random(seed)

        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0

        for (n in 0 until len) {
            val idx = startIdx + n
            if (idx >= buffer.size) break
            val frac = n.toDouble() / len.toDouble()
            val fc = (startFreq * freqRatio.pow(frac)).coerceIn(80.0, SAMPLE_RATE * 0.42)
            val omega = TWO_PI * fc / SAMPLE_RATE
            val sinW = sin(omega)
            val cosW = cos(omega)
            val alpha = sinW / (2.0 * q.coerceAtLeast(0.4))
            val a0 = 1.0 + alpha
            val b0 = alpha / a0
            val b2 = -alpha / a0
            val a1 = (-2.0 * cosW) / a0
            val a2 = (1.0 - alpha) / a0

            val x0 = rng.nextDouble() * 2.0 - 1.0
            val y0 = b0 * x0 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0

            val env = if (n < attackSamples) {
                n / attackSamples
            } else {
                val u = (n - attackSamples) / decaySamples
                exp(-7.4 * u)
            }
            buffer[idx] += y0 * env * peakGain
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack? = runCatching {
        val byteLen = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(sonificationAttributes)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(byteLen.coerceAtLeast(64))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track
    }.getOrNull()

    private fun isRobolectricRuntime(): Boolean {
        val fp = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        return fp.equals("robolectric", ignoreCase = true) ||
            model.contains("robolectric", ignoreCase = true)
    }

    companion object {
        const val SAMPLE_RATE: Int = 44_100
        private const val TWO_PI: Double = 2.0 * PI
        private const val MASTER_GAIN: Double = 1.35

        @Volatile
        private var instance: BenchoFoleySynthesizer? = null

        fun getInstance(): BenchoFoleySynthesizer =
            instance ?: synchronized(this) {
                instance ?: BenchoFoleySynthesizer().also { instance = it }
            }
    }
}
