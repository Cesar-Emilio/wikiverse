import '../../shell/app.js'
import { ApiError } from '../../core/api.js'
import { $ } from '../../core/dom.js'
import { EMAIL_PATTERN, setFormAlert, setSending, showFieldErrors } from '../../core/forms.js'
import { guestOnly, login, safeRedirectTarget } from '../../core/session.js'

if (guestOnly()) {
  const form = $('#login-form')

  form.addEventListener('submit', async (event) => {
    event.preventDefault()
    const email = form.email.value.trim()
    const password = form.password.value

    const errors = {}
    if (!EMAIL_PATTERN.test(email)) errors.email = 'Escribe un correo válido, por ejemplo nombre@correo.com'
    if (!password) errors.password = 'Escribe tu contraseña'
    showFieldErrors(form, errors)
    setFormAlert(form, '')
    if (Object.keys(errors).length > 0) return

    setSending(form, true, 'Iniciando sesión…')
    try {
      await login(email, password)
      const from = new URLSearchParams(location.search).get('from')
      location.replace(safeRedirectTarget(from))
    } catch (error) {
      if (error instanceof ApiError) {
        showFieldErrors(form, error.fields)
        setFormAlert(form, error.message)
      } else {
        setFormAlert(form, 'No se pudo iniciar sesión.')
      }
      setSending(form, false)
    }
  })
}
