package io.element.android.features.preferences.impl.chamos

import android.content.Context
import android.content.Intent
import android.net.Uri
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.matrix.api.core.DeviceId
import io.element.android.libraries.matrix.api.oauth.AccountManagementAction
import io.element.android.libraries.sessionstorage.api.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Chamos: Seguridad > Dispositivos. Lista las sesiones abiertas de la cuenta (navegadores, computadoras, teléfonos),
 * deja marcar cada una como "reconocida" y bloquearla (cerrar esa sesión). Solo existe en la app de Android.
 * "Reconocido" es una marca de esta app para avisarte de inicios nuevos; no cambia las claves de cifrado.
 */
object ChamosDispositivos {
    private const val PREFS = "chamos_dispositivos"

    private var client: MatrixClient? = null
    private var sesiones: SessionStore? = null

    fun attach(c: MatrixClient, s: SessionStore) {
        client = c
        sesiones = s
    }

    data class Dispositivo(val id: String, val nombre: String, val ultimaVez: Long, val ip: String, val esEste: Boolean, val reconocido: Boolean) {
        val tipo: String
            get() {
                val n = nombre.lowercase()
                return when {
                    listOf("firefox", "chrome", "safari", "edge", "opera", "brave", "web").any { n.contains(it) } -> "Navegador"
                    listOf("windows", "mac", "linux", "desktop", "electron").any { n.contains(it) } -> "Computadora"
                    listOf("android", "ios", "iphone", "ipad", "chamos", "element x").any { n.contains(it) } -> "Teléfono o tablet"
                    else -> "Dispositivo"
                }
            }
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun idsReconocidos(ctx: Context): MutableSet<String> = prefs(ctx).getStringSet("reconocidos", emptySet())!!.toMutableSet()

    fun reconocer(ctx: Context, id: String) {
        prefs(ctx).edit().putStringSet("reconocidos", idsReconocidos(ctx).apply { add(id) }).apply()
    }

    fun quitarReconocido(ctx: Context, id: String) {
        prefs(ctx).edit().putStringSet("reconocidos", idsReconocidos(ctx).apply { remove(id) }).apply()
    }

    private suspend fun datos() = client?.let { c -> sesiones?.getSession(c.sessionId.value) }

    private fun llamar(metodo: String, url: String, token: String): Pair<Int, String> {
        val con = URL(url).openConnection() as HttpURLConnection
        return try {
            con.requestMethod = metodo
            con.connectTimeout = 15000
            con.readTimeout = 15000
            con.setRequestProperty("Authorization", "Bearer $token")
            val code = con.responseCode
            code to ((if (code in 200..299) con.inputStream else con.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty())
        } catch (e: Exception) {
            -1 to ""
        } finally {
            con.disconnect()
        }
    }

    /** Lista las sesiones abiertas. Null si no se pudo consultar. */
    suspend fun lista(ctx: Context): List<Dispositivo>? = withContext(Dispatchers.IO) {
        val d = datos() ?: return@withContext null
        val (code, txt) = llamar("GET", d.homeserverUrl.trimEnd('/') + "/_matrix/client/v3/devices", d.accessToken)
        if (code != 200) return@withContext null
        val a = runCatching { JSONObject(txt).optJSONArray("devices") }.getOrNull() ?: return@withContext emptyList()
        val rec = idsReconocidos(ctx)
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            val id = o.optString("device_id")
            val esEste = id == d.deviceId
            Dispositivo(id, o.optString("display_name").ifBlank { "Sesión sin nombre" }, o.optLong("last_seen_ts", 0), o.optString("last_seen_ip"), esEste, esEste || rec.contains(id))
        }.sortedWith(compareByDescending<Dispositivo> { it.esEste }.thenByDescending { it.ultimaVez })
    }

    /** Dispositivos que no son este y que aún no marcaste como reconocidos (para el aviso de inicio nuevo). */
    suspend fun nuevos(ctx: Context): List<Dispositivo> {
        val l = lista(ctx) ?: return emptyList()
        val p = prefs(ctx)
        if (!p.getBoolean("inicializado", false)) {
            // Primera vez: lo que ya existe se da por conocido; solo avisamos de lo que llegue después.
            val set = idsReconocidos(ctx)
            l.forEach { set.add(it.id) }
            p.edit().putStringSet("reconocidos", set).putBoolean("inicializado", true).apply()
            return emptyList()
        }
        return l.filter { !it.reconocido }
    }

    /**
     * Bloquea: abre la página de cuenta para cerrar esa sesión (matrix.org lo exige ahí).
     * Si el servidor no tiene esa página, intenta cerrarla directamente.
     */
    suspend fun bloquear(ctx: Context, id: String): String? {
        val c = client ?: return "No hay sesión abierta."
        val url = c.getAccountManagementUrl(AccountManagementAction.DeviceDelete(DeviceId(id))).getOrNull()
        if (url != null) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return "Confirma en la página que se abrió. Vuelve y actualiza la lista."
        }
        return withContext(Dispatchers.IO) {
            val d = datos() ?: return@withContext "No hay sesión abierta."
            val (code, _) = llamar("DELETE", d.homeserverUrl.trimEnd('/') + "/_matrix/client/v3/devices/" + Uri.encode(id), d.accessToken)
            if (code in 200..299) null else "Este servidor pide confirmar con tu contraseña y aún no se puede desde aquí (código $code)."
        }
    }
}
