package io.element.android.features.messages.impl.timeline

import android.content.Context
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import io.element.android.features.messages.impl.timeline.model.event.TimelineItemImageContent
import io.element.android.libraries.matrix.api.core.EventId
import io.element.android.libraries.matrixmedia.api.MediaRequestData
import kotlinx.coroutines.delay

/**
 * Chamos: foto de una sola vez.
 *
 * - Al enviar, el nombre del archivo lleva el prefijo [PREFIJO]; así las apps de Chamos saben que es de una sola vez.
 * - Quien la recibe ve un recuadro cerrado. Solo al tocarlo se abre, 5 segundos, y luego se cierra para siempre en su teléfono
 *   (y se intenta borrar del servidor si tiene permiso).
 * - Mientras está abierta, la pantalla no deja hacer capturas.
 * Limite: Matrix guarda el archivo hasta que se borra; otras apps de Matrix verían un archivo normal.
 */
object ChamosUnaVez {
    const val PREFIJO = "chamos_una_vez_"

    /** Marca invisible que Chamos agrega al final de sus textos. */
    const val MARCA = "\u2063\u2064"
    private const val CLAVE_CHAMOS = "usuarios_chamos"
    private val _usuariosChamos = mutableStateOf<Set<String>>(emptySet())

    /** Personas de las que ya se sabe que usan Chamos (escribieron con la marca o enviaron stickers o fotos de Chamos). */
    fun usaChamos(userId: String) = userId in _usuariosChamos.value

    private fun recordarChamos(context: Context, userId: String) {
        init(context)
        if (userId in _usuariosChamos.value) return
        val nuevo = (_usuariosChamos.value + userId).toList().takeLast(5000).toSet()
        _usuariosChamos.value = nuevo
        prefs?.edit()?.putStringSet(CLAVE_CHAMOS, nuevo)?.apply()
    }

    /** Si no es null, la pantalla de enviar foto muestra el aviso de que esa función solo funciona con Chamos. Es la acción de "Enviar aviso". */
    val bloqueo = mutableStateOf<(() -> Unit)?>(null)
    const val SEGUNDOS = 5
    private const val ARCHIVO = "chamos_una_vez"
    private const val CLAVE = "vistos"

    /** Interruptor de la pantalla de enviar foto (se apaga al enviar). */
    val activo = mutableStateOf(false)

    /** Lo pone la pantalla de mensajes: borra la foto del servidor cuando se vio. */
    var borrador: ((EventId) -> Unit)? = null

    private var prefs: android.content.SharedPreferences? = null
    private val _vistos = mutableStateOf<Set<String>>(emptySet())
    val vistos: State<Set<String>> get() = _vistos

    fun esUnaVez(nombreArchivo: String?) = nombreArchivo?.startsWith(PREFIJO) == true

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)
        prefs = p
        _vistos.value = p.getStringSet(CLAVE, emptySet()).orEmpty().toSet()
        _mias.value = p.getStringSet("mias", emptySet()).orEmpty().toSet()
        _usuariosChamos.value = p.getStringSet(CLAVE_CHAMOS, emptySet()).orEmpty().toSet()
    }

    /** Reacción que manda quien abre la foto, para que la persona que la envió se entere. */
    const val REACCION_VISTA = "👁"
    private const val CLAVE_MIAS = "mias"
    private val _mias = mutableStateOf<Set<String>>(emptySet())
    val mias: State<Set<String>> get() = _mias

    /** En el teléfono de quien envió: revisa si sus fotos de una vez ya fueron abiertas (reacción 👁) o borradas. */
    fun escanear(context: Context, items: List<io.element.android.features.messages.impl.timeline.model.TimelineItem>) {
        init(context)
        for (e in items) {
            if (e !is io.element.android.features.messages.impl.timeline.model.TimelineItem.Event) continue
            val c = e.content
            if (!e.isMine) {
                val chamos = (c is io.element.android.features.messages.impl.timeline.model.event.TimelineItemTextBasedContent && c.body.endsWith(MARCA)) ||
                    (c is TimelineItemImageContent && (c.filename.startsWith("s_") || esUnaVez(c.filename)))
                if (chamos) recordarChamos(context, e.senderId.value)
                continue
            }
            val id = e.eventId?.value ?: continue
            if (c is TimelineItemImageContent && esUnaVez(c.filename)) {
                if (id !in _mias.value) registrarMia(context, id)
                if (e.reactionsState.reactions.any { it.key == REACCION_VISTA } && id !in _vistos.value) marcarVista(context, id)
            } else if (c is io.element.android.features.messages.impl.timeline.model.event.TimelineItemRedactedContent && id in _mias.value && id !in _vistos.value) {
                // La persona que la abrió la borró del servidor.
                marcarVista(context, id)
            }
        }
    }

    private fun registrarMia(context: Context, id: String) {
        init(context)
        val nuevo = (_mias.value + id).toList().takeLast(5000).toSet()
        _mias.value = nuevo
        prefs?.edit()?.putStringSet(CLAVE_MIAS, nuevo)?.apply()
    }

    fun marcarVista(context: Context, id: String) {
        init(context)
        val nuevo = (_vistos.value + id).toList().takeLast(5000).toSet()
        _vistos.value = nuevo
        prefs?.edit()?.putStringSet(CLAVE, nuevo)?.apply()
    }
}

