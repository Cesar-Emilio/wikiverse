import { api, ApiError } from '/js/core/api.js'
import { $, $$, h } from '/js/core/dom.js'
import {
  checkbox, field, setFormAlert, setSending, showFieldErrors,
} from '/js/core/forms.js'
import { alertText, emptyState, errorMessage, loadingText, params, readerHref } from '/js/core/ui.js'

let uid = 0
const nextId = (prefix) => `${prefix}-${++uid}`

/** Lista desplegable con las wikis del juego. */
export function sourceSelect(sources, value, allowNone) {
  const select = h('select', { 'data-source': true, 'data-key': 'sourceId' },
    allowNone && h('option', { value: '' }, 'Sin enlace'),
    sources.map((source) => h('option', { value: source.id, selected: String(source.id) === String(value ?? '') }, source.siteName)))
  return select
}

/** Control con etiqueta propia dentro de una fila (pasos o elementos). */
export function rowField(label, control) {
  const id = nextId('fila')
  control.id = id
  return h('div', { class: 'field' }, h('label', { for: id }, label), control)
}

/**
 * Editor de guías y checklists: datos generales, juego y una lista ordenable de filas.
 * Las diferencias entre ambos se pasan en `config`.
 */
export function mountEditor(config) {
  const content = $('[data-content]')
  const id = Number(params.get('id')) || null
  let games = []
  let dirty = false

  window.addEventListener('beforeunload', (event) => {
    if (dirty) event.preventDefault()
  })

  const currentGame = (form) => games.find((game) => String(game.id) === form.elements.gameId.value)

  function moveButtons(row) {
    const button = (text, label, action) => h('button', {
      type: 'button', class: 'icon-button', 'aria-label': label, title: label, onClick: () => { action(); dirty = true },
    }, text)
    return h('div', { class: 'edit-row__controls' },
      button('↑', 'Subir', () => row.previousElementSibling?.before(row)),
      button('↓', 'Bajar', () => row.nextElementSibling?.after(row)),
      button('✕', 'Quitar', () => {
        const list = row.parentElement
        row.remove()
        if (!list.children.length) list.append(createRow(list.closest('form'), config.emptyRow()))
      }))
  }

  function createRow(form, data) {
    const row = h('li', { class: 'edit-row' })
    if (data.id) row.dataset.id = data.id
    row.append(
      h('div', { class: 'edit-row__head' }, h('span', { class: 'edit-row__number' }), moveButtons(row)),
      h('div', { class: 'edit-row__fields' }, config.rowFields(data, currentGame(form)?.sources ?? [], form)),
      h('p', { class: 'field__error', 'data-row-error': true, hidden: true }))
    return row
  }

  function rowErrors(form, fields) {
    const rows = $$('.edit-row', form)
    rows.forEach((row) => {
      const error = $('[data-row-error]', row)
      error.hidden = true
      $$('[aria-invalid]', row).forEach((input) => input.removeAttribute('aria-invalid'))
    })
    let found = false
    for (const [key, message] of Object.entries(fields)) {
      const match = key.match(/^\w+\[(\d+)\]\.(\w+)$/)
      const row = match && rows[Number(match[1])]
      if (!row) continue
      found = true
      const error = $('[data-row-error]', row)
      error.textContent = message
      error.hidden = false
      $(`[data-key="${match[2]}"]`, row)?.setAttribute('aria-invalid', 'true')
    }
    return found
  }

  async function submit(event) {
    const form = event.currentTarget
    event.preventDefault()
    setFormAlert(form, '')
    showFieldErrors(form, {})
    rowErrors(form, {})
    const body = {
      gameId: Number(form.elements.gameId.value),
      title: form.elements.title.value.trim(),
      [config.descriptionKey]: form.elements[config.descriptionKey].value.trim(),
      published: form.elements.published.checked,
      [config.rowsKey]: $$('.edit-row', form).map((row) => config.readRow(row)),
    }
    setSending(form, true, 'Guardando…')
    try {
      const saved = await api(id ? `/api/curator/${config.kind}/${id}` : `/api/curator/${config.kind}`, {
        method: id ? 'PUT' : 'POST', body,
      })
      dirty = false
      sessionStorage.setItem('wikiverse.notice', `Se guardó «${saved.title}».`)
      location.assign(`/pages/curaduria/curaduria.html?juego=${saved.gameId}`)
    } catch (error) {
      setSending(form, false)
      if (!(error instanceof ApiError)) {
        setFormAlert(form, 'Algo salió mal. Intenta de nuevo.')
        return
      }
      showFieldErrors(form, error.fields)
      const inRows = rowErrors(form, error.fields)
      const general = error.fields[config.rowsKey]
      if (general || inRows || !Object.keys(error.fields).length) {
        setFormAlert(form, general ?? (inRows ? 'Revisa los campos marcados en la lista.' : error.message))
      }
      if (inRows) $('.edit-row [aria-invalid="true"]', form)?.focus()
    }
  }

  function render(existing) {
    const initialGame = existing?.gameId ?? Number(params.get('juego'))
    const gameId = games.some((game) => game.id === initialGame) ? initialGame : games[0].id
    const list = h('ol', { class: 'edit-list' })

    const form = h('form', { class: 'editor', novalidate: true, onSubmit: submit, onInput: () => { dirty = true } },
      h('p', { class: 'alert', role: 'alert', 'data-form-alert': true, hidden: true }),
      h('div', { class: 'panel editor__general' },
        h('div', { class: 'form-row' },
          field({
            name: 'gameId', label: 'Juego', as: 'select', value: gameId, options: games.map((game) => ({ value: game.id, label: game.name })),
          }),
          field({ name: 'title', label: 'Título', value: existing?.title, maxlength: 120, required: true })),
        field({
          name: config.descriptionKey, label: config.descriptionLabel, as: 'textarea', value: existing?.[config.descriptionKey], maxlength: 500, rows: 2,
        }),
        checkbox({ name: 'published', label: 'Publicada: visible para los jugadores', checked: existing?.published ?? false })),
      h('fieldset', { class: 'panel editor__rows' },
        h('legend', {}, config.rowsLegend),
        h('p', { class: 'muted' }, config.rowsHint),
        list,
        h('p', { class: 'field__error', id: `${config.rowsKey}-error`, hidden: true }),
        h('button', {
          type: 'button',
          class: 'button button--ghost',
          onClick: () => {
            const row = createRow(form, config.emptyRow())
            list.append(row)
            row.querySelector('input, select')?.focus()
          },
        }, config.addLabel)),
      h('div', { class: 'editor__actions' },
        h('a', { class: 'button button--quiet', href: `/pages/curaduria/curaduria.html?juego=${gameId}` }, 'Cancelar'),
        h('button', { type: 'submit', class: 'button button--primary', 'data-requires-online': true }, id ? 'Guardar cambios' : 'Crear')))

    const rows = existing?.[config.rowsKey]?.length ? existing[config.rowsKey] : [config.emptyRow()]
    list.append(...rows.map((data) => createRow(form, data)))

    // Al cambiar de juego, las filas solo pueden usar las wikis del juego nuevo
    form.elements.gameId.addEventListener('change', () => {
      const sources = currentGame(form)?.sources ?? []
      for (const select of $$('[data-source]', form)) {
        const allowNone = select.querySelector('option[value=""]') !== null
        const value = select.value
        select.replaceChildren(...sourceSelect(sources, value, allowNone).children)
      }
    })

    content.replaceChildren(
      h('nav', { class: 'breadcrumbs', 'aria-label': 'Ruta' }, h('a', { href: '/pages/curaduria/curaduria.html' }, 'Curaduría'), ` / ${id ? 'Editar' : 'Nueva'}`),
      h('h1', {}, id ? `Editar ${config.singular}` : config.newTitle),
      form)
    form.elements.title.focus()
  }

  async function load() {
    content.replaceChildren(loadingText('Cargando…'))
    try {
      const [gameList, existing] = await Promise.all([
        api('/api/curator/games'),
        id ? api(`/api/curator/${config.kind}/${id}`) : null,
      ])
      games = gameList
      if (!games.length) {
        content.replaceChildren(emptyState('Aún no tienes juegos asignados', 'Pide al SuperAdmin que te asigne un juego.'))
        return
      }
      render(existing)
    } catch (error) {
      content.replaceChildren(alertText(errorMessage(error, 'No se pudo abrir el editor.')),
        h('a', { href: '/pages/curaduria/curaduria.html' }, 'Volver a curaduría'))
    }
  }

  load()
}

/** Enlace para revisar en el lector la página escrita en la fila. */
export function previewLink(row) {
  return h('a', {
    class: 'edit-row__preview',
    href: '#',
    target: '_blank',
    rel: 'noopener',
    onClick: (event) => {
      const source = $('[data-source]', row).value
      const title = $('[data-key="pageTitle"]', row).value.trim()
      if (!source || !title) {
        event.preventDefault()
        return
      }
      event.currentTarget.href = readerHref(source, title)
    },
  }, 'Probar en el lector ↗')
}
