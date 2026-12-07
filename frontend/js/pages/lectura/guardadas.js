import '../../shell/app.js'
import { api, ApiError } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import {
  listPages, pageKey, removePage, storePage,
} from '../../features/offline-pages.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  emptyState, errorMessage, formatDate, loadingText, readerHref,
} from '../../core/ui.js'

const content = $('[data-content]')
const notice = $('[data-notice]')

const emptyView = () => emptyState('Aún no guardas páginas',
  'Al leer una página usa «Guardar» para tenerla aquí y leerla aunque no tengas conexión.',
  h('a', { class: 'button button--primary', href: 'pages/lectura/buscar.html' }, 'Buscar en las wikis'))

function offlineBadge(available) {
  return h('span', { class: `pill ${available ? 'pill--ok' : 'pill--off'}` }, available ? 'Sin conexión: lista' : 'Descargando…')
}

/** Lista con la información del servidor; marca cuáles ya están descargadas. */
function renderOnline(items, downloaded) {
  if (!items.length) {
    content.replaceChildren(emptyView())
    return
  }
  const badges = new Map()
  content.replaceChildren(h('ul', { class: 'saved-list' }, items.map((item) => {
    const key = pageKey(item.sourceId, item.title)
    const badge = offlineBadge(downloaded.has(key))
    badges.set(key, badge)
    const row = h('li', { class: 'saved-item' },
      h('div', { class: 'saved-item__body' },
        h('a', { class: 'saved-item__title', href: readerHref(item.sourceId, item.title) }, item.title),
        h('span', { class: 'saved-item__meta' }, `${item.gameName} · ${item.siteName} · guardada el ${formatDate(item.savedAt)}`)),
      badge,
      h('button', {
        type: 'button',
        class: 'button button--small button--danger-quiet',
        'aria-label': `Quitar ${item.title} de guardadas`,
        'data-requires-online': true,
        onClick: async (event) => {
          event.currentTarget.disabled = true
          try {
            await api(`/api/me/saved/${item.id}`, { method: 'DELETE' })
            await removePage(item.sourceId, item.title)
            row.remove()
            notice.textContent = `Se quitó «${item.title}».`
            if (!content.querySelector('.saved-item')) content.replaceChildren(emptyView())
          } catch (error) {
            notice.textContent = errorMessage(error, 'No se pudo quitar.')
            event.currentTarget.disabled = false
          }
        },
      }, 'Quitar'))
    return row
  })))
  return badges
}

/** Sin conexión: solo se muestran las páginas descargadas en este dispositivo. */
function renderOffline(pages) {
  notice.textContent = navigator.onLine
    ? 'No se pudo conectar con el servidor: se muestran las páginas descargadas en este dispositivo.'
    : 'Sin conexión: se muestran las páginas descargadas en este dispositivo.'
  if (!pages.length) {
    content.replaceChildren(emptyState('No hay páginas descargadas',
      'Cuando tengas conexión, las páginas que guardes se descargarán para leerlas aquí.'))
    return
  }
  pages.sort((a, b) => a.displayTitle.localeCompare(b.displayTitle, 'es'))
  content.replaceChildren(h('ul', { class: 'saved-list' }, pages.map((page) => h('li', { class: 'saved-item' },
    h('div', { class: 'saved-item__body' },
      h('a', { class: 'saved-item__title', href: readerHref(page.sourceId, page.title) }, page.displayTitle),
      h('span', { class: 'saved-item__meta' }, `${page.gameName} · ${page.siteName} · copia del ${formatDate(page.fetchedAt)}`)),
    offlineBadge(true)))))
}

/** Descarga las guardadas que faltan en este dispositivo (por ejemplo, si se guardaron en otro). */
async function downloadMissing(items, downloaded, badges) {
  for (const item of items) {
    const key = pageKey(item.sourceId, item.title)
    if (downloaded.has(key)) continue
    try {
      const page = await api(`/api/wiki/sources/${item.sourceId}/page?title=${encodeURIComponent(item.title)}`)
      await storePage({ ...page, title: item.title })
      badges.get(key)?.replaceWith(offlineBadge(true))
    } catch {
      badges.get(key)?.replaceWith(h('span', { class: 'pill pill--off' }, 'Solo con conexión'))
    }
  }
}

async function load() {
  content.replaceChildren(loadingText('Cargando tus guardadas…'))
  const stored = await listPages()
  try {
    const items = await api('/api/me/saved')
    const keys = new Set(items.map((item) => pageKey(item.sourceId, item.title)))
    // Se borran las copias de páginas que se quitaron desde otro dispositivo
    await Promise.all(stored.filter((page) => !keys.has(page.key)).map((page) => removePage(page.sourceId, page.title)))
    const downloaded = new Set(stored.map((page) => page.key).filter((key) => keys.has(key)))
    const badges = renderOnline(items, downloaded)
    if (badges) downloadMissing(items, downloaded, badges)
  } catch (error) {
    if (error instanceof ApiError && !error.isNetworkError) {
      content.replaceChildren(h('p', { class: 'alert', role: 'alert' }, error.message))
      return
    }
    renderOffline(stored)
  }
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  load()
  window.addEventListener('online', () => {
    notice.textContent = ''
    load()
  })
}

