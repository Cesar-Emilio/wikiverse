import { $$, h } from '../core/dom.js'

/**
 * Inicialización común a todas las páginas: aviso sin conexión y service worker.
 */
function renderOfflineBanners() {
  const online = navigator.onLine
  for (const slot of $$('[data-offline-banner]')) {
    if (!slot.firstChild) {
      slot.append(h('div', { class: 'offline-banner', role: 'status', 'aria-live': 'polite' },
        h('img', { src: 'assets/icons/offline.svg', alt: '', width: 20, height: 20 }),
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

// Con <base href>, un enlace «#seccion» apuntaría a la raíz de la app: se resuelve en la misma página
// (enlace para saltar al contenido y anclas dentro de las páginas de las wikis)
document.addEventListener('click', (event) => {
  const link = event.target.closest?.('a[href^="#"]')
  const id = link && decodeURIComponent(link.getAttribute('href').slice(1))
  const target = id && document.getElementById(id)
  if (!target) return
  event.preventDefault()
  if (!target.matches('a, button, input, select, textarea, [tabindex]')) target.setAttribute('tabindex', '-1')
  target.focus({ preventScroll: true })
  target.scrollIntoView({ block: 'start' })
})

if ('serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('sw.js').catch((error) => {
      console.warn('No se pudo registrar el service worker', error)
    })
  })
}
