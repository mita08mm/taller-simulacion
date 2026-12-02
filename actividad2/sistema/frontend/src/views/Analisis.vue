<script setup>
// Análisis dinámico: el usuario elige la encuesta, de 1 a 4 preguntas y, si quiere, filtra por respuestas.
// Todo sale de la estructura de la encuesta guardada en la base: no hay preguntas fijas en el código.
import { ref, reactive, computed, watch, inject, h } from 'vue'
import { useMessage, NTag } from 'naive-ui'
import { enviar, descargar } from '../api'
import { parametrosFiltro } from '../useApi'
import { textoError } from '../useAccion'
import { preguntasDe, todas, corto } from '../preguntas'
import { agregarAlReporte, reporte } from '../reporte'
import { tableros, agregarMosaico } from '../tableros'
import Estado from '../components/Estado.vue'
import Segmentadores from '../components/analisis/Segmentadores.vue'
import AgruparRespuestas from '../components/analisis/AgruparRespuestas.vue'
import ResultadoUnivariable from '../components/analisis/ResultadoUnivariable.vue'
import ResultadoBivariable from '../components/analisis/ResultadoBivariable.vue'
import ResultadoMultivariable from '../components/analisis/ResultadoMultivariable.vue'

const version = inject('version', ref(0))
const filtroFecha = inject('filtro', reactive({ desde: null, hasta: null }))
const mensaje = useMessage()

const encuesta = ref('titulados')
const variables = ref([])
const filtros = ref([])
// Agrupación de respuestas por pregunta ({ codigo: [{ nombre, valores }] }), respuesta desfavorable y agrupación automática
const grupos = ref({})
const desfavorable = ref(null)
const agruparAuto = ref(true)
// En 3 o 4 preguntas: qué respuesta se cuenta como porcentaje ({ codigo: valor }); en 1: mostrar solo algunas respuestas
const contar = ref({})
const mostrar = ref([])
const resultado = ref(null)
const error = ref(null)
const cargando = ref(false)

const secciones = computed(() => preguntasDe(encuesta.value, version.value))
const porCodigo = computed(() => Object.fromEntries(todas(secciones.value).map((p) => [p.codigo, p])))
function limpiar() { variables.value = []; filtros.value = []; grupos.value = {}; contar.value = {}; mostrar.value = []; desfavorable.value = null; resultado.value = null }

// Al abrir un gráfico desde un tablero llega su configuración completa
const pendiente = sessionStorage.getItem('abrir-analisis')
if (pendiente) {
  sessionStorage.removeItem('abrir-analisis')
  const a = JSON.parse(pendiente)
  encuesta.value = a.encuesta
  variables.value = a.variables ?? []
  filtros.value = a.filtros ?? []
  grupos.value = a.grupos ?? {}
  desfavorable.value = a.desfavorable ?? null
  contar.value = a.contar ?? {}
  mostrar.value = a.mostrar ?? []
  if (a.agrupar === false) agruparAuto.value = false
}
watch(encuesta, limpiar)

const opcionesPreguntas = computed(() => secciones.value.map((s) => ({
  type: 'group', label: s.titulo, key: 'g' + s.titulo,
  children: s.preguntas.map((p) => ({ label: p.texto, value: p.codigo, disabled: variables.value.length >= 4 && !variables.value.includes(p.codigo) })),
})))
// Las preguntas elegidas se muestran como etiquetas cortas (el texto completo, al pasar el mouse)
const etiquetaPregunta = ({ option, handleClose }) => h(NTag, { size: 'small', closable: true, onClose: (e) => { e.stopPropagation(); handleClose() }, title: option.label, style: 'margin-right: 4px' },
  { default: () => corto(option.label, 46) })
const NIVELES = { 1: 'Descriptivo y uniformidad', 2: 'Cruce: mapa de calor, independencia, incidencia y factor de riesgo', 3: 'Multivariable: las dos primeras forman los grupos', 4: 'Multivariable: las dos primeras forman los grupos' }
// Solo se agrupan preguntas con opciones de una sola respuesta (las que forman el cruce o los grupos)
const agrupables = computed(() => variables.value.slice(0, 2).map((c) => porCodigo.value[c]).filter((p) => p && ['unica', 'escala'].includes(p.tipo)))
const opcionesUnica = computed(() => (variables.value.length === 1 ? (porCodigo.value[variables.value[0]]?.opciones ?? []) : []).map((o) => ({ label: o.etiqueta, value: o.codigo })))
const hayOpciones = computed(() => opcionesUnica.value.length || (variables.value.length >= 2 && agrupables.value.length))
const intercambiar = () => { variables.value = [...variables.value].reverse(); desfavorable.value = null }
watch(variables, (v, antes) => {
  if (v[1] !== antes?.[1]) desfavorable.value = null
  if (v[0] !== antes?.[0] || v.length !== 1) mostrar.value = []
})

function pedido() {
  return {
    variables: variables.value, filtros: filtros.value, grupos: grupos.value, desfavorable: desfavorable.value,
    agrupar: agruparAuto.value, contar: contar.value, mostrar: mostrar.value,
  }
}
async function analizar() {
  if (!variables.value.length) { resultado.value = null; return }
  cargando.value = true
  error.value = null
  try {
    resultado.value = await enviar('POST', '/api/analisis', pedido(), { encuesta: encuesta.value, ...parametrosFiltro(filtroFecha) })
  } catch (e) {
    resultado.value = null
    error.value = textoError(e)
  } finally {
    cargando.value = false
  }
}
watch([variables, () => JSON.stringify(filtros.value), () => JSON.stringify(grupos.value), () => JSON.stringify(contar.value), desfavorable, agruparAuto,
  mostrar, () => filtroFecha.desde, () => filtroFecha.hasta, version], analizar, { immediate: true })

