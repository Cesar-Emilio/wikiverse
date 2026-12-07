import { api } from '/js/core/api.js'
import { h } from '/js/core/dom.js'
import {
  errorMessage, pageThumb, readerHref, timeAgo,
} from '/js/core/ui.js'

/**
 * Tarjeta de una página del historial: imagen de la página (o portada del juego), título,
 * juego y hace cuánto se abrió. El botón ✕ la quita del historial.
 */
export function historyCard(item, { onRemoved = () => {}, onError = () => {} } = {}) {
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
      disabled: !navigator.onLine,
      onClick: async (event) => {
        const button = event.currentTarget
        button.disabled = true
        try {
          await api(`/api/me/history/${item.id}`, { method: 'DELETE' })
          card.remove()
          onRemoved(item)
        } catch (error) {
          onError(errorMessage(error, 'No se pudo quitar.'))
          button.disabled = false
        }
      },
    }, '✕'))
  return card
}

export function clearHistory() {
  return api('/api/me/history', { method: 'DELETE' })
}
