import { useEffect, useState } from 'react'
import { useAuth } from '../auth/useAuth'
import { ROLE_LABELS, type Role, type User } from '../auth/types'
import { RoleBadge } from '../components/RoleBadge'
import { api, ApiError } from '../lib/api'
import './admin.css'

const ROLES: Role[] = ['SUPERADMIN', 'CURADOR', 'JUGADOR']
const dateFormat = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium' })

export function AdminUsersPage() {
  const { user: me } = useAuth()
  const [users, setUsers] = useState<User[] | null>(null)
  const [error, setError] = useState('')
  const [savingId, setSavingId] = useState<number | null>(null)
  const [notice, setNotice] = useState('')

  useEffect(() => {
    api<User[]>('/api/admin/users')
      .then(setUsers)
      .catch((e: unknown) => setError(e instanceof ApiError ? e.message : 'No se pudieron cargar los usuarios.'))
  }, [])

  async function save(target: User, changes: Partial<Pick<User, 'role' | 'active'>>) {
    setSavingId(target.id)
    setError('')
    setNotice('')
    try {
      const updated = await api<User>(`/api/admin/users/${target.id}`, {
        method: 'PATCH',
        body: { role: changes.role ?? target.role, active: changes.active ?? target.active },
      })
      setUsers((list) => list?.map((u) => (u.id === updated.id ? updated : u)) ?? null)
      setNotice(`Cambios guardados para ${updated.username}.`)
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'No se pudieron guardar los cambios.')
    } finally {
      setSavingId(null)
    }
  }

  return (
    <section className="page">
      <h1>Usuarios</h1>
      <p className="page__lead">Asigna roles y desactiva las cuentas que ya no deban entrar.</p>

      {error && <p className="alert" role="alert">{error}</p>}
      <p className="notice" role="status" aria-live="polite">{notice}</p>

      {users === null && !error && <p className="muted">Cargando usuarios…</p>}

      {users && (
        <div className="table-wrap">
          <table className="users-table">
            <thead>
              <tr>
                <th scope="col">Usuario</th>
                <th scope="col">Rol</th>
                <th scope="col">Estado</th>
                <th scope="col">Alta</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => {
                const isMe = u.id === me?.id
                const busy = savingId === u.id
                return (
                  <tr key={u.id} className={u.active ? undefined : 'is-inactive'}>
                    <td>
                      <span className="users-table__name">{u.username}{isMe && <span className="you">tú</span>}</span>
                      <span className="users-table__email">{u.email}</span>
                    </td>
                    <td>
                      {isMe ? (
                        <RoleBadge role={u.role} />
                      ) : (
                        <select aria-label={`Rol de ${u.username}`} value={u.role} disabled={busy}
                          onChange={(e) => save(u, { role: e.target.value as Role })}>
                          {ROLES.map((role) => <option key={role} value={role}>{ROLE_LABELS[role]}</option>)}
                        </select>
                      )}
                    </td>
                    <td>
                      {isMe ? (
                        <span className="status status--on">Activa</span>
                      ) : (
                        <button type="button" role="switch" aria-checked={u.active} disabled={busy}
                          aria-label={`Cuenta de ${u.username} activa`}
                          className={`toggle ${u.active ? 'toggle--on' : ''}`}
                          onClick={() => save(u, { active: !u.active })}>
                          <span className="toggle__knob" aria-hidden="true" />
                          <span>{u.active ? 'Activa' : 'Desactivada'}</span>
                        </button>
                      )}
                    </td>
                    <td>{dateFormat.format(new Date(u.createdAt))}</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
