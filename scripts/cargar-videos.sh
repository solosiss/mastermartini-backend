#!/bin/bash
# Sube los videos de una carpeta a las lecciones, por orden: 01-*.mp4 → 1.ª lección, 02-*.mp4 → 2.ª, etc.
# Uso: bash scripts/cargar-videos.sh CARPETA [BASE_URL]      (BASE_URL=http://localhost por defecto)
# Entra como ADMIN con ADMIN_EMAIL y ADMIN_PASSWORD (del entorno o de .env); ninguna clave queda escrita aquí.
cd "$(dirname "$0")/.."
[ -f .env ] && { set -a; . ./.env; set +a; }
CARPETA="${1:?Uso: bash scripts/cargar-videos.sh CARPETA [BASE_URL]}"
BASE="${2:-${BASE_URL:-http://localhost}}"
[ -d "$CARPETA" ] || { echo "No existe la carpeta $CARPETA"; exit 1; }
: "${ADMIN_EMAIL:?Falta ADMIN_EMAIL}" "${ADMIN_PASSWORD:?Falta ADMIN_PASSWORD}"

TK="$(curl -s -m 20 -X POST "$BASE/usuarios/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\",\"acceso\":\"MASTER_MARTINI\"}" | python3 -c 'import sys,json; print(json.load(sys.stdin)["token"])')" \
  || { echo "No se pudo iniciar sesión como ADMIN"; exit 1; }
[ -n "$TK" ] || { echo "No se pudo iniciar sesión como ADMIN"; exit 1; }

IDS=($(curl -s -m 20 "$BASE/catalogo/lecciones" -H "Authorization: Bearer $TK" | python3 -c 'import sys,json; print(" ".join(str(l["id"]) for l in sorted(json.load(sys.stdin), key=lambda l: l["id"])))'))
echo "Lecciones en el servidor: ${#IDS[@]}"
fallos=0
for f in "$CARPETA"/[0-9][0-9]-*.mp4; do
  [ -e "$f" ] || { echo "No hay archivos NN-*.mp4 en $CARPETA"; exit 1; }
  n=$((10#$(basename "$f" | cut -c1-2)))
  id="${IDS[$((n-1))]}"
  [ -n "$id" ] || { echo "✘ $(basename "$f"): no hay lección número $n"; fallos=$((fallos+1)); continue; }
  c="$(curl -s -m 1800 -o /tmp/cargar-videos.out -w '%{http_code}' -X POST "$BASE/videos/videos" \
        -H "Authorization: Bearer $TK" -F "leccionId=$id" -F "video=@$f;type=video/mp4")"
  case "$c" in
    201) echo "✔ $(basename "$f") → lección $id" ;;
    409) echo "• $(basename "$f"): la lección $id ya tenía video" ;;
    *)   echo "✘ $(basename "$f") → lección $id (HTTP $c: $(head -c 160 /tmp/cargar-videos.out))"; fallos=$((fallos+1)) ;;
  esac
done
rm -f /tmp/cargar-videos.out
[ "$fallos" -eq 0 ] && echo "Carga terminada." || { echo "Carga terminada con $fallos fallo(s)."; exit 1; }
