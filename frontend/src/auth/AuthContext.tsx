import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, ApiError, SESSION_EXPIRED_EVENT, tokenStore } from '../lib/api'
import type { AuthResponse, User } from './types'
import { AuthContext, type RegisterData } from './useAuth'

const USER_KEY = 'wikiverse.user'
const EXPIRES_KEY = 'wikiverse.expiresAt'

function readCachedUser(): User | null {
  const expiresAt = localStorage.getItem(EXPIRES_KEY)
  if (!tokenStore.get() || !expiresAt || new Date(expiresAt) <= new Date()) return null
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) ?? 'null') as User | null
  } catch {
    return null
  }
}

function clearSession() {
  tokenStore.clear()
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(EXPIRES_KEY)
}

export function AuthProvider({ children }: { children: ReactNode }) {
  // Se usa el usuario guardado para que la app abra aunque no haya conexión
  const [user, setUser] = useState<User | null>(readCachedUser)
  const [ready, setReady] = useState(() => user === null)

  const logout = useCallback(() => {
    clearSession()
    setUser(null)
  }, [])

  const saveSession = useCallback((response: AuthResponse) => {
    tokenStore.set(response.token)
    localStorage.setItem(USER_KEY, JSON.stringify(response.user))
    localStorage.setItem(EXPIRES_KEY, response.expiresAt)
    setUser(response.user)
  }, [])

  // Al abrir la app se confirma con el servidor que la sesión guardada sigue vigente
  useEffect(() => {
    if (!readCachedUser()) {
      clearSession()
      return
    }
    api<User>('/api/auth/me')
      .then((fresh) => {
        localStorage.setItem(USER_KEY, JSON.stringify(fresh))
        setUser(fresh)
      })
      .catch((error: unknown) => {
        // Sin conexión se conserva la sesión; si el servidor la rechaza, se cierra
        if (error instanceof ApiError && !error.isNetworkError) logout()
      })
      .finally(() => setReady(true))
  }, [logout])

  useEffect(() => {
    window.addEventListener(SESSION_EXPIRED_EVENT, logout)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, logout)
  }, [logout])

  const login = useCallback(async (email: string, password: string) => {
    saveSession(await api<AuthResponse>('/api/auth/login', { method: 'POST', body: { email, password } }))
  }, [saveSession])

  const register = useCallback(async (data: RegisterData) => {
    saveSession(await api<AuthResponse>('/api/auth/register', { method: 'POST', body: data }))
  }, [saveSession])

  const value = useMemo(() => ({ user, ready, login, register, logout }), [user, ready, login, register, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
