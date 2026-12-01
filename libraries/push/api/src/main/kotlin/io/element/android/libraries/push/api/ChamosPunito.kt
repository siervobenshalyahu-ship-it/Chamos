package io.element.android.libraries.push.api

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Chamos: puñito. Un toque que llega al otro teléfono como una vibración corta. */
object ChamosPunito {
    const val MENSAJE = "👊 Puñito"

    private val yaVibrados = LinkedHashSet<String>()

    /** Vibra una sola vez por evento (evita repetir cuando se reconstruye la notificación). */
    @Synchronized
    fun vibrarSiEs(context: Context, eventId: String, cuerpo: String?) {
        if (cuerpo?.trim() != MENSAJE) return
        if (!yaVibrados.add(eventId)) return
        if (yaVibrados.size > 100) yaVibrados.remove(yaVibrados.first())
        try {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            // toque seco y corto: pum-pum
            v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 90, 70, 140), -1))
        } catch (_: Throwable) {
        }
    }
}
