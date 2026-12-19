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
 * Hardware tactile haptics composer.
 * Uses Android VibrationEffect.Composition primitives (PRIMITIVE_TICK, PRIMITIVE_CLICK,
 * PRIMITIVE_THUD, PRIMITIVE_QUICK_RISE) on API 30+ with crisp amplitude waveforms on API 29.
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
                composeApi30(vib, cue) ?: fallbackWaveform(cue)
            } else {
                fallbackWaveform(cue)
            }
            vib.vibrate(effect)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun composeApi30(
        vib: Vibrator,
        cue: HapticCue,
    ): VibrationEffect? {
        val hasTick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)
        val hasClick = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)
        val hasQuickRise = vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE)
        val hasThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)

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

    private fun fallbackWaveform(cue: HapticCue): VibrationEffect = when (cue) {
        HapticCue.TICK -> VibrationEffect.createOneShot(9L, 95)
        HapticCue.SELECT -> VibrationEffect.createOneShot(12L, 125)
        HapticCue.FLIP -> VibrationEffect.createOneShot(11L, 110)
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
        HapticCue.HANKO -> VibrationEffect.createOneShot(24L, 215)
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
