import '../../shell/app.js'
import { $, h } from '../../core/dom.js'
import {
  mountEditor, previewLink, rowField, sourceSelect,
} from '../../features/editor.js'
import { requireUser } from '../../core/session.js'
import { renderTopbar } from '../../shell/shell.js'

const user = requireUser(['CURADOR', 'SUPERADMIN'])
if (user) {
  renderTopbar(user)
  mountEditor({
    kind: 'checklists',
    singular: 'checklist',
    newTitle: 'Nueva checklist',
    descriptionKey: 'description',
    descriptionLabel: 'Descripción',
    rowsKey: 'items',
    rowsLegend: 'Elementos',
    rowsHint: 'Coleccionables, logros o jefes que el jugador puede marcar. El enlace a la wiki es opcional. Editar un elemento conserva el progreso de los jugadores.',
    addLabel: 'Agregar elemento',
    emptyRow: () => ({ label: '', sourceId: null, pageTitle: '' }),
    rowFields(item, sources) {
      const row = h('div', { class: 'edit-row__grid' },
        rowField('Elemento', h('input', {
          type: 'text', 'data-key': 'label', maxlength: 160, value: item.label ?? '', placeholder: 'Ej. Derrotar al Wither',
        })),
        rowField('Wiki (opcional)', sourceSelect(sources, item.sourceId, true)),
        rowField('Página (opcional)', h('input', {
          type: 'text', 'data-key': 'pageTitle', maxlength: 255, value: item.pageTitle ?? '', placeholder: 'Ej. Wither',
        })))
      row.append(previewLink(row))
      return row
    },
    readRow: (row) => {
      const sourceId = Number($('[data-source]', row).value) || null
      const pageTitle = $('[data-key="pageTitle"]', row).value.trim()
      return {
        id: Number(row.dataset.id) || null,
        label: $('[data-key="label"]', row).value.trim(),
        sourceId: sourceId && pageTitle ? sourceId : null,
        pageTitle: sourceId && pageTitle ? pageTitle : null,
      }
    },
  })
}
