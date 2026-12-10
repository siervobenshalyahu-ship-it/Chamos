# Litoscopio (Android)

Identificador de rocas y minerales: identificación por foto con Claude, 9 pruebas de campo,
catálogo ilustrado de 37 minerales, ruta del minero y colección. 6 idiomas.

## Cómo obtener el APK (sin instalar nada en tu PC)
1. Crea un repositorio nuevo en GitHub (por ejemplo `litoscopio-apk`).
2. Sube TODO el contenido de esta carpeta (incluida la carpeta oculta `.github`).
   Desde la web: "Add file" → "Upload files" y arrastra las carpetas.
3. Entra en la pestaña **Actions**: el flujo "Build APK" arranca solo (tarda ~5 min).
4. Cuando termine, ve a **Releases**: ahí está `Litoscopio.apk` para descargar en tu teléfono.
5. En el teléfono, permite "Instalar apps de origen desconocido" y abre el APK.

## Identificación por foto en el APK
Las pruebas, el catálogo, la ruta del minero y la colección funcionan sin internet.
La identificación por foto necesita internet y una clave de API de Anthropic
(console.anthropic.com → API Keys). Pégala en la pestaña Identificar. Se guarda solo en el
teléfono y cada análisis se cobra en tu cuenta de Anthropic.

## Actualizar la app
Edita `app/src/main/assets/index.html` y vuelve a subirlo: GitHub genera un APK nuevo.
Nota: cada compilación se firma con una clave de prueba nueva, así que para instalar una
versión nueva puede que tengas que desinstalar la anterior (la colección se borra).
