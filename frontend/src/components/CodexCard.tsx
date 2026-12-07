/**
 * Tarjeta de muestra con forma de "tooltip" de objeto: enseña qué hace Wikiverse
 * (elegir la wiki vigente de cada juego) con un ejemplo real.
 */
export function CodexCard() {
  return (
    <figure className="codex-card" aria-label="Ejemplo de una página de wiki en Wikiverse">
      <div className="codex-card__head">
        <svg className="codex-card__icon" viewBox="0 0 32 32" aria-hidden="true">
          <path d="M16 6 L6 12 L9 26 L16 20 L23 26 L26 12 Z" fill="#7c6bd6" stroke="#eef0f5" strokeWidth="1.5" strokeLinejoin="round" />
          <path d="M16 6 L16 20" stroke="#eef0f5" strokeWidth="1.5" />
        </svg>
        <div>
          <p className="codex-card__title">Élitros</p>
          <p className="codex-card__game">Objeto de Minecraft</p>
        </div>
      </div>
      <p className="codex-card__body">
        Alas que permiten planear desde lugares altos. Se consiguen en los barcos de las ciudades del End.
      </p>
      <ul className="codex-card__sources" aria-label="Fuentes">
        <li className="source source--official">
          <span>minecraft.wiki</span>
          <span className="source__state">Wiki vigente</span>
        </li>
        <li className="source source--stale">
          <span>minecraft.fandom.com</span>
          <span className="source__state">Sin mantenimiento</span>
        </li>
      </ul>
    </figure>
  )
}
