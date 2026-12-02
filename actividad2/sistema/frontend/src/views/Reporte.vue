<script setup>
// Reporte dinámico: los análisis que el usuario fue agregando desde «Análisis», en el orden que elija.
// Se descarga como PDF (vista para imprimir), Excel o CSV; cada análisis se recalcula con los datos actuales.
import { ref } from 'vue'
import { useMessage, useDialog } from 'naive-ui'
import { descargar } from '../api'
import { textoError } from '../useAccion'
import { reporte, quitarDelReporte, mover, vaciarReporte } from '../reporte'

const emit = defineEmits(['navegar'])
const mensaje = useMessage()
const dialogo = useDialog()
const conCalculos = ref(false)
const NIVEL = { univariable: '1 pregunta', bivariable: '2 preguntas', multivariable: 'Varias preguntas' }
const periodo = (a) => (a.desde || a.hasta ? `${a.desde ?? 'inicio'} a ${a.hasta ?? 'hoy'}` : 'todo el período')

const abrirPdf = () => window.open(`${location.pathname}#/imprimir${conCalculos.value ? '?detalle=1' : ''}`, '_blank')
async function bajar(formato) {
  try { await descargar('/api/reporte/exportar', { analisis: reporte.analisis }, { formato }) } catch (e) { mensaje.error(textoError(e)) }
}
async function bajarDatos(a, formato) {
  try { await descargar('/api/reporte/datos', a, { formato }) } catch (e) { mensaje.error(textoError(e)) }
}
const vaciar = () => dialogo.warning({ title: 'Vaciar el reporte', content: '¿Quitar todos los análisis del reporte?', positiveText: 'Vaciar', negativeText: 'Cancelar', onPositiveClick: vaciarReporte })
</script>

<template>
  <div class="pagina">
    <h1 class="pagina-titulo">Reporte</h1>
    <p class="pagina-sub">Junta aquí los análisis que necesitas: en «Análisis», elige las preguntas, los filtros y las respuestas, y pulsa «Agregar al reporte». Cada análisis se vuelve a calcular con los datos actuales cuando lo descargas.</p>

    <div v-if="!reporte.analisis.length" class="vacio">
      El reporte está vacío.
      <n-button text type="primary" @click="emit('navegar', 'analisis')">Ir a Análisis</n-button>
    </div>

    <template v-else>
      <div class="acciones">
        <n-button type="primary" @click="abrirPdf">Ver e imprimir (PDF)</n-button>
        <n-checkbox v-model:checked="conCalculos">Incluir los cálculos (Ver detalle)</n-checkbox>
        <span class="espaciador" />
        <n-button secondary @click="bajar('excel')">Descargar Excel</n-button>
        <n-button secondary @click="bajar('')">Descargar CSV</n-button>
        <n-button quaternary type="error" @click="vaciar">Vaciar</n-button>
      </div>

      <div v-for="(a, i) in reporte.analisis" :key="a.id" class="item">
        <div class="numero">{{ i + 1 }}</div>
        <div class="cuerpo">
          <n-input v-model:value="a.titulo" placeholder="Título del análisis" size="small" />
          <div class="meta">
            <n-tag size="small" :bordered="false">{{ NIVEL[a.tipo] ?? `${a.variables.length} preguntas` }}</n-tag>
            <span>Encuesta a {{ a.encuesta }} · {{ periodo(a) }}</span>
            <span v-if="a.filtrosTexto?.length">· Solo: <template v-for="(f, k) in a.filtrosTexto" :key="k">{{ k ? '; ' : '' }}{{ f.respuestas.join(' o ') }}</template></span>
            <span v-if="a.mostrar?.length">· {{ a.mostrar.length }} respuesta(s) elegida(s)</span>
          </div>
        </div>
        <div class="botones">
          <n-button size="tiny" quaternary :disabled="i === 0" @click="mover(i, -1)" title="Subir">↑</n-button>
          <n-button size="tiny" quaternary :disabled="i === reporte.analisis.length - 1" @click="mover(i, 1)" title="Bajar">↓</n-button>
          <n-dropdown trigger="click" :options="[{ label: 'Respuestas individuales (Excel)', key: 'excel' }, { label: 'Respuestas individuales (CSV)', key: '' }]" @select="(k) => bajarDatos(a, k)">
            <n-button size="tiny" quaternary>Datos</n-button>
          </n-dropdown>
          <n-button size="tiny" quaternary type="error" @click="quitarDelReporte(i)" title="Quitar">✕</n-button>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.vacio { color: var(--suave); padding: 40px; text-align: center; display: grid; gap: 8px; justify-items: center; }
.acciones { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 16px; }
.item { display: flex; gap: 14px; align-items: flex-start; background: var(--superficie); border: 1px solid var(--borde); border-radius: 12px; padding: 12px 14px; margin-bottom: 10px; }
.numero { width: 26px; height: 26px; border-radius: 50%; background: var(--acento-suave); color: var(--acento); display: grid; place-items: center; font-weight: 600; font-size: 13px; flex-shrink: 0; }
.cuerpo { flex: 1; min-width: 0; display: grid; gap: 6px; }
.meta { font-size: 12.5px; color: var(--suave); display: flex; flex-wrap: wrap; gap: 6px; align-items: center; }
.botones { display: flex; gap: 2px; flex-shrink: 0; }
</style>
