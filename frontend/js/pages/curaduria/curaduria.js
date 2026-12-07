import '../../shell/app.js'
import { api } from '../../core/api.js'
import { confirmDialog, openFormDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { field } from '../../core/forms.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, formatDate, loadingText, params, readerHref,
} from '../../core/ui.js'

const content = $('[data-content]')
const notice = $('[data-notice]')
let games = []
let guides = []
let checklists = []
let featured = []
let gameFilter = params.get('juego') ?? ''

const byGame = (item) => !gameFilter || String(item.gameId) === gameFilter
const statePill = (published) => h('span', { class: `pill ${published ? 'pill--ok' : 'pill--off'}` }, published ? 'Publicada' : 'Borrador')

function newHref(page) {
  return gameFilter ? `${page}?juego=${gameFilter}` : page
}

async function remove(kind, item, label) {
  notice.textContent = ''
  const removed = await confirmDialog({
    title: `¿Eliminar «${label}»?`,
    message: kind === 'checklists'
      ? 'También se borrará el progreso que llevan los jugadores. No se puede deshacer.'
      : 'Esta acción no se puede deshacer.',
    onConfirm: () => api(`/api/curator/${kind}/${item.id}`, { method: 'DELETE' }),
  })
  if (!removed) return
  if (kind === 'guides') guides = guides.filter((g) => g.id !== item.id)
  if (kind === 'checklists') checklists = checklists.filter((c) => c.id !== item.id)
  if (kind === 'featured') featured = featured.filter((f) => f.id !== item.id)
  notice.textContent = `Se eliminó «${label}».`
  render()
}

function table(headers, rows) {
  return h('div', { class: 'table-wrap' },
    h('table', { class: 'data-table' },
      h('thead', {}, h('tr', {}, headers.map((label) => h('th', { scope: 'col' }, label)))),
      h('tbody', {}, rows)))
}

function actions(editHref, kind, item, label) {
  return h('div', { class: 'row-actions' },
    editHref && h('a', { class: 'button button--small', href: editHref, 'aria-label': `Editar ${label}` }, 'Editar'),
    h('button', {
      type: 'button',
      class: 'button button--small button--danger-quiet',
      'aria-label': `Eliminar ${label}`,
      'data-requires-online': true,
      onClick: () => remove(kind, item, label),
    }, editHref ? 'Eliminar' : 'Quitar'))
}

function guidesSection() {
  const visible = guides.filter(byGame)
  return h('section', { class: 'detail-section', 'aria-labelledby': 'titulo-guias' },
    h('div', { class: 'section-head' },
      h('h2', { id: 'titulo-guias' }, 'Guías'),
      h('a', { class: 'button button--primary button--small', href: newHref('pages/curaduria/editor-guia.html') }, 'Nueva guía')),
    visible.length
      ? table(['Guía', 'Juego', 'Pasos', 'Estado', 'Actualizada', 'Acciones'], visible.map((guide) => h('tr', {},
        h('td', {}, h('a', { class: 'data-table__name', href: `pages/juegos/guia.html?id=${guide.id}` }, guide.title)),
        h('td', {}, guide.gameName),
        h('td', {}, guide.stepCount),
        h('td', {}, statePill(guide.published)),
        h('td', {}, formatDate(guide.updatedAt)),
        h('td', {}, actions(`pages/curaduria/editor-guia.html?id=${guide.id}`, 'guides', guide, guide.title)))))
      : h('p', { class: 'muted' }, 'Aún no hay guías. Una guía enlaza páginas de la wiki en orden, con notas tuyas.'))
}

function checklistsSection() {
  const visible = checklists.filter(byGame)
  return h('section', { class: 'detail-section', 'aria-labelledby': 'titulo-checklists' },
    h('div', { class: 'section-head' },
      h('h2', { id: 'titulo-checklists' }, 'Checklists'),
      h('a', { class: 'button button--primary button--small', href: newHref('pages/curaduria/editor-checklist.html') }, 'Nueva checklist')),
    visible.length
      ? table(['Checklist', 'Juego', 'Elementos', 'Estado', 'Actualizada', 'Acciones'], visible.map((checklist) => h('tr', {},
        h('td', {}, h('a', { class: 'data-table__name', href: `pages/juegos/checklist.html?id=${checklist.id}` }, checklist.title)),
        h('td', {}, checklist.gameName),
        h('td', {}, checklist.itemCount),
        h('td', {}, statePill(checklist.published)),
        h('td', {}, formatDate(checklist.updatedAt)),
        h('td', {}, actions(`pages/curaduria/editor-checklist.html?id=${checklist.id}`, 'checklists', checklist, checklist.title)))))
      : h('p', { class: 'muted' }, 'Aún no hay checklists. Sirven para que los jugadores marquen coleccionables, logros o jefes.'))
}

