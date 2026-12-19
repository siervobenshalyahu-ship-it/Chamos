# Que ningún texto visible diga "Element": en todos los textos de pantalla se escribe "Chamos".
# No toca direcciones web, nombres de código ni atributos. Uso: python3 sin_element.py RAIZ_DE_LA_BASE
import sys, os, re, glob
root = sys.argv[1]
url = re.compile(r"https?://\S+|[\w.+-]+@[\w.-]+")
cuerpo = re.compile(r"(<(?:string|item)\b[^>]*>)(.*?)(</(?:string|item)>)", re.S)
def cambiar(txt):
    partes, ult = [], 0
    for m in url.finditer(txt):
        partes.append(re.sub(r"\bElement\b", "Chamos", re.sub(r"\bElement X\b", "Chamos", txt[ult:m.start()]))); partes.append(m.group(0)); ult = m.end()
    partes.append(re.sub(r"\bElement\b", "Chamos", re.sub(r"\bElement X\b", "Chamos", txt[ult:])))
    return "".join(partes)
archivos = []
for patron in ("**/res/values*/localazy.xml", "**/res/values*/translations.xml", "**/res/values*/strings.xml"):
    archivos += glob.glob(os.path.join(root, patron), recursive=True)
total = tocados = 0
for f in sorted(set(archivos)):
    s = open(f, encoding="utf-8").read()
    if "Element" not in s:
        continue
    n = [0]
    def rep(m):
        nuevo = cambiar(m.group(2))
        if nuevo != m.group(2): n[0] += 1
        return m.group(1) + nuevo + m.group(3)
    s2 = cuerpo.sub(rep, s)
    if s2 != s:
        open(f, "w", encoding="utf-8").write(s2); total += n[0]; tocados += 1
print("sin_element: %d textos cambiados en %d archivos" % (total, tocados))
assert total >= 1, "sin_element: no cambió nada"
