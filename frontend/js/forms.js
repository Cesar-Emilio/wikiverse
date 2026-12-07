import { $, $$ } from './dom.js'

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** Muestra los errores de cada campo junto a su input y marca los inválidos. */
export function showFieldErrors(form, errors) {
  for (const input of $$('input[name]', form)) {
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
