import '../../shell/app.js'
import { api, ApiError } from '../../core/api.js'
import { openFormDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { field } from '../../core/forms.js'
import { readPage, removePage, storePage } from '../../features/offline-pages.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, formatDate, loadingText, params, statusPill,
} from '../../core/ui.js'

const content = $('[data-content]')
const sourceId = Number(params.get('fuente'))
const requestedTitle = params.get('titulo')?.trim()

const BLOCKED_TAGS = 'script, style, iframe, object, embed, form, input, button, link, meta, base'

/**
 * El servidor ya limpia el HTML de la wiki; aquí se vuelve a revisar antes de mostrarlo
 * (sin scripts, sin eventos y sin enlaces javascript:) por si una copia guardada fuera antigua.
 */
function toSafeFragment(html) {
  const doc = new DOMParser().parseFromString(`<div>${html}</div>`, 'text/html')
  doc.querySelectorAll(BLOCKED_TAGS).forEach((element) => element.remove())
  for (const element of doc.body.querySelectorAll('*')) {
    for (const attribute of [...element.attributes]) {
      const name = attribute.name.toLowerCase()
      const value = attribute.value.trim().toLowerCase()
      if (name.startsWith('on') || name === 'style' || ((name === 'href' || name === 'src') && value.startsWith('javascript:'))) {
        element.removeAttribute(attribute.name)
      }
    }
    if (element.tagName === 'A' && element.getAttribute('target') === '_blank') {
      element.setAttribute('rel', 'noopener noreferrer')
    }
  }
  // Las tablas anchas se desplazan dentro de su propio contenedor
  for (const table of doc.body.querySelectorAll('table')) {
    if (table.parentElement.closest('table')) continue
    const wrapper = doc.createElement('div')
    wrapper.className = 'table-scroll'
    table.replaceWith(wrapper)
    wrapper.append(table)
  }
  const fragment = document.createDocumentFragment()
  fragment.append(...doc.body.firstChild.childNodes)
  return fragment
}

function attribution(page) {
  return h('aside', { class: 'attribution', 'aria-label': 'Fuente del contenido' },
    h('p', {},
      'Contenido de ', h('strong', {}, page.siteName), ` (${page.host}) bajo licencia ${page.license}. `,
      h('a', { href: page.originalUrl, target: '_blank', rel: 'noopener noreferrer' }, 'Ver la página original'),
      '.'),
    page.status === 'SIN_MANTENIMIENTO' && h('p', { class: 'attribution__warning' },
      statusPill(page.status),
      ' Esta wiki ya no se mantiene; la información puede estar desactualizada.'))
}

async function featureDialog(page) {
  const saved = await openFormDialog({
    title: 'Destacar página',
    description: `«${page.displayTitle}» aparecerá en la ficha de ${page.gameName}.`,
    body: field({
      name: 'note', label: 'Nota para los jugadores (opcional)', as: 'textarea', maxlength: 300, rows: 3, placeholder: 'Por qué vale la pena leerla',
    }),
    submitLabel: 'Destacar',
    onSubmit: (form) => api('/api/curator/featured', {
      method: 'POST',
      body: {
        gameId: page.gameId, sourceId: page.sourceId, pageTitle: page.title, note: form.elements.note.value.trim(),
      },
    }),
  })
  return Boolean(saved)
}

