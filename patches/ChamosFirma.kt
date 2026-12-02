package io.element.android.x

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.UUID

/** Comprueba que esta copia de Chamos fue firmada con la llave oficial. */
object ChamosFirma {
    // Huella SHA-256 de la llave oficial de Chamos (sin dos puntos, en minúsculas).
    private val OFICIALES = setOf(
        "7c13b8f28ea511a38ece5bdefdf91072e8a584cde92b96a7162907a48fee6931",
        "67b0771894605d9a978599287ba6755f039f1882891afdbc1557c71cc81d551f",
        "75ebe79ffdd2f0561b5dd752cc4b9d6dc5b7aff270f13e662dd84b4e2fa147f4",
        "b85445fa460d5100d48bdc08f4ff5d6a58f3d217133a9a29ded2ed623eb32aec",
    )

    @Suppress("DEPRECATION")
    fun verificar(activity: Activity): Boolean {
        val ok = try {
            val pm = activity.packageManager
            val firmas = if (Build.VERSION.SDK_INT >= 28) {
                pm.getPackageInfo(activity.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo?.apkContentsSigners
            } else {
                pm.getPackageInfo(activity.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            firmas?.any { f ->
                MessageDigest.getInstance("SHA-256").digest(f.toByteArray())
                    .joinToString("") { "%02x".format(it) } in OFICIALES
            } == true
        } catch (e: Exception) {
            false
        }
        avisarInstalacion(activity, ok)
        if (!ok) {
            AlertDialog.Builder(activity)
                .setTitle("Copia no oficial de Chamos")
                .setMessage("Esta copia no fue firmada por el equipo de Chamos y podría ser peligrosa. Descarga la app oficial desde la página de Chamos.")
                .setCancelable(false)
                .setPositiveButton("Salir") { _, _ -> activity.finishAffinity() }
                .show()
        }
        return ok
    }

    /** El token de Firebase se pide por reflexión (compila igual con o sin Google). Sirve para que el servidor reconozca las apps con la firma nueva. */
    private fun tokenFirebase(): String? = try {
        val fm = Class.forName("com.google.firebase.messaging.FirebaseMessaging")
        val inst = fm.getMethod("getInstance").invoke(null)
        val tarea = fm.getMethod("getToken").invoke(inst)
        val tareas = Class.forName("com.google.android.gms.tasks.Tasks")
        val clase = Class.forName("com.google.android.gms.tasks.Task")
        tareas.getMethod("await", clase).invoke(null, tarea) as? String
    } catch (e: Throwable) {
        null
    }

    /**
     * Cuenta la instalación (una vez por versión): modelo del teléfono, versión y si la firma es la oficial.
     * Sin nombre, número ni mensajes; solo un identificador aleatorio de la instalación.
     */
    private fun avisarInstalacion(activity: Activity, firmaOk: Boolean) {
        try {
            val c = activity.applicationContext
            val version = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"
            val p = c.getSharedPreferences("chamos_stats", android.content.Context.MODE_PRIVATE)
            if (p.getString("inst_v", "") == version) return
            val anon = p.getString("anon", null) ?: UUID.randomUUID().toString().also { p.edit().putString("anon", it).apply() }
            val cuerpo = org.json.JSONObject()
                .put("t", "instalacion").put("id", anon).put("v", version)
                .put("m", "${Build.MANUFACTURER} ${Build.MODEL}")
                .put("p", if (firmaOk) "firma oficial" else "FIRMA NO OFICIAL")

            Thread {
                try {
                    val con = URL("https://chamos-push.siervodeyhwh57.workers.dev/e").openConnection() as HttpURLConnection
                    con.requestMethod = "POST"
                    con.connectTimeout = 8000
                    con.readTimeout = 8000
                    con.doOutput = true
                    con.setRequestProperty("content-type", "text/plain")
                    con.setRequestProperty("x-chamos-app", activity.packageName)
                    tokenFirebase()?.let { cuerpo.put("fcm", it) } // fuera del hilo principal
                    con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
                    if (con.responseCode in 200..299) p.edit().putString("inst_v", version).apply()
                    con.disconnect()
                } catch (e: Exception) {
                }
            }.start()
        } catch (e: Exception) {
        }
    }
}
