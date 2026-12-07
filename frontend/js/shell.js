import { $, h } from './dom.js'
import { logout, ROLE_LABELS } from './session.js'

const READERS = ['JUGADOR', 'CURADOR']

const NAV = [
  { href: '/', label: 'Inicio', match: ['/', '/index.html'] },
  { href: '/buscar.html', label: 'Buscar', match: ['/buscar.html', '/lector.html'], roles: READERS },
  {
    href: '/juegos.html', label: 'Juegos', match: ['/juegos.html', '/juego.html', '/guia.html', '/checklist.html'], roles: READERS,
  },
  { href: '/guardadas.html', label: 'Guardadas', match: ['/guardadas.html'], roles: READERS },
  {
    href: '/curaduria.html', label: 'Curaduría', match: ['/curaduria.html', '/editor-guia.html', '/editor-checklist.html'], roles: ['CURADOR'],
  },
  { href: '/admin-juegos.html', label: 'Juegos', match: ['/admin-juegos.html'], roles: ['SUPERADMIN'] },
  { href: '/admin-wikis.html', label: 'Wikis', match: ['/admin-wikis.html'], roles: ['SUPERADMIN'] },
  { href: '/admin-catalogos.html', label: 'Plataformas y géneros', match: ['/admin-catalogos.html'], roles: ['SUPERADMIN'] },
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
