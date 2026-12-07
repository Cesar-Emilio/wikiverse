import { api } from '/js/core/api.js'
import { openFormDialog } from '/js/core/dialog.js'
import { h } from '/js/core/dom.js'
import { checkbox, field } from '/js/core/forms.js'

/** Duraciones que ofrece la moderación; sin horas la suspensión es permanente. */
export const BAN_DURATIONS = [
  { value: '24', label: '24 horas' },
  { value: '72', label: '3 días' },
  { value: '168', label: '7 días' },
  { value: '720', label: '30 días' },
  { value: '', label: 'Permanente' },
]

const endFormat = new Intl.DateTimeFormat('es-MX', {
  day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
})

/** «hasta el 9 dic 2026, 18:30» o «de forma permanente». */
export function banUntil(expiresAt) {
  return expiresAt ? `hasta el ${endFormat.format(new Date(expiresAt))}` : 'de forma permanente'
}

/**
 * Ventana para suspender a alguien del foro. Si no se pasa `username`, pide el nombre de usuario.
 * Devuelve la respuesta del servidor ({ ban, removedThreads, removedMessages }) o null si se canceló.
 */
export function banDialog({ username = null } = {}) {
  return openFormDialog({
    title: username ? `Suspender a ${username}` : 'Suspender a un usuario',
    description: 'Mientras dure la suspensión podrá leer el foro, pero no abrir temas, responder ni dar me gusta.',
    body: [
      !username && field({
        name: 'username', label: 'Nombre de usuario', required: true, maxlength: 30, autocomplete: 'off',
      }),
      field({
        name: 'hours', label: 'Duración', as: 'select', value: '72', options: BAN_DURATIONS,
      }),
      field({
        name: 'reason', label: 'Motivo', as: 'textarea', rows: 3, maxlength: 300, required: true,
        hint: 'La persona lo verá en el foro.', placeholder: 'Ej. Spam en varios temas',
      }),
      checkbox({ name: 'removeContent', label: 'Quitar también todos sus temas y mensajes del foro' }),
    ],
    submitLabel: 'Suspender',
    sendingLabel: 'Suspendiendo…',
    danger: true,
    onSubmit: (form) => api('/api/moderation/bans', {
      method: 'POST',
      body: {
        username: username ?? form.elements.username.value.trim(),
        hours: form.elements.hours.value ? Number(form.elements.hours.value) : null,
        reason: form.elements.reason.value.trim(),
        removeContent: form.elements.removeContent.checked,
      },
    }),
  })
}

/** Texto para avisar qué pasó después de suspender. */
export function banSummary({ ban, removedThreads, removedMessages }) {
  const removed = []
  if (removedThreads) removed.push(`${removedThreads} tema${removedThreads === 1 ? '' : 's'}`)
  if (removedMessages) removed.push(`${removedMessages} mensaje${removedMessages === 1 ? '' : 's'}`)
  return `Se suspendió a ${ban.username} ${banUntil(ban.expiresAt)}.${removed.length ? ` Se quitaron ${removed.join(' y ')}.` : ''}`
}

/** Aviso que ve en el foro quien está suspendido. */
export function banNotice(ban) {
  return h('div', { class: 'ban-notice', role: 'status' },
    h('strong', {}, `Estás suspendido del foro ${banUntil(ban.expiresAt)}.`),
    h('span', {}, `Motivo: ${ban.reason}`),
    h('span', { class: 'muted' }, 'Puedes leer los temas, pero no escribir ni dar me gusta.'))
}