/** Para quien envió, cuando la foto ya se borró del servidor porque la abrieron. */
@Composable
fun ChamosFotoUnaVezBorrada(eventId: EventId?, esMio: Boolean): Boolean {
    val context = LocalContext.current
    ChamosUnaVez.init(context)
    val id = eventId?.value
    if (!esMio || id == null || id !in ChamosUnaVez.mias.value) return false
    ChamosAro(texto = "📸 Foto vista\nYa la abrió tu contacto", vista = true, puedeAbrir = false, onClick = {})
    return true
}

@Composable
private fun ChamosAro(texto: String, vista: Boolean, puedeAbrir: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colorAro = if (vista) Color(0xFF2E9BFF) else Color(0xFFB04DFF)
    Box(modifier = modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .drawBehind {
                    val pintura = android.graphics.Paint().apply {
                        isAntiAlias = true
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = 5.dp.toPx()
                        color = colorAro.toArgb()
                        setShadowLayer(18.dp.toPx(), 0f, 0f, colorAro.toArgb())
                    }
                    drawIntoCanvas { it.nativeCanvas.drawCircle(size.width / 2, size.height / 2, size.minDimension / 2 - 10.dp.toPx(), pintura) }
                }
                .padding(10.dp)
                .clip(CircleShape)
                .background(Color(0xFF1B1530))
                .then(if (puedeAbrir) Modifier.clickable(onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = texto,
                color = if (puedeAbrir) Color(0xFF39FF14) else Color(0xFFB8C0CC),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

/** Reemplaza a la foto normal en el chat cuando es de una sola vez. */
@Composable
fun ChamosFotoUnaVez(
    content: TimelineItemImageContent,
    eventId: EventId?,
    esMio: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    ChamosUnaVez.init(context)
    val vistos by ChamosUnaVez.vistos
    val vista = eventId != null && eventId.value in vistos
    var abierta by remember { mutableStateOf(false) }
    val puedeAbrir = !esMio && !vista && eventId != null
    val texto = when {
        esMio && vista -> "📸 Foto vista\nYa la abrió tu contacto"
        esMio -> "📸 Foto de una vez\nEnviada"
        vista -> "📸 Foto vista\nYa no se puede abrir"
        eventId == null -> "📸 Foto de una vez\nEnviando…"
        else -> "📸 Toca para abrir\n${ChamosUnaVez.SEGUNDOS} s, una sola vez"
    }
    // Aro de neón: violeta mientras está cerrada (enviada), azul cuando ya se abrió.
    ChamosAro(texto = texto, vista = vista, puedeAbrir = puedeAbrir, onClick = { abierta = true }, modifier = modifier)
    if (abierta && eventId != null) {
        ChamosVisorUnaVez(
            content = content,
            onTerminar = { seVio ->
                abierta = false
                if (seVio) {
                    ChamosUnaVez.marcarVista(context, eventId.value)
                    ChamosUnaVez.borrador?.invoke(eventId)
                }
            },
        )
    }
}

@Composable
private fun ChamosVisorUnaVez(content: TimelineItemImageContent, onTerminar: (seVio: Boolean) -> Unit) {
    var cargada by remember { mutableStateOf(false) }
    var fallo by remember { mutableStateOf(false) }
    var restante by remember { mutableIntStateOf(ChamosUnaVez.SEGUNDOS) }
    // Si la foto no carga, no se gasta: se puede volver a intentar.
    LaunchedEffect(cargada) {
        if (cargada) {
            while (restante > 0) { delay(1000); restante-- }
            onTerminar(true)
        }
    }
    LaunchedEffect(fallo) { if (fallo) { delay(1500); onTerminar(false) } }
    Dialog(
        onDismissRequest = { /* no se puede cerrar antes: la foto ya se está viendo */ if (!cargada) onTerminar(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        // Sin capturas de pantalla mientras la foto está abierta.
        val ventana = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(ventana) { ventana?.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE) }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            AsyncImage(
                model = MediaRequestData(content.mediaSource, MediaRequestData.Kind.Content),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                onState = { estado ->
                    if (estado is AsyncImagePainter.State.Success) cargada = true
                    if (estado is AsyncImagePainter.State.Error) fallo = true
                },
            )
            Column(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = when {
                        fallo -> "No se pudo abrir. Intenta de nuevo."
                        !cargada -> "Cargando…"
                        else -> "$restante"
                    },
                    color = Color(0xFF39FF14),
                    fontSize = if (cargada) 34.sp else 16.sp,
                )
                if (cargada) Text("Después de 5 segundos se cierra para siempre", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
