// Service worker de Wikiverse.
// Cambia CACHE_VERSION cada vez que se modifiquen archivos del frontend para que
// los dispositivos descarguen la versión nueva.
const CACHE_VERSION = 'v14'
const CACHE_NAME = `wikiverse-${CACHE_VERSION}`
// Imágenes de otros sitios (portadas, imágenes de las wikis). No dependen de la versión de la app.
const IMAGE_CACHE = 'wikiverse-images'
const MAX_IMAGES = 300
// Imágenes de las páginas guardadas: las llena offline-pages.js y solo se vacía al quitar la página.
const SAVED_IMAGE_CACHE = 'wikiverse-saved-images'
const KEEP = [CACHE_NAME, IMAGE_CACHE, SAVED_IMAGE_CACHE]

// Páginas por área: pages/<área>/<página>.html con su script en js/pages/<área>/<página>.js
const AREAS = {
  auth: ['login', 'registro'],
  lectura: ['buscar', 'lector', 'guardadas', 'historial'],
  juegos: ['juegos', 'juego', 'guia', 'checklist'],
  foro: ['foro'],
  curaduria: ['curaduria', 'editor-guia', 'editor-checklist'],
  admin: ['juegos', 'wikis', 'catalogos', 'usuarios'],
  moderacion: ['moderacion'],
}
const PAGES = Object.entries(AREAS).flatMap(([area, pages]) => pages.map((page) => `${area}/${page}`))

// Módulos compartidos: js/<carpeta>/<módulo>.js
const MODULES = {
  core: ['config', 'api', 'session', 'dom', 'forms', 'ui', 'dialog'],
  shell: ['shell', 'menu', 'app'],
  features: ['offline-pages', 'history', 'follow', 'editor', 'moderation'],
}

// Raíz de la app: / en local, /wikiverse/ o /wikiverse-test/ detrás del proxy. Las rutas de abajo
// son relativas a este archivo, así que funcionan en cualquiera.
const ROOT = new URL('./', self.location).pathname

// Archivos que se guardan al instalar la app para que abra sin conexión
const APP_SHELL = [
  './',
  'index.html',
  '404.html',
  ...PAGES.map((page) => `pages/${page}.html`),
  'manifest.webmanifest',
  'favicon.ico',
  'css/base.css',
  'css/auth.css',
  'css/shell.css',
  'css/admin.css',
  'css/app.css',
  ...Object.entries(MODULES).flatMap(([folder, names]) => names.map((name) => `js/${folder}/${name}.js`)),
  'js/pages/inicio.js',
  ...PAGES.map((page) => `js/pages/${page}.js`),
  'assets/icons/logo.svg',
  'assets/icons/offline.svg',
  'assets/icons/pwa-192x192.png',
  'assets/icons/apple-touch-icon-180x180.png',
  'assets/fonts/atkinson-hyperlegible-latin-400-normal.woff2',
  'assets/fonts/atkinson-hyperlegible-latin-700-normal.woff2',
  'assets/fonts/chakra-petch-latin-500-normal.woff2',
  'assets/fonts/chakra-petch-latin-600-normal.woff2',
  'assets/fonts/chakra-petch-latin-700-normal.woff2',
]

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(APP_SHELL))
      .then(() => self.skipWaiting()),
  )
})

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys
        .filter((key) => key.startsWith('wikiverse-') && !KEEP.includes(key))
        .map((key) => caches.delete(key))))
      .then(() => self.clients.claim()),
  )
})

/*
 * Estrategias:
 *  - Páginas HTML ............ network first (contenido al día; sin red, la copia guardada).
 *  - Fuentes e íconos ........ cache first (no cambian entre versiones de la app).
 *  - Estilos y scripts ....... stale-while-revalidate (abre al instante y se actualiza detrás).
 *  - Imágenes de otros sitios  cache first en su propia caché (portadas y páginas guardadas sin conexión).
 *  - api/ .................... solo red: son datos por usuario y deben estar al día.
 */
self.addEventListener('fetch', (event) => {
  const { request } = event
  if (request.method !== 'GET') return

  const url = new URL(request.url)
  if (url.origin !== self.location.origin) {
    if (request.destination === 'image' && url.protocol === 'https:') event.respondWith(remoteImage(event, request))
    return
  }
  if (url.pathname.startsWith(`${ROOT}api/`)) return

  if (request.mode === 'navigate') {
    event.respondWith(networkFirst(request))
  } else if (url.pathname.startsWith(`${ROOT}assets/`)) {
    event.respondWith(cacheFirst(request))
  } else {
    event.respondWith(staleWhileRevalidate(event, request))
  }
})

/** Páginas: se intenta la red y, sin conexión, se usa la copia guardada. */
async function networkFirst(request) {
  const cache = await caches.open(CACHE_NAME)
  try {
    const response = await fetch(request)
    if (response.ok) cache.put(request, response.clone())
    return response
  } catch {
    return (await cache.match(request, { ignoreSearch: true }))
      ?? (await cache.match('index.html'))
  }
}

/** Fuentes e íconos: si ya están guardados no se vuelven a pedir. */
async function cacheFirst(request) {
  const cache = await caches.open(CACHE_NAME)
  const cached = await cache.match(request)
  if (cached) return cached
  const response = await fetch(request)
  if (response.ok) cache.put(request, response.clone())
  return response
}

/** Estilos y scripts: respuesta inmediata desde caché y se actualiza en segundo plano. */
async function staleWhileRevalidate(event, request) {
  const cache = await caches.open(CACHE_NAME)
  const cached = await cache.match(request)
  const update = fetch(request)
    .then((response) => {
      if (response.ok) cache.put(request, response.clone())
      return response
    })
    .catch(() => cached)
  if (cached) {
    event.waitUntil(update)
    return cached
  }
  return update
}

/**
 * Portadas e imágenes de las wikis. Se piden con CORS (Fandom, wiki.gg y Steam lo permiten) para
 * guardar una respuesta normal; las de sitios sin CORS se muestran pero no se guardan, porque las
 * respuestas opacas ocupan mucho de la cuota del navegador.
 */
async function remoteImage(event, request) {
  const options = { ignoreVary: true }
  const cached = (await caches.match(request.url, { ...options, cacheName: SAVED_IMAGE_CACHE }))
    ?? (await caches.match(request.url, { ...options, cacheName: IMAGE_CACHE }))
  if (cached) return cached
  try {
    const response = await fetchCors(request.url)
    if (response.ok) {
      const copy = response.clone()
      event.waitUntil(caches.open(IMAGE_CACHE).then(async (cache) => {
        await cache.put(request.url, copy)
        await trim(cache, MAX_IMAGES)
      }))
    }
    return response
  } catch {
    return fetch(request).catch(() => Response.error())
  }
}

/**
 * Pide una imagen con CORS. Si falla se intenta una vez más sin la caché HTTP: el navegador pudo
 * haberla guardado antes desde un <img> normal y esa copia no siempre sirve para una petición CORS.
 */
function fetchCors(url) {
  const options = { mode: 'cors', credentials: 'omit', referrerPolicy: 'no-referrer' }
  return fetch(url, options).catch(() => fetch(url, { ...options, cache: 'reload' }))
}

/** Borra las imágenes más antiguas cuando la caché pasa del límite. */
async function trim(cache, max) {
  const keys = await cache.keys()
  await Promise.all(keys.slice(0, Math.max(0, keys.length - max)).map((key) => cache.delete(key)))
}
