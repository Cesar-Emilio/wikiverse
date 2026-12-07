import '../../shell/app.js'
import { api } from '../../core/api.js'
import { confirmDialog, openFormDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { checkbox, field } from '../../core/forms.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import {
  alertText, emptyState, errorMessage, loadingText, params, STATUS_LABELS, statusPill,
} from '../../core/ui.js'

const content = $('[data-content]')
const notice = $('[data-notice]')
const gameFilter = $('[data-game-filter]')
let wikis = []
let games = []

function wikiForm(wiki) {
  const selectedGame = wiki?.gameId ?? (gameFilter.value || games[0]?.id)
  return [
    field({
      name: 'gameId', label: 'Juego', as: 'select', value: selectedGame, options: games.map((g) => ({ value: g.id, label: g.name })),
    }),
    field({
      name: 'apiUrl',
      label: 'Dirección de la API',
      type: 'url',
      value: wiki?.apiUrl,
      required: true,
      placeholder: 'https://es.minecraft.wiki/api.php',
      hint: 'Termina en api.php. Wikiverse consulta la wiki para obtener su nombre, idioma y formato de enlaces.',
    }),
    h('div', { class: 'form-row' },
      field({
        name: 'status',
        label: 'Estado',
        as: 'select',
        value: wiki?.status ?? 'VIGENTE',
        options: Object.entries(STATUS_LABELS).map(([value, label]) => ({ value, label })),
        hint: 'Vigente: la que mantiene la comunidad hoy.',
      }),
      field({ name: 'license', label: 'Licencia', value: wiki?.license ?? 'CC BY-SA', maxlength: 40, required: true })),
    checkbox({ name: 'active', label: 'Disponible para buscar y leer', checked: wiki?.active ?? true }),
  ]
}

async function editWiki(wiki = null) {
  notice.textContent = ''
  const saved = await openFormDialog({
    title: wiki ? `Editar ${wiki.siteName}` : 'Conectar wiki',
    description: wiki ? null : 'Agrega la wiki de un juego a partir de la dirección de su API de MediaWiki.',
    body: wikiForm(wiki),
    submitLabel: wiki ? 'Guardar cambios' : 'Conectar',
    sendingLabel: 'Consultando la wiki…',
    onSubmit: (form) => api(wiki ? `/api/admin/wikis/${wiki.id}` : '/api/admin/wikis', {
      method: wiki ? 'PUT' : 'POST',
      body: {
        gameId: Number(form.elements.gameId.value),
        apiUrl: form.elements.apiUrl.value.trim(),
        status: form.elements.status.value,
        license: form.elements.license.value.trim(),
        active: form.elements.active.checked,
      },
    }),
  })
  if (!saved) return
  wikis = wiki ? wikis.map((w) => (w.id === saved.id ? saved : w)) : [...wikis, saved]
  render()
  notice.textContent = wiki ? `Se guardaron los cambios de ${saved.siteName}.` : `Se conectó ${saved.siteName} (${saved.host}).`
}

async function removeWiki(wiki) {
  notice.textContent = ''
  const removed = await confirmDialog({
    title: `¿Eliminar ${wiki.siteName}?`,
    message: 'Si hay guías, checklists o páginas guardadas que la usan no se podrá eliminar: en ese caso desactívala.',
    onConfirm: () => api(`/api/admin/wikis/${wiki.id}`, { method: 'DELETE' }),
  })
  if (removed) {
    wikis = wikis.filter((w) => w.id !== wiki.id)
    render()
    notice.textContent = `Se eliminó ${wiki.siteName}.`
  }
}

function row(wiki) {
  return h('tr', { class: wiki.active ? null : 'is-inactive' },
    h('td', {},
      h('span', { class: 'data-table__name' }, wiki.siteName),
      h('a', {
        class: 'data-table__sub', href: `https://${wiki.host}`, target: '_blank', rel: 'noopener noreferrer',
      }, wiki.host)),
    h('td', {}, wiki.gameName),
    h('td', {}, wiki.language?.toUpperCase() ?? '—'),
    h('td', {}, statusPill(wiki.status)),
    h('td', {}, wiki.license),
    h('td', {}, h('span', { class: `pill ${wiki.active ? 'pill--ok' : 'pill--off'}` }, wiki.active ? 'Activa' : 'Inactiva')),
    h('td', {},
      h('div', { class: 'row-actions' },
        h('button', { type: 'button', class: 'button button--small', 'aria-label': `Editar ${wiki.siteName}`, onClick: () => editWiki(wiki) }, 'Editar'),
        h('button', {
          type: 'button', class: 'button button--small button--danger-quiet', 'aria-label': `Eliminar ${wiki.siteName}`, onClick: () => removeWiki(wiki),
        }, 'Eliminar'))))
}

function render() {
  if (!games.length) {
    content.replaceChildren(emptyState('Primero registra un juego', 'Cada wiki pertenece a un juego.',
      h('a', { class: 'button button--primary', href: 'pages/admin/juegos.html' }, 'Ir a juegos')))
    return
  }
  const gameId = Number(gameFilter.value) || null
  const visible = wikis
    .filter((wiki) => !gameId || wiki.gameId === gameId)
    .sort((a, b) => a.gameName.localeCompare(b.gameName, 'es') || a.siteName.localeCompare(b.siteName, 'es'))
  content.replaceChildren(visible.length
    ? h('div', { class: 'table-wrap' },
      h('table', { class: 'data-table' },
        h('thead', {}, h('tr', {},
          ['Wiki', 'Juego', 'Idioma', 'Estado', 'Licencia', 'Disponible', 'Acciones']
            .map((label) => h('th', { scope: 'col' }, label)))),
        h('tbody', {}, visible.map(row))))
    : emptyState('Sin wikis conectadas', 'Conecta la wiki que mantiene la comunidad y, si existe, la copia antigua para avisar que está abandonada.'))
}

async function load() {
  content.replaceChildren(loadingText('Cargando wikis…'))
  try {
    ;[wikis, games] = await Promise.all([api('/api/admin/wikis'), api('/api/admin/games')])
    gameFilter.append(...games.map((game) => h('option', { value: game.id, selected: params.get('juego') === String(game.id) }, game.name)))
    $('[data-new]').disabled = !games.length
    render()
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudieron cargar las wikis.')))
  }
}

const user = requireUser(['SUPERADMIN'])
if (user) {
  renderTopbar(user)
  $('[data-new]').addEventListener('click', () => editWiki())
  gameFilter.addEventListener('change', () => {
    const url = new URL(location.href)
    if (gameFilter.value) url.searchParams.set('juego', gameFilter.value)
    else url.searchParams.delete('juego')
    history.replaceState(null, '', url)
    render()
  })
  load()
}
