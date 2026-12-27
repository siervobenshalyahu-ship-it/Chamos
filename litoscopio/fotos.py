#!/usr/bin/env python3
"""Descarga fotos reales de cada mineral desde Wikipedia/Wikimedia Commons (licencias libres)
y genera fotos.js para la app. Uso: python3 fotos.py <carpeta assets>"""
import json, os, re, sys, time, urllib.parse, urllib.request

TITULOS = {
 "quartz":"Quartz","calcite":"Calcite","orthoclase":"Orthoclase","plagioclase":"Plagioclase",
 "muscovite":"Muscovite","biotite":"Biotite","pyrite":"Pyrite","chalcopyrite":"Chalcopyrite",
 "galena":"Galena","magnetite":"Magnetite","hematite":"Hematite","goethite":"Goethite",
 "malachite":"Malachite","azurite":"Azurite","garnet":"Garnet","olivine":"Olivine",
 "tourmaline":"Schorl","hornblende":"Hornblende","augite":"Augite","fluorite":"Fluorite",
 "gypsum":"Gypsum","barite":"Baryte","dolomite":"Dolomite_(mineral)","talc":"Talc",
 "epidote":"Epidote","chlorite":"Chlorite_group","sphalerite":"Sphalerite","gold":"Gold",
 "copper":"Native_copper","arsenopyrite":"Arsenopyrite","cinnabar":"Cinnabar",
 "chrysotile":"Chrysotile","serpentine":"Serpentine_subgroup","apatite":"Apatite",
 "topaz":"Topaz","corundum":"Corundum","diamond":"Diamond",
 "beryl":"Beryl",
 "emerald":"Emerald",
 "aquamarine":"Aquamarine_(gem)",
 "ruby":"Ruby",
 "sapphire":"Sapphire",
 "amethyst":"Amethyst",
 "citrine":"Citrine",
 "opal":"Opal",
 "jadeite":"Jadeite",
 "nephrite":"Nephrite",
 "turquoise":"Turquoise",
 "zircon":"Zircon",
 "spinel":"Spinel",
 "peridot":"Peridot",
 "tanzanite":"Tanzanite",
 "elbaite":"Elbaite",
 "lapis":"Lapis_lazuli",
 "rhodochrosite":"Rhodochrosite",
 "kunzite":"Kunzite",
 "moonstone":"Moonstone_(gemstone)",
 "amber":"Amber",
 "agate":"Agate",
 "jasper":"Jasper",
 "r_granite":"Granite","r_basalt":"Basalt","r_gabbro":"Gabbro","r_rhyolite":"Rhyolite",
 "r_obsidian":"Obsidian","r_pumice":"Pumice","r_pegmatite":"Pegmatite","r_sandstone":"Sandstone",
 "r_limestone":"Limestone","r_shale":"Shale","r_conglomerate":"Conglomerate_(geology)","r_slate":"Slate",
 "r_schist":"Schist","r_gneiss":"Gneiss","r_marble":"Marble","r_quartzite":"Quartzite",
}
UA = {"User-Agent": "Litoscopio/1.1 (app educativa de minerales; github.com/siervobenshalyahu-ship-it/Chamos)"}

def get(url):
    ultimo = None
    for intento in range(5):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=30) as r:
                return r.read()
        except Exception as e:  # 429 u otros: se espera y se reintenta
            ultimo = e
            time.sleep(2 + intento * 3)
    raise ultimo

def propias(dest, datos):
    """Fotos aportadas por el autor (carpeta fotos_propias): <id>.jpg es la principal y <id>_2.jpg, <id>_3.jpg... van en la galeria.
    Tienen prioridad sobre las de Wikimedia."""
    import shutil
    src = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fotos_propias")
    if not os.path.isdir(src):
        return
    carpeta = os.path.join(dest, "fotos")
    os.makedirs(carpeta, exist_ok=True)
    grupos = {}
    for nombre in sorted(os.listdir(src)):
        base, ext = os.path.splitext(nombre)
        if ext.lower() not in (".jpg", ".jpeg", ".png", ".webp"):
            continue
        mid = re.sub(r"_\d+$", "", base)
        grupos.setdefault(mid, []).append(nombre)
    for mid, nombres in grupos.items():
        nombres.sort(key=lambda n: (os.path.splitext(n)[0] != mid, n))
        rutas = []
        for n in nombres:
            shutil.copyfile(os.path.join(src, n), os.path.join(carpeta, "p_" + n))
            rutas.append("fotos/p_" + n)
        datos[mid] = {"src": rutas[0], "extra": rutas[1:], "credito": "", "propia": True}
        print("propias:", mid, len(rutas))

def main(dest):
    carpeta = os.path.join(dest, "fotos")
    os.makedirs(carpeta, exist_ok=True)
    datos = {}
    for mid, titulo in TITULOS.items():
        try:
            s = json.loads(get("https://en.wikipedia.org/api/rest_v1/page/summary/" + urllib.parse.quote(titulo)))
            th = (s.get("thumbnail") or {}).get("source") or ""
            orig = (s.get("originalimage") or {}).get("source") or ""
            if not th:
                print("sin foto:", mid); continue
            url = re.sub(r"/\d+px-", "/480px-", th)
            try:
                img = get(url)
            except Exception:
                img = get(th)
            ext = ".png" if th.lower().endswith(".png") else ".jpg"
            with open(os.path.join(carpeta, mid + ext), "wb") as f:
                f.write(img)
            archivo = urllib.parse.unquote(orig.rsplit("/", 1)[-1]) if orig else ""
            datos[mid] = {
                "src": "fotos/" + mid + ext,
                "credito": "https://commons.wikimedia.org/wiki/File:" + urllib.parse.quote(archivo) if archivo else s.get("content_urls", {}).get("desktop", {}).get("page", ""),
            }
            print("ok:", mid, len(img), "bytes")
            time.sleep(1.2)
        except Exception as e:
            print("error:", mid, e)
    propias(dest, datos)
    with open(os.path.join(dest, "fotos.js"), "w", encoding="utf-8") as f:
        f.write("window.FOTOS=" + json.dumps(datos, ensure_ascii=False) + ";\n")
    print("fotos:", len(datos), "de", len(TITULOS))

if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "app/src/main/assets")
