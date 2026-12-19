# Sonidos propios de Chamos en lugar de los de Element, con 10 tonos de mensajes y 10 de llamadas para elegir
# (salsa baúl, merengue, reguetón viejo y música llanera). Uso: python3 sonidos_chamos.py RAIZ_DE_LA_BASE RUTA_PATCHES
import sys, os, shutil, glob
root, pdir = sys.argv[1], sys.argv[2]
raw = os.path.join(root, "libraries/push/impl/src/main/res/raw")
os.makedirs(raw, exist_ok=True)
nombres = ["message.mp3", "chamos_suave.mp3", "chamos_llamada.mp3"] + ["chamos_msg_%d.mp3" % i for i in range(2, 11)] + ["chamos_llam_%d.mp3" % i for i in range(2, 11)]
for n in nombres:
    shutil.copy(os.path.join(pdir, "sonidos", n), os.path.join(raw, n))
viejo = os.path.join(raw, "element_fade.mp3")
if os.path.exists(viejo):
    os.remove(viejo)
# que la reducción de recursos no borre los tonos (se buscan por nombre)
open(os.path.join(raw, "chamos_keep.xml"), "w", encoding="utf-8").write(
    '<?xml version="1.0" encoding="utf-8"?>\n<resources xmlns:tools="http://schemas.android.com/tools" tools:keep="@raw/message,@raw/chamos_*" />\n')
# pantalla de Estilos: la lista para elegir los tonos
home = os.path.join(root, "features/home/impl/src/main/kotlin/io/element/android/features/home/impl")
assert os.path.isdir(home), "sonidos_chamos: no encontré la carpeta de la pantalla principal"
shutil.copy(os.path.join(pdir, "ChamosSonidos.kt"), os.path.join(home, "ChamosSonidos.kt"))
# R.raw.element_fade ya no existe
tocados = 0
for f in glob.glob(os.path.join(root, "**/*.kt"), recursive=True):
    s = open(f, encoding="utf-8").read()
    if "R.raw.element_fade" in s:
        open(f, "w", encoding="utf-8").write(s.replace("R.raw.element_fade", "R.raw.chamos_suave")); tocados += 1
assert tocados >= 1, "sonidos_chamos: no encontré R.raw.element_fade"

nc = os.path.join(root, "libraries/push/impl/src/main/kotlin/io/element/android/libraries/push/impl/notifications/channels/NotificationChannels.kt")
s = open(nc, encoding="utf-8").read()
def una(v, n):
    global s
    assert s.count(v) == 1, "sonidos_chamos: %r aparece %d veces" % (v[:70], s.count(v))
    s = s.replace(v, n)
# canales nuevos (el tono de un canal no se puede cambiar)
una('NOISY_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_MENSAJES_V1"', 'NOISY_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_MENSAJES_V2"')
una('RINGING_CALL_NOTIFICATION_CHANNEL_ID_BASE = "RINGING_CALL_NOTIFICATION_CHANNEL_ID"', 'RINGING_CALL_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_LLAMADA_V1"')
# "predeterminado" y "suave" son los de Chamos; "del teléfono" sigue siendo el del sistema
una("""        NotificationSound.ElementDefault -> Settings.System.DEFAULT_NOTIFICATION_URI
        NotificationSound.ElementFade -> Settings.System.DEFAULT_NOTIFICATION_URI""",
    """        NotificationSound.ElementDefault -> bundledMessageSoundUri()
        NotificationSound.ElementFade -> bundledFadeSoundUri()""")
una("""        NotificationSound.SystemDefault,
        NotificationSound.ElementDefault,
        NotificationSound.ElementFade -> Settings.System.DEFAULT_RINGTONE_URI""",
    """        NotificationSound.SystemDefault -> Settings.System.DEFAULT_RINGTONE_URI
        NotificationSound.ElementDefault,
        NotificationSound.ElementFade -> bundledRingingSoundUri()""")
# el tono de Chamos elegido en Estilos (archivo chamos_sonidos) decide cuál suena
una("""    private fun bundledMessageSoundUri(): Uri =
        "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.message}".toUri()
""", open(os.path.join(pdir, "tonos_mediastore.kt.txt"), encoding="utf-8").read() + """    private fun chamosIdx(clave: String): Int =
        context.getSharedPreferences("chamos_sonidos", Context.MODE_PRIVATE).getInt(clave, 0).coerceIn(0, 9)

    private fun chamosRawUri(nombre: String, respaldo: Int): Uri {
        val id = context.resources.getIdentifier(nombre, "raw", context.packageName).takeIf { it != 0 } ?: respaldo
        return "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$id".toUri()
    }

    private fun bundledMessageSoundUri(): Uri {
        val i = chamosIdx("msg")
        return chamosRawUri(if (i == 0) "message" else "chamos_msg_" + (i + 1), R.raw.message)
    }

    private fun bundledRingingSoundUri(): Uri {
        val i = chamosIdx("llam")
        return chamosRawUri(if (i == 0) "chamos_llamada" else "chamos_llam_" + (i + 1), R.raw.chamos_llamada)
    }
""")
# al elegir un tono en Estilos se recrea el canal; al abrir la app se aplica el elegido
una("""    init {
        createNotificationChannels()
    }""", """    private val escuchaSonidosChamos = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, clave ->
        runCatching {
            when (clave) {
                "msg" -> recreateNoisyChannel(NotificationSound.ElementDefault, 100 + chamosIdx("msg"))
                "llam" -> recreateRingingCallChannel(NotificationSound.ElementDefault, 100 + chamosIdx("llam"))
            }
        }
    }

    init {
        createNotificationChannels()
        runCatching {
            val p = context.getSharedPreferences("chamos_sonidos", Context.MODE_PRIVATE)
            if (p.contains("msg")) recreateNoisyChannel(NotificationSound.ElementDefault, 100 + chamosIdx("msg"))
            if (p.contains("llam")) recreateRingingCallChannel(NotificationSound.ElementDefault, 100 + chamosIdx("llam"))
            p.registerOnSharedPreferenceChangeListener(escuchaSonidosChamos)
        }
        publicarTonosChamos()
    }""")
open(nc, "w", encoding="utf-8").write(s)
print("sonidos_chamos OK")
