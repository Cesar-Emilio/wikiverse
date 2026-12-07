import { API_URL } from '/js/core/config.js'

const TOKEN_KEY = 'wikiverse.token'

/** Evento que avisa que el servidor rechazó el token de la sesión. */
export const SESSION_EXPIRED_EVENT = 'wikiverse:session-expired'

export class ApiError extends Error {
  constructor(status, message, fields = {}) {
    super(message)
    this.status = status
    this.fields = fields
  }

  get isNetworkError() {
    return this.status === 0
  }
}

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

/**
 * Llama a la API del backend con el token de la sesión y convierte los errores
 * en ApiError con el mensaje y los campos inválidos que devuelve el servidor.
 */
export async function api(path, { method = 'GET', body } = {}) {
  const token = tokenStore.get()
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, navigator.onLine
      ? 'No se pudo conectar con el servidor. Intenta de nuevo en unos momentos.'
      : 'Estás sin conexión. Vuelve a intentarlo cuando tengas internet.')
  }

  if (response.status === 204) return undefined

  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401 && token) {
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
    }
    throw new ApiError(
      response.status,
      data?.message ?? 'La solicitud no se pudo completar.',
      data?.fields ?? {},
    )
  }
  return data
}
