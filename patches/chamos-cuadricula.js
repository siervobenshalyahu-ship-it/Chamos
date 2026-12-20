/*
 * Chamos: estilo de la cuadrícula de videollamadas con varias personas.
 * Solo agrega estilos (CSS) a la página de Element Call: no toca el audio, el video ni la conexión,
 * así que si un selector no existe simplemente no hace nada.
 */
(function () {
  if (window.__chamosCuadricula) return;
  window.__chamosCuadricula = true;
  var css = [
    /* colores del tema de Element Call -> fondo oscuro con tinte de Chamos */
    ":root{--chamos-neon:#7c5cff;--chamos-neon2:#22d3ee;--chamos-habla:#39ff88;}",
    "html,body{background:#0b0d1a !important;}",
    /* mosaicos: esquinas redondeadas, borde fino de neón y sombra suave */
    "[class*='_tile_'],[class*='tile-module'],[class*='Tile']{border-radius:20px !important;overflow:hidden;",
    "  box-shadow:0 0 0 1px rgba(124,92,255,.45),0 0 14px rgba(34,211,238,.18) !important;}",
    /* quien está hablando se resalta en verde neón */
    "[class*='speaking']{box-shadow:0 0 0 3px var(--chamos-habla),0 0 22px rgba(57,255,136,.55) !important;}",
    /* etiqueta con el nombre: más grande y con fondo legible sobre el video */
    "[class*='nameTag'],[class*='NameTag'],[class*='name-tag']{background:rgba(11,13,26,.72) !important;",
    "  color:#fff !important;border-radius:14px !important;font-size:14px !important;font-weight:600 !important;",
    "  padding:4px 10px !important;backdrop-filter:blur(6px);}",
    /* icono de micrófono silenciado: rojo para verlo de lejos */
    "[class*='nameTag'] svg,[class*='NameTag'] svg{color:#ff5d73 !important;fill:currentColor;}",
    /* círculo con la inicial cuando no hay cámara */
    "[class*='avatar'],[class*='Avatar']{box-shadow:0 0 0 2px rgba(124,92,255,.6);}",
    /* botones de abajo (cámara, micrófono, ajustes, colgar): redondos con brillo */
    "[class*='footer'] button,[class*='Footer'] button{box-shadow:0 0 12px rgba(124,92,255,.35);}"
  ].join("\n");
  function poner() {
    try {
      if (document.getElementById("chamos-cuadricula")) return;
      var st = document.createElement("style");
      st.id = "chamos-cuadricula";
      st.textContent = css;
      (document.head || document.documentElement).appendChild(st);
    } catch (e) {}
  }
  poner();
  document.addEventListener("DOMContentLoaded", poner);
  /* si la página reemplaza el <head>, se vuelve a poner */
  try { new MutationObserver(poner).observe(document.documentElement, { childList: true }); } catch (e) {}
})();
