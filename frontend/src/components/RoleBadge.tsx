import { ROLE_LABELS, type Role } from '../auth/types'

/** Cada rol usa un color de "rareza" para distinguirse de un vistazo. */
export function RoleBadge({ role }: { role: Role }) {
  return <span className={`role-badge role-badge--${role.toLowerCase()}`}>{ROLE_LABELS[role]}</span>
}
