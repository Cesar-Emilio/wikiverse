# Despliegue en AWS

Todo corre en una sola EC2 con IP elástica. El dominio `cesarzpll.duckdns.org` apunta a esa IP y un solo nginx con HTTPS reparte las rutas entre los proyectos.

```
Internet ─443/80─► nginx ──┬──► wikiverse-front-prod:80    /wikiverse/
                           ├──► wikiverse-api-prod:8080    /wikiverse/api/
                           ├──► wikiverse-front-test:80    /wikiverse-test/
                           └──► wikiverse-api-test:8080    /wikiverse-test/api/ ──► mysql:3306
         ─3306──────────────────────────────────────────────────────────────────► mysql
Host: Jenkins :8080 (fuera de Docker)
Redes: proxy-net (nginx, frontends y APIs) · bd-net (APIs y MySQL)
```

- **Grupo de seguridad:** solo 22 (SSH), 8080 (Jenkins), 80, 443 y 3306.
- **Contenedores de los proyectos:** no publican puertos. nginx los alcanza por nombre dentro de `proxy-net`, y solo las APIs llegan a MySQL por `bd-net`.
- **Rutas de nginx:** cada proyecto tiene su archivo en `nginx/proyectos/<proyecto>.conf`. `default.conf` los incluye a todos dentro del mismo servidor HTTPS.
- **MySQL:** un solo contenedor con una base por ambiente: `wikiverse_prod` y `wikiverse_test`.

## Archivos

| Archivo | Qué es |
|---|---|
| `Jenkinsfile` | Pipeline: construye las imágenes, levanta los contenedores y comprueba que la API responda |
| `docker-compose.yml` | Servicios `api` y `front` de Wikiverse, unidos a `proxy-net` |
| `backend/Dockerfile` | Compila con Maven y corre el jar con Java 21 |
| `frontend/Dockerfile` | nginx con los archivos estáticos (`frontend/docker/nginx.conf`) |
| `.env.example` | Variables de cada ambiente: van en Jenkins como credencial |
| `infra/ec2/` | Entorno compartido de la EC2: nginx, certbot y MySQL |
| `infra/ec2/nginx/proyectos/wikiverse.conf` | Rutas de Wikiverse (`/wikiverse/` y `/wikiverse-test/`) |

## 1. Entorno de la EC2 (una sola vez)

En `~/environment`, donde ya están `certbot/` y el compose de nginx:

1. Crea las redes compartidas, si no existen:
   ```bash
   docker network create proxy-net
   docker network create bd-net
   ```
2. Copia `docker-compose.yml`, `nginx/default.conf` y `nginx/proyectos/wikiverse.conf` de `infra/ec2/`.
   - Cada proyecto pone sus `location` en su propio `nginx/proyectos/<proyecto>.conf`, apuntando a sus contenedores por nombre.
3. Copia `infra/ec2/mysql/init/01-wikiverse.sh` a `~/environment/mysql/init/`. Crea la base `wikiverse_prod`, la base `wikiverse_test` y el usuario `wikiverse` la primera vez que arranca MySQL.
   - Si el volumen de MySQL ya tenía datos, el script no corre solo. Córrelo una vez a mano:
     ```bash
     docker exec -i mysql sh < mysql/init/01-wikiverse.sh
     ```
4. Crea `~/environment/.env` a partir de `infra/ec2/.env.example` con las contraseñas de MySQL.
5. Levanta todo:
   ```bash
   docker compose up -d
   ```

Notas:
- nginx arranca aunque Wikiverse todavía no esté desplegado. Mientras tanto responde 502 en esas rutas.
- nginx se recarga cada 6 horas para tomar los certificados que renueve certbot.

## 2. Jenkins

**Credenciales** (*Manage Jenkins → Credentials*), de tipo **Secret file**, a partir de `.env.example`:

| ID | Contenido |
|---|---|
| `wikiverse-env-test` | `DB_NAME=wikiverse_test` y su propio `JWT_SECRET` |
| `wikiverse-env-prod` | `DB_NAME=wikiverse_prod` y su propio `JWT_SECRET` |

En ambas va la misma `DB_PASSWORD` que pusiste en `WIKIVERSE_DB_PASSWORD`, y `CORS_ALLOWED_ORIGINS=https://cesarzpll.duckdns.org`. El token de GitHub va como otra credencial (*Username with password* o *Secret text*).

**Jobs:** dos de tipo *Pipeline* con *Pipeline script from SCM* sobre este repositorio y el `Jenkinsfile` de la raíz:

| Job | Branch specifier |
|---|---|
| `wikiverse-test` | `*/test` |
| `wikiverse-prod` | `*/prod` |

- En ambos activa **GitHub hook trigger for GITScm polling**.
- El `Jenkinsfile` deduce el ambiente de la rama y usa la credencial `wikiverse-env-<rama>`.

**Webhook en GitHub:**
- En *Settings → Webhooks*: `http://100.51.129.147:8080/github-webhook/`, de tipo `application/json`, con el evento *push*.
- Un push o un PR fusionado en `test` o `prod` despliega ese ambiente. Los cambios en `develop` no despliegan nada.

## 3. Flujo

```
main (subida inicial) → develop ──PR──► test ──PR──► prod
```

| Ambiente | URL |
|---|---|
| Test | https://cesarzpll.duckdns.org/wikiverse-test/ |
| Prod | https://cesarzpll.duckdns.org/wikiverse/ |

## Por qué el frontend usa rutas relativas

La app se publica bajo una ruta (`/wikiverse/`, `/wikiverse-test/`) y no en la raíz del dominio. Por eso no tiene rutas absolutas:

- Cada página declara su raíz con `<base href>` (`./` o `../../`). Todos los enlaces y scripts se resuelven desde ahí.
- La API se llama en `<raíz de la app>/api/...`.
- La misma imagen funciona en test, en prod y en local (`http://localhost:5500/`).

La página 404 es la excepción: se muestra en cualquier ruta. El nginx del frontend le pone la raíz correcta con el encabezado `X-Forwarded-Prefix` que envía el proxy.

## Probar las imágenes en local

Con Docker Desktop, usando archivos `.env` de prueba:

```bash
docker network create proxy-net
docker compose -p ec2-local -f infra/ec2/docker-compose.yml --env-file ec2.env up -d mysql
APP_ENV=test docker compose -p wikiverse-test --env-file test.env up -d --build
```
