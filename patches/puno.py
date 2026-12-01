# El puñito 👊 al lado de cada chat. Uso: python3 puno.py RAIZ_DEL_REPO CARPETA_PATCHES
import sys, os, shutil
root, pdir = sys.argv[1], sys.argv[2]

def edit(path, pairs):
    s = open(path, encoding="utf-8").read()
    for old, new in pairs:
        assert s.count(old) == 1, (path, old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w", encoding="utf-8").write(s)

hdir = os.path.join(root, "features/home/impl/src/main/kotlin/io/element/android/features/home/impl")
shutil.copyfile(os.path.join(pdir, "ChamosPuno.kt"), os.path.join(hdir, "ChamosPuno.kt"))
fdir = os.path.join(root, "libraries/pushproviders/firebase/src/main/kotlin/io/element/android/libraries/pushproviders/firebase")
shutil.copyfile(os.path.join(pdir, "ChamosPunoRx.kt"), os.path.join(fdir, "ChamosPunoRx.kt"))

# Botón 👊 al final de cada fila de chat (solo en chats normales, no en invitaciones)
edit(os.path.join(hdir, "components/RoomSummaryRow.kt"), [
    ("internal val minHeight = 84.dp\n",
     "import io.element.android.features.home.impl.BotonPuno\n\ninternal val minHeight = 84.dp\n"),
    ("        Column(\n            modifier = Modifier.fillMaxWidth(),\n            content = content,\n        )\n",
     "        Column(\n            modifier = Modifier.weight(1f),\n            content = content,\n        )\n"
     "        if (room.displayType == RoomSummaryDisplayType.ROOM) {\n"
     "            Spacer(modifier = Modifier.width(8.dp))\n"
     "            BotonPuno(roomId = room.roomId.value, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterVertically))\n"
     "        }\n"),
])

# Recibir: antes de que Element intente leer el mensaje
edit(os.path.join(fdir, "VectorFirebaseMessagingService.kt"), [
    ("    override fun onMessageReceived(message: RemoteMessage) {\n",
     "    override fun onMessageReceived(message: RemoteMessage) {\n"
     "        if (ChamosPunoRx.recibir(this, message.data)) return\n"),
])
print("puno: aplicado")
