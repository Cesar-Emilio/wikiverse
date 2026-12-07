import '../../shell/app.js'
import { api } from '../../core/api.js'
import { confirmDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { clearHistory, historyCard } from '../../features/history.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, loadingText,
} from '../../core/ui.js'

const content = $('[data-content]')
const notice = $('[data-notice]')
const clearButton = $('[data-clear-history]')

const dayFormat = new Intl.DateTimeFormat('es-MX', { weekday: 'long', day: 'numeric', month: 'long' })

function dayKey(date) {
  return `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`
}

/** «Hoy», «Ayer» o el día con su fecha. */
function dayLabel(date) {
  const today = new Date()
  const yesterday = new Date(today)
  yesterday.setDate(today.getDate() - 1)
  if (dayKey(date) === dayKey(today)) return 'Hoy'
  if (dayKey(date) === dayKey(yesterday)) return 'Ayer'
  const label = dayFormat.format(date)
  return label[0].toUpperCase() + label.slice(1)
}

function groupByDay(items) {
  const groups = new Map()
  for (const item of items) {
    const date = new Date(item.viewedAt)
    const key = dayKey(date)
    if (!groups.has(key)) groups.set(key, { label: dayLabel(date), items: [] })
    groups.get(key).items.push(item)
  }
  return [...groups.values()]
}

function renderEmpty() {
  clearButton.hidden = true
  content.replaceChildren(emptyState('Tu historial está vacío',
    'Cuando abras páginas desde el buscador, una guía o tus guardadas, aparecerán aquí con su imagen.',
    h('a', { class: 'button button--primary', href: 'pages/juegos/juegos.html' }, 'Explorar juegos')))
}

const cardOptions = {
  onRemoved: (item) => {
    notice.textContent = `Se quitó «${item.displayTitle}» del historial.`
    // Si el día se quedó sin páginas se quita su encabezado
    for (const group of content.querySelectorAll('.history-day')) {
      if (!group.querySelector('.history-card')) group.remove()
    }
    if (!content.querySelector('.history-card')) renderEmpty()
  },
  onError: (message) => { notice.textContent = message },
}

function render(items) {
  if (!items.length) {
    renderEmpty()
    return
  }
  clearButton.hidden = false
  content.replaceChildren(...groupByDay(items).map((group, index) => h('section', {
    class: 'history-day', 'aria-labelledby': `dia-${index}`,
  },
  h('h2', { id: `dia-${index}` }, group.label),
  h('ul', { class: 'history-grid' }, group.items.map((item) => historyCard(item, cardOptions))))))
}

clearButton.addEventListener('click', async () => {
  const done = await confirmDialog({
    title: 'Borrar historial',
    message: 'Se quitarán todas las páginas de tu historial. Tus guardadas no se tocan.',
    confirmLabel: 'Borrar todo',
    onConfirm: () => clearHistory(),
  })
  if (done) {
    renderEmpty()
    notice.textContent = 'Se borró tu historial.'
  }
})

const user = requireUser(['JUGADOR', 'CURADOR', 'MODERADOR'])
if (user) {
  renderTopbar(user)
  content.replaceChildren(loadingText('Cargando tu historial…'))
  try {
    render(await api('/api/me/history?limit=30'))
  } catch (error) {
    content.replaceChildren(navigator.onLine
      ? alertText(errorMessage(error, 'No se pudo cargar tu historial. Intenta de nuevo en un momento.'))
      : emptyState('Sin conexión', 'Tu historial se mostrará cuando vuelvas a tener conexión.',
        h('a', { class: 'button button--primary', href: 'pages/lectura/guardadas.html' }, 'Leer mis guardadas')))
  }
}
