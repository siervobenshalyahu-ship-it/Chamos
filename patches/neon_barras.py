# Neón multicolor en las dos barras plegables (la de arriba y la de abajo), ligado a los ajustes de Estilos.
# Copia las versiones nuevas sobre la base. Uso: python3 neon_barras.py RAIZ_DE_LA_BASE RUTA_PATCHES
import sys, os, shutil

root, pdir = sys.argv[1], sys.argv[2]
d = os.path.join(root, "features/home/impl/src/main/kotlin/io/element/android/features/home/impl")
assert os.path.isdir(d), "no se encontró la carpeta de la pantalla principal"
for f in ("ChamosNeonBarra.kt", "ChamosBarraAbajo.kt", "ChamosBarraOvalada.kt", "ChamosEstilosDialog.kt"):
    shutil.copy(os.path.join(pdir, f), os.path.join(d, f))
    print("copiado", f)
# comprobaciones: las barras ya están conectadas en HomeView y los ajustes existen
hv = open(os.path.join(d, "HomeView.kt"), encoding="utf-8").read()
assert "ChamosBarraAbajo(" in hv and "ChamosBarraOvalada(" in hv, "HomeView no usa las barras plegables"
ce = open(os.path.join(root, "libraries/compound/src/main/kotlin/io/element/android/compound/theme/ChamosEstilo.kt"), encoding="utf-8").read()
for k in ("aroModo", "aroColor", "marcoColor", "neonColores"):
    assert k in ce, "falta " + k + " en ChamosEstilo"
print("Neón de las barras actualizado")
