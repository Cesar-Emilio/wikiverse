import '../../shell/app.js'
import { api } from '../../core/api.js'
import { $, $$, h } from '../../core/dom.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, gameCover, loadingText, readerHref,
} from '../../core/ui.js'

const filters = $('[data-filters]')
const gamesSlot = $('[data-games]')
const heading = $('[data-heading]')
const summary = $('[data-summary]')
const content = $('[data-content]')
let games = []
let lastData = null
let searchId = 0

const plural = (count, word) => `${count} ${word}${count === 1 ? '' : 's'}`

// ---------- Estado en la dirección: ?q=…&juego=1&juego=4&en=titulo&limite=10&vacias=1 ----------

function readState() {
  const params = new URLSearchParams(location.search)
  return {
    q: params.get('q')?.trim() ?? '',
    games: params.getAll('juego').map(Number).filter(Boolean),
    titleOnly: params.get('en') === 'titulo',
    limit: ['6', '10', '20'].includes(params.get('limite')) ? params.get('limite') : '6',
    showEmpty: params.get('vacias') === '1',
  }
}

function currentState() {
  return {
    q: $('#buscar-global')?.value.trim() ?? '',
    games: $$('input[name="juego"]:checked', filters).map((input) => Number(input.value)),
    titleOnly: filters.elements.en.value === 'titulo',
    limit: filters.elements.limite.value,
    showEmpty: filters.elements.vacias.checked,
  }
}

function writeState(state, { push = false } = {}) {
  const params = new URLSearchParams()
  if (state.q) params.set('q', state.q)
  for (const id of state.games) params.append('juego', id)
  if (state.titleOnly) params.set('en', 'titulo')
  if (state.limit !== '6') params.set('limite', state.limit)
  if (state.showEmpty) params.set('vacias', '1')
  const url = `${location.pathname}${params.size ? `?${params}` : ''}`
  history[push ? 'pushState' : 'replaceState'](null, '', url)
}

function applyState(state) {
  const input = $('#buscar-global')
  if (input) input.value = state.q
  filters.elements.en.value = state.titleOnly ? 'titulo' : 'todo'
  filters.elements.limite.value = state.limit
  filters.elements.vacias.checked = state.showEmpty
  const chosen = new Set(state.games)
  for (const box of $$('input[name="juego"]', filters)) box.checked = chosen.has(Number(box.value))
}

// ---------- Filtros ----------

function renderGames() {
  if (!games.length) {
    gamesSlot.replaceChildren(h('p', { class: 'muted' }, 'Aún no hay juegos en el catálogo.'))
    return
  }
  gamesSlot.replaceChildren(...games.map((game) => h('label', { class: 'game-filter', title: game.name },
    h('input', { type: 'checkbox', name: 'juego', value: game.id }),
    gameCover(game, 'cover game-filter__cover'),
    h('span', { class: 'game-filter__name' }, game.name),
    h('span', { class: 'game-filter__count', title: `${plural(game.wikiCount, 'wiki')} conectada${game.wikiCount === 1 ? '' : 's'}` },
      game.wikiCount))))
}

function pick(kind) {
  for (const box of $$('input[name="juego"]', filters)) {
    box.checked = kind === 'followed' && games.some((game) => game.followed && game.id === Number(box.value))
  }
  filtersChanged()
}

/** Solo volver a buscar cuando cambia algo que el servidor necesita; mostrar vacías es local. */
function filtersChanged(event) {
  const state = currentState()
  writeState(state)
  if (event?.target?.name === 'vacias' && lastData) {
    renderResults(lastData, state)
    return
  }
  run(state)
}

// ---------- Resultados ----------

