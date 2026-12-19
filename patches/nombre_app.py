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

# Mensaje de bienvenida: aclara que vincular el número de teléfono es opcional.
import glob
MSG = "Bienvenido a Chamos, la app hecha solo para venezolanos. No es obligatorio vincular tu número de teléfono."
tot = 0
archivos = glob.glob(os.path.join(root, "**/res/values/localazy.xml"), recursive=True)
archivos += glob.glob(os.path.join(root, "**/res/values-es*/translations.xml"), recursive=True)
for f in archivos:
    s = open(f, encoding="utf8").read()
    s2, n = re.subn(r'(<string name="screen_onboarding_welcome_message">)"[^"]*"(</string>)', lambda m: m.group(1) + '"' + MSG + '"' + m.group(2), s)
    if n:
        open(f, "w", encoding="utf8").write(s2)
        tot += n
print("Mensaje de bienvenida actualizado en", tot, "archivos")
assert tot >= 1, "no se encontró el mensaje de bienvenida"
