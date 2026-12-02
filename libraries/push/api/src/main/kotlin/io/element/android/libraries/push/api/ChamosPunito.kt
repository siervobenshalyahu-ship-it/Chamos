package io.element.android.libraries.push.api

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build

/** Chamos: puñito. Un toque que llega al otro teléfono como una vibración corta. */
object ChamosPunito {
    const val MENSAJE = "\uD83D\uDC4A Puñito"
    private const val CANAL = "CHAMOS_PUNITO_V1"

    fun esPunito(cuerpo: String?): Boolean = cuerpo?.trim() == MENSAJE

    /**
     * Canal propio del puñito: importancia alta, vibración corta pum-pum. La vibra el sistema al mostrar
     * la notificación, así que funciona también con la app cerrada (una app en segundo plano no puede vibrar sola).
     */
    fun canal(context: Context): String {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CANAL) == null) {
                val c = NotificationChannel(CANAL, "Puñito", NotificationManager.IMPORTANCE_HIGH)
                c.description = "Un toque que hace vibrar tu teléfono"
                c.enableVibration(true)
                c.vibrationPattern = longArrayOf(0, 120, 80, 220)
                c.setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                nm.createNotificationChannel(c)
            }
        }
        return CANAL
    }
}
