#!/bin/bash
# Prueba de humo de punta a punta contra Nginx (roles ADMIN y CLIENTE, pedidos y videos). Falla (código ≠ 0) si algo no responde como se espera.
# Uso: bash scripts/humo.sh            (BASE_URL=http://localhost por defecto)
cd "$(dirname "$0")/.."
[ -f .env ] && { set -a; . ./.env; set +a; }
BASE="${BASE_URL:-http://localhost}"
SUF="$(date +%s)"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
# Claves distintas en cada ejecución: las cuentas que crea esta prueba no quedan con una clave conocida
CLAVE="H$(openssl rand -hex 8)"; NUEVA="N$(openssl rand -hex 8)"; OTRA="O$(openssl rand -hex 8)"
fallos=0

ok()   { echo "  ✔ $1"; }
falla(){ echo "  ✘ $1"; fallos=$((fallos+1)); }

# llamar METODO RUTA TOKEN [CUERPO] → imprime "CODIGO\nCUERPO"
llamar() {
  local m="$1" r="$2" t="$3" b="$4"
  local args=(-s -m 20 -X "$m" "$BASE$r" -w $'\n%{http_code}')
  [ -n "$t" ] && args+=(-H "Authorization: Bearer $t")
  [ -n "$b" ] && args+=(-H "Content-Type: application/json" -d "$b")
  curl "${args[@]}"
}
codigo() { echo "$1" | tail -n1; }
cuerpo() { echo "$1" | sed '$d'; }
campo()  { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval('d'+sys.argv[1]))" "$1"; }
# subir LECCION ARCHIVO TOKEN CODIGO_ESPERADO DESCRIPCION [MINIATURA]  → POST /videos/videos (multipart)
subir() {
  local args=(-s -m 60 -o "$TMP/sub.out" -w '%{http_code}' -X POST "$BASE/videos/videos" -F "leccionId=$1" -F "video=@$2;type=video/mp4")
  [ -n "$3" ] && args+=(-H "Authorization: Bearer $3")
  [ -n "$6" ] && args+=(-F "miniatura=@$6;type=image/jpeg")
  local c; c="$(curl "${args[@]}")"
  if [ "$c" = "$4" ]; then ok "$5"; else falla "$5 (esperaba $4, llegó $c: $(head -c 200 "$TMP/sub.out"))"; fi
}
espera() { # espera METODO RUTA TOKEN CUERPO CODIGO_ESPERADO DESCRIPCION
  local r; r="$(llamar "$1" "$2" "$3" "$4")"
  if [ "$(codigo "$r")" = "$5" ]; then ok "$6"; else falla "$6 (esperaba $5, llegó $(codigo "$r"): $(cuerpo "$r" | head -c 200))"; fi
  LAST="$(cuerpo "$r")"
}

echo "== Esperando a los servicios en $BASE"
for i in $(seq 1 60); do
  c=$(curl -s -m 5 -o /dev/null -w '%{http_code}' "$BASE/usuarios/actuator/health"); [ "$c" = 200 ] && break; sleep 3
done
for s in usuarios catalogo pedidos videos; do
  [ "$(curl -s -m 5 -o /dev/null -w '%{http_code}' "$BASE/$s/actuator/health")" = 200 ] && ok "$s responde" || falla "$s no responde"
done

