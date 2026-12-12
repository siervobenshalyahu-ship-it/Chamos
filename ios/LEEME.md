# Chamos para iPhone (pendiente de la cuenta Apple Developer)

Base: Element X iOS (https://github.com/element-hq/element-x-ios, AGPL-3.0), igual que Chamos en Android es un fork de Element X Android.

Esta carpeta contiene la receta (`marca.sh` + el workflow `compilar-ios.yml`) que:
1. Baja Element X iOS en un Mac de GitHub.
2. Le pone nombre "Chamos", el identificador y el icono de Chamos.
3. Compila sin firmar (comprobación) y deja el resultado como artefacto.

## Secretos que habrá que crear en el repo Chamos cuando exista la cuenta de pago
- `APPLE_CERT_P12_B64`: certificado de distribución (.p12) en base64
- `APPLE_CERT_PASSWORD`: clave del .p12
- `APPLE_PROFILE_B64`: perfil de aprovisionamiento (.mobileprovision) en base64
- `APPLE_TEAM_ID`: identificador del equipo
El paso de firma y exportación todavía no está escrito: se completa cuando existan.

## Lo que NO está hecho
Las funciones propias de Chamos en Android (Estados, Muro, Videos, juegos, tienda, traductor…) están en Kotlin y no existen en iPhone. Esta versión sale con el marco y los chats de Element X; cada función hay que reescribirla en Swift.
Nada de esto se ha podido probar sin un Mac.
