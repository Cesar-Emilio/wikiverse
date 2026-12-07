/**
 * Copias de las páginas guardadas en IndexedDB para leerlas sin conexión.
 * La lista de guardadas vive en el servidor; aquí solo está el contenido ya limpio.
 * Sus imágenes se descargan aparte en la Cache Storage que consulta el service worker.
 */
const DB_NAME = 'wikiverse'
const STORE = 'pages'
const IMAGE_CACHE = 'wikiverse-saved-images' // el mismo nombre que en sw.js

let dbPromise = null

function openDb() {
  dbPromise ??= new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, 1)
    request.onupgradeneeded = () => {
      request.result.createObjectStore(STORE, { keyPath: 'key' })
    }
    request.onsuccess = () => resolve(request.result)
    request.onerror = () => reject(request.error)
  })
  return dbPromise
}

async function run(mode, action) {
  const db = await openDb()
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE, mode)
    const request = action(tx.objectStore(STORE))
    tx.oncomplete = () => resolve(request?.result)
    tx.onerror = () => reject(tx.error)
  })
}

export const pageKey = (sourceId, title) => `${sourceId}|${title}`

/** Direcciones de las imágenes de una página (las del contenido y la principal). */
function imageUrls(page) {
  const doc = new DOMParser().parseFromString(page.html ?? '', 'text/html')
  const urls = [...doc.images].map((img) => img.getAttribute('src'))
  if (page.imageUrl) urls.push(page.imageUrl)
  return [...new Set(urls.filter((url) => url?.startsWith('https://')))]
}

/** Descarga las imágenes de la página; las que no permiten CORS se quedan como solo en línea. */
async function cacheImages(page) {
  if (!('caches' in window)) return
  const cache = await caches.open(IMAGE_CACHE)
  await Promise.all(imageUrls(page).map(async (url) => {
    if (await cache.match(url, { ignoreVary: true })) return
    try {
      // Segundo intento sin la caché HTTP: la copia que dejó un <img> normal puede no servir para CORS
      const options = { mode: 'cors', credentials: 'omit', referrerPolicy: 'no-referrer' }
      const response = await fetch(url, options).catch(() => fetch(url, { ...options, cache: 'reload' }))
      if (response.ok) await cache.put(url, response)
    } catch {
      // sin CORS o sin conexión: la página se lee igual, sin esa imagen
    }
  }))
}

async function uncacheImages(page) {
  if (!page || !('caches' in window)) return
  const others = (await listPages()).filter((other) => other.key !== page.key)
  const stillUsed = new Set(others.flatMap(imageUrls))
  const cache = await caches.open(IMAGE_CACHE)
  await Promise.all(imageUrls(page).filter((url) => !stillUsed.has(url)).map((url) => cache.delete(url)))
}

export async function storePage(page) {
  const result = await run('readwrite', (store) => store.put({ ...page, key: pageKey(page.sourceId, page.title) }))
  cacheImages(page).catch(() => {})
  return result
}

export function readPage(sourceId, title) {
  return run('readonly', (store) => store.get(pageKey(sourceId, title))).catch(() => undefined)
}

export async function removePage(sourceId, title) {
  const page = await readPage(sourceId, title)
  await run('readwrite', (store) => store.delete(pageKey(sourceId, title))).catch(() => undefined)
  await uncacheImages(page).catch(() => {})
}

export function listPages() {
  return run('readonly', (store) => store.getAll()).catch(() => [])
}

/** Quita la sesión anterior: al cerrar sesión no deben quedar páginas de otro usuario. */
export async function clearPages() {
  await run('readwrite', (store) => store.clear()).catch(() => undefined)
  if ('caches' in window) await caches.delete(IMAGE_CACHE).catch(() => {})
}
