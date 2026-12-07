import { api } from '/js/core/api.js'
import { h } from '/js/core/dom.js'
import { errorMessage } from '/js/core/ui.js'

/** Botón para seguir o dejar de seguir un juego. */
export function followButton(game, { onChange = () => {}, onError = () => {} } = {}) {
  let followed = game.followed
  const button = h('button', {
    type: 'button',
    class: 'button button--small follow-button',
    'data-requires-online': true,
    disabled: !navigator.onLine,
  })

  function paint() {
    button.textContent = followed ? '✓ Siguiendo' : '+ Seguir'
    button.setAttribute('aria-pressed', String(followed))
    button.setAttribute('aria-label', `${followed ? 'Dejar de seguir' : 'Seguir'} ${game.name}`)
    button.classList.toggle('is-on', followed)
  }

  button.addEventListener('click', async () => {
    button.disabled = true
    try {
      await api(`/api/me/games/${game.id}`, { method: followed ? 'DELETE' : 'PUT' })
      followed = !followed
      game.followed = followed
      onChange(followed)
    } catch (error) {
      onError(errorMessage(error, 'No se pudo actualizar.'))
    }
    paint()
    button.disabled = !navigator.onLine
  })
  paint()
  return button
}
