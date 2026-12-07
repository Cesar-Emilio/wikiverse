# Wikiverse: frontend

Sitio estático en HTML, CSS y JavaScript (módulos ES), sin frameworks ni paso de compilación. Es una PWA: se puede instalar y avisa cuando no hay conexión.

## Estructura

```
frontend/
├── index.html            Inicio (según el rol)
├── 404.html
├── Dockerfile            Imagen nginx para el despliegue (configuración en docker/nginx.conf)
├── manifest.webmanifest  Datos para instalar la PWA
├── sw.js                 Service worker: caché de la app y modo sin conexión
├── pages/                Una página por pantalla, agrupadas por área
│   ├── auth/             login, registro
│   ├── lectura/          buscar, lector, guardadas, historial
│   ├── juegos/           juegos, juego, guia, checklist
│   ├── foro/             foro
│   ├── curaduria/        curaduria, editor-guia, editor-checklist
│   ├── moderacion/       moderacion (suspensiones del foro)
│   └── admin/            juegos, wikis, catalogos, usuarios
├── js/
│   ├── core/             config, api (cliente con JWT), session (roles), dom, forms, ui, dialog
│   ├── shell/            app (aviso sin conexión y service worker), shell (barra superior), menu
│   ├── features/         offline-pages (guardadas en IndexedDB), history, follow, editor, moderation
│   └── pages/            Script de cada página, en las mismas áreas que pages/
├── css/                  Estilos base y por sección
└── assets/               Íconos, tipografías y capturas de la PWA
```

Todas las rutas son relativas, así que la app funciona en cualquier ruta del dominio: `/` en local, `/wikiverse/` y `/wikiverse-test/` detrás del proxy.

- Cada página declara su raíz con `<base href>` (`./` en `index.html`, `../../` en `pages/<área>/`). Los enlaces se escriben sin `/` inicial: `pages/foro/foro.html`.
- Los `import` son relativos al propio módulo: `../core/api.js`.
- La API se llama en `<raíz de la app>/api/...`.
- Para comparar la página actual se usa `appPath()` de `js/core/dom.js`, no `location.pathname`.

## Pantallas

| Rol | Páginas |
|---|---|
| Todos | `auth/login`, `auth/registro`, `index` (inicio según el rol), `foro/foro` |
| SuperAdmin | `admin/juegos`, `admin/wikis`, `admin/catalogos` (plataformas y géneros), `admin/usuarios` |
| Jugador, Curador y Moderador | `lectura/*` y `juegos/*` |
| Curador | `curaduria/*` |
| Moderador y SuperAdmin | `moderacion/moderacion`; en el foro pueden borrar cualquier tema o mensaje y suspender a su autor |

Las páginas guardadas se descargan en IndexedDB, con sus imágenes en la caché del service worker, y el lector las muestra cuando no hay conexión. Al cerrar sesión se borran del dispositivo.

## Desarrollo local

1. Levanta el backend en `http://localhost:8080`.
2. Sirve esta carpeta como raíz del sitio, por ejemplo con la extensión Live Server de VS Code (puerto 5500) o con:

   ```
   npx http-server frontend -p 5500 -c-1
   ```

3. Abre `http://localhost:5500/pages/auth/login.html`.

En desarrollo, `js/core/config.js` envía las llamadas a `http://localhost:8080`. En producción el proxy inverso publica el frontend y su API bajo la misma ruta (ver `infra/README.md`).

Cuando cambies archivos del frontend, sube `CACHE_VERSION` en `sw.js` para que los dispositivos tomen la versión nueva.
