/**
 * Copias de las páginas guardadas en IndexedDB para leerlas sin conexión.
 * La lista de guardadas vive en el servidor; aquí solo está el contenido ya limpio.
 */
const DB_NAME = 'wikiverse'
const STORE = 'pages'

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

export function storePage(page) {
  return run('readwrite', (store) => store.put({ ...page, key: pageKey(page.sourceId, page.title) }))
}

export function readPage(sourceId, title) {
  return run('readonly', (store) => store.get(pageKey(sourceId, title))).catch(() => undefined)
}

export function removePage(sourceId, title) {
  return run('readwrite', (store) => store.delete(pageKey(sourceId, title))).catch(() => undefined)
}

export function listPages() {
  return run('readonly', (store) => store.getAll()).catch(() => [])
}

/** Quita la sesión anterior: al cerrar sesión no deben quedar páginas de otro usuario. */
export function clearPages() {
  return run('readwrite', (store) => store.clear()).catch(() => undefined)
}
