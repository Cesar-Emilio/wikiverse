// Service worker de Wikiverse.
// Cambia CACHE_VERSION cada vez que se modifiquen archivos del frontend para que
// los dispositivos descarguen la versión nueva.
const CACHE_VERSION = 'v10'
const CACHE_NAME = `wikiverse-${CACHE_VERSION}`

const PAGES = [
  'index', 'login', 'registro', 'usuarios', '404',
  'admin-juegos', 'admin-wikis', 'admin-catalogos',
  'buscar', 'lector', 'juegos', 'juego', 'guardadas', 'guia', 'checklist',
  'curaduria', 'editor-guia', 'editor-checklist', 'historial', 'foro',
]

const SCRIPTS = [
  'config', 'api', 'session', 'dom', 'forms', 'app', 'shell', 'menu', 'history', 'ui', 'dialog', 'follow', 'editor', 'offline-pages',
]

// Archivos que se guardan al instalar la app para que abra sin conexión
const APP_SHELL = [
  '/',
  ...PAGES.map((page) => `/${page}.html`),
  '/manifest.webmanifest',
  '/favicon.ico',
  '/css/base.css',
  '/css/auth.css',
  '/css/shell.css',
  '/css/admin.css',
  '/css/app.css',
  ...SCRIPTS.map((script) => `/js/${script}.js`),
  ...PAGES.filter((page) => page !== '404').map((page) => `/js/pages/${page === 'index' ? 'inicio' : page}.js`),
  '/assets/icons/logo.svg',
  '/assets/icons/offline.svg',
  '/assets/icons/pwa-192x192.png',
  '/assets/icons/apple-touch-icon-180x180.png',
  '/assets/fonts/atkinson-hyperlegible-latin-400-normal.woff2',
  '/assets/fonts/atkinson-hyperlegible-latin-700-normal.woff2',
  '/assets/fonts/chakra-petch-latin-500-normal.woff2',
  '/assets/fonts/chakra-petch-latin-600-normal.woff2',
  '/assets/fonts/chakra-petch-latin-700-normal.woff2',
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
        .filter((key) => key.startsWith('wikiverse-') && key !== CACHE_NAME)
        .map((key) => caches.delete(key))))
      .then(() => self.clients.claim()),
  )
})

self.addEventListener('fetch', (event) => {
  const { request } = event
  if (request.method !== 'GET') return

  const url = new URL(request.url)
  // La API siempre va a la red: los datos no se sirven desde la caché
  if (url.origin !== self.location.origin || url.pathname.startsWith('/api/')) return

  if (request.mode === 'navigate') {
    event.respondWith(networkFirst(request))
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
      ?? (await cache.match('/index.html'))
  }
}

/** Estilos, scripts, íconos y fuentes: respuesta inmediata desde caché y se actualiza en segundo plano. */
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
