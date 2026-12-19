package io.element.android.features.home.impl

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val NOMBRES_MENSAJE = listOf(
    "Chamos (cuatro)", "Salsa baúl: piano", "Salsa baúl: conga y metales", "Merengue: tambora y güira", "Merengue: acordeón",
    "Reguetón viejo: dembow", "Reguetón viejo: sintetizador", "Llanera: arpa", "Llanera: cuatro y maracas", "Joropo corto",
)
private val NOMBRES_LLAMADA = listOf(
    "Chamos (joropo de cuatro)", "Salsa baúl: montuno", "Salsa baúl: metales y cencerro", "Merengue: acordeón", "Merengue: tambora y güira",
    "Reguetón viejo: dembow", "Reguetón viejo: bajo", "Llanera: arpa", "Llanera: cuatro y maracas", "Fiesta Chamos",
)
private fun rawMensaje(i: Int) = if (i == 0) "message" else "chamos_msg_" + (i + 1)
private fun rawLlamada(i: Int) = if (i == 0) "chamos_llamada" else "chamos_llam_" + (i + 1)

/** Sonidos de Chamos para los mensajes y las llamadas: se elige con el círculo y se oye con ▶. */
@Composable
internal fun ChamosSonidosSeccion() {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("chamos_sonidos", Context.MODE_PRIVATE) }
    var msg by remember { mutableIntStateOf(prefs.getInt("msg", 0).coerceIn(0, 9)) }
    var llam by remember { mutableIntStateOf(prefs.getInt("llam", 0).coerceIn(0, 9)) }
    val reproductor = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { runCatching { reproductor[0]?.release() } } }
    fun sonar(nombre: String) {
        runCatching { reproductor[0]?.release() }
        val id = ctx.resources.getIdentifier(nombre, "raw", ctx.packageName)
        if (id == 0) return
        reproductor[0] = MediaPlayer.create(ctx, id)?.also { it.setOnCompletionListener { p -> p.release() }; it.start() }
    }
    Text("Sonidos de Chamos: mensajes", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    NOMBRES_MENSAJE.forEachIndexed { i, nombre ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { msg = i; prefs.edit().putInt("msg", i).apply(); sonar(rawMensaje(i)) },
        ) {
            RadioButton(selected = msg == i, onClick = { msg = i; prefs.edit().putInt("msg", i).apply(); sonar(rawMensaje(i)) })
            Text(nombre, modifier = Modifier.weight(1f))
            TextButton(onClick = { sonar(rawMensaje(i)) }) { Text("▶") }
        }
    }
    Text("Sonidos de Chamos: llamadas", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    NOMBRES_LLAMADA.forEachIndexed { i, nombre ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { llam = i; prefs.edit().putInt("llam", i).apply(); sonar(rawLlamada(i)) },
        ) {
            RadioButton(selected = llam == i, onClick = { llam = i; prefs.edit().putInt("llam", i).apply(); sonar(rawLlamada(i)) })
            Text(nombre, modifier = Modifier.weight(1f))
            TextButton(onClick = { sonar(rawLlamada(i)) }) { Text("▶") }
        }
    }
}
