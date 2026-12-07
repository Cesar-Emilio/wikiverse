import { h } from '/js/core/dom.js'

const SVG_NS = 'http://www.w3.org/2000/svg'

/** Íconos de línea de 24×24 que toman el color del texto. */
const ICONS = {
  user: ['M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z', 'M4.5 20a7.5 7.5 0 0 1 15 0'],
  chevron: ['m6 9 6 6 6-6'],
  search: ['M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14Z', 'm20 20-3.5-3.5'],
  clock: ['M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Z', 'M12 7v5l3 2'],
  star: ['m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1-4.4-4.3 6.1-.9Z'],
  logout: ['M15 4h3a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-3', 'M10 17l5-5-5-5', 'M15 12H4'],
  grid: ['M4 4h6v6H4Z', 'M14 4h6v6h-6Z', 'M4 14h6v6H4Z', 'M14 14h6v6h-6Z'],
  home: ['M4 11 12 4l8 7', 'M6 10v10h12V10'],
  heart: ['M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10Z'],
}

export function icon(name, size = 20) {
  const svg = document.createElementNS(SVG_NS, 'svg')
  for (const [key, value] of Object.entries({
    viewBox: '0 0 24 24', width: size, height: size, fill: 'none', stroke: 'currentColor',
    'stroke-width': 2, 'stroke-linecap': 'round', 'stroke-linejoin': 'round', 'aria-hidden': 'true', class: 'icon',
  })) svg.setAttribute(key, value)
  for (const d of ICONS[name]) {
    const path = document.createElementNS(SVG_NS, 'path')
    path.setAttribute('d', d)
    svg.append(path)
  }
  return svg
}

const openMenus = new Set()

function closeAll(except = null) {
  for (const menu of openMenus) if (menu !== except) menu.close()
}

document.addEventListener('click', (event) => {
  for (const menu of openMenus) if (!menu.root.contains(event.target)) menu.close()
})

/**
 * Menú desplegable accesible: el botón indica si está abierto (aria-expanded), se cierra con
 * Escape, al hacer clic fuera o al salir con el teclado, y las flechas recorren sus opciones.
 */
export function dropdown({ trigger, items, className = '', label, align = 'start' }) {
  const panel = h('div', { class: `dropdown__panel dropdown__panel--${align}`, role: 'menu', 'aria-label': label }, items)
  for (const item of panel.querySelectorAll('a, button')) item.setAttribute('role', 'menuitem')
  trigger.setAttribute('aria-haspopup', 'menu')
  trigger.setAttribute('aria-expanded', 'false')
  const root = h('div', { class: `dropdown ${className}` }, trigger, panel)

  const menu = {
    root,
    open() {
      closeAll(menu)
      root.dataset.open = ''
      trigger.setAttribute('aria-expanded', 'true')
      openMenus.add(menu)
    },
    close({ focus = false } = {}) {
      delete root.dataset.open
      trigger.setAttribute('aria-expanded', 'false')
      openMenus.delete(menu)
      if (focus) trigger.focus()
    },
  }
  const options = () => [...panel.querySelectorAll('[role="menuitem"]')]

  trigger.addEventListener('click', (event) => {
    // Si el disparador es un enlace, el clic navega; solo en pantallas táctiles (sin hover)
    // el primer toque abre el menú, porque ahí no hay otra forma de verlo
    if (trigger.tagName === 'A') {
      if (root.dataset.open === undefined && matchMedia('(hover: none)').matches) {
        event.preventDefault()
        menu.open()
      }
      return
    }
    if (root.dataset.open === undefined) menu.open()
    else menu.close()
  })
  trigger.addEventListener('keydown', (event) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      menu.open()
      options()[0]?.focus()
    }
  })
  panel.addEventListener('keydown', (event) => {
    const list = options()
    const index = list.indexOf(document.activeElement)
    if (event.key === 'Escape') {
      menu.close({ focus: true })
    } else if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault()
      const step = event.key === 'ArrowDown' ? 1 : -1
      list[(index + step + list.length) % list.length]?.focus()
    } else if (event.key === 'Home' || event.key === 'End') {
      event.preventDefault()
      list.at(event.key === 'Home' ? 0 : -1)?.focus()
    }
  })
  root.addEventListener('focusout', (event) => {
    if (!root.contains(event.relatedTarget)) menu.close()
  })
  trigger.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') menu.close()
  })
  return root
}
