import '../../shell/app.js'
import { api, ApiError } from '../../core/api.js'
import { confirmDialog, openFormDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { field } from '../../core/forms.js'
import { banDialog, banNotice, banSummary } from '../../features/moderation.js'
import { icon } from '../../shell/menu.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar, roleBadge } from '../../shell/shell.js'
import {
  alertText, errorMessage, gameCover, loadingText, timeAgo,
} from '../../core/ui.js'

const REFRESH_MS = 15000
const MAX_MESSAGE = 1000

const forum = $('[data-forum]')
const threadList = $('[data-threads]')
const threadPanel = $('[data-thread]')
const notice = $('[data-notice]')
const gameFilter = $('[data-game-filter]')
const capacity = $('[data-capacity]')
const banSlot = $('[data-ban-notice]')
const newThreadButton = $('[data-new-thread]')

const state = {
  overview: null,
  games: [],
  openId: Number(new URLSearchParams(location.search).get('tema')) || null,
  order: 'populares',
}

/** Minutos u horas en formato corto: «25 min», «3 h». */
function shortSpan(minutes) {
  return minutes < 60 ? `${minutes} min` : `${Math.floor(minutes / 60)} h`
}

const minutesUntil = (date) => Math.max(0, Math.round((new Date(date) - Date.now()) / 60000))
const minutesSince = (date) => Math.max(0, Math.floor((Date.now() - new Date(date)) / 60000))

/** «Última actividad: hace 3 h». En rojo cuando al tema le quedan menos de 3 horas sin mensajes. */
function activityBadge(thread) {
  const since = minutesSince(thread.lastActivityAt)
  const urgent = minutesUntil(thread.expiresAt) < 180
  return h('span', {
    class: `expiry${urgent ? ' expiry--urgent' : ''}`,
    title: `Si nadie escribe, desaparece en ${shortSpan(minutesUntil(thread.expiresAt))}`,
  },
  icon('clock', 14), `Última actividad: ${since < 1 ? 'hace un momento' : `hace ${shortSpan(since)}`}`)
}

function setUrl() {
  const params = new URLSearchParams()
  if (gameFilter.value) params.set('juego', gameFilter.value)
  if (state.openId) params.set('tema', state.openId)
  history.replaceState(null, '', `${location.pathname}${params.size ? `?${params}` : ''}`)
}

// ---------- Lista de temas ----------

function sortedThreads() {
  const list = [...state.overview.threads]
  if (state.order === 'populares') {
    list.sort((a, b) => b.popularity - a.popularity || new Date(b.lastActivityAt) - new Date(a.lastActivityAt))
  }
  return list
}

function threadItem(thread) {
  return h('li', {},
    h('a', {
      class: `thread-item${thread.id === state.openId ? ' is-open' : ''}`,
      href: `pages/foro/foro.html?tema=${thread.id}`,
      'aria-current': thread.id === state.openId ? 'true' : null,
      onClick: (event) => {
        event.preventDefault()
        openThread(thread.id)
      },
    },
    gameCover({ name: thread.gameName, coverUrl: thread.gameCoverUrl }, 'cover thread-item__cover'),
    h('span', { class: 'thread-item__body' },
      h('span', { class: 'thread-item__title' }, thread.title),
      h('span', { class: 'thread-item__meta' }, `${thread.gameName} · por ${thread.authorName}`),
      thread.lastPreview && h('span', { class: 'thread-item__preview' },
        h('strong', {}, `${thread.lastAuthor}: `), thread.lastPreview),
      h('span', { class: 'thread-item__stats' },
        h('span', { title: 'Mensajes' }, `💬 ${thread.messageCount}`),
        h('span', { title: 'Me gusta' }, `♥ ${thread.likeCount}`),
        activityBadge(thread)))))
}

function renderCapacity() {
  const { overview } = state
  const used = overview.threads.length
  // Con filtro por juego solo se ven sus temas; el cupo se cuenta con todos
  capacity.replaceChildren(
    !gameFilter.value && h('div', { class: 'capacity__bar', role: 'meter', 'aria-valuemin': 0, 'aria-valuemax': overview.maxThreads, 'aria-valuenow': used, 'aria-label': 'Temas activos en el foro' },
      h('span', { style: `width: ${Math.min(100, (used / overview.maxThreads) * 100)}%` })),
    h('p', { class: 'capacity__text' },
      gameFilter.value ? `${used} tema${used === 1 ? '' : 's'} de este juego` : `${used} de ${overview.maxThreads} temas activos`,
      ` · tienes ${overview.myThreads} de ${overview.maxThreadsPerUser} abiertos`))
}

/** Quien está suspendido ve el motivo y no puede abrir temas. */
function renderBan() {
  const { ban } = state.overview
  banSlot.replaceChildren(...(ban ? [banNotice(ban)] : []))
  newThreadButton.hidden = Boolean(ban)
}

const banned = () => Boolean(state.overview?.ban)

function renderList() {
  const threads = sortedThreads()
  renderBan()
  renderCapacity()
  threadList.replaceChildren(...(threads.length
    ? threads.map(threadItem)
    : [h('li', { class: 'muted thread-list__empty' }, gameFilter.value
      ? 'Este juego no tiene temas activos. ¡Abre el primero!'
      : 'No hay temas activos. ¡Abre el primero!')]))
}

async function loadList() {
  try {
    const qs = gameFilter.value ? `?gameId=${gameFilter.value}` : ''
    const overview = await api(`/api/forum/threads${qs}`)
    // La clave incluye el filtro y un tramo de 5 minutos para que la cuenta regresiva no se quede vieja
    const key = JSON.stringify([overview, gameFilter.value, Math.floor(Date.now() / 300000)])
    const unchanged = key === state.listKey
    state.listKey = key
    state.overview = overview
    if (unchanged && threadList.querySelector('.thread-item, .thread-list__empty')) return
    renderList()
  } catch (error) {
    threadList.replaceChildren(h('li', {}, alertText(errorMessage(error, 'No se pudieron cargar los temas.'))))
  }
}

// ---------- Tema abierto ----------

let threadView = null // { id, header, messages, form }

function messageItem(message, thread) {
  const likeButton = h('button', {
    type: 'button',
    class: `like-button${message.liked ? ' is-on' : ''}`,
    'aria-pressed': String(message.liked),
    'aria-label': `${message.liked ? 'Quitar me gusta' : 'Me gusta'} (${message.likeCount})`,
    title: message.mine ? 'No puedes darle me gusta a tu propio mensaje' : 'Me gusta',
    disabled: message.mine || banned() || !navigator.onLine,
    'data-requires-online': !message.mine && !banned(),
    onClick: async () => {
      likeButton.disabled = true
      try {
        const result = await api(`/api/forum/messages/${message.id}/like`, { method: message.liked ? 'DELETE' : 'PUT' })
        Object.assign(message, { liked: result.liked, likeCount: result.likeCount })
        likeButton.replaceWith(messageItem(message, thread).querySelector('.like-button'))
        loadList()
      } catch (error) {
        notice.textContent = errorMessage(error, 'No se pudo registrar el me gusta.')
        likeButton.disabled = false
      }
    },
  }, icon('heart', 16), String(message.likeCount))

  return h('li', { class: `message${message.opening ? ' message--opening' : ''}${message.mine ? ' message--mine' : ''}`, id: `mensaje-${message.id}` },
    h('header', { class: 'message__head' },
      h('strong', { class: 'message__author' }, message.authorName),
      message.authorRole !== 'JUGADOR' && roleBadge(message.authorRole),
      message.authorName === thread.authorName && h('span', { class: 'message__op' }, 'autor del tema'),
      h('time', { class: 'message__time', datetime: message.createdAt, title: new Date(message.createdAt).toLocaleString('es-MX') },
        timeAgo(message.createdAt))),
    h('p', { class: 'message__body' }, message.body),
    h('footer', { class: 'message__actions' },
      likeButton,
      message.canDelete && h('button', {
        type: 'button',
        class: 'button button--small button--danger-quiet',
        'data-requires-online': true,
        onClick: () => removeMessage(message),
      }, 'Borrar'),
      message.canBan && h('button', {
        type: 'button',
        class: 'button button--small button--danger-quiet',
        'data-requires-online': true,
        onClick: () => banAuthor(message),
      }, 'Suspender')))
}

function threadHeader(detail) {
  const { thread } = detail
  return h('header', { class: 'thread-head' },
    h('button', { type: 'button', class: 'button button--small thread-head__back', onClick: closeThread }, '← Temas'),
    h('div', { class: 'thread-head__main' },
      h('p', { class: 'thread-head__game' },
        gameCover({ name: thread.gameName, coverUrl: thread.gameCoverUrl }, 'cover thread-head__cover'),
        h('a', { href: `pages/juegos/juego.html?id=${thread.gameId}` }, thread.gameName)),
      h('h2', {}, thread.title),
      h('p', { class: 'thread-head__meta' },
        `Abierto por ${thread.authorName} ${timeAgo(thread.createdAt)} · ${thread.messageCount} mensaje${thread.messageCount === 1 ? '' : 's'} · ♥ ${thread.likeCount}`),
      activityBadge(thread)),
    detail.canDelete && h('button', {
      type: 'button',
      class: 'button button--small button--danger-quiet',
      'data-requires-online': true,
      onClick: () => removeThread(thread),
    }, detail.canModerate && !thread.mine ? 'Borrar tema (moderación)' : 'Borrar tema'))
}

function replyForm(threadId) {
  const textarea = h('textarea', {
    id: 'respuesta', name: 'body', rows: 3, maxlength: MAX_MESSAGE, required: true, placeholder: 'Escribe tu respuesta…', 'aria-describedby': 'respuesta-contador',
  })
  const counter = h('span', { class: 'reply__counter', id: 'respuesta-contador' }, `0/${MAX_MESSAGE}`)
  const error = h('p', { class: 'field__error', role: 'alert', hidden: true })
  const send = h('button', { type: 'submit', class: 'button button--primary', 'data-requires-online': true, disabled: !navigator.onLine }, 'Enviar')
  const form = h('form', { class: 'reply', novalidate: true },
    h('label', { class: 'visually-hidden', for: 'respuesta' }, 'Tu respuesta'),
    textarea,
    error,
    h('div', { class: 'reply__bar' },
      counter,
      send))

  textarea.addEventListener('input', () => {
    counter.textContent = `${textarea.value.length}/${MAX_MESSAGE}`
  })
  textarea.addEventListener('keydown', (event) => {
    if (event.key === 'Enter' && (event.ctrlKey || event.metaKey)) form.requestSubmit()
  })
  form.addEventListener('submit', async (event) => {
    event.preventDefault()
    const body = textarea.value.trim()
    error.hidden = true
    if (!body) {
      error.textContent = 'Escribe un mensaje.'
      error.hidden = false
      textarea.focus()
      return
    }
    send.disabled = true
    send.textContent = 'Enviando…'
    try {
      const message = await api(`/api/forum/threads/${threadId}/messages`, { method: 'POST', body: { body } })
      textarea.value = ''
      counter.textContent = `0/${MAX_MESSAGE}`
      await refreshThread()
      $(`#mensaje-${message.id}`)?.scrollIntoView({ block: 'nearest' })
      loadList()
    } catch (err) {
      error.textContent = errorMessage(err, 'No se pudo enviar el mensaje.')
      error.hidden = false
      if (err instanceof ApiError && err.status === 404) refreshThread()
    } finally {
      send.disabled = !navigator.onLine
      send.textContent = 'Enviar'
    }
  })
  return form
}

function renderEmptyThread() {
  threadView = null
  threadPanel.replaceChildren(h('div', { class: 'forum-welcome' },
    h('h2', {}, 'Elige un tema o abre uno nuevo'),
    h('ul', { class: 'forum-welcome__rules' },
      h('li', {}, 'Cada tema es de un juego y cualquiera puede responder.'),
      h('li', {}, `Si pasan ${state.overview?.lifetimeHours ?? 24} horas sin mensajes nuevos, el tema desaparece para siempre.`),
      h('li', {}, `El foro tiene lugar para ${state.overview?.maxThreads ?? 30} temas. Cuando se llena, el menos popular (menos mensajes y me gusta) deja su lugar al nuevo.`),
      h('li', {}, `Puedes tener hasta ${state.overview?.maxThreadsPerUser ?? 2} temas abiertos a la vez.`))))
}

function renderThread(detail) {
  const sameThread = threadView?.id === detail.thread.id
  // Si nada cambió no se vuelve a dibujar, para no quitarle el foco a quien navega con el teclado
  const snapshot = JSON.stringify([detail, Math.floor(Date.now() / 300000)])
  if (sameThread && threadView.snapshot === snapshot) return
  if (sameThread) threadView.snapshot = snapshot
  const header = threadHeader(detail)
  const messages = h('ol', { class: 'messages', 'aria-label': 'Mensajes' }, detail.messages.map((message) => messageItem(message, detail.thread)))
  if (sameThread) {
    // Al refrescar se conservan el formulario y lo que se estaba escribiendo
    threadView.header.replaceWith(header)
    threadView.messages.replaceWith(messages)
    Object.assign(threadView, { header, messages })
    return
  }
  const form = banned()
    ? h('p', { class: 'reply reply--blocked muted' }, 'Estás suspendido del foro: puedes leer, pero no responder.')
    : replyForm(detail.thread.id)
  threadView = {
    id: detail.thread.id, header, messages, form, snapshot,
  }
  threadPanel.replaceChildren(header, messages, form)
}

async function refreshThread() {
  if (!state.openId) return
  try {
    renderThread(await api(`/api/forum/threads/${state.openId}`))
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notice.textContent = error.message
      state.openId = null
      setUrl()
      renderEmptyThread()
      forum.dataset.view = 'list'
      loadList()
      return
    }
    if (!threadView) threadPanel.replaceChildren(alertText(errorMessage(error, 'No se pudo abrir el tema.')))
  }
}

