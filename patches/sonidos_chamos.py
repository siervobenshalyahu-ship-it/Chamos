# Sonidos propios de Chamos en lugar de los de Element: tono de mensajes, tono suave y tono de llamada.
# Uso: python3 sonidos_chamos.py RAIZ_DE_LA_BASE RUTA_PATCHES
import sys, os, re, shutil, glob
root, pdir = sys.argv[1], sys.argv[2]
raw = os.path.join(root, "libraries/push/impl/src/main/res/raw")
os.makedirs(raw, exist_ok=True)
# 1) archivos: message.mp3 pasa a ser el de Chamos; el suave y el de llamada son nuevos; se borra el de Element
for n in ("message.mp3", "chamos_suave.mp3", "chamos_llamada.mp3"):
    shutil.copy(os.path.join(pdir, "sonidos", n), os.path.join(raw, n))
viejo = os.path.join(raw, "element_fade.mp3")
if os.path.exists(viejo):
    os.remove(viejo)
# 2) referencias a R.raw.element_fade
tocados = 0
for f in glob.glob(os.path.join(root, "**/*.kt"), recursive=True):
    s = open(f, encoding="utf-8").read()
    if "R.raw.element_fade" in s:
        open(f, "w", encoding="utf-8").write(s.replace("R.raw.element_fade", "R.raw.chamos_suave")); tocados += 1
assert tocados >= 1, "sonidos_chamos: no encontré R.raw.element_fade"
# 3) canales: los tonos de un canal no se pueden cambiar, así que se estrenan canales nuevos
nc = os.path.join(root, "libraries/push/impl/src/main/kotlin/io/element/android/libraries/push/impl/notifications/channels/NotificationChannels.kt")
s = open(nc, encoding="utf-8").read()
def una(viejo, nuevo):
    global s
    assert s.count(viejo) == 1, "sonidos_chamos: %r aparece %d veces" % (viejo[:60], s.count(viejo))
    s = s.replace(viejo, nuevo)
una('NOISY_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_MENSAJES_V1"', 'NOISY_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_MENSAJES_V2"')
una('RINGING_CALL_NOTIFICATION_CHANNEL_ID_BASE = "RINGING_CALL_NOTIFICATION_CHANNEL_ID"', 'RINGING_CALL_NOTIFICATION_CHANNEL_ID_BASE = "CHAMOS_LLAMADA_V1"')
# 4) lo "predeterminado" y "suave" son los de Chamos; "del teléfono" sigue siendo el del sistema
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
una("""    private fun bundledFadeSoundUri(): Uri =""",
    """    private fun bundledRingingSoundUri(): Uri =
        "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.chamos_llamada}".toUri()

    private fun bundledFadeSoundUri(): Uri =""")
open(nc, "w", encoding="utf-8").write(s)
print("sonidos_chamos OK")
