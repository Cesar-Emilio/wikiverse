import '../../shell/app.js'
import { ApiError } from '../../core/api.js'
import { $ } from '../../core/dom.js'
import { EMAIL_PATTERN, setFormAlert, setSending, showFieldErrors } from '../../core/forms.js'
import { guestOnly, register } from '../../core/session.js'

const USERNAME_PATTERN = /^[A-Za-z0-9_.-]{3,30}$/

function validate({ username, email, password }) {
  const errors = {}
  if (!USERNAME_PATTERN.test(username)) {
    errors.username = 'Usa de 3 a 30 caracteres: letras, números, punto, guion o guion bajo'
  }
  if (!EMAIL_PATTERN.test(email)) errors.email = 'Escribe un correo válido, por ejemplo nombre@correo.com'
  if (password.length < 8 || !/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    errors.password = 'La contraseña necesita al menos 8 caracteres, con letras y números'
  }
  return errors
}

if (guestOnly()) {
  const form = $('#register-form')

  form.addEventListener('submit', async (event) => {
    event.preventDefault()
    const data = {
      username: form.username.value.trim(),
      email: form.email.value.trim(),
      password: form.password.value,
    }

    const errors = validate(data)
    showFieldErrors(form, errors)
    setFormAlert(form, '')
    if (Object.keys(errors).length > 0) return

    setSending(form, true, 'Creando cuenta…')
    try {
      await register(data)
      location.replace('./')
    } catch (error) {
      if (error instanceof ApiError) {
        showFieldErrors(form, error.fields)
        setFormAlert(form, error.message)
      } else {
        setFormAlert(form, 'No se pudo crear la cuenta.')
      }
      setSending(form, false)
    }
  })
}