async function openThread(id) {
  state.openId = id
  setUrl()
  forum.dataset.view = 'thread'
  for (const item of threadList.querySelectorAll('.thread-item')) {
    const open = item.getAttribute('href') === `pages/foro/foro.html?tema=${id}`
    item.classList.toggle('is-open', open)
    if (open) item.setAttribute('aria-current', 'true')
    else item.removeAttribute('aria-current')
  }
  if (threadView?.id !== id) {
    threadView = null
    threadPanel.replaceChildren(loadingText('Abriendo el tema…'))
  }
  await refreshThread()

}

function closeThread() {
  state.openId = null
  setUrl()
  forum.dataset.view = 'list'
  renderEmptyThread()
  renderList()
}

async function removeThread(thread) {
  const done = await confirmDialog({
    title: 'Borrar tema',
    message: `«${thread.title}» y todos sus mensajes se borrarán para siempre.`,
    onConfirm: () => api(`/api/forum/threads/${thread.id}`, { method: 'DELETE' }),
  })
  if (done) {
    notice.textContent = `Se borró «${thread.title}».`
    closeThread()
    loadList()
  }
}

async function removeMessage(message) {
  const done = await confirmDialog({
    title: 'Borrar mensaje',
    message: 'El mensaje se borrará para siempre.',
    onConfirm: () => api(`/api/forum/messages/${message.id}`, { method: 'DELETE' }),
  })
  if (done) {
    await refreshThread()
    loadList()
  }
}

