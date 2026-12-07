import { $, $$, h } from '/js/core/dom.js'

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** Muestra los errores de cada campo junto a su input y marca los inválidos. */
export function showFieldErrors(form, errors) {
  for (const input of $$('input[name], select[name], textarea[name]', form)) {
    const message = errors[input.name]
    const errorEl = $(`#${input.name}-error`, form)
    const hintEl = $(`#${input.name}-hint`, form)
    if (message) {
      input.setAttribute('aria-invalid', 'true')
    } else {
      input.removeAttribute('aria-invalid')
    }
    if (errorEl) {
      errorEl.textContent = message ?? ''
      errorEl.hidden = !message
    }
    if (hintEl) hintEl.hidden = Boolean(message)
  }
  const firstInvalid = $('[aria-invalid="true"]', form)
  firstInvalid?.focus()
}

export function setFormAlert(form, message) {
  const alert = $('[data-form-alert]', form)
  alert.textContent = message
  alert.hidden = !message
}

/** Deshabilita el botón mientras se envía y cambia su texto. */
export function setSending(form, sending, sendingLabel) {
  const button = $('button[type="submit"]', form)
  button.dataset.label ??= button.textContent
  button.dataset.sending = sending ? 'true' : ''
  button.textContent = sending ? sendingLabel : button.dataset.label
  button.disabled = sending || !navigator.onLine
}

/**
 * Crea un campo con su etiqueta, ayuda y espacio para el error. El error se busca por
 * el id `${name}-error`, igual que en los formularios de login y registro.
 */
export function field({ name, label, type = 'text', value = '', hint = null, as = 'input', options = [], ...attrs }) {
  const id = `campo-${name}`
  const describedBy = [hint && `${name}-hint`, `${name}-error`].filter(Boolean).join(' ')
  let control
  if (as === 'select') {
    control = h('select', { id, name, 'aria-describedby': describedBy, ...attrs },
      options.map((option) => h('option', {
        value: option.value,
        selected: String(option.value) === String(value ?? ''),
      }, option.label)))
  } else if (as === 'textarea') {
    control = h('textarea', { id, name, 'aria-describedby': describedBy, ...attrs })
    control.value = value ?? ''
  } else {
    control = h('input', { id, name, type, 'aria-describedby': describedBy, ...attrs })
    control.value = value ?? ''
  }
  return h('div', { class: 'field' },
    h('label', { for: id }, label),
    control,
    hint && h('p', { class: 'field__hint', id: `${name}-hint` }, hint),
    h('p', { class: 'field__error', id: `${name}-error`, hidden: true }))
}

/** Casilla de verificación con su texto. */
export function checkbox({ name, label, checked = false, value = 'true' }) {
  return h('label', { class: 'check' },
    h('input', { type: 'checkbox', name, value, checked }),
    h('span', {}, label))
}

/** Grupo de casillas para elegir varios elementos de un catálogo. */
export function checkGroup({ name, legend, items, selected = [], empty = 'No hay opciones todavía.' }) {
  const chosen = new Set(selected.map(String))
  return h('fieldset', { class: 'choices' },
    h('legend', {}, legend),
    items.length
      ? h('div', { class: 'choices__list' },
        items.map((item) => checkbox({ name, label: item.name, value: item.id, checked: chosen.has(String(item.id)) })))
      : h('p', { class: 'muted' }, empty))
}

/** Valores marcados de un grupo de casillas, como números. */
export function checkedIds(form, name) {
  return $$(`input[name="${name}"]:checked`, form).map((input) => Number(input.value))
}

/** Primer mensaje de los errores por campo (útil en listas como los pasos de una guía). */
export function firstFieldMessage(fields) {
  return Object.values(fields ?? {})[0] ?? null
}
