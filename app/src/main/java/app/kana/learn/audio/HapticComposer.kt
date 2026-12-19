package app.kana.learn.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi

enum class HapticCue {
    TICK,
    SELECT,
    FLIP,
    CORRECT,
    WRONG,
    HANKO,
    STREAK,
    COMPLETE,
}

/**
 * Hardware tactile haptics composer calibrated across API 26..37 (Redmi Note 10 Lite through Pixel).
 * Uses VibrationEffect.Composition primitives on API 30+ (and PRIMITIVE_THUD on API 31+),
 * with clean amplitude-safe VibrationEffect.createOneShot / createWaveform fallbacks on API 26..29.
 */
class HapticComposer(context: Context) {

    private val appContext: Context = context.applicationContext

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun play(
        cue: HapticCue,
        hapticsEnabled: Boolean = true,
    ) {
        if (!hapticsEnabled || isRobolectricRuntime()) return
        val vib = vibrator ?: return
        if (!runCatching { vib.hasVibrator() }.getOrDefault(false)) return

        runCatching {
            val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                composeApi30(vib, cue) ?: fallbackApi26Effect(vib, cue)
            } else {
                fallbackApi26Effect(vib, cue)
            }
            vib.vibrate(effect)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun composeApi30(
        vib: Vibrator,
        cue: HapticCue,
    ): VibrationEffect? {
        val hasTick = runCatching {
            vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        }.getOrDefault(false)
        val hasClick = runCatching {
            vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        }.getOrDefault(false)
        val hasQuickRise = runCatching {
            vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
        }.getOrDefault(false)
        val hasThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching {
                vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
            }.getOrDefault(false)

        val comp = VibrationEffect.startComposition()
        return when (cue) {
            HapticCue.TICK -> {
                if (!hasTick) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f).compose()
            }

            HapticCue.SELECT -> {
                if (!hasClick) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f).compose()
            }

            HapticCue.FLIP -> {
                if (!hasTick) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.72f).compose()
            }

            HapticCue.CORRECT -> {
                if (!hasClick || !hasQuickRise) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f, 36)
                    .compose()
            }

            HapticCue.WRONG -> {
                if (hasThud) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.68f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.45f, 52)
                        .compose()
                } else if (hasClick) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 55)
                        .compose()
                } else {
                    null
                }
            }

            HapticCue.HANKO -> {
                if (hasThud) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.90f, 0)
                        .apply {
                            if (hasTick) addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.50f, 18)
                        }
                        .compose()
                } else if (hasClick) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f).compose()
                } else {
                    null
                }
            }

            HapticCue.STREAK -> {
                if (!hasClick) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.88f, 44)
                    .compose()
            }

            HapticCue.COMPLETE -> {
                if (!hasQuickRise || !hasClick) return null
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.58f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.82f, 48)
                    .apply {
                        if (hasThud) {
                            addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.75f, 58)
                        } else {
                            addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.92f, 58)
                        }
                    }
                    .compose()
            }
        }
    }

    /**
     * API 26..29 safe fallback (and fallback when API 30+ primitives are unavailable).
     * Devices lacking hardware amplitude control (common on ERM motors / older MIUI builds)
     * receive crisp DEFAULT_AMPLITUDE VibrationEffect.createOneShot pulses.
     */
    private fun fallbackApi26Effect(
        vib: Vibrator,
        cue: HapticCue,
    ): VibrationEffect {
        val supportsAmplitude = runCatching { vib.hasAmplitudeControl() }.getOrDefault(false)
        if (!supportsAmplitude) {
            return fallbackOneShot(cue, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
        }
        return runCatching {
            when (cue) {
                HapticCue.TICK -> VibrationEffect.createOneShot(9L, 95)
                HapticCue.SELECT -> VibrationEffect.createOneShot(12L, 125)
                HapticCue.FLIP -> VibrationEffect.createOneShot(11L, 110)
                HapticCue.HANKO -> VibrationEffect.createOneShot(24L, 215)
                HapticCue.CORRECT -> VibrationEffect.createWaveform(
                    longArrayOf(0L, 12L, 38L, 18L),
                    intArrayOf(0, 120, 0, 185),
                    -1,
                )
                HapticCue.WRONG -> VibrationEffect.createWaveform(
                    longArrayOf(0L, 26L, 56L, 24L),
                    intArrayOf(0, 180, 0, 130),
                    -1,
                )
                HapticCue.STREAK -> VibrationEffect.createWaveform(
                    longArrayOf(0L, 14L, 42L, 20L),
                    intArrayOf(0, 160, 0, 210),
                    -1,
                )
                HapticCue.COMPLETE -> VibrationEffect.createWaveform(
                    longArrayOf(0L, 14L, 46L, 16L, 48L, 32L),
                    intArrayOf(0, 130, 0, 175, 0, 225),
                    -1,
                )
            }
        }.getOrElse {
            fallbackOneShot(cue, amplitude = VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }

    private fun fallbackOneShot(
        cue: HapticCue,
        amplitude: Int,
    ): VibrationEffect {
        val durationMs = when (cue) {
            HapticCue.TICK -> 10L
            HapticCue.SELECT -> 14L
            HapticCue.FLIP -> 12L
            HapticCue.CORRECT -> 18L
            HapticCue.WRONG -> 34L
            HapticCue.HANKO -> 26L
            HapticCue.STREAK -> 22L
            HapticCue.COMPLETE -> 38L
        }
        return VibrationEffect.createOneShot(durationMs, amplitude)
    }

    private fun isRobolectricRuntime(): Boolean {
        val fp = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        return fp.equals("robolectric", ignoreCase = true) ||
            model.contains("robolectric", ignoreCase = true)
    }

    companion object {
        @Volatile
        private var instance: HapticComposer? = null

        fun getInstance(context: Context): HapticComposer =
            instance ?: synchronized(this) {
                instance ?: HapticComposer(context).also { instance = it }
            }
    }
}
