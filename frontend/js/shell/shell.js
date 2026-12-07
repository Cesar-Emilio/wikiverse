import { $, h } from '/js/core/dom.js'
import { dropdown, icon } from '/js/shell/menu.js'
import { logout, ROLE_LABELS } from '/js/core/session.js'

const READERS = ['JUGADOR', 'CURADOR', 'MODERADOR']
const HOME_PATHS = ['/', '/index.html']

/**
 * Navegación por rol. Un grupo con `items` se muestra como menú desplegable; el grupo se marca
 * como actual cuando la página abierta es una de sus opciones (o está en `match`).
 */
const NAV = [
  {
    label: 'Inicio',
    href: '/',
    roles: READERS,
    match: [...HOME_PATHS, '/pages/lectura/buscar.html', '/pages/lectura/lector.html'],
    items: [
      { href: '/pages/juegos/juegos.html', label: 'Juegos', match: ['/pages/juegos/juegos.html', '/pages/juegos/juego.html', '/pages/juegos/guia.html', '/pages/juegos/checklist.html'] },
      { href: '/pages/lectura/guardadas.html', label: 'Guardadas', match: ['/pages/lectura/guardadas.html'] },
      { href: '/pages/lectura/historial.html', label: 'Historial', match: ['/pages/lectura/historial.html'] },
    ],
  },
  { label: 'Inicio', href: '/', roles: ['SUPERADMIN'], match: HOME_PATHS },
  {
    label: 'Administración',
    roles: ['SUPERADMIN'],
    items: [
      { href: '/pages/admin/juegos.html', label: 'Juegos', match: ['/pages/admin/juegos.html'] },
      { href: '/pages/admin/wikis.html', label: 'Wikis', match: ['/pages/admin/wikis.html'] },
      { href: '/pages/admin/catalogos.html', label: 'Plataformas y géneros', match: ['/pages/admin/catalogos.html'] },
      { href: '/pages/admin/usuarios.html', label: 'Usuarios', match: ['/pages/admin/usuarios.html'] },
      { href: '/pages/moderacion/moderacion.html', label: 'Moderación del foro', match: ['/pages/moderacion/moderacion.html'] },
    ],
  },
  { label: 'Foro', href: '/pages/foro/foro.html', match: ['/pages/foro/foro.html'] },
  {
    label: 'Curaduría', href: '/pages/curaduria/curaduria.html', roles: ['CURADOR'], match: ['/pages/curaduria/curaduria.html', '/pages/curaduria/editor-guia.html', '/pages/curaduria/editor-checklist.html'],
  },
  { label: 'Moderación', href: '/pages/moderacion/moderacion.html', roles: ['MODERADOR'], match: ['/pages/moderacion/moderacion.html'] },
]

export function roleBadge(role) {
  return h('span', { class: `role-badge role-badge--${role.toLowerCase()}` }, ROLE_LABELS[role])
}

const here = (paths = []) => paths.includes(location.pathname)

function navGroup(group) {
  const current = here(group.match) || group.items.some((item) => here(item.match))
  const options = group.items.map((item) => h('a', {
    class: 'dropdown__item', href: item.href, 'aria-current': here(item.match) ? 'page' : null,
  }, item.label))

  // El botón completo es el disparador: el subrayado indica que despliega un menú y crece al pasar
  // el ratón. Con enlace propio (Inicio) el clic lleva a la página; en pantallas táctiles el primer
  // toque abre el menú y el segundo navega.
  const className = `nav-link nav-link--dropdown${current ? ' is-current' : ''}`
  const trigger = group.href
    ? h('a', { class: className, href: group.href, 'aria-current': here(HOME_PATHS) && group.href === '/' ? 'page' : null }, group.label)
    : h('button', { type: 'button', class: className }, group.label)
  return dropdown({ trigger, items: options, label: group.label, className: 'dropdown--nav dropdown--hover' })
}

function navLink(item) {
  return h('a', { class: 'nav-link', href: item.href, 'aria-current': here(item.match) ? 'page' : null }, item.label)
}

/** Buscador global: lleva a la página de resultados con lo que se escribió. */
function searchBox() {
  const query = location.pathname === '/pages/lectura/buscar.html' ? new URLSearchParams(location.search).get('q') ?? '' : ''
  const input = h('input', {
    class: 'topbar__search-input',
    id: 'buscar-global',
    name: 'q',
    type: 'search',
    minlength: 2,
    maxlength: 100,
    required: true,
    autocomplete: 'off',
    placeholder: 'Busca en todos los juegos y wikis',
  })
  input.value = query
  return h('form', { class: 'topbar__search', role: 'search', action: '/pages/lectura/buscar.html', 'data-topbar-search': true },
    h('label', { class: 'visually-hidden', for: 'buscar-global' }, 'Buscar en las wikis'),
    icon('search', 18),
    input,
    h('kbd', { class: 'topbar__search-key', title: 'Pulsa / para buscar' }, '/'),
    h('button', { type: 'submit', class: 'visually-hidden' }, 'Buscar'))
}

function profileMenu(user) {
  const reader = READERS.includes(user.role)
  const trigger = h('button', { type: 'button', class: 'avatar-button', 'aria-label': `Tu perfil: ${user.username}` },
    icon('user', 22))
  const items = [
    h('div', { class: 'profile-card', role: 'presentation' },
      h('span', { class: 'profile-card__avatar', 'aria-hidden': 'true' }, icon('user', 26)),
      h('span', { class: 'profile-card__text' },
        h('strong', {}, user.username),
        user.email && h('span', { class: 'muted' }, user.email),
        roleBadge(user.role))),
    reader && h('a', { class: 'dropdown__item', href: '/pages/lectura/historial.html' }, icon('clock', 18), 'Historial'),
    reader && h('a', { class: 'dropdown__item', href: '/pages/lectura/guardadas.html' }, icon('star', 18), 'Guardadas'),
    reader && h('a', { class: 'dropdown__item', href: '/pages/juegos/juegos.html' }, icon('grid', 18), 'Mis juegos'),
    h('hr', { class: 'dropdown__divider' }),
    h('button', { type: 'button', class: 'dropdown__item dropdown__item--danger', onClick: logout }, icon('logout', 18), 'Cerrar sesión'),
  ]
  return dropdown({ trigger, items, label: 'Perfil', className: 'dropdown--profile', align: 'end' })
}

/** Dibuja la barra superior: navegación del rol, buscador y menú del perfil. */
export function renderTopbar(user) {
  const groups = NAV.filter((item) => !item.roles || item.roles.includes(user.role))
  const reader = READERS.includes(user.role)

  $('[data-topbar]').replaceChildren(
    h('a', { href: '/', class: 'topbar__brand', 'aria-label': 'Wikiverse, inicio' },
      h('span', { class: 'logo' },
        h('img', { src: '/assets/icons/logo.svg', alt: '', width: 32, height: 32 }),
        h('span', { class: 'logo__name' }, 'Wikiverse'))),
    h('nav', { class: 'topbar__nav', 'aria-label': 'Principal' },
      groups.map((group) => (group.items ? navGroup(group) : navLink(group)))),
    reader && searchBox(),
    h('div', { class: 'topbar__user' }, profileMenu(user)),
  )
}

// «/» enfoca el buscador desde cualquier página, salvo mientras se escribe en otro campo
document.addEventListener('keydown', (event) => {
  if (event.key !== '/' || event.ctrlKey || event.metaKey || event.altKey) return
  if (event.target.closest('input, textarea, select, [contenteditable="true"]')) return
  const input = $('#buscar-global')
  if (input) {
    event.preventDefault()
    input.focus()
    input.select()
  }
})
