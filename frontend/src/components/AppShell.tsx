import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { ROLE_LABELS } from '../auth/types'
import { Logo } from './Logo'
import { OfflineBanner } from './OfflineBanner'
import { RoleBadge } from './RoleBadge'
import './shell.css'

export function AppShell() {
  const { user, logout } = useAuth()
  if (!user) return null

  return (
    <div className="shell">
      <a className="skip-link" href="#contenido">Saltar al contenido</a>
      <header className="topbar">
        <NavLink to="/" className="topbar__brand" aria-label="Wikiverse, inicio">
          <Logo size={32} />
        </NavLink>
        <nav className="topbar__nav" aria-label="Principal">
          <NavLink to="/" end>Inicio</NavLink>
          {user.role === 'SUPERADMIN' && <NavLink to="/admin/usuarios">Usuarios</NavLink>}
        </nav>
        <div className="topbar__user">
          <span className="topbar__name">{user.username}</span>
          <RoleBadge role={user.role} />
          <button type="button" className="button button--quiet" onClick={logout}
            aria-label={`Cerrar sesión de ${user.username} (${ROLE_LABELS[user.role]})`}>
            Cerrar sesión
          </button>
        </div>
      </header>
      <OfflineBanner />
      <main id="contenido" className="shell__main">
        <Outlet />
      </main>
    </div>
  )
}
