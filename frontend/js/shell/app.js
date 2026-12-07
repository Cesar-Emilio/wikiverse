import { $$, h } from '/js/core/dom.js'

/**
 * Inicialización común a todas las páginas: aviso sin conexión y service worker.
 */
function renderOfflineBanners() {
  const online = navigator.onLine
  for (const slot of $$('[data-offline-banner]')) {
    if (!slot.firstChild) {
      slot.append(h('div', { class: 'offline-banner', role: 'status', 'aria-live': 'polite' },
        h('img', { src: '/assets/icons/offline.svg', alt: '', width: 20, height: 20 }),
        h('p', {}, 'Estás sin conexión. Lo que requiera internet se habilitará cuando vuelvas a conectarte.')))
    }
    slot.hidden = online
  }
  // Los botones que necesitan al servidor se desactivan sin conexión
  for (const button of $$('[data-requires-online]')) {
    button.disabled = !online || button.dataset.sending === 'true'
  }
}

window.addEventListener('online', renderOfflineBanners)
window.addEventListener('offline', renderOfflineBanners)
renderOfflineBanners()

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch((error) => {
      console.warn('No se pudo registrar el service worker', error)
    })
  })
}
