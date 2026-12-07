import '../app.js'
import { $, $$ } from '../dom.js'
import { requireUser } from '../session.js'
import { renderTopbar } from '../shell.js'

const INTRO = {
  SUPERADMIN: 'Administras los catálogos de Wikiverse y las cuentas de los usuarios.',
  CURADOR: 'Preparas guías, checklists y páginas destacadas para los juegos que tienes asignados.',
  JUGADOR: 'Busca en las wikis de tus juegos, guarda páginas para leerlas sin conexión y lleva tu progreso.',
}

const user = requireUser()
if (user) {
  renderTopbar(user)
  $('[data-greeting]').textContent = `Hola, ${user.username}`
  $('[data-intro]').textContent = INTRO[user.role]
  for (const block of $$('[data-for-role]')) {
    block.hidden = !block.dataset.forRole.split(' ').includes(user.role)
  }
}
