/**
 * Crea elementos del DOM. El texto siempre se inserta como nodo de texto,
 * nunca como HTML, para que los datos de los usuarios no puedan inyectar código.
 */
/**
 * Ruta de la página abierta relativa a la raíz de la app: '' en el inicio, 'pages/foro/foro.html', etc.
 * La raíz cambia según dónde se publique (/, /wikiverse/, /wikiverse-test/), por eso se toma de <base>.
 */
export function appPath() {
  const root = new URL(document.baseURI).pathname
  return location.pathname.startsWith(root) ? location.pathname.slice(root.length) : location.pathname
}

export function h(tag, attrs = {}, ...children) {
  const element = document.createElement(tag)
  for (const [key, value] of Object.entries(attrs)) {
    if (value === false || value === null || value === undefined) continue
    if (key === 'class') {
      element.className = value
    } else if (key.startsWith('on') && typeof value === 'function') {
      element.addEventListener(key.slice(2).toLowerCase(), value)
    } else {
      element.setAttribute(key, value === true ? '' : String(value))
    }
  }
  element.append(...children.flat().filter((child) => child !== null && child !== undefined && child !== false))
  return element
}

export const $ = (selector, root = document) => root.querySelector(selector)
export const $$ = (selector, root = document) => [...root.querySelectorAll(selector)]