// Guardar en el reporte o en un tablero, y descargas
const titulo = computed(() => variables.value.map((c) => corto(porCodigo.value[c]?.texto ?? c, 50)).join(' × '))
const completo = () => ({
  ...pedido(), encuesta: encuesta.value, desde: filtroFecha.desde, hasta: filtroFecha.hasta, titulo: titulo.value,
  filtrosTexto: resultado.value?.filtros ?? [], tipo: resultado.value?.tipoAnalisis,
})
function alReporte() {
  agregarAlReporte(completo())
  mensaje.success(`Agregado al reporte (${reporte.analisis.length})`)
}
const opcionesTablero = computed(() => tableros.lista.filter((t) => t.encuesta === encuesta.value).map((t) => ({ label: t.nombre, key: t.id })))
function aTablero(id) {
  agregarMosaico(id, completo())
  mensaje.success(`Agregado a «${tableros.lista.find((t) => t.id === id)?.nombre}»`)
}
const opcionesDescarga = [
  { label: 'Este análisis (Excel)', key: 'analisis:excel' },
  { label: 'Las respuestas individuales (Excel)', key: 'datos:excel' },
  { label: 'Las respuestas individuales (CSV)', key: 'datos:' },
]
async function bajar(clave) {
  const [que, formato] = clave.split(':')
  try {
    if (que === 'analisis') await descargar('/api/reporte/exportar', { analisis: [completo()] }, { formato })
    else await descargar('/api/reporte/datos', completo(), { formato })
  } catch (e) { mensaje.error(textoError(e)) }
}
</script>

<template>
  <div class="pagina">
    <h1 class="pagina-titulo">Análisis</h1>

    <div class="barra-analisis">
      <n-radio-group v-model:value="encuesta" size="small">
        <n-radio-button value="titulados">Titulados</n-radio-button>
        <n-radio-button value="empleadores">Empleadores</n-radio-button>
      </n-radio-group>
      <n-select v-model:value="variables" :options="opcionesPreguntas" multiple filterable clearable size="small"
        :render-tag="etiquetaPregunta" placeholder="Elige de 1 a 4 preguntas" class="selector" />
    </div>
    <div class="linea">
      <Segmentadores v-model="filtros" :secciones="secciones" />
      <span v-if="variables.length" class="nivel">{{ NIVELES[variables.length] }}</span>
    </div>

    <n-collapse v-if="hayOpciones" class="opciones">
      <n-collapse-item title="Opciones" name="o">
        <div v-if="opcionesUnica.length" class="opcion">
          <span>Mostrar solo estas respuestas</span>
          <n-select v-model:value="mostrar" :options="opcionesUnica" multiple clearable size="small" placeholder="Todas" style="max-width: 520px" />
        </div>
        <template v-if="variables.length >= 2">
          <div v-for="p in agrupables" :key="p.codigo" class="opcion">
            <span>{{ corto(p.texto, 70) }}</span>
            <AgruparRespuestas :model-value="grupos[p.codigo] ?? []" :pregunta="p" @update:model-value="(g) => (grupos = { ...grupos, [p.codigo]: g })" />
          </div>
          <n-checkbox v-model:checked="agruparAuto" size="small">Juntar categorías con muy pocos casos para que la prueba sea válida</n-checkbox>
        </template>
      </n-collapse-item>
    </n-collapse>

    <Estado :cargando="cargando && !resultado" :error="error" />

    <template v-if="resultado">
      <div class="acciones">
        <span class="conteo">
          {{ resultado.nFiltrado }} de {{ resultado.nTotal }} respuestas
          <template v-if="resultado.limpieza"> · {{ resultado.limpieza }}</template>
        </span>
        <span class="espaciador" />
        <n-button size="small" secondary @click="alReporte">+ Reporte</n-button>
        <n-dropdown :options="opcionesTablero" trigger="click" @select="aTablero">
          <n-button size="small" secondary :disabled="!opcionesTablero.length">+ Tablero ▾</n-button>
        </n-dropdown>
        <n-dropdown :options="opcionesDescarga" trigger="click" @select="bajar">
          <n-button size="small" quaternary>Descargar ▾</n-button>
        </n-dropdown>
      </div>
      <ResultadoUnivariable v-if="resultado.univariable" :key="variables.join()" :r="resultado.univariable" />
      <ResultadoBivariable v-else-if="resultado.bivariable" :r="resultado.bivariable" v-model:desfavorable="desfavorable" @intercambiar="intercambiar" />
      <ResultadoMultivariable v-else-if="resultado.multivariable" :r="resultado.multivariable" v-model:contar="contar" />
    </template>
    <div v-else-if="!variables.length && !error" class="vacio">Elige una pregunta para empezar.</div>
  </div>
</template>

<style scoped>
.barra-analisis { display: flex; gap: 10px; align-items: center; margin: 6px 0 10px; }
.selector { flex: 1; min-width: 0; }
.linea { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 12px; }
.nivel { color: var(--suave); font-size: 12.5px; }
.opciones { margin-bottom: 14px; }
.opciones :deep(.n-collapse-item__header-main) { font-size: var(--t-meta); color: var(--suave); }
.opcion { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 4px 0; font-size: 13px; }
.acciones { display: flex; align-items: center; gap: 6px; margin: 6px 0 12px; }
.conteo { color: var(--suave); font-size: 12.5px; }
.vacio { color: var(--suave); padding: 60px 0; text-align: center; }
</style>
