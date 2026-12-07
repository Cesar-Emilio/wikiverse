# Wikiverse

Hub de wikis de videojuegos: un solo buscador para consultar las wikis de distintos juegos (Fandom, wiki.gg y wikis independientes basadas en MediaWiki), con lectura limpia sin anuncios, guías curadas, checklists de coleccionables y lectura sin conexión.

## Problema

Las wikis de videojuegos están dispersas entre varias plataformas, muchas comunidades migraron y dejaron versiones abandonadas, y las páginas suelen ser lentas y estar llenas de anuncios, sobre todo en el celular. Wikiverse concentra las fuentes oficiales de cada juego en un solo lugar y permite consultarlas incluso sin conexión mientras se juega.

## Roles

| Rol | Funciones |
|---|---|
| SuperAdmin | CRUD de catálogos: juegos, wikis/fuentes, plataformas, géneros y tipos de contenido; gestión de usuarios |
| Curador | Páginas destacadas, guías que agrupan varias páginas y checklists de coleccionables de los juegos asignados |
| Jugador | Búsqueda en varias wikis, páginas guardadas para leer sin conexión, seguimiento de juegos y progreso en checklists |

## Stack

- **Frontend:** HTML, CSS y JavaScript sin frameworks (PWA)
- **Backend:** Spring Boot
- **Base de datos:** MySQL
- **Infraestructura:** Docker, Jenkins, AWS EC2, proxy inverso con HTTPS (Certbot + DuckDNS)

## Estructura

```
wikiverse/
├── backend/    API REST en Spring Boot
└── frontend/   PWA en HTML, CSS y JavaScript
```

## Flujo de ramas

```
main (subida inicial) → develop → [PR] → test → [PR] → prod
```

## Atribución

El contenido de las wikis consultadas pertenece a sus respectivas comunidades y se muestra bajo su licencia (generalmente CC BY-SA), con enlace a la página original.
