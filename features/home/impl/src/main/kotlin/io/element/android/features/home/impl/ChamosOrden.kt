/*
 * Chamos: chats anclados (arriba de la lista) y archivados (escondidos en "Archivados"). Se guarda en el teléfono.
 */

package io.element.android.features.home.impl

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ChamosOrden {
    private const val PREFS = "chamos_orden"
    private var cargado = false
    var anclados by mutableStateOf<Set<String>>(emptySet())
        private set
    var archivados by mutableStateOf<Set<String>>(emptySet())
        private set

    fun cargar(c: Context) {
        if (cargado) return
        cargado = true
        try {
            val p = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            anclados = p.getStringSet("anclados", emptySet()).orEmpty().toSet()
            archivados = p.getStringSet("archivados", emptySet()).orEmpty().toSet()
        } catch (_: Exception) {
        }
    }

    private fun guardar(c: Context) {
        try {
            c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putStringSet("anclados", anclados).putStringSet("archivados", archivados).apply()
        } catch (_: Exception) {
        }
    }

    fun alternarAncla(c: Context, id: String) {
        cargar(c)
        anclados = if (id in anclados) anclados - id else anclados + id
        if (id in anclados) archivados = archivados - id
        guardar(c)
    }

    fun alternarArchivo(c: Context, id: String) {
        cargar(c)
        archivados = if (id in archivados) archivados - id else archivados + id
        if (id in archivados) anclados = anclados - id
        guardar(c)
    }
}
