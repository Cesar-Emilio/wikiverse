import { api, ApiError, SESSION_EXPIRED_EVENT, tokenStore } from '/js/core/api.js'
import { clearPages } from '/js/features/offline-pages.js'

const USER_KEY = 'wikiverse.user'
const EXPIRES_KEY = 'wikiverse.expiresAt'

export const ROLE_LABELS = {
  SUPERADMIN: 'SuperAdmin',
  CURADOR: 'Curador',
  MODERADOR: 'Moderador',
  JUGADOR: 'Jugador',
}

/** Usuario guardado en el dispositivo; permite abrir la app aunque no haya conexión. */
export function getCachedUser() {
  const expiresAt = localStorage.getItem(EXPIRES_KEY)
  if (!tokenStore.get() || !expiresAt || new Date(expiresAt) <= new Date()) return null
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) ?? 'null')
  } catch {
    return null
  }
}

function saveSession({ token, expiresAt, user }) {
  tokenStore.set(token)
  localStorage.setItem(EXPIRES_KEY, expiresAt)
  localStorage.setItem(USER_KEY, JSON.stringify(user))
}

function clearSession() {
  tokenStore.clear()
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(EXPIRES_KEY)
}

export async function login(email, password) {
  saveSession(await api('/api/auth/login', { method: 'POST', body: { email, password } }))
}

export async function register(data) {
  saveSession(await api('/api/auth/register', { method: 'POST', body: data }))
}

export function logout() {
  clearSession()
  // Las páginas guardadas para leer sin conexión pertenecen a esta cuenta
  clearPages().finally(() => location.replace('/pages/auth/login.html'))
}

window.addEventListener(SESSION_EXPIRED_EVENT, logout)

/** Solo acepta rutas internas para evitar redirecciones a otros sitios. */
export function safeRedirectTarget(value) {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') ? value : '/'
}

function reveal() {
  document.body.removeAttribute('data-guard')
}

/**
 * Protege una página: sin sesión manda al login y con un rol no permitido regresa al inicio.
 * Después confirma con el servidor que la sesión sigue vigente.
 */
export function requireUser(roles = null) {
  const user = getCachedUser()
  if (!user) {
    clearSession()
    const from = encodeURIComponent(location.pathname)
    location.replace(`/pages/auth/login.html?from=${from}`)
    return null
  }
  if (roles && !roles.includes(user.role)) {
    location.replace('/')
    return null
  }
  reveal()

  api('/api/auth/me')
    .then((fresh) => {
      localStorage.setItem(USER_KEY, JSON.stringify(fresh))
      if (roles && !roles.includes(fresh.role)) location.replace('/')
    })
    .catch((error) => {
      // Sin conexión se conserva la sesión; si el servidor la rechaza, se cierra
      if (error instanceof ApiError && !error.isNetworkError) logout()
    })

  return user
}

/** Login y registro: si ya hay sesión, no tiene caso mostrarlos. */
export function guestOnly() {
  if (getCachedUser()) {
    location.replace('/')
    return false
  }
  reveal()
  return true
}
