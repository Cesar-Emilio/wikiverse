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
    kind: 'guides',
    singular: 'guía',
    newTitle: 'Nueva guía',
    descriptionKey: 'summary',
    descriptionLabel: 'Resumen',
    rowsKey: 'steps',
    rowsLegend: 'Pasos',
    rowsHint: 'Cada paso abre una página de la wiki. Agrega una nota con lo que el jugador debe hacer ahí.',
    addLabel: 'Agregar paso',
    emptyRow: () => ({ sourceId: null, pageTitle: '', note: '' }),
    rowFields(step, sources) {
      const row = h('div', { class: 'edit-row__grid' },
        rowField('Wiki', sourceSelect(sources, step.sourceId, false)),
        rowField('Página', h('input', {
          type: 'text', 'data-key': 'pageTitle', maxlength: 255, value: step.pageTitle ?? '', placeholder: 'Ej. Portal del End',
        })),
        rowField('Nota (opcional)', h('textarea', { 'data-key': 'note', maxlength: 500, rows: 2 }, step.note ?? '')))
      row.append(previewLink(row))
      return row
    },
    readRow: (row) => ({
      sourceId: Number($('[data-source]', row).value) || null,
      pageTitle: $('[data-key="pageTitle"]', row).value.trim(),
      note: $('[data-key="note"]', row).value.trim(),
    }),
  })
}
