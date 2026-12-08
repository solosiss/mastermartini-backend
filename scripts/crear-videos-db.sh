#!/bin/bash
# Crea videos_db y su usuario en un MySQL que YA estaba inicializado (el script de inicio solo corre con el volumen vacío).
# Úsalo una vez, desde la carpeta del backend, con el .env en su sitio. Es seguro repetirlo.
cd "$(dirname "$0")/.."
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS videos_db CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS "videos"@"%" IDENTIFIED BY "$MYSQL_VIDEOS_PASSWORD";
GRANT ALL PRIVILEGES ON videos_db.* TO "videos"@"%";
FLUSH PRIVILEGES;
SQL' 2>&1 | grep -v 'Using a password' ; echo "videos_db lista"
