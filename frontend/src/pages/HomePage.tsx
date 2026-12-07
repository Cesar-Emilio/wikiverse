import { Link } from 'react-router'
import { useAuth } from '../auth/useAuth'
import type { Role } from '../auth/types'

const INTRO: Record<Role, string> = {
  SUPERADMIN: 'Administras los catálogos de Wikiverse y las cuentas de los usuarios.',
  CURADOR: 'Preparas guías, checklists y páginas destacadas para los juegos que tienes asignados.',
  JUGADOR: 'Busca en las wikis de tus juegos, guarda páginas para leerlas sin conexión y lleva tu progreso.',
}

export function HomePage() {
  const { user } = useAuth()
  if (!user) return null

  return (
    <section className="page">
      <h1>Hola, {user.username}</h1>
      <p className="page__lead">{INTRO[user.role]}</p>

      {user.role === 'SUPERADMIN' ? (
        <div className="empty">
          <h2>Empieza por las cuentas</h2>
          <p>Asigna el rol de curador a quien vaya a preparar guías y desactiva las cuentas que ya no se usen.</p>
          <Link className="button button--primary" to="/admin/usuarios">Gestionar usuarios</Link>
        </div>
      ) : (
        <div className="empty">
          <h2>La búsqueda en wikis llega en la siguiente versión</h2>
          <p>Tu cuenta ya está lista. En cuanto se agreguen los primeros juegos podrás buscar en sus wikis desde aquí.</p>
        </div>
      )}
    </section>
  )
}
