import { $, h } from './dom.js'
import { logout, ROLE_LABELS } from './session.js'

const NAV = [
  { href: '/', label: 'Inicio', match: ['/', '/index.html'] },
  { href: '/usuarios.html', label: 'Usuarios', match: ['/usuarios.html'], roles: ['SUPERADMIN'] },
]

export function roleBadge(role) {
  return h('span', { class: `role-badge role-badge--${role.toLowerCase()}` }, ROLE_LABELS[role])
}

/** Dibuja la barra superior con la navegación que corresponde al rol del usuario. */
export function renderTopbar(user) {
  const links = NAV
    .filter((item) => !item.roles || item.roles.includes(user.role))
    .map((item) => h('a', {
      href: item.href,
      'aria-current': item.match.includes(location.pathname) ? 'page' : null,
    }, item.label))

  $('[data-topbar]').replaceChildren(
    h('a', { href: '/', class: 'topbar__brand', 'aria-label': 'Wikiverse, inicio' },
      h('span', { class: 'logo' },
        h('img', { src: '/assets/icons/logo.svg', alt: '', width: 32, height: 32 }),
        h('span', { class: 'logo__name' }, 'Wikiverse'))),
    h('nav', { class: 'topbar__nav', 'aria-label': 'Principal' }, links),
    h('div', { class: 'topbar__user' },
      h('span', { class: 'topbar__name' }, user.username),
      roleBadge(user.role),
      h('button', {
        type: 'button',
        class: 'button button--quiet',
        'aria-label': `Cerrar sesión de ${user.username} (${ROLE_LABELS[user.role]})`,
        onClick: logout,
      }, 'Cerrar sesión')),
  )
}
