import '../app.js'
import { api } from '../api.js'
import { $, $$, h } from '../dom.js'
import { followButton } from '../follow.js'
import { listPages } from '../offline-pages.js'
import { requireUser } from '../session.js'
import { renderTopbar } from '../shell.js'
import {
  errorMessage, gameCover, pageThumb, readerHref, timeAgo,
} from '../ui.js'

const INTRO = {
  SUPERADMIN: 'Administras los catálogos de Wikiverse y las cuentas de los usuarios.',
  CURADOR: 'Preparas guías, checklists y páginas destacadas para los juegos que tienes asignados.',
  JUGADOR: 'Busca en las wikis de tus juegos, guarda páginas para leerlas sin conexión y lleva tu progreso.',
}

const muted = (...children) => h('p', { class: 'muted' }, ...children)

// ---------- Visto recientemente ----------

const historySlot = $('[data-history]')
const historyStatus = $('[data-history-status]')
const clearButton = $('[data-clear-history]')

function historyCard(item) {
  const card = h('li', { class: 'history-card' },
    h('a', { class: 'history-card__link', href: readerHref(item.sourceId, item.title) },
      pageThumb(item, 'thumb history-card__thumb'),
      h('span', { class: 'history-card__body' },
        h('span', { class: 'history-card__title' }, item.displayTitle),
        h('span', { class: 'history-card__game' }, item.gameName),
        h('span', { class: 'history-card__time' }, timeAgo(item.viewedAt)))),
    h('button', {
      type: 'button',
      class: 'history-card__remove',
      'aria-label': `Quitar ${item.displayTitle} del historial`,
      title: 'Quitar del historial',
      'data-requires-online': true,
      onClick: async (event) => {
        event.currentTarget.disabled = true
        try {
          await api(`/api/me/history/${item.id}`, { method: 'DELETE' })
          card.remove()
          historyStatus.textContent = `Se quitó «${item.displayTitle}» del historial.`
          if (!historySlot.querySelector('.history-card')) renderHistory([])
        } catch (error) {
          historyStatus.textContent = errorMessage(error, 'No se pudo quitar.')
          event.currentTarget.disabled = false
        }
      },
    }, '✕'))
  return card
}

function renderHistory(items) {
  clearButton.hidden = !items.length
  historySlot.replaceChildren(items.length
    ? h('ul', { class: 'history-row' }, items.map(historyCard))
    : muted('Aquí aparecerán las páginas que abras, con su imagen y el juego al que pertenecen.'))
}

async function loadHistory() {
  try {
    renderHistory(await api('/api/me/history?limit=12'))
  } catch {
    historySlot.replaceChildren(muted('Tu historial se mostrará cuando tengas conexión.'))
  }
}

clearButton.addEventListener('click', async () => {
  clearButton.disabled = true
  try {
    await api('/api/me/history', { method: 'DELETE' })
    renderHistory([])
    historyStatus.textContent = 'Se borró tu historial.'
  } catch (error) {
    historyStatus.textContent = errorMessage(error, 'No se pudo borrar el historial.')
  } finally {
    clearButton.disabled = !navigator.onLine
  }
})

// ---------- Tus juegos y guardadas ----------

async function renderFollowed() {
  const slot = $('[data-followed]')
  try {
    const games = await api('/api/me/games')
    slot.replaceChildren(games.length
      ? h('ul', { class: 'tile-row' }, games.map((game) => h('li', {},
        h('a', { class: 'tile', href: `/juego.html?id=${game.id}` },
          gameCover(game, 'cover tile__cover'),
          h('span', { class: 'tile__name' }, game.name)))))
      : muted('Aún no sigues juegos. ', h('a', { href: '/juegos.html' }, 'Explora el catálogo'), ' y sigue los tuyos.'))
  } catch {
    slot.replaceChildren(muted('Tus juegos se mostrarán cuando tengas conexión.'))
  }
}

async function renderSaved() {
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
    : muted('Las páginas que guardes aparecerán aquí y podrás leerlas sin conexión.'))
}

// ---------- Recomendaciones ----------

function recommendationGroup(title, list) {
  return h('section', { class: 'rec-group' }, h('h3', {}, title), list)
}

function pageCards(pages) {
  return h('ul', { class: 'rec-pages' }, pages.map((page) => h('li', {},
    h('a', { class: 'rec-page', href: readerHref(page.sourceId, page.title) },
      pageThumb(page, 'thumb rec-page__thumb'),
      h('span', { class: 'rec-page__body' },
        h('span', { class: 'rec-page__title' }, page.title),
        h('span', { class: 'rec-page__game' }, page.gameName),
        page.note && h('span', { class: 'rec-page__note' }, `“${page.note}”`),
        h('span', { class: 'rec-page__reason' }, page.reason))))))
}

function contentCards(items) {
  return h('ul', { class: 'rec-content' }, items.map((item) => h('li', {},
    h('a', { class: 'rec-content__card', href: item.kind === 'GUIA' ? `/guia.html?id=${item.id}` : `/checklist.html?id=${item.id}` },
      gameCover({ name: item.gameName, coverUrl: item.gameCoverUrl }, 'cover rec-content__cover'),
      h('span', { class: 'rec-content__body' },
        h('span', { class: `kind kind--${item.kind.toLowerCase()}` }, item.kind === 'GUIA' ? 'Guía' : 'Checklist'),
        h('span', { class: 'rec-content__title' }, item.title),
        h('span', { class: 'rec-content__meta' }, `${item.gameName} · ${item.detail}`))))))
}

function gameCards(games) {
  return h('ul', { class: 'rec-games' }, games.map((game) => h('li', { class: 'rec-game' },
    h('a', { class: 'rec-game__link', href: `/juego.html?id=${game.id}` },
      gameCover(game, 'cover rec-game__cover'),
      h('span', { class: 'rec-game__name' }, game.name),
      h('span', { class: 'rec-game__reason' }, game.reason)),
    followButton({ ...game, followed: false }, { onChange: renderFollowed }))))
}

async function renderRecommendations() {
  const slot = $('[data-recommendations]')
  const lead = $('[data-recommendations-lead]')
  try {
    const data = await api('/api/me/recommendations')
    lead.textContent = data.personalized
      ? 'Según los juegos que sigues y lo que has leído.'
      : 'Para empezar. Sigue tus juegos y las recomendaciones se ajustarán a ti.'
    const groups = [
      data.pages.length && recommendationGroup('Páginas que recomiendan los curadores', pageCards(data.pages)),
      data.content.length && recommendationGroup('Guías y checklists', contentCards(data.content)),
      data.games.length && recommendationGroup(data.personalized ? 'Juegos que te pueden gustar' : 'Juegos para explorar', gameCards(data.games)),
    ].filter(Boolean)
    slot.replaceChildren(...(groups.length
      ? groups
      : [muted('Ya viste todo lo recomendado por ahora. Vuelve cuando los curadores agreguen contenido nuevo.')]))
  } catch {
    lead.textContent = ''
    slot.replaceChildren(muted('Las recomendaciones se mostrarán cuando tengas conexión.'))
  }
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
    loadHistory()
    renderFollowed()
    renderSaved()
    renderRecommendations()
  }
}
