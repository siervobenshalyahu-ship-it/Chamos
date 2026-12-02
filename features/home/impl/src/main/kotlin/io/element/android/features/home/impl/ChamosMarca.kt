package io.element.android.features.home.impl

/** Identifica a esta app ante los servidores de Chamos (paquete). Lo fija MainActivity al abrir. */
object ChamosMarca {
    @Volatile
    var pkg: String = "?"

    /** Marca las llamadas al servidor de Chamos: la app y que es de la firma nueva. */
    fun marcar(c: java.net.URLConnection) {
        c.setRequestProperty("x-chamos-app", pkg)
        c.setRequestProperty("x-chamos-fr", "2")
    }
}