echo "== Registro, login de los dos roles y verificación"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Panadería Humo $SUF\",\"rut\":\"76.000.000-0\",\"rubro\":\"PANADERIA\",\"direccion\":\"Calle Humo 1\",\"telefono\":\"+56 9 1111 1111\",\"numEmpleados\":3,\"nombreAdmin\":\"Ana Humo\",\"email\":\"cli$SUF@humo.cl\",\"password\":\"$CLAVE\"}" 201 "registrar negocio (queda un CLIENTE)"
CLI_TK="$(echo "$LAST" | campo "['token']")"; NEG_ID="$(echo "$LAST" | campo "['negocioId']")"
[ "$(echo "$LAST" | campo "['rol']")" = "CLIENTE" ] && ok "el rol del negocio es CLIENTE" || falla "el rol del negocio no es CLIENTE"
espera POST /usuarios/auth/login "" "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\",\"acceso\":\"MASTER_MARTINI\"}" 200 "login del ADMIN por Acceso Master Martini"
ADM_TK="$(echo "$LAST" | campo "['token']")"
espera POST /usuarios/auth/login "" "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\",\"acceso\":\"NEGOCIO\"}" 401 "el ADMIN NO entra por el acceso de negocios"
espera POST /usuarios/auth/login "" "{\"email\":\"cli$SUF@humo.cl\",\"password\":\"$CLAVE\",\"acceso\":\"MASTER_MARTINI\"}" 401 "el CLIENTE NO entra por Acceso Master Martini"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"Calle Humo 1"}' 403 "negocio sin verificar no puede pedir"
espera PUT "/usuarios/negocios/$NEG_ID/verificar" "$CLI_TK" "" 403 "el CLIENTE no verifica negocios"
espera PUT "/usuarios/negocios/$NEG_ID/verificar" "$ADM_TK" "" 200 "el ADMIN verifica el negocio"
espera POST /usuarios/auth/renovar "$CLI_TK" "" 200 "el cliente renueva su token"
CLI_TK="$(echo "$LAST" | campo "['token']")"
espera GET /usuarios/equipo "$CLI_TK" "" 404 "ya no existen las rutas de equipo"

echo "== Catálogo"
espera GET /catalogo/insumos "" "" 401 "sin token se rechaza"
espera GET /catalogo/insumos "$CLI_TK" "" 200 "lista de insumos"
[ "$(echo "$LAST" | python3 -c 'import sys,json; print(len(json.load(sys.stdin)))')" -ge 7 ] && ok "hay al menos 7 insumos" || falla "faltan insumos iniciales"
espera GET /catalogo/lecciones "$CLI_TK" "" 200 "lista de lecciones"
espera POST /catalogo/insumos "$CLI_TK" '{"nombre":"Hack","descripcion":"x"}' 403 "el CLIENTE no crea insumos"
LEC='{"titulo":"Lección de humo","descripcion":"d","categoria":"Recetas","chef":"Chef Humo","dificultad":"Básico","recomendadoPara":["PANADERIA_PASTELERIA"],"insumoIds":[1]}'
espera POST /catalogo/lecciones "$CLI_TK" "$LEC" 403 "el CLIENTE no crea lecciones"
espera POST /catalogo/lecciones "$ADM_TK" "$LEC" 201 "el ADMIN crea una lección sin YouTube"
LEC_ID="$(echo "$LAST" | campo "['id']")"

echo "== Pedidos"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"Calle Humo 1","notas":"humo"}' 201 "el CLIENTE pide su primera muestra, gratis"
PED_ID="$(echo "$LAST" | campo "['id']")"
[ "$(echo "$LAST" | campo "['estado']")" = "PENDIENTE" ] && ok "nace PENDIENTE" || falla "estado inicial incorrecto"
espera POST /pedidos/pedidos "$ADM_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"x"}' 403 "el ADMIN no crea pedidos"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":11}],"direccionEnvio":"x"}' 400 "cantidad 11 se rechaza"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":999,"cantidad":1}],"direccionEnvio":"x"}' 422 "insumo inexistente se rechaza"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$CLI_TK" "" 403 "el CLIENTE no aprueba"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$ADM_TK" "" 200 "el ADMIN aprueba"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$ADM_TK" "" 409 "aprobar dos veces da 409"
espera PUT "/pedidos/pedidos/$PED_ID/despachar" "$CLI_TK" "" 403 "el CLIENTE no despacha"
espera PUT "/pedidos/pedidos/$PED_ID/despachar" "$ADM_TK" "" 200 "el ADMIN despacha"
[ "$(echo "$LAST" | campo "['estado']")" = "DESPACHADO" ] && ok "estado final DESPACHADO" || falla "estado final incorrecto"
espera GET /pedidos/pedidos "$ADM_TK" "" 200 "el ADMIN lista todos los pedidos"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":3,"cantidad":1}],"direccionEnvio":"x"}' 402 "la segunda muestra pide medio de pago"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":3,"cantidad":1}],"direccionEnvio":"x","metodoPago":"WEBPAY"}' 201 "otro pedido para cancelar"
CAN_ID="$(echo "$LAST" | campo "['id']")"

