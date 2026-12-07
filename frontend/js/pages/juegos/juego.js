import '../../shell/app.js'
import { api } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import { followButton } from '../../features/follow.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, errorMessage, gameCover, loadingText, params, progressBar, readerHref, statusPill,
} from '../../core/ui.js'

const content = $('[data-content]')
const gameId = Number(params.get('id'))

function section(title, content, emptyText) {
  const id = `seccion-${title.toLowerCase().replace(/\W+/g, '-')}`
  return h('section', { class: 'detail-section', 'aria-labelledby': id },
    h('h2', { id }, title),
    content ?? h('p', { class: 'muted' }, emptyText))
}

function header(detail, notice) {
  const { game } = detail
  return h('header', { class: 'game-hero' },
    gameCover(game, 'cover game-hero__cover'),
    h('div', { class: 'game-hero__body' },
      h('h1', {}, game.name),
      h('p', { class: 'muted' }, [game.releaseYear, game.platforms.join(', ')].filter(Boolean).join(' · ')),
      game.description && h('p', { class: 'game-hero__description' }, game.description),
      h('div', { class: 'chips' }, game.genres.map((genre) => h('span', { class: 'chip' }, genre))),
      h('div', { class: 'game-hero__actions' },
        followButton(game, {
          onChange: (followed) => { notice.textContent = followed ? `Ahora sigues ${game.name}.` : `Dejaste de seguir ${game.name}.` },
          onError: (message) => { notice.textContent = message },
        }),
        detail.canCurate && h('a', { class: 'button button--small', href: `pages/curaduria/curaduria.html?juego=${game.id}` }, 'Administrar contenido')),
      h('form', { class: 'search-form search-form--compact', role: 'search', action: 'pages/lectura/buscar.html' },
        h('input', { type: 'hidden', name: 'juego', value: game.id }),
        h('label', { class: 'visually-hidden', for: 'q' }, `Buscar en las wikis de ${game.name}`),
        h('input', {
          class: 'input', id: 'q', name: 'q', type: 'search', minlength: 2, maxlength: 100, required: true, placeholder: `Buscar en las wikis de ${game.name}`,
        }),
        h('button', { type: 'submit', class: 'button button--primary', 'data-requires-online': true }, 'Buscar'))))
}

function render(detail) {
  const notice = h('p', { class: 'notice', role: 'status', 'aria-live': 'polite' })
  document.title = `${detail.game.name} - Wikiverse`

  content.replaceChildren(
    h('nav', { class: 'breadcrumbs', 'aria-label': 'Ruta' }, h('a', { href: 'pages/juegos/juegos.html' }, 'Juegos'), ' / ', detail.game.name),
    header(detail, notice),
    notice,
    h('div', { class: 'detail-grid' },
      h('div', { class: 'detail-main' },
        section('Páginas destacadas', detail.featured.length ? h('ul', { class: 'link-list' }, detail.featured.map((page) => h('li', {},
          h('a', { class: 'link-list__title', href: readerHref(page.sourceId, page.pageTitle) }, page.pageTitle),
          h('span', { class: 'link-list__meta' }, `${page.siteName} · recomendada por ${page.curator}`),
          page.note && h('p', { class: 'link-list__note' }, page.note)))) : null,
        'Los curadores todavía no destacan páginas.'),
        section('Guías', detail.guides.length ? h('ul', { class: 'card-list' }, detail.guides.map((guide) => h('li', { class: 'mini-card' },
          h('a', { class: 'mini-card__title', href: `pages/juegos/guia.html?id=${guide.id}` }, guide.title),
          guide.summary && h('p', {}, guide.summary),
          h('span', { class: 'mini-card__meta' }, `${guide.stepCount} paso${guide.stepCount === 1 ? '' : 's'} · por ${guide.author}`)))) : null,
        'Aún no hay guías para este juego.'),
        section('Checklists', detail.checklists.length ? h('ul', { class: 'card-list' }, detail.checklists.map((checklist) => h('li', { class: 'mini-card' },
          h('a', { class: 'mini-card__title', href: `pages/juegos/checklist.html?id=${checklist.id}` }, checklist.title),
          checklist.description && h('p', {}, checklist.description),
          progressBar(checklist.doneCount, checklist.itemCount, `Progreso en ${checklist.title}`)))) : null,
        'Aún no hay checklists para este juego.')),
      h('aside', { class: 'detail-side' },
        section('Wikis', detail.sources.length ? h('ul', { class: 'source-list' }, detail.sources.map((source) => h('li', {},
          h('span', { class: 'source-list__name' }, source.siteName),
          h('span', { class: 'source-list__meta' }, `${source.host} · ${source.language?.toUpperCase() ?? ''} · ${source.license}`),
          statusPill(source.status)))) : null,
        'Este juego aún no tiene wikis conectadas.'),
        section('Curadores', detail.curators.length ? h('p', {}, detail.curators.join(', ')) : null,
          'Sin curadores asignados.'))))
}

async function load() {
  if (!gameId) {
    content.replaceChildren(alertText('Falta indicar el juego.'), h('a', { href: 'pages/juegos/juegos.html' }, 'Ver todos los juegos'))
    return
  }
  content.replaceChildren(loadingText('Cargando juego…'))
  try {
    render(await api(`/api/games/${gameId}`))
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo cargar el juego.')),
      h('a', { href: 'pages/juegos/juegos.html' }, 'Ver todos los juegos'))
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  load()
}
