# Que ninguna pantalla diga "Element": el nombre que usan los textos de bienvenida, del QR y de invitar
# sale de ApplicationConfig.kt. Uso: python3 nombre_app.py RAIZ_DE_LA_BASE
import sys, os, re

root = sys.argv[1]
p = os.path.join(root, "appconfig/src/main/kotlin/io/element/android/appconfig/ApplicationConfig.kt")
t = open(p, encoding="utf8").read()
for k in ("PRODUCTION_APPLICATION_NAME", "DESKTOP_APPLICATION_NAME"):
    t, n = re.subn(r'(const val %s: String = )"[^"]*"' % k, r'\1"Chamos"', t)
    assert n == 1, "no se encontró " + k
open(p, "w", encoding="utf8").write(t)
print("Nombre de la app en los textos: Chamos")