echo "== Aislamiento entre negocios"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Otro Negocio $SUF\",\"rut\":\"77.000.000-0\",\"rubro\":\"GELATERIA\",\"direccion\":\"Calle Otra 2\",\"telefono\":\"+56 9 2222 2222\",\"numEmpleados\":2,\"nombreAdmin\":\"Beto Otro\",\"email\":\"otro$SUF@humo.cl\",\"password\":\"$CLAVE\"}" 201 "registrar un segundo negocio"
OTRO_TK="$(echo "$LAST" | campo "['token']")"
espera DELETE "/pedidos/pedidos/$CAN_ID" "$OTRO_TK" "" 404 "el otro negocio no ve ni cancela mi pedido (404)"
espera DELETE "/pedidos/pedidos/$CAN_ID" "$CLI_TK" "" 200 "el CLIENTE cancela su pedido pendiente"

echo "== Casos límite"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Repetido\",\"rut\":\"1-9\",\"rubro\":\"PANADERIA\",\"direccion\":\"x\",\"telefono\":\"1\",\"numEmpleados\":1,\"nombreAdmin\":\"X\",\"email\":\" CLI$SUF@HUMO.CL \",\"password\":\"$CLAVE\"}" 409 "correo duplicado aunque cambien mayúsculas y espacios"
espera POST /usuarios/auth/login "" '{roto' 400 "JSON roto da 400 (no 500)"
espera POST /usuarios/auth/login "" '{}' 400 "login sin campos da 400"
espera GET /usuarios/auth/login "" "" 405 "método equivocado da 405"
espera POST /usuarios/auth/renovar "" "" 401 "renovar sin token da 401"
espera GET /usuarios/perfil "$CLI_TK" "" 200 "perfil del cliente"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":6},{"insumoId":1,"cantidad":6}],"direccionEnvio":"x"}' 400 "mismo insumo repetido que suma más de 10 se rechaza"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":0}],"direccionEnvio":"x"}' 400 "cantidad 0 se rechaza"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":1,"cantidad":2}],"direccionEnvio":"x","metodoPago":"DEBITO","negocioId":999}' 201 "un negocioId enviado en el cuerpo se ignora"
[ "$(echo "$LAST" | campo "['negocioId']")" = "$NEG_ID" ] && ok "el pedido quedó en MI negocio" || falla "el pedido quedó en otro negocio"
espera PUT "/pedidos/limite/$NEG_ID" "$CLI_TK" '{"maxUnidadesMes":4}' 403 "el CLIENTE no fija su tope"
espera PUT "/pedidos/limite/$NEG_ID" "$ADM_TK" '{"maxUnidadesMes":4}' 200 "el ADMIN fija un tope de 4"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":2,"cantidad":2}],"direccionEnvio":"x"}' 409 "superar el tope mensual da 409 (ya hay 3 unidades)"
espera POST /pedidos/pedidos "$CLI_TK" '{"items":[{"insumoId":2,"cantidad":1}],"direccionEnvio":"x","metodoPago":"CREDITO"}' 201 "pedir justo hasta el tope se acepta"

