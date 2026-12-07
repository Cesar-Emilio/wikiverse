import '../../shell/app.js'
import { api } from '../../core/api.js'
import { confirmDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { requireUser } from '../../core/session.js'
import { errorMessage, formatDate } from '../../core/ui.js'
import { banDialog, banSummary, banUntil } from '../../features/moderation.js'
import { renderTopbar, roleBadge } from '../../shell/shell.js'

const alertEl = $('[data-alert]')
const noticeEl = $('[data-notice]')
const rowsEl = $('[data-rows]')

function showError(message) {
  alertEl.textContent = message
  alertEl.hidden = !message
}

function row(ban) {
  return h('tr', {},
    h('td', {},
      h('span', { class: 'data-table__name' }, ban.username),
      ban.role !== 'JUGADOR' && roleBadge(ban.role)),
    h('td', {}, ban.reason),
    h('td', {}, ban.expiresAt ? banUntil(ban.expiresAt).replace('hasta el ', '') : 'Permanente'),
    h('td', {}, `${ban.moderatorName}, ${formatDate(ban.createdAt)}`),
    h('td', {}, h('button', {
      type: 'button',
      class: 'button button--small button--ghost',
      'data-requires-online': true,
      onClick: () => lift(ban),
    }, 'Levantar')))
}

async function lift(ban) {
  const done = await confirmDialog({
    title: 'Levantar suspensión',
    message: `${ban.username} podrá volver a escribir en el foro.`,
    confirmLabel: 'Levantar',
    onConfirm: () => api(`/api/moderation/bans/${ban.userId}`, { method: 'DELETE' }),
  })
  if (done) {
    noticeEl.textContent = `Se levantó la suspensión de ${ban.username}.`
    load()
  }
}

async function load() {
  showError('')
  try {
    const bans = await api('/api/moderation/bans')
    rowsEl.replaceChildren(...bans.map(row))
    $('[data-table]').hidden = !bans.length
    $('[data-empty]').hidden = Boolean(bans.length)
  } catch (error) {
    showError(errorMessage(error, 'No se pudieron cargar las suspensiones.'))
  } finally {
    $('[data-loading]').hidden = true
  }
}

const user = requireUser(['MODERADOR', 'SUPERADMIN'])
if (user) {
  renderTopbar(user)
  $('[data-ban]').addEventListener('click', async () => {
    const result = await banDialog()
    if (!result) return
    noticeEl.textContent = banSummary(result)
    load()
  })
  load()
}
