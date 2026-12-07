// En producción el proxy inverso publica el frontend en una ruta (por ejemplo /wikiverse/) y la API
// debajo de ella (/wikiverse/api/), así que las llamadas van a la raíz de la app. En desarrollo local (por ejemplo,
// Live Server en el puerto 5500) el backend corre aparte en el puerto 8080.
const LOCAL_HOSTS = ['localhost', '127.0.0.1']
const isLocalDev = LOCAL_HOSTS.includes(location.hostname) && !['', '80', '443'].includes(location.port)

// Raíz de la app sin la diagonal final: este archivo está en js/core/
const APP_ROOT = new URL('../../', import.meta.url).href.replace(/\/$/, '')

export const API_URL = isLocalDev ? 'http://localhost:8080' : APP_ROOT
