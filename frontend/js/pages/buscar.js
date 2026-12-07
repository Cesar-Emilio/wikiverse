import '../app.js'
import { api } from '../api.js'
import { $, h } from '../dom.js'
import { requireUser } from '../session.js'
import { renderTopbar } from '../shell.js'
import {
  alertText, emptyState, errorMessage, loadingText, params, readerHref,
} from '../ui.js'

const form = $('[data-search]')
const content = $('[data-content]')
let searchId = 0

function sourceResults(source) {
  const heading = h('header', { class: 'result-group__header' },
    h('h2', {}, source.siteName),
    h('p', { class: 'muted' }, `${source.gameName} · ${source.host} · ${source.language?.toUpperCase() ?? ''}`))

  let body
  if (source.error) {
    body = h('p', { class: 'result-group__error' }, `No respondió: ${source.error}`)
  } else if (!source.results.length) {
    body = h('p', { class: 'muted' }, 'Sin resultados en esta wiki.')
  } else {
    body = h('ol', { class: 'results' }, source.results.map((result) => h('li', { class: 'result' },
      h('a', { class: 'result__title', href: readerHref(source.sourceId, result.title) }, result.title),
      result.snippet && h('p', { class: 'result__snippet' }, result.snippet))))
  }
  return h('section', { class: 'result-group' }, heading, body)
}

async function search(query, gameId) {
  const current = ++searchId
  content.replaceChildren(loadingText(`Buscando «${query}» en las wikis…`))
  try {
    const qs = new URLSearchParams({ q: query })
    if (gameId) qs.set('gameId', gameId)
    const data = await api(`/api/wiki/search?${qs}`)
    if (current !== searchId) return
    if (!data.sources.length) {
      content.replaceChildren(emptyState('No hay wikis para buscar',
        'Este juego todavía no tiene wikis vigentes conectadas.'))
      return
    }
    const total = data.sources.reduce((sum, source) => sum + source.results.length, 0)
    content.replaceChildren(
      h('p', { class: 'muted', role: 'status' }, total
        ? `${total} resultado${total === 1 ? '' : 's'} en ${data.sources.length} wiki${data.sources.length === 1 ? '' : 's'}.`
        : `No hubo resultados para «${data.query}». Prueba con otras palabras o revisa la ortografía.`),
      ...data.sources.filter((source) => source.results.length || source.error).map(sourceResults))
  } catch (error) {
    if (current !== searchId) return
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo completar la búsqueda.')),
      h('p', { hidden: navigator.onLine }, 'Sin conexión puedes leer tus ', h('a', { href: '/guardadas.html' }, 'páginas guardadas'), '.'))
  }
}

function submit(event) {
  event.preventDefault()
  const query = form.elements.q.value.trim()
  const gameId = form.elements.juego.value
  if (query.length < 2) {
    content.replaceChildren(alertText('Escribe al menos 2 caracteres.'))
    form.elements.q.focus()
    return
  }
  const url = new URL(location.href)
  url.searchParams.set('q', query)
  if (gameId) url.searchParams.set('juego', gameId)
  else url.searchParams.delete('juego')
  history.replaceState(null, '', url)
  search(query, gameId)
}

async function loadGames() {
  try {
    const games = await api('/api/games')
    form.elements.juego.append(...games.map((game) => h('option', { value: game.id }, game.name)))
    form.elements.juego.value = params.get('juego') ?? ''
  } catch {
    // Sin la lista de juegos se puede buscar en todos
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  form.addEventListener('submit', submit)
  form.elements.q.value = params.get('q') ?? ''
  await loadGames()
  if (form.elements.q.value.trim().length >= 2) {
    search(form.elements.q.value.trim(), form.elements.juego.value)
  } else {
    form.elements.q.focus()
  }
}
