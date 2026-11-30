#!/bin/bash
# Crea una base y un usuario por servicio; cada usuario solo ve su base.
set -e
mysql -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
CREATE DATABASE IF NOT EXISTS usuarios_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS catalogo_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS pedidos_db CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'usuarios'@'%' IDENTIFIED BY '${MYSQL_USUARIOS_PASSWORD}';
CREATE USER IF NOT EXISTS 'catalogo'@'%' IDENTIFIED BY '${MYSQL_CATALOGO_PASSWORD}';
CREATE USER IF NOT EXISTS 'pedidos'@'%' IDENTIFIED BY '${MYSQL_PEDIDOS_PASSWORD}';
GRANT ALL PRIVILEGES ON usuarios_db.* TO 'usuarios'@'%';
GRANT ALL PRIVILEGES ON catalogo_db.* TO 'catalogo'@'%';
GRANT ALL PRIVILEGES ON pedidos_db.* TO 'pedidos'@'%';
FLUSH PRIVILEGES;
SQL
