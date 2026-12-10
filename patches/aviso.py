# Aviso especial de Chamos (foto a pantalla completa + música): copia ChamosAviso.kt y lo arranca desde MainActivity.
import os, re, shutil, sys
root = sys.argv[1]
aqui = os.path.dirname(os.path.abspath(__file__))
appdir = os.path.join(root, "app", "src", "main", "kotlin", "io", "element", "android", "x")
shutil.copy(os.path.join(aqui, "ChamosAviso.kt"), os.path.join(appdir, "ChamosAviso.kt"))
ma = os.path.join(appdir, "MainActivity.kt")
t = open(ma, encoding="utf-8").read()
if "ChamosAviso.iniciar" in t:
    print("aviso.py: ya estaba")
    sys.exit(0)
m = re.search(r"^( *)(?:if \(ChamosFirma\.verificar\(this\)\) )?ChamosUpdater\.checkForUpdate\(this\)\n", t, re.M)
assert m, "aviso.py: no encontré dónde insertar en MainActivity"
t = t[:m.start()] + m.group(1) + "ChamosAviso.iniciar(application)\n" + t[m.start():]
open(ma, "w", encoding="utf-8").write(t)
print("aviso.py: listo")
