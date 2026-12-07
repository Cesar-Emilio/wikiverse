import '../../shell/app.js'
import { api, ApiError } from '../../core/api.js'
import { $, h } from '../../core/dom.js'
import { requireUser, ROLE_LABELS } from '../../core/session.js'
import { renderTopbar, roleBadge } from '../../shell/shell.js'

const ROLES = ['SUPERADMIN', 'CURADOR', 'MODERADOR', 'JUGADOR']
const dateFormat = new Intl.DateTimeFormat('es-MX', { dateStyle: 'medium' })

const me = requireUser(['SUPERADMIN'])

const alertEl = $('[data-alert]')
const noticeEl = $('[data-notice]')
const rowsEl = $('[data-rows]')
let users = []

function showError(message) {
  alertEl.textContent = message
  alertEl.hidden = !message
}

function renderRows(savingId = null) {
  rowsEl.replaceChildren(...users.map((user) => renderRow(user, savingId === user.id)))
}

function renderRow(user, busy) {
  const isMe = user.id === me.id

  const roleCell = isMe
    ? roleBadge(user.role)
    : h('select', {
      'aria-label': `Rol de ${user.username}`,
      disabled: busy,
      onChange: (event) => save(user, { role: event.target.value }),
    }, ROLES.map((role) => h('option', { value: role, selected: role === user.role }, ROLE_LABELS[role])))

  const statusCell = isMe
    ? h('span', { class: 'status--on' }, 'Activa')
    : h('button', {
      type: 'button',
      role: 'switch',
      'aria-checked': String(user.active),
      'aria-label': `Cuenta de ${user.username} activa`,
      class: `toggle${user.active ? ' toggle--on' : ''}`,
      disabled: busy,
      onClick: () => save(user, { active: !user.active }),
    },
    h('span', { class: 'toggle__knob', 'aria-hidden': 'true' }),
    h('span', {}, user.active ? 'Activa' : 'Desactivada'))

  return h('tr', { class: user.active ? null : 'is-inactive' },
    h('td', {},
      h('span', { class: 'data-table__name' }, user.username, isMe && h('span', { class: 'you' }, 'tú')),
      h('span', { class: 'data-table__email' }, user.email)),
    h('td', {}, roleCell),
    h('td', {}, statusCell),
    h('td', {}, dateFormat.format(new Date(user.createdAt))))
}

async function save(user, changes) {
  showError('')
  noticeEl.textContent = ''
  renderRows(user.id)
  try {
    const updated = await api(`/api/admin/users/${user.id}`, {
      method: 'PATCH',
      body: { role: changes.role ?? user.role, active: changes.active ?? user.active },
    })
    users = users.map((u) => (u.id === updated.id ? updated : u))
    noticeEl.textContent = `Cambios guardados para ${updated.username}.`
  } catch (error) {
    showError(error instanceof ApiError ? error.message : 'No se pudieron guardar los cambios.')
  }
  renderRows()
}

async function load() {
  try {
    users = await api('/api/admin/users')
    renderRows()
    $('[data-table]').hidden = false
  } catch (error) {
    showError(error instanceof ApiError ? error.message : 'No se pudieron cargar los usuarios.')
  } finally {
    $('[data-loading]').hidden = true
  }
}

if (me) {
  renderTopbar(me)
  load()
}
