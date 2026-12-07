const BASE_URL = import.meta.env.VITE_API_URL ?? ''
const TOKEN_KEY = 'wikiverse.token'

export class ApiError extends Error {
  readonly status: number
  readonly fields: Record<string, string>

  constructor(status: number, message: string, fields: Record<string, string> = {}) {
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
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

/** Evento que avisa al AuthProvider que el servidor rechazó el token. */
export const SESSION_EXPIRED_EVENT = 'wikiverse:session-expired'

type RequestOptions = {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
}

export async function api<T>(path: string, { method = 'GET', body }: RequestOptions = {}): Promise<T> {
  const token = tokenStore.get()
  const headers: Record<string, string> = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = `Bearer ${token}`

  let response: Response
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, navigator.onLine
      ? 'No se pudo conectar con el servidor. Intenta de nuevo en unos momentos.'
      : 'Estás sin conexión. Vuelve a intentarlo cuando tengas internet.')
  }

  if (response.status === 204) return undefined as T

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
  return data as T
}
