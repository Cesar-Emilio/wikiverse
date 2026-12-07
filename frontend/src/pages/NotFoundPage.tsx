import { Link } from 'react-router'

export function NotFoundPage() {
  return (
    <main className="not-found">
      <h1>Esta página no existe</h1>
      <p>Revisa la dirección o vuelve al inicio.</p>
      <Link className="button button--primary" to="/">Ir al inicio</Link>
    </main>
  )
}
