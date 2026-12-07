import '../app.js'
import { api } from '../api.js'
import { $, $$, h } from '../dom.js'
import { listPages } from '../offline-pages.js'
import { requireUser } from '../session.js'
import { renderTopbar } from '../shell.js'
import { gameCover, readerHref } from '../ui.js'

const INTRO = {
  SUPERADMIN: 'Administras los catálogos de Wikiverse y las cuentas de los usuarios.',
  CURADOR: 'Preparas guías, checklists y páginas destacadas para los juegos que tienes asignados.',
  JUGADOR: 'Busca en las wikis de tus juegos, guarda páginas para leerlas sin conexión y lleva tu progreso.',
}

async function renderFollowed() {
  const slot = $('[data-followed]')
  try {
    const games = await api('/api/me/games')
    slot.replaceChildren(games.length
      ? h('ul', { class: 'tile-row' }, games.map((game) => h('li', {},
        h('a', { class: 'tile', href: `/juego.html?id=${game.id}` },
          gameCover(game, 'cover tile__cover'),
          h('span', { class: 'tile__name' }, game.name)))))
      : h('p', { class: 'muted' }, 'Aún no sigues juegos. ', h('a', { href: '/juegos.html' }, 'Explora el catálogo'), ' y sigue los tuyos.'))
  } catch {
    slot.replaceChildren(h('p', { class: 'muted' }, 'Tus juegos se mostrarán cuando tengas conexión.'))
  }
}

async function renderRecent() {
  const slot = $('[data-recent]')
  let items
  try {
    items = (await api('/api/me/saved')).map((item) => ({ ...item, label: item.title }))
  } catch {
    items = (await listPages()).map((page) => ({ ...page, label: page.displayTitle }))
  }
  slot.replaceChildren(items.length
    ? h('ul', { class: 'link-list' }, items.slice(0, 5).map((item) => h('li', {},
      h('a', { class: 'link-list__title', href: readerHref(item.sourceId, item.title) }, item.label),
      h('span', { class: 'link-list__meta' }, `${item.gameName} · ${item.siteName}`))))
    : h('p', { class: 'muted' }, 'Las páginas que guardes aparecerán aquí y podrás leerlas sin conexión.'))
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  $('[data-greeting]').textContent = `Hola, ${user.username}`
  $('[data-intro]').textContent = INTRO[user.role]
  for (const block of $$('[data-for-role]')) {
    block.hidden = !block.dataset.forRole.split(' ').includes(user.role)
  }
  if (user.role !== 'SUPERADMIN') {
    renderFollowed()
    renderRecent()
  }
}
