#!/bin/bash
# Levanta todo el backend desde cero (MySQL, los 3 servicios y Nginx) y espera a que responda.
set -e
cd "$(dirname "$0")/.."

[ -f .env ] || { echo "Falta backend/.env: copia .env.example a .env y cambia los valores."; exit 1; }
grep -qE '^JWT_SECRET=.{32,}' .env || { echo "JWT_SECRET en .env debe tener al menos 32 caracteres."; exit 1; }
grep -q 'cambia' .env && echo "AVISO: .env aún tiene valores de ejemplo ('cambia...'). Cámbialos antes de exponer el servidor."
[ -x docker/mysql/init/01-crear-bases.sh ] || chmod +x docker/mysql/init/01-crear-bases.sh

# Las imágenes se construyen de una en una: tres compilaciones de Gradle en paralelo agotan los 4 GB de una instancia mediana.
COMPOSE_PARALLEL_LIMIT=1 docker compose build
docker compose up -d

echo "Esperando a que los servicios respondan..."
for i in $(seq 1 60); do
  [ "$(curl -s -m 5 -o /dev/null -w '%{http_code}' http://localhost/usuarios/actuator/health)" = 200 ] && { echo "Listo: http://localhost"; exit 0; }
  sleep 3
done
echo "Los servicios no respondieron a tiempo. Revisa: docker compose logs"
exit 1
