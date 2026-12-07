import '../../shell/app.js'
import { api } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, errorMessage, loadingText, params, progressBar, readerHref,
} from '../../core/ui.js'

const content = $('[data-content]')
let checklist = null
let hideDone = false

function renderProgress() {
  const done = checklist.items.filter((item) => item.done).length
  $('[data-progress]').replaceChildren(progressBar(done, checklist.items.length, `Progreso en ${checklist.title}`))
}

function itemRow(item) {
  const id = `elemento-${item.id}`
  const input = h('input', { type: 'checkbox', id, checked: item.done, 'data-requires-online': true })
  const row = h('li', { class: `check-item${item.done ? ' is-done' : ''}`, hidden: hideDone && item.done },
    input,
    h('label', { for: id }, item.label),
    item.pageTitle && h('a', {
      class: 'check-item__link', href: readerHref(item.sourceId, item.pageTitle), 'aria-label': `Ver ${item.pageTitle} en ${item.siteName}`,
    }, 'Ver en la wiki'))

  input.addEventListener('change', async () => {
    const done = input.checked
    item.done = done
    row.classList.toggle('is-done', done)
    renderProgress()
    input.disabled = true
    try {
      await api(`/api/checklists/${checklist.id}/items/${item.id}/progress`, { method: 'PUT', body: { done } })
      if (hideDone && done) row.hidden = true
    } catch (error) {
      // Se revierte si el servidor no guardó el cambio
      item.done = !done
      input.checked = !done
      row.classList.toggle('is-done', !done)
      renderProgress()
      $('[data-status]').textContent = errorMessage(error, 'No se pudo guardar tu progreso.')
    } finally {
      input.disabled = !navigator.onLine
    }
  })
  return row
}

function renderItems() {
  $('[data-items]').replaceChildren(...checklist.items.map(itemRow))
}

function render() {
  document.title = `${checklist.title} - Wikiverse`
  content.replaceChildren(
    h('nav', { class: 'breadcrumbs', 'aria-label': 'Ruta' },
      h('a', { href: `pages/juegos/juego.html?id=${checklist.gameId}` }, checklist.gameName), ' / Checklist'),
    h('header', { class: 'doc-header' },
      h('h1', {}, checklist.title),
      checklist.description && h('p', { class: 'page__lead' }, checklist.description),
      h('p', { class: 'muted' }, `Por ${checklist.author}`),
      !checklist.published && h('p', { class: 'pill pill--off' }, 'Borrador: solo la ven los curadores')),
    h('div', { class: 'checklist-bar' },
      h('div', { 'data-progress': true }),
      h('label', { class: 'check' },
        h('input', {
          type: 'checkbox',
          onChange: (event) => {
            hideDone = event.target.checked
            renderItems()
          },
        }),
        h('span', {}, 'Ocultar completados'))),
    h('p', { class: 'notice', role: 'status', 'aria-live': 'polite', 'data-status': true }),
    h('ul', { class: 'check-list', 'data-items': true }))
  renderProgress()
  renderItems()
}

async function load() {
  content.replaceChildren(loadingText('Cargando checklist…'))
  try {
    checklist = await api(`/api/checklists/${Number(params.get('id'))}`)
    render()
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo cargar la checklist.')),
      h('a', { href: 'pages/juegos/juegos.html' }, 'Ver juegos'))
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  load()
}
