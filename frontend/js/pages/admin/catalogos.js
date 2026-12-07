import '../../shell/app.js'
import { api } from '../../core/api.js'
import { confirmDialog, openFormDialog } from '../../core/dialog.js'
import { $, h } from '../../core/dom.js'
import { field } from '../../core/forms.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'
import { errorMessage } from '../../core/ui.js'

const CATALOGS = [
  {
    endpoint: '/api/admin/platforms', title: 'Plataformas', newLabel: 'Nueva plataforma', example: 'Ej. Steam Deck',
  },
  {
    endpoint: '/api/admin/genres', title: 'Géneros', newLabel: 'Nuevo género', example: 'Ej. Metroidvania',
  },
]

/** Panel con alta, cambio de nombre y eliminación para un catálogo de nombres. */
function catalogPanel(catalog) {
  let items = []
  const headingId = `titulo-${catalog.title.toLowerCase()}`
  const list = h('ul', { class: 'catalog-list', 'aria-labelledby': headingId })
  const errorEl = h('p', { class: 'alert', role: 'alert', hidden: true })
  const notice = h('p', { class: 'notice', role: 'status', 'aria-live': 'polite' })
  const input = h('input', {
    class: 'input', name: 'name', maxlength: 60, required: true, placeholder: catalog.example, 'aria-label': catalog.newLabel,
  })
  const addButton = h('button', { type: 'submit', class: 'button button--primary', 'data-requires-online': true }, 'Agregar')

  function setError(message) {
    errorEl.textContent = message ?? ''
    errorEl.hidden = !message
  }

  function render() {
    if (!items.length) {
      list.replaceChildren(h('li', { class: 'catalog-list__empty' }, `Aún no hay ${catalog.title.toLowerCase()}.`))
      return
    }
    list.replaceChildren(...items.map((item) => h('li', { class: 'catalog-list__item' },
      h('span', { class: 'catalog-list__name' }, item.name),
      h('div', { class: 'row-actions' },
        h('button', {
          type: 'button', class: 'button button--small', 'aria-label': `Renombrar ${item.name}`, onClick: () => rename(item),
        }, 'Renombrar'),
        h('button', {
          type: 'button', class: 'button button--small button--danger-quiet', 'aria-label': `Eliminar ${item.name}`, onClick: () => remove(item),
        }, 'Eliminar')))))
  }

  const sort = () => items.sort((a, b) => a.name.localeCompare(b.name, 'es'))

  async function add(event) {
    event.preventDefault()
    setError('')
    notice.textContent = ''
    const name = input.value.trim()
    if (!name) {
      setError('Escribe un nombre.')
      input.focus()
      return
    }
    addButton.disabled = true
    try {
      const created = await api(catalog.endpoint, { method: 'POST', body: { name } })
      items.push(created)
      sort()
      render()
      input.value = ''
      notice.textContent = `Se agregó «${created.name}».`
    } catch (error) {
      setError(errorMessage(error, 'No se pudo agregar.'))
    } finally {
      addButton.disabled = !navigator.onLine
      input.focus()
    }
  }

  async function rename(item) {
    const updated = await openFormDialog({
      title: `Renombrar «${item.name}»`,
      body: field({ name: 'name', label: 'Nombre', value: item.name, maxlength: 60, required: true }),
      onSubmit: (form) => api(`${catalog.endpoint}/${item.id}`, { method: 'PUT', body: { name: form.elements.name.value.trim() } }),
    })
    if (updated) {
      items = items.map((it) => (it.id === updated.id ? updated : it))
      sort()
      render()
      notice.textContent = `Se renombró a «${updated.name}».`
    }
  }

  async function remove(item) {
    const removed = await confirmDialog({
      title: `¿Eliminar «${item.name}»?`,
      message: 'Solo se puede eliminar si ningún juego lo tiene asignado.',
      onConfirm: () => api(`${catalog.endpoint}/${item.id}`, { method: 'DELETE' }),
    })
    if (removed) {
      items = items.filter((it) => it.id !== item.id)
      render()
      notice.textContent = `Se eliminó «${item.name}».`
    }
  }

  async function load() {
    list.replaceChildren(h('li', { class: 'catalog-list__empty' }, 'Cargando…'))
    try {
      items = await api(catalog.endpoint)
      render()
    } catch (error) {
      list.replaceChildren()
      setError(errorMessage(error, 'No se pudo cargar el catálogo.'))
    }
  }

  load()
  return h('section', { class: 'panel', 'aria-labelledby': headingId },
    h('h2', { id: headingId }, catalog.title),
    h('form', { class: 'inline-form', novalidate: true, onSubmit: add }, input, addButton),
    errorEl,
    notice,
    list)
}

const user = requireUser(['SUPERADMIN'])
if (user) {
  renderTopbar(user)
  $('[data-content]').replaceChildren(...CATALOGS.map(catalogPanel))
}
