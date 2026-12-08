#!/bin/bash
# Crea .env con claves aleatorias (solo legible por ti). Uso: bash scripts/crear-env.sh [correo-del-admin]
set -e
cd "$(dirname "$0")/.."
[ -e .env ] && { echo ".env ya existe. Si lo borras para generar claves nuevas, borra también el volumen de MySQL."; exit 1; }
al() { openssl rand -hex "$1"; }
umask 077
cat > .env <<FIN
JWT_SECRET=$(al 32)
MYSQL_ROOT_PASSWORD=$(al 16)
MYSQL_USUARIOS_PASSWORD=$(al 16)
MYSQL_CATALOGO_PASSWORD=$(al 16)
MYSQL_PEDIDOS_PASSWORD=$(al 16)
MYSQL_VIDEOS_PASSWORD=$(al 16)
ADMIN_EMAIL=${1:-admin@mastermartini.cl}
ADMIN_PASSWORD=$(al 8)
VIDEOS_RESERVA_MB=2048
MODO_DEMO=false
FIN
echo ".env creado. Las claves están solo en ese archivo (el admin entra con ADMIN_EMAIL y ADMIN_PASSWORD)."
