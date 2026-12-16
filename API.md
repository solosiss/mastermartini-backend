# API de Club Master Martini

Contrato que usará la app (Retrofit). Una sola dirección base (Nginx): `http://<servidor>/`. Cada servicio cuelga de un prefijo: `/usuarios`, `/catalogo`, `/pedidos`, `/videos`.

## Reglas generales

- **Autenticación:** `Authorization: Bearer <token>` en todo salvo las rutas marcadas *pública*. El token dura 4 horas.
- **Roles:** solo dos. `ADMIN` = Master Martini (sin negocio, entra por `acceso: MASTER_MARTINI`); `CLIENTE` = cualquier negocio registrado (entra por `acceso: NEGOCIO`).
- **Alcance:** los datos de un negocio solo los ve ese negocio. Un recurso de otro negocio responde `404`, igual que si no existiera. El `ADMIN` ve todos.
- **Errores:** siempre JSON `{"codigo": "...", "mensaje": "..."}`.

| HTTP | Cuándo |
|---|---|
| 400 | Datos inválidos (`DATOS_INVALIDOS`, `CANTIDAD_INVALIDA`, `CODIGO_INVALIDO`) |
| 401 | Sin token, token vencido o inválido (`NO_AUTENTICADO`) o credenciales malas (`CREDENCIALES_INVALIDAS`) |
| 403 | Rol sin permiso (`SIN_PERMISO`) o negocio sin verificar (`NEGOCIO_NO_VERIFICADO`) |
| 404 | No existe, o es de otro negocio (`NO_ENCONTRADO`) |
| 409 | Conflicto (`EMAIL_DUPLICADO`, `INSUMO_DUPLICADO`, `TOPE_MENSUAL`, `ESTADO_INVALIDO`) |
| 422 | Referencia inexistente (`INSUMO_INEXISTENTE`) |
| 502 | Pedidos no pudo consultar el catálogo (`CATALOGO_NO_DISPONIBLE`) |

Las respuestas de login y registro:

```json
{ "token": "eyJ...", "rol": "CLIENTE", "negocioId": 3, "verificado": false, "nombre": "Ana" }
```

## Usuarios (`/usuarios`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /auth/registro-negocio` | pública | `nombreNegocio, rut, rubro, direccion, telefono, numEmpleados (≥1), nombreAdmin, email, password (≥6)` | 201 sesión. Crea el negocio (sin verificar) y su primer ADMIN |
| `POST /auth/login` | pública | `email, password, acceso` (`NEGOCIO` o `MASTER_MARTINI`) | 200 sesión. El `ADMIN` solo entra por `MASTER_MARTINI` y el `CLIENTE` solo por `NEGOCIO`; un acceso cruzado da el mismo 401 que una clave mala |
| `POST /auth/renovar` | autenticado | — | 200 sesión nueva con rol y `verificado` actuales |
| `POST /auth/recuperar` | pública | `email` | 200 `{"codigoDemo": "123456"}` (el código solo aparece con `MODO_DEMO=true`; si el correo no existe, 404 `CUENTA_NO_ENCONTRADA`) |
| `POST /auth/restablecer` | pública | `email, codigo, nuevaPassword (≥6)` | 204. El código vence a los 15 minutos, sirve una vez y se anula tras 5 intentos fallidos |
| `GET /perfil` | autenticado | — | `{id, nombre, email, rol, lecturaAumentada, negocio}` |
| `PUT /perfil` | autenticado | `nombre?, lecturaAumentada?` y, si la cuenta tiene negocio: `direccion?, telefono?, numEmpleados?` | perfil actualizado |
| `GET /negocios` | ADMIN | — | todos los negocios |
| `PUT /negocios/{id}/verificar` | ADMIN | — | negocio verificado |
| `PUT /negocios/{id}/rechazar` | ADMIN | — | negocio con `rechazado: true` y `verificado: false` (verificarlo después lo deshace) |

Ya no hay equipos ni creación de comerciales: cada negocio tiene una cuenta CLIENTE. Las bajas o la verificación se ven en la app al llamar a `/auth/renovar`.

## Catálogo (`/catalogo`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `GET /insumos` | autenticado | — | insumos activos `{id, clave, nombre, descripcion, imagenRecurso, imagenMediaId}` |
| `GET /insumos/{id}` | autenticado | — | un insumo |
| `POST /insumos` | ADMIN | `nombre, descripcion, imagenRecurso?, imagenMediaId?` | 201 insumo (la `clave` se genera del nombre) |
| `PUT /insumos/{id}` | ADMIN | igual | insumo |
| `DELETE /insumos/{id}` | ADMIN | — | 204, borrado lógico |
| `PUT /insumos/{id}/imagen` | ADMIN | `image/jpeg`, hasta 1 MB | insumo con `imagenRecurso: "subida_<ms>"` |
| `GET /insumos/{id}/imagen` | sesión | — | `image/jpeg`; 404 si no tiene |
| `GET /lecciones` | autenticado | — | lecciones con `insumos` y `tieneReceta`, sin la receta |
| `GET /lecciones/{id}` | autenticado | — | lección con su `receta` (`{ingredientes, pasos}` o `null`) |
| `POST /lecciones` | ADMIN | `titulo, descripcion, categoria, chef, youtubeId?, dificultad, recomendadoPara[], insumoIds[]` | 201 lección |
| `PUT /lecciones/{id}` | ADMIN | igual | lección |
| `DELETE /lecciones/{id}` | ADMIN | — | 204. Borra también su receta y el progreso asociado |
| `PUT /lecciones/{id}/receta` | ADMIN | `ingredientes[], pasos[]` (ambas con al menos un elemento, sin líneas vacías) | receta guardada (reemplaza la anterior) |
| `GET /progreso` | autenticado | — | `[{leccionId, guardada, completada}]` del usuario; es privado |
| `PUT /progreso/{leccionId}` | autenticado | `guardada?, completada?` | progreso. Solo cambia lo que se envía |

