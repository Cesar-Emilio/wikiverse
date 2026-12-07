# Wikiverse: frontend

Sitio estático en HTML, CSS y JavaScript (módulos ES), sin frameworks ni paso de compilación. Es una PWA: se puede instalar y avisa cuando no hay conexión.

## Estructura

```
frontend/
├── *.html              Una página por pantalla
├── css/                Estilos base y por sección
├── js/
│   ├── config.js       URL del backend según el entorno
│   ├── api.js          Cliente de la API con el token JWT
│   ├── session.js      Sesión, roles y protección de páginas
│   ├── app.js          Aviso sin conexión y registro del service worker
│   ├── dialog.js       Ventanas modales de formulario y confirmación
│   ├── offline-pages.js  Copias de las páginas guardadas en IndexedDB
│   └── pages/          Lógica de cada página
├── assets/             Íconos y tipografías locales
├── manifest.webmanifest
└── sw.js               Service worker (caché de la app para modo sin conexión)
```

## Pantallas

| Rol | Páginas |
|---|---|
| Todos | `login`, `registro`, `index` (inicio según el rol) |
| SuperAdmin | `admin-juegos`, `admin-wikis`, `admin-catalogos` (plataformas y géneros), `usuarios` |
| Jugador y Curador | `buscar`, `lector`, `juegos`, `juego`, `guardadas`, `guia`, `checklist` |
| Curador | `curaduria`, `editor-guia`, `editor-checklist` |

Las páginas guardadas se descargan en IndexedDB y el lector las muestra cuando no hay conexión. Al cerrar sesión se borran del dispositivo.

## Desarrollo local

1. Levanta el backend en `http://localhost:8080`.
2. Sirve esta carpeta como raíz del sitio, por ejemplo con la extensión Live Server de VS Code (puerto 5500) o con:

   ```
   npx http-server frontend -p 5500 -c-1
   ```

3. Abre `http://localhost:5500/login.html`.

En desarrollo, `js/config.js` envía las llamadas a `http://localhost:8080`. En producción el proxy inverso sirve el frontend y `/api` en el mismo dominio.

Cuando cambies archivos del frontend, sube `CACHE_VERSION` en `sw.js` para que los dispositivos tomen la versión nueva.