echo "== Videos"
python3 - "$TMP" <<'PY'
import struct, sys
d = sys.argv[1]
caja = lambda t, c: struct.pack(">I", 8 + len(c)) + t + c
mvhd = caja(b"mvhd", b"\x00\x00\x00\x00" + struct.pack(">IIII", 0, 0, 1000, 5000))
mp4 = caja(b"ftyp", b"isom\x00\x00\x00\x00isom") + caja(b"moov", mvhd) + caja(b"mdat", bytes(2000))
open(d + "/v.mp4", "wb").write(mp4)
open(d + "/ts.mp4", "wb").write((b"\x47" + bytes(187)) * 4)
open(d + "/m.jpg", "wb").write(b"\xff\xd8\xff\xe0" + bytes(50))
PY
subir "$LEC_ID" "$TMP/v.mp4" "" 401 "subir sin sesión da 401"
subir "$LEC_ID" "$TMP/v.mp4" "$CLI_TK" 403 "el CLIENTE no sube videos"
subir "$LEC_ID" "$TMP/ts.mp4" "$ADM_TK" 415 "un archivo que no es MP4 (MPEG-TS) da 415"
subir "$LEC_ID" "$TMP/v.mp4" "$ADM_TK" 201 "el ADMIN sube un MP4 con su miniatura" "$TMP/m.jpg"
subir "$LEC_ID" "$TMP/v.mp4" "$ADM_TK" 409 "la lección ya tiene video: 409"
espera GET /videos/videos "$CLI_TK" "" 200 "el CLIENTE lista los videos"
[ "$(echo "$LAST" | python3 -c "import sys,json; print([v['duracionSeg'] for v in json.load(sys.stdin) if v['leccionId']==$LEC_ID])")" = "[5]" ] && ok "la duración guardada es 5 s" || falla "duración incorrecta"
[ "$(curl -s -m 20 -o /dev/null -w '%{http_code}' "$BASE/videos/videos/$LEC_ID/archivo")" = 401 ] && ok "el video sin sesión da 401" || falla "el video se entrega sin sesión"
c="$(curl -s -m 20 -o "$TMP/r.bin" -w '%{http_code} %{size_download}' -H "Authorization: Bearer $CLI_TK" -H 'Range: bytes=0-99' "$BASE/videos/videos/$LEC_ID/archivo")"
[ "$c" = "206 100" ] && ok "Range bytes=0-99 devuelve 206 con 100 bytes" || falla "Range no funciona (llegó: $c)"
[ "$(curl -s -m 20 -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $CLI_TK" "$BASE/videos/videos/$LEC_ID/miniatura")" = 200 ] && ok "la miniatura se entrega" || falla "la miniatura no se entrega"
espera DELETE "/videos/videos/$LEC_ID" "$CLI_TK" "" 403 "el CLIENTE no borra videos"
espera DELETE "/videos/videos/$LEC_ID" "$ADM_TK" "" 204 "el ADMIN borra el video"
espera DELETE "/catalogo/lecciones/$LEC_ID" "$ADM_TK" "" 204 "el ADMIN borra la lección de prueba"

echo "== Recuperar contraseña"
espera POST /usuarios/auth/recuperar "" "{\"email\":\"cli$SUF@humo.cl\"}" 200 "pedir código de recuperación"
CODIGO="$(echo "$LAST" | campo "['codigoDemo']")"
if [ "$CODIGO" = "None" ]; then
  ok "MODO_DEMO=false: el código no viaja en la respuesta (se omite el resto)"
else
  espera POST /usuarios/auth/restablecer "" "{\"email\":\"cli$SUF@humo.cl\",\"codigo\":\"$CODIGO\",\"nuevaPassword\":\"$NUEVA\"}" 204 "restablecer con el código"
  espera POST /usuarios/auth/restablecer "" "{\"email\":\"cli$SUF@humo.cl\",\"codigo\":\"$CODIGO\",\"nuevaPassword\":\"$OTRA\"}" 400 "el código no sirve dos veces"
  espera POST /usuarios/auth/login "" "{\"email\":\"cli$SUF@humo.cl\",\"password\":\"$NUEVA\",\"acceso\":\"NEGOCIO\"}" 200 "login con la clave nueva"
  espera POST /usuarios/auth/login "" "{\"email\":\"cli$SUF@humo.cl\",\"password\":\"$CLAVE\",\"acceso\":\"NEGOCIO\"}" 401 "la clave vieja ya no entra"
fi

echo
if [ "$fallos" -eq 0 ]; then echo "PRUEBA DE HUMO OK"; else echo "PRUEBA DE HUMO CON $fallos FALLO(S)"; exit 1; fi
