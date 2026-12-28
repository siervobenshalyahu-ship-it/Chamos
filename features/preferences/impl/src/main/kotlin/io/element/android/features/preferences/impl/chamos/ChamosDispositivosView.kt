package io.element.android.features.preferences.impl.chamos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.libraries.designsystem.components.list.ListItemContent
import io.element.android.libraries.designsystem.theme.components.IconSource
import io.element.android.libraries.designsystem.theme.components.ListItem
import io.element.android.libraries.designsystem.theme.components.Text as ElText
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Chamos: entrada "Seguridad: dispositivos" en Ajustes, con aviso de inicios de sesión nuevos. */
@Composable
fun ChamosDispositivosItem() {
    val ctx = LocalContext.current
    var abierto by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<List<ChamosDispositivos.Dispositivo>>(emptyList()) }
    LaunchedEffect(Unit) { aviso = ChamosDispositivos.nuevos(ctx) }
    ListItem(
        content = { ElText("Seguridad: dispositivos con tu cuenta") },
        leadingContent = ListItemContent.Icon(IconSource.Vector(CompoundIcons.LockSolid())),
        onClick = { abierto = true },
    )
    if (abierto) ChamosDispositivosDialog(onCerrar = { abierto = false })
    if (aviso.isNotEmpty() && !abierto) {
        val d = aviso.first()
        AlertDialog(
            onDismissRequest = { aviso = emptyList() },
            title = { Text("Inicio de sesión nuevo") },
            text = {
                Text("Se abrió tu cuenta en: ${d.nombre} (${d.tipo})" + (if (d.ip.isNotBlank()) "\nDirección: ${d.ip}" else "") +
                    (if (aviso.size > 1) "\n\nY ${aviso.size - 1} más." else "") + "\n\n¿Fuiste tú?")
            },
            confirmButton = {
                TextButton(onClick = { aviso.forEach { ChamosDispositivos.reconocer(ctx, it.id) }; aviso = emptyList() }) { Text("Fui yo") }
            },
            dismissButton = { TextButton(onClick = { aviso = emptyList(); abierto = true }) { Text("Revisar / bloquear") } },
        )
    }
}

@Composable
private fun ChamosDispositivosDialog(onCerrar: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var lista by remember { mutableStateOf<List<ChamosDispositivos.Dispositivo>?>(null) }
    var fallo by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var recarga by remember { mutableStateOf(0) }

    LaunchedEffect(recarga) {
        val l = ChamosDispositivos.lista(ctx)
        fallo = l == null
        lista = l
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Dispositivos con tu cuenta") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Estos navegadores, computadoras y teléfonos tienen tu cuenta abierta. Si no reconoces alguno, bloquéalo. Esto solo se puede hacer desde la app de Android.")
                mensaje?.let { Text(modifier = Modifier.padding(top = 8.dp), text = it) }
                val l = lista
                when {
                    fallo -> Text(modifier = Modifier.padding(top = 12.dp), text = "No se pudo cargar la lista. Revisa tu conexión.")
                    l == null -> Text(modifier = Modifier.padding(top = 12.dp), text = "Cargando…")
                    else -> l.forEach { d ->
                        val cuando = if (d.ultimaVez > 0) DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(d.ultimaVez)) else "sin datos"
                        Text(
                            modifier = Modifier.padding(top = 14.dp),
                            text = d.nombre + (if (d.esEste) " (este)" else "") + "\n" + d.tipo + " · última vez: " + cuando +
                                (if (d.ip.isNotBlank()) " · ${d.ip}" else "") + "\n" + (if (d.reconocido) "Reconocido" else "SIN RECONOCER"),
                        )
                        if (!d.esEste) {
                            Column {
                                if (!d.reconocido) TextButton(onClick = { ChamosDispositivos.reconocer(ctx, d.id); recarga++ }) { Text("Reconocer (es mío)") }
                                else TextButton(onClick = { ChamosDispositivos.quitarReconocido(ctx, d.id); recarga++ }) { Text("Quitar reconocimiento") }
                                TextButton(onClick = { scope.launch { mensaje = ChamosDispositivos.bloquear(ctx, d.id); recarga++ } }) { Text("Bloquear") }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { recarga++ }) { Text("Actualizar") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } },
    )
}
