import '../../shell/app.js'
import { api } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import { followButton } from '../../features/follow.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, gameCover, loadingText,
} from '../../core/ui.js'

const content = $('[data-content]')
const filterInput = $('[data-filter]')
const onlyFollowed = $('[data-only-followed]')
let games = []

function card(game) {
  return h('li', { class: 'game-card' },
    h('a', { class: 'game-card__link', href: `pages/juegos/juego.html?id=${game.id}` },
      gameCover(game, 'cover game-card__cover'),
      h('span', { class: 'game-card__body' },
        h('span', { class: 'game-card__name' }, game.name),
        h('span', { class: 'game-card__meta' },
          [game.releaseYear, game.wikiCount === 1 ? '1 wiki' : `${game.wikiCount} wikis`].filter(Boolean).join(' · ')),
        h('span', { class: 'chips' }, game.genres.map((genre) => h('span', { class: 'chip' }, genre))))),
    h('div', { class: 'game-card__actions' },
      followButton(game, { onChange: () => onlyFollowed.checked && render() })))
}

function render() {
  if (!games.length) {
    content.replaceChildren(emptyState('Aún no hay juegos', 'El SuperAdmin todavía no registra juegos.'))
    return
  }
  const term = filterInput.value.trim().toLocaleLowerCase('es')
  const visible = games.filter((game) => (!onlyFollowed.checked || game.followed)
    && (!term || [game.name, ...game.genres].some((text) => text.toLocaleLowerCase('es').includes(term))))
  content.replaceChildren(visible.length
    ? h('ul', { class: 'game-grid' }, visible.map(card))
    : h('p', { class: 'muted' }, onlyFollowed.checked && !term
      ? 'Todavía no sigues ningún juego.'
      : 'Ningún juego coincide con el filtro.'))
}

async function load() {
  content.replaceChildren(loadingText('Cargando juegos…'))
  try {
    games = await api('/api/games')
    render()
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudieron cargar los juegos.')))
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  filterInput.addEventListener('input', render)
  onlyFollowed.addEventListener('change', render)
  load()
}
