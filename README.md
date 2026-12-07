# Wikiverse

Hub de wikis de videojuegos: un solo buscador para consultar las wikis de distintos juegos (Fandom, wiki.gg y wikis independientes basadas en MediaWiki), con lectura limpia sin anuncios, guías curadas, checklists de coleccionables y lectura sin conexión.

## Problema

Las wikis de videojuegos están dispersas entre varias plataformas, muchas comunidades migraron y dejaron versiones abandonadas, y las páginas suelen ser lentas y estar llenas de anuncios, sobre todo en el celular. Wikiverse concentra las fuentes oficiales de cada juego en un solo lugar y permite consultarlas incluso sin conexión mientras se juega.

## Roles

| Rol | Funciones |
|---|---|
| SuperAdmin | CRUD de catálogos: juegos, wikis (fuentes), plataformas y géneros; asignación de curadores; gestión de usuarios |
| Curador | Páginas destacadas, guías que agrupan varias páginas y checklists de coleccionables de los juegos asignados |
| Moderador | Lo mismo que un jugador y, además, modera el foro: borra temas y mensajes, y suspende usuarios (temporal o permanentemente, quitando su contenido si hace falta) |
| Jugador | Búsqueda en varias wikis, páginas guardadas para leer sin conexión, historial, seguimiento de juegos, progreso en checklists y foro |

## Stack

- **Frontend:** HTML, CSS y JavaScript sin frameworks (PWA)
- **Backend:** Spring Boot
- **Base de datos:** MySQL
- **Infraestructura:** Docker, Jenkins, AWS EC2, proxy inverso con HTTPS (Certbot + DuckDNS)

## Estructura

```
wikiverse/
├── backend/                         API REST en Spring Boot
│   └── src/main/java/mx/edu/utez/wikiverse/
│       ├── controller/              Endpoints REST
│       ├── service/                 Reglas de negocio (búsqueda, foro, moderación, autenticación)
│       ├── repository/              Repositorios de Spring Data JPA
│       ├── model/                   Entidades y enums
│       ├── dto/                     Peticiones y respuestas de la API
│       ├── security/                JWT, roles y usuario actual
│       ├── client/                  Cliente de MediaWiki y limpieza del HTML
│       ├── config/                  Propiedades y datos iniciales
│       └── exception/               Errores de la API
├── frontend/                        PWA en HTML, CSS y JavaScript
│   ├── index.html, 404.html, sw.js, manifest.webmanifest
│   ├── pages/<área>/                Páginas: auth, lectura, juegos, foro, curaduria, moderacion, admin
│   ├── js/                          core, shell, features y pages/<área>
│   ├── css/
│   └── assets/
├── infra/                           Despliegue: entorno de la EC2 (nginx, certbot, MySQL) y guía
├── docker-compose.yml               API y frontend en Docker
├── Jenkinsfile                      Pipeline de test y prod
└── .env.example                     Variables de cada ambiente (credencial de Jenkins)
```

## Datos de ejemplo

Con la variable `DEMO_DATA=true`, el backend carga al arrancar (solo si aún no hay juegos) 19 juegos con 28 wikis reales, entre ellos Minecraft, Terraria, Pokémon, Stardew Valley, Hollow Knight y Elden Ring. Cada uno trae su wiki vigente y, cuando existe, la copia de Fandom marcada como sin mantenimiento.

## Despliegue

En una EC2 con Docker y Jenkins, detrás de un proxy inverso con HTTPS:

- Prod: https://cesarzpll.duckdns.org/wikiverse/
- Test: https://cesarzpll.duckdns.org/wikiverse-test/

Los pasos están en [infra/README.md](infra/README.md).

## Flujo de ramas

```
main (subida inicial) → develop → [PR] → test → [PR] → prod
```

## Atribución

El contenido de las wikis consultadas pertenece a sus respectivas comunidades y se muestra bajo su licencia (generalmente CC BY-SA), con enlace a la página original.
