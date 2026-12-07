import { ApiError } from '/js/core/api.js'
import { h } from '/js/core/dom.js'

/** Parámetros de la dirección actual (?fuente=…&titulo=…). */
export const params = new URLSearchParams(location.search)

export function errorMessage(error, fallback) {
  return error instanceof ApiError ? error.message : fallback
}

export function readerHref(sourceId, title) {
  return `/pages/lectura/lector.html?fuente=${sourceId}&titulo=${encodeURIComponent(title)}`
}

export const STATUS_LABELS = {
  VIGENTE: 'Vigente',
  SIN_MANTENIMIENTO: 'Sin mantenimiento',
}

/** Indica si la wiki es la que mantiene la comunidad o una copia abandonada. */
export function statusPill(status) {
  return h('span', { class: `pill ${status === 'VIGENTE' ? 'pill--ok' : 'pill--warn'}` }, STATUS_LABELS[status])
}

export function loadingText(text) {
  return h('p', { class: 'muted loading', role: 'status' }, text)
}

export function alertText(message) {
  return h('p', { class: 'alert', role: 'alert' }, message)
}

export function emptyState(title, text, action = null) {
  return h('div', { class: 'empty' }, h('h2', {}, title), text && h('p', {}, text), action)
}

const COVER_COLORS = ['#3446d4', '#2f8f5b', '#c4314b', '#9a6a06', '#6b3fb3', '#1d7f8c']

/**
 * Portada del juego. La imagen se muestra completa sobre una versión desenfocada de sí misma,
 * así se ven bien tanto los logotipos como las carátulas. Sin imagen, o si no carga, se usan
 * las iniciales del juego sobre un color fijo.
 */
export function gameCover(game, className = 'cover') {
  if (!game.coverUrl) return coverInitials(game, className)
  const image = (imageClass, extra = {}) => h('img', {
    class: imageClass, src: game.coverUrl, alt: '', loading: 'lazy', decoding: 'async', referrerpolicy: 'no-referrer', ...extra,
  })
  const frame = h('span', { class: `${className} cover--image`, 'aria-hidden': 'true' },
    image('cover__backdrop'),
    image('cover__art', { onError: () => frame.replaceWith(coverInitials(game, className)) }))
  return frame
}

function coverInitials(game, className) {
  const initials = game.name.split(/\s+/).filter((word) => /^[\p{L}\p{N}]/u.test(word))
    .slice(0, 2).map((word) => word[0].toUpperCase()).join('')
  const hash = [...game.name].reduce((acc, char) => (acc * 31 + char.codePointAt(0)) >>> 0, 7)
  const color = COVER_COLORS[hash % COVER_COLORS.length]
  return h('span', { class: `${className} cover--initials`, style: `--cover: ${color}`, 'aria-hidden': 'true' }, initials)
}

/**
 * Imagen de una página de la wiki (por ejemplo, el sprite de un objeto). Los sprites pequeños se
 * amplían sin suavizado para que no se vean borrosos. Si la página no tiene imagen, o no carga,
 * se usa la portada del juego.
 */
export function pageThumb({ imageUrl, gameName, gameCoverUrl }, className = 'thumb') {
  const fallback = () => gameCover({ name: gameName, coverUrl: gameCoverUrl }, `cover ${className}`)
  if (!imageUrl) return fallback()
  const frame = h('span', { class: `${className} thumb--page`, 'aria-hidden': 'true' })
  frame.append(h('img', {
    src: imageUrl,
    alt: '',
    loading: 'lazy',
    decoding: 'async',
    referrerpolicy: 'no-referrer',
    onLoad: (event) => {
      if (event.currentTarget.naturalWidth <= 96) frame.classList.add('thumb--pixel')
    },
    onError: () => frame.replaceWith(fallback()),
  }))
  return frame
}

const relativeFormat = new Intl.RelativeTimeFormat('es', { numeric: 'auto' })
const RELATIVE_STEPS = [['minute', 60], ['hour', 24], ['day', 7], ['week', 4.35], ['month', 12], ['year', Infinity]]

/** «hace 5 minutos», «ayer», «hace 2 semanas»… */
export function timeAgo(value) {
  let amount = (new Date(value) - Date.now()) / 60000
  if (Math.abs(amount) < 1) return 'hace un momento'
  for (const [unit, size] of RELATIVE_STEPS) {
    if (Math.abs(amount) < size) return relativeFormat.format(Math.round(amount), unit)
    amount /= size
  }
  return formatDate(value)
}

const dateFormat = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium' })

export function formatDate(value) {
  return dateFormat.format(new Date(value))
}

/** Barra de progreso accesible para checklists. */
export function progressBar(done, total, label) {
  const percent = total ? Math.round((done / total) * 100) : 0
  return h('div', { class: 'progress' },
    h('div', {
      class: 'progress__track',
      role: 'progressbar',
      'aria-label': label,
      'aria-valuemin': 0,
      'aria-valuemax': total,
      'aria-valuenow': done,
      'aria-valuetext': `${done} de ${total}`,
    }, h('span', { class: 'progress__fill', style: `width: ${percent}%` })),
    h('span', { class: 'progress__text' }, `${done}/${total}`))
}
