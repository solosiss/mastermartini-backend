# Backend de Club Master Martini

Tres microservicios Spring Boot (Kotlin) con una base MySQL por servicio, Nginx como entrada única y todo en Docker. Contrato de endpoints para la app: [`API.md`](API.md).

```
App Android (Retrofit)
        │  http
     Nginx :80 ──►  /usuarios  → usuarios-service :8081 → usuarios_db
               ──►  /catalogo  → catalogo-service :8082 → catalogo_db
               ──►  /pedidos   → pedidos-service  :8083 → pedidos_db     (un solo MySQL, 4 bases y 4 usuarios)
```

| Servicio | Qué hace |
|---|---|
| **usuarios** | Negocios y usuarios con dos roles (`ADMIN` = Master Martini, `CLIENTE` = negocio), login, registro, recuperar contraseña, perfil, verificación de negocios |
| **catalogo** | Insumos, lecciones, recetas y progreso de cada usuario |
| **pedidos** | Pedidos de muestra con estados, tope mensual por negocio y validación de insumos contra Catálogo |
| **videos** | Guarda y entrega los videos propios (archivos en un volumen; MySQL solo guarda sus datos), con `Range` para adelantar. Sin límite de tiempo ni de tamaño: solo frena la reserva de disco |

## Requisitos

- Docker (con Compose). Para correr las pruebas, además JDK 17.

## Levantar todo en local

```bash
cd mastermartinibackend
bash scripts/crear-env.sh   # genera .env con claves al azar (no se sube a git)
bash scripts/levantar.sh    # construye, arranca y espera a que responda: http://localhost
bash scripts/humo.sh        # prueba de punta a punta; termina con "PRUEBA DE HUMO OK"
```

- El **ADMIN** (Master Martini) se crea al arrancar con `ADMIN_EMAIL` y `ADMIN_PASSWORD` del `.env`. Entra por el acceso "Master Martini" de la app (`acceso: MASTER_MARTINI`). Los negocios son `CLIENTE` y entran por `acceso: NEGOCIO`.
- Los negocios se registran con `POST /usuarios/auth/registro-negocio`; quedan **sin verificar** hasta que el ADMIN los verifique, y mientras tanto no pueden pedir muestras.
- El código de "recuperar contraseña" se envía por Gmail: en la instancia, `bash scripts/configurar-correo.sh`.
- `MODO_DEMO=true` hace que "recuperar contraseña" devuelva el código en la respuesta en vez de enviarlo. En producción déjalo en `false`.
- El archivo `docker/mysql/init/01-crear-bases.sh` necesita permiso de ejecución (`chmod +x`); git lo conserva al clonar, y `levantar.sh` lo repone si falta.

## Videos

```bash
bash scripts/cargar-videos.sh ~/Desktop/desarrollo\ movil/videos     # sube 01-*.mp4 a la 1.ª lección, 02-*.mp4 a la 2.ª...
```

- Los archivos se guardan en el volumen Docker `videos_data` (`/data/videos`), con nombre UUID. Si se borra el volumen o se termina la instancia, **se pierden**: conserva los originales aparte.
- `VIDEOS_RESERVA_MB` (2048 por defecto): una subida se aborta con 507 si dejaría menos disco libre que eso. El disco es compartido con MySQL.
- Una subida ocupa el disco dos veces un momento (Tomcat guarda un temporal y luego se copia al volumen); la reserva lo cubre.

## Actualizar un servidor que ya tenía datos (cambio a ADMIN/CLIENTE y videos)

