package io.element.android.features.home.impl

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * El puñito 👊: un toque y al otro teléfono le llega una vibración corta ("ya estoy en el sitio").
 * No es un mensaje: no queda en el chat y no suena.
 */
object ChamosPuno {
    private const val BASE = "https://chamos-push.siervodeyhwh57.workers.dev"
    private const val PREFS = "chamos_puno"
    @Volatile private var registrando = false

    private fun http(ruta: String, token: String, cuerpo: JSONObject): Int {
        val con = URL(BASE + ruta).openConnection() as HttpURLConnection
        return try {
            con.requestMethod = "POST"
            con.connectTimeout = 6000
            con.readTimeout = 6000
            con.doOutput = true
            con.setRequestProperty("Authorization", "Bearer $token")
            con.setRequestProperty("content-type", "application/json")
            con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
            con.responseCode
        } finally {
            con.disconnect()
        }
    }

    /** Manda el puño a la sala. Devuelve true si el servidor lo aceptó. */
    suspend fun enviar(roomId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val token = ChamosNumero.tokenSesion() ?: return@withContext false
            http("/puno", token, JSONObject().put("room_id", roomId)) in 200..299
        } catch (e: Exception) {
            android.util.Log.w("Chamos", "puno", e)
            false
        }
    }

    /** Le dice al servidor a qué teléfono mandar los puños (el token de Firebase). Una vez cada 12 horas. */
    suspend fun registrar(c: Context) {
        if (registrando) return
        val p = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - p.getLong("reg", 0L) < 12L * 3600_000L) return
        registrando = true
        withContext(Dispatchers.IO) {
            try {
                val sesion = ChamosNumero.tokenSesion() ?: return@withContext
                val fcm = tokenFirebase() ?: return@withContext
                if (http("/puno/registrar", sesion, JSONObject().put("fcm", fcm)) in 200..299) {
                    p.edit().putLong("reg", System.currentTimeMillis()).apply()
                }
            } catch (e: Exception) {
                android.util.Log.w("Chamos", "puno registrar", e)
            } finally {
                registrando = false
            }
        }
    }

    /** El token de Firebase se pide por reflexión: así compila igual con o sin Google. */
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
}

/** El botón 👊 que va al lado de cada chat. */
@Composable
fun BotonPuno(roomId: String, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val tacto = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var estado by remember(roomId) { mutableStateOf(0) } // 0 listo, 1 enviado, 2 error
    var espera by remember(roomId) { mutableStateOf(false) }
    LaunchedEffect(Unit) { ChamosPuno.registrar(contexto) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .background(if (estado == 1) Color(0x55F4B54A) else Color(0x22FFFFFF), CircleShape)
            .clickable(enabled = !espera) {
                espera = true
                tacto.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                    val ok = ChamosPuno.enviar(roomId)
                    estado = if (ok) 1 else 2
                    delay(1400)
                    estado = 0
                    espera = false
                }
            },
    ) {
        Text(text = when (estado) { 1 -> "✓"; 2 -> "⚠"; else -> "👊" }, fontSize = 22.sp)
    }
}
