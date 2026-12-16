#!/usr/bin/env bash
# Guarda el Gmail que envía los códigos en el .env de esta instancia y reinicia usuarios. Se corre en mm-ec2-1.
set -euo pipefail
cd "$(dirname "$0")/.."
f=docker-compose.yml; [ -f docker-compose.ec2-1.yml ] && f=docker-compose.ec2-1.yml

read -rp "Correo de Gmail que enviará los códigos: " usuario
read -rsp "Contraseña de aplicación (16 letras, no se ve al escribir): " clave; echo
clave="${clave// /}"
[[ "$usuario" == *@* && ${#clave} -eq 16 ]] || { echo "Correo inválido o la clave no tiene 16 letras. No se cambió nada."; exit 1; }

sed -i '/^MAIL_USERNAME=/d; /^MAIL_PASSWORD=/d' .env
[ -z "$(tail -c1 .env)" ] || echo >> .env
printf 'MAIL_USERNAME=%s\nMAIL_PASSWORD=%s\n' "$usuario" "$clave" >> .env

# El compose propio de la instancia puede no traer estas variables
if ! grep -q MAIL_USERNAME "$f"; then
  awk '{ print } /MODO_DEMO/ && !hecho { match($0, /^ */); s = substr($0, 1, RLENGTH); print s "MAIL_USERNAME: ${MAIL_USERNAME:-}"; print s "MAIL_PASSWORD: ${MAIL_PASSWORD:-}"; hecho = 1 }' "$f" > "$f.nuevo"
  cat "$f.nuevo" > "$f" && rm "$f.nuevo"
fi

sudo docker compose -f "$f" up -d --build --no-deps usuarios
sudo docker compose -f "$f" exec -T usuarios sh -c '[ -n "$MAIL_USERNAME" ] && [ -n "$MAIL_PASSWORD" ]' \
  && echo "Listo: usuarios ya puede enviar correos." \
  || echo "El contenedor no recibió las variables. Manda esta salida."