async function banAuthor(message) {
  const result = await banDialog({ username: message.authorName })
  if (!result) return
  notice.textContent = banSummary(result)
  await loadList()
  refreshThread()
}

// ---------- Nuevo tema ----------

async function newThread() {
  if (!state.games.length) {
    notice.textContent = 'Todavía no hay juegos en el catálogo.'
    return
  }
  const created = await openFormDialog({
    title: 'Nuevo tema',
    description: `Durará mientras la gente responda: tras ${state.overview?.lifetimeHours ?? 24} h sin mensajes desaparece.`,
    body: [
      field({
        name: 'gameId', label: 'Juego', as: 'select', value: gameFilter.value, options: state.games.map((game) => ({ value: game.id, label: game.name })),
      }),
      field({
        name: 'title', label: 'Título', maxlength: 80, minlength: 3, required: true, placeholder: 'Ej. ¿Qué semilla recomiendan?',
      }),
      field({
        name: 'body', label: 'Primer mensaje', as: 'textarea', rows: 4, maxlength: MAX_MESSAGE, required: true,
      }),
    ],
    submitLabel: 'Publicar',
    sendingLabel: 'Publicando…',
    onSubmit: (form) => api('/api/forum/threads', {
      method: 'POST',
      body: {
        gameId: Number(form.elements.gameId.value), title: form.elements.title.value.trim(), body: form.elements.body.value.trim(),
      },
    }),
  })
  if (!created) return
  notice.textContent = created.removed.length
    ? `Tu tema ya está publicado. El foro estaba lleno, así que salió «${created.removed.join('», «')}», el menos popular.`
    : 'Tu tema ya está publicado.'
  if (gameFilter.value && Number(gameFilter.value) !== created.thread.gameId) gameFilter.value = ''
  await loadList()
  openThread(created.thread.id)
}

// ---------- Inicio ----------

async function loadGames() {
  try {
    state.games = await api('/api/games')
  } catch {
    state.games = []
  }
  gameFilter.append(...state.games.map((game) => h('option', { value: game.id }, game.name)))
  const fromUrl = new URLSearchParams(location.search).get('juego')
  if (fromUrl && state.games.some((game) => String(game.id) === fromUrl)) gameFilter.value = fromUrl
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  newThreadButton.addEventListener('click', newThread)
  gameFilter.addEventListener('change', () => {
    setUrl()
    loadList()
  })
  for (const radio of document.querySelectorAll('input[name="orden"]')) {
    radio.addEventListener('change', () => {
      state.order = radio.value
      renderList()
    })
  }

  threadList.replaceChildren(h('li', {}, loadingText('Cargando temas…')))
  await loadGames()
  await loadList()
  if (state.openId) openThread(state.openId)
  else renderEmptyThread()

  // Como en un café: los temas y mensajes se actualizan solos mientras la página está a la vista
  setInterval(() => {
    if (document.visibilityState !== 'visible' || !navigator.onLine) return
    loadList()
    refreshThread()
  }, REFRESH_MS)
}
