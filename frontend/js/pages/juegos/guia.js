import '../../shell/app.js'
import { api } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, errorMessage, formatDate, loadingText, params, readerHref,
} from '../../core/ui.js'

const content = $('[data-content]')

function render(guide) {
  document.title = `${guide.title} - Wikiverse`
  content.replaceChildren(
    h('nav', { class: 'breadcrumbs', 'aria-label': 'Ruta' },
      h('a', { href: `pages/juegos/juego.html?id=${guide.gameId}` }, guide.gameName), ' / Guía'),
    h('header', { class: 'doc-header' },
      h('h1', {}, guide.title),
      guide.summary && h('p', { class: 'page__lead' }, guide.summary),
      h('p', { class: 'muted' }, `Por ${guide.author} · actualizada el ${formatDate(guide.updatedAt)}`),
      !guide.published && h('p', { class: 'pill pill--off' }, 'Borrador: solo la ven los curadores')),
    h('ol', { class: 'steps' }, guide.steps.map((step) => h('li', { class: 'step' },
      h('div', { class: 'step__body' },
        h('a', { class: 'step__title', href: readerHref(step.sourceId, step.pageTitle) }, step.pageTitle),
        h('span', { class: 'step__source' }, step.siteName),
        step.note && h('p', { class: 'step__note' }, step.note))))))
}

async function load() {
  content.replaceChildren(loadingText('Cargando guía…'))
  try {
    render(await api(`/api/guides/${Number(params.get('id'))}`))
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo cargar la guía.')),
      h('a', { href: 'pages/juegos/juegos.html' }, 'Ver juegos'))
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  load()
}
