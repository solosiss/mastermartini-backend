#!/bin/bash
# Busca imágenes en la API de medios de mastermartini.cl: ./scripts/buscar-media.sh caravella
# Muestra id, slug y URL. Abre cada imagen antes de asignarla a un insumo (imagen_media_id).
set -e
[ -n "$1" ] || { echo "uso: $0 <texto a buscar>"; exit 1; }
curl -s -G "https://mastermartini.cl/wp-json/wp/v2/media" --data-urlencode "search=$1" -d "per_page=20&_fields=id,slug,source_url" |
python3 -c "
import json,sys
for m in json.load(sys.stdin): print(m['id'], m['slug'], m['source_url'])"