`imagenRecurso` es el nombre de una imagen incluida en la app (por ejemplo `prod_caravella`). `imagenMediaId` es el id de la imagen en la API de medios de mastermartini.cl: la app pide `GET https://mastermartini.cl/wp-json/wp/v2/media/{id}?_fields=source_url,alt_text` para obtener la dirección de la foto.

## Pedidos (`/pedidos`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /pedidos` | CLIENTE | `items: [{insumoId, cantidad}], direccionEnvio, notas?, metodoPago?` | 201 pedido. Siempre nace `PENDIENTE` |
| `GET /pedidos` | CLIENTE (su negocio), ADMIN (todos) | — | pedidos, los más nuevos primero |
| `PUT /pedidos/{id}/aprobar` | ADMIN | — | pedido `APROBADO` (solo desde `PENDIENTE`) |
| `PUT /pedidos/{id}/rechazar` | ADMIN | — | pedido `RECHAZADO` (solo desde `PENDIENTE`) |
| `PUT /pedidos/{id}/despachar` | ADMIN | — | pedido `DESPACHADO` (solo desde `APROBADO`) |
| `PUT /pedidos/{id}/estado/{estado}` | ADMIN | — | pedido en `estado`: `PENDIENTE`, `APROBADO` (en preparación), `DESPACHADO` (en tránsito) o `ENTREGADO`, en cualquier orden (no desde `RECHAZADO` ni `CANCELADO`) |
| `DELETE /pedidos/{id}` | CLIENTE que lo creó | — | pedido `CANCELADO` (solo desde `PENDIENTE`) |
| `GET /limite/{negocioId}` | CLIENTE (su negocio), ADMIN | — | `{"maxUnidadesMes": 30}` |
| `PUT /limite/{negocioId}` | ADMIN | `{"maxUnidadesMes": n}` | `{"maxUnidadesMes": n}` |

Reglas de los pedidos: el negocio debe estar verificado; cada insumo lleva de 1 a 10 unidades (si se repite un insumo, se suman y el total sigue siendo ≤ 10); el negocio no puede superar su tope mensual (30 unidades por defecto, mes calendario de Chile), contando los pedidos pendientes, aprobados, despachados y entregados; los rechazados y cancelados liberan cupo. El primer pedido del negocio es gratis y de 1 sola unidad (`422 PRIMERA_MUESTRA` si trae más); los siguientes exigen `metodoPago` (`CREDITO`, `DEBITO` o `WEBPAY`, pago simulado) o responden `402 PAGO_REQUERIDO`.

```json
{ "id": 12, "negocioId": 3, "usuarioId": 7, "estado": "PENDIENTE", "notas": "", "direccionEnvio": "Calle 1 #23",
  "creadoEn": "2026-11-21T15:00:00Z", "actualizadoEn": "2026-11-21T15:00:00Z",
  "items": [ { "insumoId": 1, "insumoNombre": "Chocolate Caravella", "cantidad": 2 } ] }
```

## Videos (`/videos`)

Los videos viven en el servidor (volumen Docker); MySQL solo guarda sus datos. **Sin límite de tiempo ni de tamaño.** El único freno es el disco: si quedaría menos de `VIDEOS_RESERVA_MB` (2048 por defecto) libres, responde `507 SIN_ESPACIO`.

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /videos` | ADMIN | multipart: `leccionId`, `video` (MP4), `miniatura?` (JPEG/PNG) | 201 `{leccionId, duracionSeg, tieneMiniatura}`. 409 `VIDEO_YA_EXISTE` si la lección ya tiene video; 415 `NO_ES_MP4` / `NO_ES_IMAGEN`; 507 `SIN_ESPACIO` |
| `GET /videos` | autenticado | — | `[{leccionId, duracionSeg, tieneMiniatura}]` |
| `GET /videos/{leccionId}/archivo` | autenticado | cabecera `Range` opcional | el MP4; con `Range` responde `206` (así adelanta ExoPlayer) |
| `GET /videos/{leccionId}/miniatura` | autenticado | — | la imagen; 404 si no tiene |
| `DELETE /videos/{leccionId}` | ADMIN | — | 204, borra la fila y los archivos |

Un video se acepta solo si es un MP4 real (firma `ftyp`); un flujo MPEG-TS con extensión `.mp4` (lo que entrega YouTube por HLS) se rechaza. El nombre en disco es siempre un UUID generado por el servidor. Un video sin enlace de sesión nunca se entrega.
