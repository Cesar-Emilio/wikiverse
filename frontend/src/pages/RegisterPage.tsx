import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { Field } from '../components/Field'
import { useOnlineStatus } from '../hooks/useOnlineStatus'
import { ApiError } from '../lib/api'
import { AuthLayout } from './AuthLayout'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const USERNAME_PATTERN = /^[A-Za-z0-9_.-]{3,30}$/

type Form = { username: string; email: string; password: string }

function validate({ username, email, password }: Form) {
  const errors: Record<string, string> = {}
  if (!USERNAME_PATTERN.test(username.trim())) {
    errors.username = 'Usa de 3 a 30 caracteres: letras, números, punto, guion o guion bajo'
  }
  if (!EMAIL_PATTERN.test(email.trim())) errors.email = 'Escribe un correo válido, por ejemplo nombre@correo.com'
  if (password.length < 8 || !/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    errors.password = 'La contraseña necesita al menos 8 caracteres, con letras y números'
  }
  return errors
}

export function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const online = useOnlineStatus()
  const [form, setForm] = useState<Form>({ username: '', email: '', password: '' })
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState('')
  const [sending, setSending] = useState(false)

  const update = (key: keyof Form) => (event: ChangeEvent<HTMLInputElement>) =>
    setForm((current) => ({ ...current, [key]: event.target.value }))

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const found = validate(form)
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      await register({ username: form.username.trim(), email: form.email.trim(), password: form.password })
      navigate('/', { replace: true })
    } catch (error) {
      if (error instanceof ApiError) {
        setErrors(error.fields)
        setFormError(error.message)
      } else {
        setFormError('No se pudo crear la cuenta.')
      }
    } finally {
      setSending(false)
    }
  }

  return (
    <AuthLayout>
      <form className="auth__form" onSubmit={handleSubmit} noValidate>
        <h2>Crea tu cuenta</h2>
        <p className="auth__lead">Con tu cuenta puedes guardar páginas y seguir tus juegos.</p>
        {formError && <p className="alert" role="alert">{formError}</p>}
        <Field label="Nombre de usuario" autoComplete="username" value={form.username}
          onChange={update('username')} error={errors.username} />
        <Field label="Correo" type="email" autoComplete="email" value={form.email}
          onChange={update('email')} error={errors.email} />
        <Field label="Contraseña" type="password" autoComplete="new-password" value={form.password}
          onChange={update('password')} error={errors.password}
          hint="Al menos 8 caracteres, con letras y números." />
        <button className="button button--primary button--block" type="submit" disabled={sending || !online}>
          {sending ? 'Creando cuenta…' : 'Crear cuenta'}
        </button>
        <p className="auth__switch">¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link></p>
      </form>
    </AuthLayout>
  )
}
