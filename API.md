# API de Club Master Martini

Contrato que usará la app (Retrofit). Una sola dirección base (Nginx): `http://<servidor>/`. Cada servicio cuelga de un prefijo: `/usuarios`, `/catalogo`, `/pedidos`.

## Reglas generales

- **Autenticación:** `Authorization: Bearer <token>` en todo salvo las rutas marcadas *pública*. El token dura 4 horas.
- **Roles:** `ADMIN` (dueño del negocio), `ENCARGADO`, `EMPLEADO`, `COMERCIAL` (Master Martini, sin negocio).
- **Alcance:** los datos de un negocio solo los ve ese negocio. Un recurso de otro negocio responde `404`, igual que si no existiera. El `COMERCIAL` ve todos.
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
{ "token": "eyJ...", "rol": "ADMIN", "negocioId": 3, "verificado": false, "nombre": "Ana" }
```

## Usuarios (`/usuarios`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /auth/registro-negocio` | pública | `nombreNegocio, rut, rubro, direccion, telefono, numEmpleados (≥1), nombreAdmin, email, password (≥6)` | 201 sesión. Crea el negocio (sin verificar) y su primer ADMIN |
| `POST /auth/login` | pública | `email, password, acceso` (`NEGOCIO` o `MASTER_MARTINI`) | 200 sesión. El `COMERCIAL` solo entra por `MASTER_MARTINI`, el resto solo por `NEGOCIO`; un acceso cruzado da el mismo 401 que una clave mala |
| `POST /auth/renovar` | autenticado | — | 200 sesión nueva con rol y `verificado` actuales |
| `POST /auth/recuperar` | pública | `email` | 200 `{"codigoDemo": "123456"}` (el código solo aparece con `MODO_DEMO=true`; si el correo no existe responde igual, sin código) |
| `POST /auth/restablecer` | pública | `email, codigo, nuevaPassword (≥6)` | 204. El código vence a los 15 minutos, sirve una vez y se anula tras 5 intentos fallidos |
| `GET /perfil` | autenticado | — | `{id, nombre, email, rol, lecturaAumentada, negocio}` |
| `PUT /perfil` | autenticado | `nombre?, lecturaAumentada?` y, solo ADMIN: `direccion?, telefono?, numEmpleados?` | perfil actualizado |
| `GET /equipo` | ADMIN | — | miembros activos del negocio |
| `POST /equipo` | ADMIN | `nombre, email, password, rol` (`ENCARGADO` o `EMPLEADO`) | 201 usuario |
| `PUT /equipo/{id}` | ADMIN | `nombre?, rol?` | usuario. Un ADMIN no se modifica |
| `DELETE /equipo/{id}` | ADMIN | — | 204, borrado lógico. Un ADMIN no se borra |
| `GET /negocios` | COMERCIAL | — | todos los negocios |
| `PUT /negocios/{id}/verificar` | COMERCIAL | — | negocio verificado |
| `POST /comerciales` | COMERCIAL | `nombre, email, password` | 201 usuario COMERCIAL |

Los cambios de rol, de baja o de verificación se ven en la app al llamar a `/auth/renovar`.

## Catálogo (`/catalogo`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `GET /insumos` | autenticado | — | insumos activos `{id, clave, nombre, descripcion, imagenRecurso, imagenMediaId}` |
| `GET /insumos/{id}` | autenticado | — | un insumo |
| `POST /insumos` | COMERCIAL | `nombre, descripcion, imagenRecurso?, imagenMediaId?` | 201 insumo (la `clave` se genera del nombre) |
| `PUT /insumos/{id}` | COMERCIAL | igual | insumo |
| `DELETE /insumos/{id}` | COMERCIAL | — | 204, borrado lógico |
| `GET /lecciones` | autenticado | — | lecciones con `insumos` y `tieneReceta`, sin la receta |
| `GET /lecciones/{id}` | autenticado | — | lección con su `receta` (`{ingredientes, pasos}` o `null`) |
| `POST /lecciones` | COMERCIAL | `titulo, descripcion, categoria, chef, youtubeId, dificultad, recomendadoPara[], insumoIds[]` | 201 lección |
| `PUT /lecciones/{id}` | COMERCIAL | igual | lección |
| `DELETE /lecciones/{id}` | COMERCIAL | — | 204. Borra también su receta y el progreso asociado |
| `PUT /lecciones/{id}/receta` | COMERCIAL | `ingredientes[], pasos[]` (ambas con al menos un elemento, sin líneas vacías) | receta guardada (reemplaza la anterior) |
| `GET /progreso` | autenticado | — | `[{leccionId, guardada, completada}]` del usuario; es privado |
| `PUT /progreso/{leccionId}` | autenticado | `guardada?, completada?` | progreso. Solo cambia lo que se envía |

`imagenRecurso` es el nombre de una imagen incluida en la app (por ejemplo `prod_caravella`). `imagenMediaId` es el id de la imagen en la API de medios de mastermartini.cl: la app pide `GET https://mastermartini.cl/wp-json/wp/v2/media/{id}?_fields=source_url,alt_text` para obtener la dirección de la foto.

## Pedidos (`/pedidos`)

| Método y ruta | Rol | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /pedidos` | ADMIN, ENCARGADO | `items: [{insumoId, cantidad}], direccionEnvio, notas?` | 201 pedido. Nace `APROBADO` si lo crea un ADMIN y `PENDIENTE` si lo crea un ENCARGADO |
| `GET /pedidos` | ADMIN, ENCARGADO (su negocio), COMERCIAL (todos) | — | pedidos, los más nuevos primero |
| `PUT /pedidos/{id}/aprobar` | ADMIN | — | pedido `APROBADO` (solo desde `PENDIENTE`) |
| `PUT /pedidos/{id}/rechazar` | ADMIN | — | pedido `RECHAZADO` (solo desde `PENDIENTE`) |
| `PUT /pedidos/{id}/despachar` | COMERCIAL | — | pedido `DESPACHADO` (solo desde `APROBADO`) |
| `DELETE /pedidos/{id}` | creador o ADMIN | — | pedido `CANCELADO` (solo desde `PENDIENTE`) |
| `GET /limite/{negocioId}` | ADMIN, ENCARGADO (su negocio), COMERCIAL | — | `{"maxUnidadesMes": 30}` |
| `PUT /limite/{negocioId}` | COMERCIAL | `{"maxUnidadesMes": n}` | `{"maxUnidadesMes": n}` |

Reglas de los pedidos: el negocio debe estar verificado; cada insumo lleva de 1 a 10 unidades (si se repite un insumo, se suman y el total sigue siendo ≤ 10); el negocio no puede superar su tope mensual (30 unidades por defecto, mes calendario de Chile), contando los pedidos pendientes, aprobados y despachados; los rechazados y cancelados liberan cupo.

```json
{ "id": 12, "negocioId": 3, "usuarioId": 7, "estado": "PENDIENTE", "notas": "", "direccionEnvio": "Calle 1 #23",
  "creadoEn": "2026-11-21T15:00:00Z", "actualizadoEn": "2026-11-21T15:00:00Z",
  "items": [ { "insumoId": 1, "insumoNombre": "Chocolate Caravella", "cantidad": 2 } ] }
```
