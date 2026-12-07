import '../app.js'
import { api } from '../api.js'
import { confirmDialog, openFormDialog } from '../dialog.js'
import { $, h } from '../dom.js'
import { checkbox, checkedIds, checkGroup, field } from '../forms.js'
import { requireUser } from '../session.js'
import { renderTopbar } from '../shell.js'
import { alertText, emptyState, errorMessage, gameCover, loadingText } from '../ui.js'

const content = $('[data-content]')
const notice = $('[data-notice]')
let games = []
let catalogs = { genres: [], platforms: [], curators: [] }
let filter = ''

const names = (items) => items.map((item) => item.name).join(', ') || '—'

function gameForm(game) {
  return [
    field({ name: 'name', label: 'Nombre', value: game?.name, maxlength: 80, required: true }),
    h('div', { class: 'form-row' },
      field({
        name: 'releaseYear', label: 'Año de lanzamiento', type: 'number', value: game?.releaseYear, min: 1970, max: 2100, inputmode: 'numeric',
      }),
      field({
        name: 'coverUrl', label: 'Portada (opcional)', type: 'url', value: game?.coverUrl, hint: 'Dirección https de una imagen.', placeholder: 'https://…',
      })),
    field({
      name: 'description', label: 'Descripción', as: 'textarea', value: game?.description, maxlength: 500, rows: 3,
    }),
    checkGroup({
      name: 'genreIds', legend: 'Géneros', items: catalogs.genres, selected: game?.genres.map((g) => g.id) ?? [], empty: 'Primero registra géneros en «Plataformas y géneros».',
    }),
    checkGroup({
      name: 'platformIds', legend: 'Plataformas', items: catalogs.platforms, selected: game?.platforms.map((p) => p.id) ?? [], empty: 'Primero registra plataformas en «Plataformas y géneros».',
    }),
    checkGroup({
      name: 'curatorIds', legend: 'Curadores', items: catalogs.curators, selected: game?.curators.map((c) => c.id) ?? [], empty: 'No hay curadores. Asigna el rol en «Usuarios».',
    }),
    checkbox({ name: 'active', label: 'Visible para los jugadores', checked: game?.active ?? true }),
  ]
}

function readGame(form) {
  const year = form.elements.releaseYear.value.trim()
  return {
    name: form.elements.name.value.trim(),
    releaseYear: year ? Number(year) : null,
    coverUrl: form.elements.coverUrl.value.trim(),
    description: form.elements.description.value.trim(),
    genreIds: checkedIds(form, 'genreIds'),
    platformIds: checkedIds(form, 'platformIds'),
    curatorIds: checkedIds(form, 'curatorIds'),
    active: form.elements.active.checked,
  }
}

async function editGame(game = null) {
  notice.textContent = ''
  const saved = await openFormDialog({
    title: game ? `Editar ${game.name}` : 'Nuevo juego',
    wide: true,
    body: gameForm(game),
    submitLabel: game ? 'Guardar cambios' : 'Registrar juego',
    onSubmit: (form) => api(game ? `/api/admin/games/${game.id}` : '/api/admin/games', {
      method: game ? 'PUT' : 'POST',
      body: readGame(form),
    }),
  })
  if (!saved) return
  games = game ? games.map((g) => (g.id === saved.id ? saved : g)) : [...games, saved]
  games.sort((a, b) => a.name.localeCompare(b.name, 'es'))
  render()
  notice.textContent = game ? `Se guardaron los cambios de ${saved.name}.` : `Se registró ${saved.name}. Ahora conecta sus wikis.`
}

async function removeGame(game) {
  notice.textContent = ''
  const removed = await confirmDialog({
    title: `¿Eliminar ${game.name}?`,
    message: 'Se eliminará el juego. Si ya tiene wikis, guías o páginas guardadas no se podrá: en ese caso desactívalo.',
    onConfirm: () => api(`/api/admin/games/${game.id}`, { method: 'DELETE' }),
  })
  if (removed) {
    games = games.filter((g) => g.id !== game.id)
    render()
    notice.textContent = `Se eliminó ${game.name}.`
  }
}

function row(game) {
  return h('tr', { class: game.active ? null : 'is-inactive' },
    h('td', {},
      h('div', { class: 'game-cell' },
        gameCover(game, 'cover cover--thumb'),
        h('div', {},
          h('span', { class: 'data-table__name' }, game.name),
          h('span', { class: 'data-table__sub' }, game.releaseYear ?? 'Sin año')))),
    h('td', {}, names(game.genres)),
    h('td', {}, names(game.platforms)),
    h('td', {}, names(game.curators)),
    h('td', {}, h('a', { href: `/admin-wikis.html?juego=${game.id}` }, game.sourceCount === 1 ? '1 wiki' : `${game.sourceCount} wikis`)),
    h('td', {}, h('span', { class: `pill ${game.active ? 'pill--ok' : 'pill--off'}` }, game.active ? 'Activo' : 'Inactivo')),
    h('td', {},
      h('div', { class: 'row-actions' },
        h('button', { type: 'button', class: 'button button--small', 'aria-label': `Editar ${game.name}`, onClick: () => editGame(game) }, 'Editar'),
        h('button', {
          type: 'button', class: 'button button--small button--danger-quiet', 'aria-label': `Eliminar ${game.name}`, onClick: () => removeGame(game),
        }, 'Eliminar'))))
}

function render() {
  if (!games.length) {
    content.replaceChildren(emptyState('Todavía no hay juegos',
      'Registra el primero; después podrás conectar sus wikis y asignarle curadores.'))
    return
  }
  const term = filter.toLocaleLowerCase('es')
  const visible = games.filter((game) => game.name.toLocaleLowerCase('es').includes(term))
  content.replaceChildren(visible.length
    ? h('div', { class: 'table-wrap' },
      h('table', { class: 'data-table' },
        h('thead', {}, h('tr', {},
          ['Juego', 'Géneros', 'Plataformas', 'Curadores', 'Wikis', 'Estado', 'Acciones']
            .map((label) => h('th', { scope: 'col' }, label)))),
        h('tbody', {}, visible.map(row))))
    : h('p', { class: 'muted' }, `Ningún juego coincide con «${filter}».`))
}

async function load() {
  content.replaceChildren(loadingText('Cargando juegos…'))
  try {
    const [gameList, genres, platforms, curators] = await Promise.all([
      api('/api/admin/games'), api('/api/admin/genres'), api('/api/admin/platforms'), api('/api/admin/games/curators'),
    ])
    games = gameList
    catalogs = { genres, platforms, curators }
    $('[data-new]').disabled = false
    render()
  } catch (error) {
    content.replaceChildren(alertText(errorMessage(error, 'No se pudieron cargar los juegos.')))
  }
}

const user = requireUser(['SUPERADMIN'])
if (user) {
  renderTopbar(user)
  $('[data-new]').addEventListener('click', () => editGame())
  $('[data-filter]').addEventListener('input', (event) => {
    filter = event.target.value.trim()
    render()
  })
  load()
}
