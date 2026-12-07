export type Role = 'SUPERADMIN' | 'CURADOR' | 'JUGADOR'

export type User = {
  id: number
  username: string
  email: string
  role: Role
  active: boolean
  createdAt: string
}

export type AuthResponse = {
  token: string
  expiresAt: string
  user: User
}

export const ROLE_LABELS: Record<Role, string> = {
  SUPERADMIN: 'SuperAdmin',
  CURADOR: 'Curador',
  JUGADOR: 'Jugador',
}
