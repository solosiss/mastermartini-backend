#!/bin/bash
# Prueba de humo de punta a punta contra Nginx. Falla (código ≠ 0) si algo no responde como se espera.
# Uso: bash scripts/humo.sh            (BASE_URL=http://localhost por defecto)
cd "$(dirname "$0")/.."
[ -f .env ] && { set -a; . ./.env; set +a; }
BASE="${BASE_URL:-http://localhost}"
SUF="$(date +%s)"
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
espera() { # espera METODO RUTA TOKEN CUERPO CODIGO_ESPERADO DESCRIPCION
  local r; r="$(llamar "$1" "$2" "$3" "$4")"
  if [ "$(codigo "$r")" = "$5" ]; then ok "$6"; else falla "$6 (esperaba $5, llegó $(codigo "$r"): $(cuerpo "$r" | head -c 200))"; fi
  LAST="$(cuerpo "$r")"
}

echo "== Esperando a los servicios en $BASE"
for i in $(seq 1 60); do
  c=$(curl -s -m 5 -o /dev/null -w '%{http_code}' "$BASE/usuarios/actuator/health"); [ "$c" = 200 ] && break; sleep 3
done
for s in usuarios catalogo pedidos; do
  [ "$(curl -s -m 5 -o /dev/null -w '%{http_code}' "$BASE/$s/actuator/health")" = 200 ] && ok "$s responde" || falla "$s no responde"
done

echo "== Registro y verificación del negocio"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Panadería Humo $SUF\",\"rut\":\"76.000.000-0\",\"rubro\":\"PANADERIA\",\"direccion\":\"Calle Humo 1\",\"telefono\":\"+56 9 1111 1111\",\"numEmpleados\":3,\"nombreAdmin\":\"Ana Humo\",\"email\":\"admin$SUF@humo.cl\",\"password\":\"$CLAVE\"}" 201 "registrar negocio"
ADMIN_TK="$(echo "$LAST" | campo "['token']")"; NEG_ID="$(echo "$LAST" | campo "['negocioId']")"
espera POST /usuarios/auth/login "" "{\"email\":\"$COMERCIAL_EMAIL\",\"password\":\"$COMERCIAL_PASSWORD\",\"acceso\":\"MASTER_MARTINI\"}" 200 "login del comercial por Acceso Master Martini"
COM_TK="$(echo "$LAST" | campo "['token']")"
espera POST /usuarios/auth/login "" "{\"email\":\"$COMERCIAL_EMAIL\",\"password\":\"$COMERCIAL_PASSWORD\",\"acceso\":\"NEGOCIO\"}" 401 "el comercial NO entra por el acceso de negocios"
espera POST /pedidos/pedidos "$ADMIN_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"Calle Humo 1"}' 403 "negocio sin verificar no puede pedir"
espera PUT "/usuarios/negocios/$NEG_ID/verificar" "$COM_TK" "" 200 "el comercial verifica el negocio"
espera POST /usuarios/auth/renovar "$ADMIN_TK" "" 200 "el admin renueva su token"
ADMIN_TK="$(echo "$LAST" | campo "['token']")"

echo "== Equipo"
espera POST /usuarios/equipo "$ADMIN_TK" "{\"nombre\":\"Luis Encargado\",\"email\":\"enc$SUF@humo.cl\",\"password\":\"$CLAVE\",\"rol\":\"ENCARGADO\"}" 201 "el admin crea un encargado"
ENC_ID="$(echo "$LAST" | campo "['id']")"
espera POST /usuarios/auth/login "" "{\"email\":\"enc$SUF@humo.cl\",\"password\":\"$CLAVE\",\"acceso\":\"NEGOCIO\"}" 200 "login del encargado"
ENC_TK="$(echo "$LAST" | campo "['token']")"
espera GET /usuarios/equipo "$ENC_TK" "" 403 "el encargado no gestiona el equipo"

echo "== Catálogo"
espera GET /catalogo/insumos "" "" 401 "sin token se rechaza"
espera GET /catalogo/insumos "$ENC_TK" "" 200 "lista de insumos"
[ "$(echo "$LAST" | python3 -c 'import sys,json; print(len(json.load(sys.stdin)))')" -ge 7 ] && ok "hay al menos 7 insumos" || falla "faltan insumos iniciales"
espera GET /catalogo/lecciones "$ENC_TK" "" 200 "lista de lecciones"
espera POST /catalogo/insumos "$ENC_TK" '{"nombre":"Hack","descripcion":"x"}' 403 "el encargado no crea insumos"

echo "== Pedidos"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":1,"cantidad":2}],"direccionEnvio":"Calle Humo 1","notas":"humo"}' 201 "el encargado crea un pedido"
PED_ID="$(echo "$LAST" | campo "['id']")"
[ "$(echo "$LAST" | campo "['estado']")" = "PENDIENTE" ] && ok "nace PENDIENTE" || falla "estado inicial incorrecto"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":1,"cantidad":11}],"direccionEnvio":"x"}' 400 "cantidad 11 se rechaza"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":999,"cantidad":1}],"direccionEnvio":"x"}' 422 "insumo inexistente se rechaza"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$ENC_TK" "" 403 "el encargado no aprueba"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$ADMIN_TK" "" 200 "el admin aprueba"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$ADMIN_TK" "" 409 "aprobar dos veces da 409"
espera PUT "/pedidos/pedidos/$PED_ID/despachar" "$COM_TK" "" 200 "el comercial despacha"
[ "$(echo "$LAST" | campo "['estado']")" = "DESPACHADO" ] && ok "estado final DESPACHADO" || falla "estado final incorrecto"