async function addFeatured() {
  notice.textContent = ''
  const options = games.filter((game) => game.sources.length)
  const initial = options.find((game) => String(game.id) === gameFilter) ?? options[0]
  const sourceOptions = (game) => game.sources.map((source) => ({ value: source.id, label: `${source.siteName} (${source.host})` }))

  const gameField = field({
    name: 'gameId', label: 'Juego', as: 'select', value: initial.id, options: options.map((g) => ({ value: g.id, label: g.name })),
  })
  const sourceField = field({
    name: 'sourceId', label: 'Wiki', as: 'select', options: sourceOptions(initial),
  })
  gameField.querySelector('select').addEventListener('change', (event) => {
    const game = options.find((g) => String(g.id) === event.target.value)
    sourceField.querySelector('select').replaceChildren(...sourceOptions(game).map((o) => h('option', { value: o.value }, o.label)))
  })

  const created = await openFormDialog({
    title: 'Destacar página',
    description: 'Tip: también puedes destacar desde el lector con el botón «Destacar en el juego».',
    body: [
      gameField,
      sourceField,
      field({
        name: 'pageTitle', label: 'Título de la página', maxlength: 255, required: true, placeholder: 'Ej. Encantamientos', hint: 'Tal como aparece en la wiki.',
      }),
      field({
        name: 'note', label: 'Nota para los jugadores (opcional)', as: 'textarea', maxlength: 300, rows: 3,
      }),
    ],
    submitLabel: 'Destacar',
    onSubmit: (form) => api('/api/curator/featured', {
      method: 'POST',
      body: {
        gameId: Number(form.elements.gameId.value),
        sourceId: Number(form.elements.sourceId.value),
        pageTitle: form.elements.pageTitle.value.trim(),
        note: form.elements.note.value.trim(),
      },
    }),
  })
  if (created) {
    featured = [...featured, created]
    notice.textContent = `Se destacó «${created.pageTitle}».`
    render()
  }
}

function featuredSection() {
  const visible = featured.filter(byGame)
  const canAdd = games.some((game) => game.sources.length)
  return h('section', { class: 'detail-section', 'aria-labelledby': 'titulo-destacadas' },
    h('div', { class: 'section-head' },
      h('h2', { id: 'titulo-destacadas' }, 'Páginas destacadas'),
      h('button', {
        type: 'button', class: 'button button--primary button--small', disabled: !canAdd, 'data-requires-online': true, onClick: addFeatured,
      }, 'Destacar página')),
    visible.length
      ? table(['Página', 'Juego', 'Wiki', 'Nota', 'Acciones'], visible.map((page) => h('tr', {},
        h('td', {}, h('a', { class: 'data-table__name', href: readerHref(page.sourceId, page.pageTitle) }, page.pageTitle)),
        h('td', {}, page.gameName),
        h('td', {}, page.siteName),
        h('td', {}, page.note || '—'),
        h('td', {}, actions(null, 'featured', page, page.pageTitle)))))
      : h('p', { class: 'muted' }, 'Destaca las páginas que más ayudan a quien empieza a jugar.'))
}

function render() {
  if (!games.length) {
    content.replaceChildren(emptyState('Aún no tienes juegos asignados',
      'El SuperAdmin te asigna los juegos que vas a curar. Cuando lo haga, aparecerán aquí.'))
    return
  }
  const filter = h('label', { class: 'toolbar__filter' },
    h('span', {}, 'Juego'),
    h('select', {
      onChange: (event) => {
        gameFilter = event.target.value
        const url = new URL(location.href)
        if (gameFilter) url.searchParams.set('juego', gameFilter)
        else url.searchParams.delete('juego')
        history.replaceState(null, '', url)
        render()
      },
    },
    h('option', { value: '' }, 'Todos mis juegos'),
    games.map((game) => h('option', { value: game.id, selected: String(game.id) === gameFilter }, game.name))))

  content.replaceChildren(h('div', { class: 'toolbar' }, filter), guidesSection(), checklistsSection(), featuredSection())
}

async function load() {
  content.replaceChildren(loadingText('Cargando tu contenido…'))
  try {
    ;[games, guides, checklists, featured] = await Promise.all([
      api('/api/curator/games'), api('/api/curator/guides'), api('/api/curator/checklists'), api('/api/curator/featured'),
    ])
    if (gameFilter && !games.some((game) => String(game.id) === gameFilter)) gameFilter = ''
    render()
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo cargar tu contenido.')))
  }
}

const user = requireUser(['CURADOR', 'SUPERADMIN'])
if (user) {
  renderTopbar(user)
  const saved = sessionStorage.getItem('wikiverse.notice')
  if (saved) {
    notice.textContent = saved
    sessionStorage.removeItem('wikiverse.notice')
  }
  load()
}
