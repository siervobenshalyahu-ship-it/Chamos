package io.element.android.libraries.pushproviders.firebase

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Recibe el puñito 👊: una vibración corta, sin sonido, con un aviso que desaparece solo.
 * Devuelve true si el mensaje era un puño (y entonces Element no tiene que hacer nada más).
 */
object ChamosPunoRx {
    private const val CANAL = "chamos_puno"
    private val PATRON = longArrayOf(0, 140, 90, 140, 90, 320)

    @JvmStatic
    fun recibir(c: Context, data: Map<String, String>): Boolean {
        if (data["chamos_puno"] != "1") return false
        try {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val de = (data["de"] ?: "").ifBlank { "Alguien" }
            val texto = "👊 $de ya está en el sitio"
            val abrir = c.packageManager.getLaunchIntentForPackage(c.packageName)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                PendingIntent.getActivity(c, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val n: Notification
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (nm.getNotificationChannel(CANAL) == null) {
                    val ch = NotificationChannel(CANAL, "Puñitos", NotificationManager.IMPORTANCE_HIGH)
                    ch.description = "Un puñito del otro teléfono: solo vibra"
                    ch.enableVibration(true)
                    ch.vibrationPattern = PATRON
                    ch.setSound(null, null)
                    ch.setShowBadge(false)
                    nm.createNotificationChannel(ch)
                }
                n = Notification.Builder(c, CANAL)
                    .setSmallIcon(android.R.drawable.stat_notify_chat)
                    .setContentText(texto)
                    .setAutoCancel(true)
                    .setTimeoutAfter(8000)
                    .setContentIntent(abrir)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                n = Notification.Builder(c)
                    .setSmallIcon(android.R.drawable.stat_notify_chat)
                    .setContentText(texto)
                    .setAutoCancel(true)
                    .setVibrate(PATRON)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setContentIntent(abrir)
                    .build()
            }
            nm.notify("chamos_puno", (data["room_id"] ?: "").hashCode(), n)
        } catch (e: Exception) {
            android.util.Log.w("Chamos", "puno rx", e)
        }
        return true
    }
}
