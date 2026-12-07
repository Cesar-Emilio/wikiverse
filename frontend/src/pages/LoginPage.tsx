import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/useAuth'
import { Field } from '../components/Field'
import { useOnlineStatus } from '../hooks/useOnlineStatus'
import { ApiError } from '../lib/api'
import { AuthLayout } from './AuthLayout'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const online = useOnlineStatus()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState('')
  const [sending, setSending] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const found: Record<string, string> = {}
    if (!EMAIL_PATTERN.test(email.trim())) found.email = 'Escribe un correo válido, por ejemplo nombre@correo.com'
    if (!password) found.password = 'Escribe tu contraseña'
    setErrors(found)
    setFormError('')
    if (Object.keys(found).length > 0) return

    setSending(true)
    try {
      await login(email.trim(), password)
      const from = (location.state as { from?: string } | null)?.from
      navigate(from ?? '/', { replace: true })
    } catch (error) {
      if (error instanceof ApiError) {
        setErrors(error.fields)
        setFormError(error.message)
      } else {
        setFormError('No se pudo iniciar sesión.')
      }
    } finally {
      setSending(false)
    }
  }

  return (
    <AuthLayout>
      <form className="auth__form" onSubmit={handleSubmit} noValidate>
        <h2>Inicia sesión</h2>
        <p className="auth__lead">Usa el correo con el que te registraste.</p>
        {formError && <p className="alert" role="alert">{formError}</p>}
        <Field label="Correo" type="email" autoComplete="email" value={email}
          onChange={(e) => setEmail(e.target.value)} error={errors.email} />
        <Field label="Contraseña" type="password" autoComplete="current-password" value={password}
          onChange={(e) => setPassword(e.target.value)} error={errors.password} />
        <button className="button button--primary button--block" type="submit" disabled={sending || !online}>
          {sending ? 'Iniciando sesión…' : 'Iniciar sesión'}
        </button>
        <p className="auth__switch">¿Aún no tienes cuenta? <Link to="/registro">Crea una</Link></p>
      </form>
    </AuthLayout>
  )
}