function sourceResults(source) {
  let body
  if (source.error) {
    body = h('p', { class: 'result-group__error' }, source.error)
  } else if (!source.results.length) {
    body = h('p', { class: 'muted result-group__empty' }, 'Sin resultados en esta wiki.')
  } else {
    body = h('ol', { class: 'results' }, source.results.map((result) => h('li', { class: 'result' },
      h('a', { class: 'result__title', href: readerHref(source.sourceId, result.title) }, result.title),
      result.snippet && h('p', { class: 'result__snippet' }, result.snippet))))
  }
  return h('section', { class: 'result-group', 'aria-label': `${source.siteName}, ${source.gameName}` },
    h('header', { class: 'result-group__header' },
      h('h2', {}, source.siteName),
      h('span', { class: 'result-group__meta' }, source.gameName, ' · ', source.host,
        source.language ? ` · ${source.language.toUpperCase()}` : ''),
      source.results.length > 0 && h('span', { class: 'result-group__count' }, source.results.length)),
    body)
}

function renderResults(data, state) {
  const total = data.sources.reduce((sum, source) => sum + source.results.length, 0)
  const answered = data.sources.filter((source) => source.results.length).length
  const scope = state.titleOnly ? 'solo en títulos' : 'en títulos y contenido'
  summary.textContent = total
    ? `${plural(total, 'resultado')} en ${plural(answered, 'wiki')}, ${scope}.`
    : `Sin resultados ${scope}.`
  const visible = data.sources.filter((source) => state.showEmpty || source.results.length || source.error)
  content.replaceChildren(...(total || visible.length
    ? visible.map(sourceResults)
    : [emptyState(`Nada para «${data.query}»`,
      state.titleOnly
        ? 'Prueba buscando también en el contenido de las páginas, o con otras palabras.'
        : 'Prueba con otras palabras, revisa la ortografía o quita el filtro de juegos.')]))
}

async function run(state) {
  const current = ++searchId
  heading.textContent = state.q ? `Resultados para «${state.q}»` : 'Buscar en las wikis'
  document.title = state.q ? `${state.q} - Buscar - Wikiverse` : 'Buscar - Wikiverse'
  lastData = null
  if (state.q.length < 2) {
    summary.textContent = ''
    content.replaceChildren(emptyState(state.q ? 'Escribe al menos 2 letras' : '¿Qué quieres buscar?',
      'Usa el buscador de la barra superior (o pulsa /). Los filtros de la izquierda acotan la búsqueda.'))
    return
  }
  summary.textContent = ''
  content.replaceChildren(loadingText(`Buscando «${state.q}»…`))
  try {
    const qs = new URLSearchParams({ q: state.q, match: state.titleOnly ? 'title' : 'all', limit: state.limit })
    for (const id of state.games) qs.append('gameId', id)
    const data = await api(`/api/wiki/search?${qs}`)
    if (current !== searchId) return
    if (!data.sources.length) {
      summary.textContent = ''
      content.replaceChildren(emptyState('No hay wikis para buscar',
        state.games.length ? 'Los juegos elegidos todavía no tienen wikis vigentes conectadas.' : 'Aún no hay wikis vigentes conectadas.'))
      return
    }
    lastData = data
    renderResults(data, state)
  } catch (error) {
    if (current !== searchId) return
    summary.textContent = ''
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo completar la búsqueda.')),
      h('p', { hidden: navigator.onLine }, 'Sin conexión puedes leer tus ', h('a', { href: 'pages/lectura/guardadas.html' }, 'páginas guardadas'), '.'))
  }
}

async function loadGames() {
  try {
    games = await api('/api/games')
  } catch {
    games = []
  }
  renderGames()
}

const user = requireUser(['JUGADOR', 'CURADOR', 'MODERADOR'])
if (user) {
  renderTopbar(user)
  // En pantallas angostas los filtros empiezan plegados para que los resultados queden arriba
  if (matchMedia('(max-width: 760px)').matches) $('[data-filters-panel]').open = false

  // El buscador de la barra superior busca aquí mismo, conservando los filtros
  $('[data-topbar-search]').addEventListener('submit', (event) => {
    event.preventDefault()
    const state = currentState()
    writeState(state, { push: true })
    run(state)
  })
  filters.addEventListener('change', filtersChanged)
  for (const button of $$('[data-pick]', filters)) button.addEventListener('click', () => pick(button.dataset.pick))
  window.addEventListener('popstate', () => {
    const state = readState()
    applyState(state)
    run(state)
  })

  await loadGames()
  const state = readState()
  applyState(state)
  run(state)
  if (!state.q) $('#buscar-global')?.focus()
}