function render(page, { savedItem, offlineCopy, canFeature }) {
  document.title = `${page.displayTitle} - Wikiverse`
  let saved = savedItem

  const status = h('p', { class: 'notice', role: 'status', 'aria-live': 'polite' })
  const saveButton = h('button', {
    type: 'button',
    class: 'button button--ghost',
    'aria-pressed': String(Boolean(saved)),
    'data-requires-online': true,
    disabled: !navigator.onLine,
  })

  function paintSave() {
    saveButton.setAttribute('aria-pressed', String(Boolean(saved)))
    saveButton.textContent = saved ? '★ Guardada' : '☆ Guardar'
  }

  saveButton.addEventListener('click', async () => {
    saveButton.disabled = true
    status.textContent = ''
    try {
      // La copia sin conexión no trae el id de la guardada: se busca al volver la conexión
      if (saved && !saved.id) saved = await findSaved(page)
      if (saved) {
        await api(`/api/me/saved/${saved.id}`, { method: 'DELETE' })
        await removePage(page.sourceId, page.title)
        saved = null
        status.textContent = 'Se quitó de tus guardadas.'
      } else {
        saved = await api('/api/me/saved', { method: 'POST', body: { sourceId: page.sourceId, title: page.title } })
        await storePage(page)
        status.textContent = 'Guardada. Podrás leerla sin conexión en este dispositivo.'
      }
    } catch (error) {
      status.textContent = errorMessage(error, 'No se pudo actualizar.')
    }
    paintSave()
    saveButton.disabled = !navigator.onLine
  })
  paintSave()

  const featureButton = canFeature && h('button', {
    type: 'button',
    class: 'button button--ghost',
    'data-requires-online': true,
    onClick: async () => {
      if (await featureDialog(page)) status.textContent = `Se destacó en la ficha de ${page.gameName}.`
    },
  }, 'Destacar en el juego')

  const article = h('article', { class: 'wiki-content', lang: page.language ?? null })
  article.append(toSafeFragment(page.html))
  // Copias guardadas con versiones anteriores traen enlaces absolutos (/lector.html o /pages/lectura/lector.html)
  for (const link of article.querySelectorAll('a[href^="/lector.html?"], a[href^="/pages/lectura/lector.html?"]')) {
    link.setAttribute('href', 'pages/lectura/lector.html' + link.getAttribute('href').slice(link.getAttribute('href').indexOf('?')))
  }

  content.replaceChildren(
    h('nav', { class: 'breadcrumbs', 'aria-label': 'Ruta' },
      h('a', { href: `pages/juegos/juego.html?id=${page.gameId}` }, page.gameName), ' / ', h('span', {}, page.siteName)),
    h('header', { class: 'reader__header' },
      h('h1', {}, page.displayTitle),
      h('div', { class: 'reader__actions' },
        saveButton,
        featureButton,
        h('a', {
          class: 'button button--quiet', href: page.originalUrl, target: '_blank', rel: 'noopener noreferrer',
        }, 'Abrir en la wiki ↗'))),
    h('p', { class: 'offline-copy', role: 'status', hidden: !offlineCopy },
      `Estás leyendo la copia guardada el ${formatDate(page.fetchedAt)}.`),
    status,
    attribution(page),
    article,
    attribution(page))
}

async function findSaved(page) {
  const saved = await api('/api/me/saved').catch(() => [])
  return saved.find((item) => item.sourceId === page.sourceId && item.title === page.title) ?? null
}

async function canFeatureIn(gameId, role) {
  if (role !== 'CURADOR' && role !== 'SUPERADMIN') return false
  const games = await api('/api/curator/games').catch(() => [])
  return games.some((game) => game.id === gameId)
}

async function load(user) {
  if (!sourceId || !requestedTitle) {
    content.replaceChildren(emptyState('Falta la página', 'Abre una página desde la búsqueda, una guía o tus guardadas.',
      h('a', { class: 'button button--primary', href: 'pages/lectura/buscar.html' }, 'Ir a buscar')))
    return
  }
  content.replaceChildren(loadingText('Cargando la página…'))
  try {
    const page = await api(`/api/wiki/sources/${sourceId}/page?title=${encodeURIComponent(requestedTitle)}`)
    const [savedItem, canFeature] = await Promise.all([findSaved(page), canFeatureIn(page.gameId, user.role)])
    // Si está guardada, se actualiza la copia sin conexión con la versión más reciente
    if (savedItem) storePage(page).catch(() => {})
    render(page, { savedItem, offlineCopy: false, canFeature })
    // Se anota en el historial del inicio; si falla no afecta la lectura
    api('/api/me/history', { method: 'POST', body: { sourceId: page.sourceId, title: page.title } }).catch(() => {})
  } catch (error) {
    const copy = await readPage(sourceId, requestedTitle)
    if (copy && (!(error instanceof ApiError) || error.isNetworkError || error.status >= 500)) {
      render(copy, { savedItem: { id: null }, offlineCopy: true, canFeature: false })
      return
    }
    content.replaceChildren(alertText(errorMessage(error, 'No se pudo abrir la página.')),
      h('p', {}, h('a', { href: 'pages/lectura/buscar.html' }, 'Volver a buscar')))
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  load(user)
}
