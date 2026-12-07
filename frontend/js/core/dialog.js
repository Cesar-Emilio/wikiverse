import { ApiError } from '/js/core/api.js'
import { $, h } from '/js/core/dom.js'
import { setFormAlert, setSending, showFieldErrors } from '/js/core/forms.js'

/**
 * Abre una ventana modal con un formulario. `onSubmit` recibe el formulario y puede
 * lanzar ApiError: sus mensajes se muestran dentro de la ventana sin cerrarla.
 * Devuelve una promesa con el resultado de `onSubmit`, o null si se canceló.
 */
export function openFormDialog({
  title, description = null, body = [], submitLabel = 'Guardar', sendingLabel = 'Guardando…',
  danger = false, wide = false, onSubmit,
}) {
  return new Promise((resolve) => {
    let result = null
    const titleId = `modal-titulo-${Date.now()}`

    const form = h('form', { class: 'modal__form', novalidate: true },
      h('header', { class: 'modal__header' },
        h('h2', { id: titleId }, title),
        description && h('p', { class: 'muted' }, description)),
      h('p', { class: 'alert', role: 'alert', 'data-form-alert': true, hidden: true }),
      h('div', { class: 'modal__body' }, body),
      h('footer', { class: 'modal__actions' },
        h('button', { type: 'button', class: 'button button--ghost', onClick: () => dialog.close() }, 'Cancelar'),
        h('button', {
          type: 'submit',
          class: `button ${danger ? 'button--danger' : 'button--primary'}`,
          'data-requires-online': true,
          disabled: !navigator.onLine,
        }, submitLabel)))

    const dialog = h('dialog', { class: `modal${wide ? ' modal--wide' : ''}`, 'aria-labelledby': titleId }, form)

    form.addEventListener('submit', async (event) => {
      event.preventDefault()
      setFormAlert(form, '')
      showFieldErrors(form, {})
      setSending(form, true, sendingLabel)
      try {
        result = (await onSubmit(form)) ?? true
        dialog.close()
      } catch (error) {
        if (error instanceof ApiError) {
          showFieldErrors(form, error.fields)
          if (!Object.keys(error.fields).length || !$('[aria-invalid="true"]', form)) {
            setFormAlert(form, error.message)
          }
        } else {
          setFormAlert(form, 'Algo salió mal. Intenta de nuevo.')
          console.error(error)
        }
      } finally {
        if (dialog.open) setSending(form, false)
      }
    })

    dialog.addEventListener('close', () => {
      dialog.remove()
      resolve(result)
    })

    document.body.append(dialog)
    dialog.showModal()
    // Enfoca el primer campo editable, o el botón principal si solo es una confirmación
    const first = form.querySelector('.modal__body input:not([type="checkbox"]), .modal__body select, .modal__body textarea')
    ;(first ?? form.querySelector('button[type="submit"]')).focus()
  })
}

/** Confirmación antes de una acción irreversible, como eliminar. */
export function confirmDialog({ title, message, confirmLabel = 'Eliminar', onConfirm }) {
  return openFormDialog({
    title,
    body: h('p', {}, message),
    submitLabel: confirmLabel,
    sendingLabel: 'Eliminando…',
    danger: true,
    onSubmit: onConfirm,
  })
}
