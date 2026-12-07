// En producción el proxy inverso sirve el frontend y /api en el mismo dominio,
// así que las llamadas van a rutas relativas. En desarrollo local (por ejemplo,
// Live Server en el puerto 5500) el backend corre aparte en el puerto 8080.
const LOCAL_HOSTS = ['localhost', '127.0.0.1']
const isLocalDev = LOCAL_HOSTS.includes(location.hostname) && !['', '80', '443'].includes(location.port)

export const API_URL = isLocalDev ? 'http://localhost:8080' : ''