echo "== Aislamiento entre negocios"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Otro Negocio $SUF\",\"rut\":\"77.000.000-0\",\"rubro\":\"GELATERIA\",\"direccion\":\"Calle Otra 2\",\"telefono\":\"+56 9 2222 2222\",\"numEmpleados\":2,\"nombreAdmin\":\"Beto Otro\",\"email\":\"otro$SUF@humo.cl\",\"password\":\"$CLAVE\"}" 201 "registrar un segundo negocio"
OTRO_TK="$(echo "$LAST" | campo "['token']")"
espera PUT "/pedidos/pedidos/$PED_ID/aprobar" "$OTRO_TK" "" 404 "el otro negocio no ve el pedido (404)"

echo "== Casos límite"
espera POST /usuarios/auth/registro-negocio "" "{\"nombreNegocio\":\"Repetido\",\"rut\":\"1-9\",\"rubro\":\"PANADERIA\",\"direccion\":\"x\",\"telefono\":\"1\",\"numEmpleados\":1,\"nombreAdmin\":\"X\",\"email\":\" ADMIN$SUF@HUMO.CL \",\"password\":\"$CLAVE\"}" 409 "correo duplicado aunque cambien mayúsculas y espacios"
espera POST /usuarios/auth/login "" '{roto' 400 "JSON roto da 400 (no 500)"
espera POST /usuarios/auth/login "" '{}' 400 "login sin campos da 400"
espera GET /usuarios/auth/login "" "" 405 "método equivocado da 405"
espera POST /usuarios/auth/renovar "" "" 401 "renovar sin token da 401"
espera GET /usuarios/perfil "$ADMIN_TK" "" 200 "perfil del admin"
ADMIN_ID="$(echo "$LAST" | campo "['id']")"
espera DELETE "/usuarios/equipo/$ADMIN_ID" "$ADMIN_TK" "" 400 "el admin no puede borrarse a sí mismo"
espera PUT "/usuarios/equipo/$ENC_ID" "$OTRO_TK" '{"nombre":"Hack"}' 404 "el admin de otro negocio no edita a mi encargado (404)"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":1,"cantidad":6},{"insumoId":1,"cantidad":6}],"direccionEnvio":"x"}' 400 "mismo insumo repetido que suma más de 10 se rechaza"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":1,"cantidad":0}],"direccionEnvio":"x"}' 400 "cantidad 0 se rechaza"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"x","negocioId":999}' 201 "un negocioId enviado en el cuerpo se ignora"
[ "$(echo "$LAST" | campo "['negocioId']")" = "$NEG_ID" ] && ok "el pedido quedó en MI negocio" || falla "el pedido quedó en otro negocio"
espera PUT "/pedidos/limite/$NEG_ID" "$COM_TK" '{"maxUnidadesMes":4}' 200 "el comercial fija un tope de 4"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":2,"cantidad":2}],"direccionEnvio":"x"}' 409 "superar el tope mensual da 409 (ya hay 3 unidades)"
espera POST /pedidos/pedidos "$ENC_TK" '{"items":[{"insumoId":2,"cantidad":1}],"direccionEnvio":"x"}' 201 "pedir justo hasta el tope se acepta"
espera POST /usuarios/equipo "$ADMIN_TK" "{\"nombre\":\"Eva Empleada\",\"email\":\"emp$SUF@humo.cl\",\"password\":\"$CLAVE\",\"rol\":\"EMPLEADO\"}" 201 "el admin crea un empleado"
espera POST /usuarios/auth/login "" "{\"email\":\"emp$SUF@humo.cl\",\"password\":\"$CLAVE\",\"acceso\":\"NEGOCIO\"}" 200 "login del empleado"
EMP_TK="$(echo "$LAST" | campo "['token']")"
espera GET /pedidos/pedidos "$EMP_TK" "" 403 "el empleado no ve pedidos"
espera POST /pedidos/pedidos "$EMP_TK" '{"items":[{"insumoId":1,"cantidad":1}],"direccionEnvio":"x"}' 403 "el empleado no pide muestras"
espera PUT /catalogo/progreso/1 "$EMP_TK" '{"guardada":true}' 200 "el empleado guarda una lección"

echo "== Recuperar contraseña"
espera POST /usuarios/auth/recuperar "" "{\"email\":\"enc$SUF@humo.cl\"}" 200 "pedir código de recuperación"
CODIGO="$(echo "$LAST" | campo "['codigoDemo']")"
if [ "$CODIGO" = "None" ]; then
  ok "MODO_DEMO=false: el código no viaja en la respuesta (se omite el resto)"
else
  espera POST /usuarios/auth/restablecer "" "{\"email\":\"enc$SUF@humo.cl\",\"codigo\":\"$CODIGO\",\"nuevaPassword\":\"$NUEVA\"}" 204 "restablecer con el código"
  espera POST /usuarios/auth/restablecer "" "{\"email\":\"enc$SUF@humo.cl\",\"codigo\":\"$CODIGO\",\"nuevaPassword\":\"$OTRA\"}" 400 "el código no sirve dos veces"
  espera POST /usuarios/auth/login "" "{\"email\":\"enc$SUF@humo.cl\",\"password\":\"$NUEVA\",\"acceso\":\"NEGOCIO\"}" 200 "login con la clave nueva"
  espera POST /usuarios/auth/login "" "{\"email\":\"enc$SUF@humo.cl\",\"password\":\"$CLAVE\",\"acceso\":\"NEGOCIO\"}" 401 "la clave vieja ya no entra"
fi

echo
if [ "$fallos" -eq 0 ]; then echo "PRUEBA DE HUMO OK"; else echo "PRUEBA DE HUMO CON $fallos FALLO(S)"; exit 1; fi
