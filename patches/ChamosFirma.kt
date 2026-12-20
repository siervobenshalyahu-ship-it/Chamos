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
        "1aaccf431ac05a0e3d005ec8406b0e9bc776f35f3f3c42f4d888721de95e9926",
    )

    @Suppress("DEPRECATION")
    fun verificar(activity: Activity): Boolean {
        var huellas: List<String> = emptyList()
        val ok = try {
            val pm = activity.packageManager
            val firmas = if (Build.VERSION.SDK_INT >= 28) {
                pm.getPackageInfo(activity.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo?.apkContentsSigners
            } else {
                pm.getPackageInfo(activity.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            huellas = firmas?.map { f ->
                MessageDigest.getInstance("SHA-256").digest(f.toByteArray())
                    .joinToString("") { "%02x".format(it) }
            }.orEmpty()
            huellas.any { it in OFICIALES }
        } catch (e: Exception) {
            false
        }
        avisarInstalacion(activity, ok)
        // Interruptor remoto: si esta versión o esta firma fue retirada, la app queda fuera de servicio.
        ChamosBloqueo.revisar(activity, huellas)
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
    /** Firebase puede tardar en iniciarse al abrir la app: se reintenta unos segundos (ya estamos fuera del hilo principal). */
    private fun tokenFirebase(): String? {
        repeat(8) {
            val t = tokenFirebaseUna()
            if (!t.isNullOrEmpty()) return t
            try { Thread.sleep(4000) } catch (e: InterruptedException) { return null }
        }
        return null
    }

    @Volatile private var errorToken = ""
    @Volatile private var contextoApp: android.content.Context? = null

    private fun tokenFirebaseUna(): String? = try {
        // Firebase nuevo: getToken() está desactivado; el identificador llega por onRegistered y la app lo guarda aquí.
        val guardado = contextoApp!!.getSharedPreferences(contextoApp!!.packageName + "_preferences", android.content.Context.MODE_PRIVATE).getString("FCM_TOKEN", null)
        if (!guardado.isNullOrEmpty()) guardado else tokenViejo()
    } catch (e: Throwable) {
        errorToken = (e.javaClass.simpleName + ": " + (e.message ?: "")).take(110)
        null
    }

    private fun tokenViejo(): String? = try {
        val fm = Class.forName("com.google.firebase.messaging.FirebaseMessaging")
        val inst = fm.getMethod("getInstance").invoke(null)
        val tarea = fm.getMethod("getToken").invoke(inst)
        val tareas = Class.forName("com.google.android.gms.tasks.Tasks")
        val clase = Class.forName("com.google.android.gms.tasks.Task")
        tareas.getMethod("await", clase).invoke(null, tarea) as? String
    } catch (e: Throwable) {
        val causa = e.cause ?: e
        errorToken = (causa.javaClass.simpleName + ": " + (causa.message ?: "")).take(110)
        null
    }

    /**
     * Cuenta la instalación (una vez por versión): modelo del teléfono, versión y si la firma es la oficial.
     * Sin nombre, número ni mensajes; solo un identificador aleatorio de la instalación.
     */
    private fun avisarInstalacion(activity: Activity, firmaOk: Boolean) {
        try {
            val c = activity.applicationContext
            contextoApp = c
            val version = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "?"
            val p = c.getSharedPreferences("chamos_stats", android.content.Context.MODE_PRIVATE)
            val anon = p.getString("anon", null) ?: UUID.randomUUID().toString().also { p.edit().putString("anon", it).apply() }

            Thread {
                try {
                    val token = tokenFirebase() // fuera del hilo principal
                    val contar = p.getString("inst_v", "") != version
                    // Si el token no estaba o cambió, se avisa otra vez para que el servidor reconozca la app y entregue las notificaciones.
                    val registrarToken = token != null && token != p.getString("fcm_reg", "")
                    // Diagnóstico: cada 6 horas se avisa aunque no haya nada nuevo (con el motivo si no hubo token)
                    val pasoTiempo = System.currentTimeMillis() - p.getLong("fcm_t", 0L) > 6 * 3600 * 1000L
                    if (!contar && !registrarToken && !pasoTiempo) return@Thread
                    val cuerpo = org.json.JSONObject()
                        .put("t", "instalacion").put("id", anon).put("v", version)
                        .put("m", "${Build.MANUFACTURER} ${Build.MODEL}")
                        .put("p", if (firmaOk) "firma oficial" else "FIRMA NO OFICIAL")
                    if (token != null) cuerpo.put("fcm", token) else cuerpo.put("te", if (errorToken.isEmpty()) "sin token (nulo)" else errorToken)
                    if (!contar) cuerpo.put("re", 1)
                    val con = URL("https://chamos-push.siervodeyhwh57.workers.dev/e").openConnection() as HttpURLConnection
                    con.requestMethod = "POST"
                    con.connectTimeout = 8000
                    con.readTimeout = 8000
                    con.doOutput = true
                    con.setRequestProperty("content-type", "text/plain")
                    con.setRequestProperty("x-chamos-app", activity.packageName)
                    con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
                    if (con.responseCode in 200..299) {
                        val ed = p.edit()
                        if (contar) ed.putString("inst_v", version)
                        if (token != null) ed.putString("fcm_reg", token)
                        ed.putLong("fcm_t", System.currentTimeMillis())
                        ed.apply()
                    }
                    con.disconnect()
                } catch (e: Exception) {
                }
            }.start()
        } catch (e: Exception) {
        }
    }
}

/**
 * Interruptor remoto de Chamos. El servidor (/app/estado) puede declarar obsoleta una versión (por número)
 * o una firma (por huella). Esa copia muestra un aviso que no se puede cerrar y manda a la página oficial.
 * Si no hay internet se mantiene el último estado conocido; nunca bloquea por un error de red.
 */
object ChamosBloqueo {
    private const val PREFS = "chamos_bloqueo"
    private const val URL_ESTADO = "https://chamos-push.siervodeyhwh57.workers.dev/app/estado"
    private const val PAGINA = "https://chamos.pages.dev"

    private fun menor(a: String, b: String): Boolean {
        val x = a.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val y = b.split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) {
            val p = x.getOrElse(i) { 0 }
            val q = y.getOrElse(i) { 0 }
            if (p != q) return p < q
        }
        return false
    }

    fun revisar(activity: Activity, huellas: List<String>) {
        try {
            val c = activity.applicationContext
            val p = c.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            val version = c.packageManager.getPackageInfo(c.packageName, 0).versionName ?: "0"
            if (p.getBoolean("b", false)) mostrar(activity, p.getString("m", null), p.getString("u", null))
            Thread {
                try {
                    val con = URL(URL_ESTADO).openConnection() as HttpURLConnection
                    con.connectTimeout = 6000
                    con.readTimeout = 6000
                    val texto = try {
                        if (con.responseCode !in 200..299) return@Thread
                        con.inputStream.bufferedReader().use { it.readText() }
                    } finally {
                        con.disconnect()
                    }
                    val j = org.json.JSONObject(texto)
                    val minimo = j.optString("min", "")
                    val firmas = j.optJSONArray("firmas")
                    val bloqueadas = (0 until (firmas?.length() ?: 0)).map { firmas!!.getString(it).lowercase() }
                    val bloquear = (minimo.isNotEmpty() && menor(version, minimo)) || huellas.any { it in bloqueadas }
                    val msg = j.optString("mensaje", "")
                    val url = j.optString("url", "")
                    p.edit().putBoolean("b", bloquear).putString("m", msg).putString("u", url).apply()
                    if (bloquear) activity.runOnUiThread { mostrar(activity, msg, url) }
                } catch (e: Exception) {
                }
            }.start()
        } catch (e: Exception) {
        }
    }

    private var abierto = false

    private fun mostrar(activity: Activity, mensaje: String?, url: String?) {
        if (abierto || activity.isFinishing) return
        abierto = true
        val texto = if (mensaje.isNullOrBlank())
            "Esta versión de Chamos ya no funciona. Desinstálala y descarga la nueva desde la página oficial de Chamos. Para no perder tus chats cifrados, ten a la mano tu clave de recuperación."
        else mensaje
        val d = AlertDialog.Builder(activity)
            .setTitle("Esta versión de Chamos quedó obsoleta")
            .setMessage(texto)
            .setCancelable(false)
            .setPositiveButton("Abrir la página oficial", null)
            .setNegativeButton("Salir") { _, _ -> activity.finishAffinity() }
            .create()
        d.setOnDismissListener { abierto = false }
        d.setOnShowListener {
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                try {
                    activity.startActivity(
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(if (url.isNullOrBlank()) PAGINA else url)),
                    )
                } catch (e: Exception) {
                }
            }
        }
        d.show()
    }
}
