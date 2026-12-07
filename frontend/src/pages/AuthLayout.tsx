import type { ReactNode } from 'react'
import { CodexCard } from '../components/CodexCard'
import { Logo } from '../components/Logo'
import { OfflineBanner } from '../components/OfflineBanner'
import './auth.css'

export function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="auth">
      <aside className="auth__showcase">
        <Logo />
        <div className="auth__pitch">
          <h1>Las wikis de tus juegos, en un solo lugar.</h1>
          <p>
            Buscamos en la wiki vigente de cada juego y te mostramos la página sin anuncios.
            Guárdala y consúltala aunque estés sin internet.
          </p>
        </div>
        <CodexCard />
      </aside>
      <main className="auth__panel">
        <div className="auth__mobile-brand"><Logo /></div>
        <OfflineBanner />
        {children}
      </main>
    </div>
  )
}