1. **Cambia `JWT_SECRET`** en el `.env` (todas las sesiones se cierran). El servidor además rechaza ya los tokens emitidos antes del cambio de roles.
2. Añade al `.env`: `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `MYSQL_VIDEOS_PASSWORD` y `VIDEOS_RESERVA_MB` (puedes reutilizar los valores de `COMERCIAL_*`; ese usuario pasa a ADMIN).
3. Crea la base de videos **una vez** (el script de inicio de MySQL solo corre con el volumen vacío): `bash scripts/crear-videos-db.sh`.
4. `COMPOSE_PARALLEL_LIMIT=1 docker compose build && docker compose up -d`. **No uses `down -v`**: borra todos los datos.
5. La migración de usuarios renombra los roles: ADMIN, ENCARGADO y EMPLEADO pasan a CLIENTE, y COMERCIAL a ADMIN.

## Pruebas y cobertura

```bash
./gradlew check                 # pruebas unitarias (JUnit + MockK) y regla de cobertura mínima del 80% por servicio
./gradlew jacocoTestReport      # informe: <servicio>/build/reports/jacoco/test/html/index.html
```

La cobertura se mide sin `config`, `dto`, `entidades`, `repos` ni la clase `*Application` (son configuración, datos e interfaces, no lógica). Con el último informe: usuarios 85%, catálogo 84%, pedidos 87% (instrucciones).

## Ver la base de datos (HeidiSQL o DBeaver)

MySQL solo escucha en `127.0.0.1:3306` de la máquina donde corre Docker: **nunca se abre al exterior**. Usuario `root` con `MYSQL_ROOT_PASSWORD` del `.env`, o el usuario de cada servicio (`usuarios`, `catalogo`, `pedidos`). Para mirar la base de AWS se usa un túnel SSH y no un puerto abierto:

```bash
ssh -i clave.pem -L 3307:127.0.0.1:3306 ubuntu@<IP-elastica>      # y conectar a 127.0.0.1:3307
```

HeidiSQL (solo Windows) y DBeaver (Mac, Windows, Linux) permiten configurar el túnel SSH en la propia conexión.

## Despliegue en AWS (Learner Lab)

> Esta guía **no se ha probado en AWS**; quien despliegue debe verificar cada paso y corregirla aquí.

1. **Iniciar el laboratorio** y esperar el círculo verde. Las sesiones duran unas 4 horas y los servicios se apagan al terminar.
2. **Crear una instancia EC2:** Ubuntu 24.04, tipo `t3.medium` (4 GB; con menos de 4 GB se quedan sin memoria los 3 servicios y MySQL), disco de 20 GB, un par de claves `.pem`.
3. **Grupo de seguridad:** abrir el puerto **22** solo a tu IP y el **80** a todos. **No abrir el 3306.**
4. **Elastic IP:** crearla y asociarla a la instancia. Sin ella la IP cambia al reiniciar y la app queda apuntando a una dirección vieja.
5. **Instalar Docker** en la instancia y que arranque con el sistema:
   ```bash
   sudo apt update && sudo apt install -y docker.io docker-compose-v2 git
   sudo systemctl enable --now docker && sudo usermod -aG docker $USER   # cerrar sesión y volver a entrar
   ```
6. **Traer el código:** `git clone <repositorio público>` y entrar a la carpeta del repositorio.
7. **Crear el `.env`** en la instancia con `bash scripts/crear-env.sh` (claves al azar, `MODO_DEMO=false`). Nunca se copia al repositorio ni se comparte por chat.
8. **Levantar y comprobar** (la primera vez tarda varios minutos: construye las 3 imágenes una por una; no lo hagas con `docker compose up --build`, que las compila en paralelo y puede agotar los 4 GB):
   ```bash
   bash scripts/levantar.sh
   BASE_URL=http://<IP-elastica> bash scripts/humo.sh     # debe terminar en PRUEBA DE HUMO OK
   ```
9. **Si el laboratorio se reinicia:** iniciar el laboratorio, iniciar la instancia. Los contenedores vuelven solos (`restart: unless-stopped`, Docker habilitado al arrancar). Comprobar con `humo.sh` antes de cualquier demostración. La Elastic IP no cambia.
10. **Antes de la defensa:** hacer los pasos 1 a 8 con tiempo y probar la app desde un teléfono contra esa IP.

## Seguridad y límites conocidos

- Ningún secreto va en el repositorio: `.env`, la clave `.pem` y las credenciales de AWS quedan fuera (`.gitignore`).
- La API usa **http**, no https. La app bloquea `http` por defecto y necesita una excepción de seguridad de red solo para ese servidor (va en el diseño de la app).
- Los tokens duran 4 horas y no hay refresh. Quien se da de baja o cambia de rol sigue valiendo hasta que su token venza; la app llama a `/auth/renovar` al abrirse.
- El tope mensual por defecto (30 unidades) es un valor inventado y está fijo en el código (`LIMITE_POR_DEFECTO`); el ADMIN puede cambiarlo por negocio con `PUT /limite/{negocioId}`.
- Los pedidos no usan bloqueo optimista: dos acciones simultáneas sobre el mismo pedido podrían pisarse.
- Las imágenes de los insumos vienen de la API de medios de mastermartini.cl (WordPress). No es una API que Master Martini mantenga para esto y puede cambiar; la app conserva imágenes propias como respaldo.
