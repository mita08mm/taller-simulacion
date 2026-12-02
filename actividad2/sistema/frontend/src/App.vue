<script setup>
import { ref, reactive, provide, computed, watch, h } from 'vue'
import { esAR, dateEsAR } from 'naive-ui'
import { obtener } from './api'
import { parametrosFiltro } from './useApi'
import { temaNaive as tema } from './tema'
import Analisis from './views/Analisis.vue'
import Datos from './views/Datos.vue'
import Editor from './views/Editor.vue'
import RespuestasAdmin from './views/RespuestasAdmin.vue'
import EncuestaPublica from './views/EncuestaPublica.vue'
import Reporte from './views/Reporte.vue'
import ImprimirReporte from './views/ImprimirReporte.vue'
import Tablero from './views/Tablero.vue'
import { tableros, nuevoTablero } from './tableros'

// Ruta pública del formulario: #/encuesta/titulados o #/encuesta/empleadores (sin el menú del panel)
const hash = ref(location.hash)
window.addEventListener('hashchange', () => { hash.value = location.hash })
const encuestaPublica = computed(() => hash.value.match(/^#\/encuesta\/(titulados|empleadores)/)?.[1] ?? null)
// Reporte para imprimir o guardar en PDF: #/imprimir (sin el menú)
const esImpresion = computed(() => hash.value.startsWith('#/imprimir'))

const version = ref(0)
provide('version', version)
const estado = ref(null)
// Filtro global por fecha de respuesta: separa datos nuevos de antiguos o fija una fecha de corte
const filtro = reactive({ desde: null, hasta: null })
provide('filtro', filtro)
const aIso = (ms) => (ms == null ? null : new Date(ms).toISOString().slice(0, 10))
const rango = ref(null)
watch(rango, (r) => { filtro.desde = aIso(r?.[0]); filtro.hasta = aIso(r?.[1]) })
// Fechas con respuestas (de las dos encuestas): fuera de ese rango no se puede elegir nada en los calendarios
const rangoDatos = ref(null)
provide('rangoDatos', rangoDatos)
const aFecha = (iso) => { const [y, m, d] = iso.split('-').map(Number); return new Date(y, m - 1, d) }
async function cargarRangoDatos() {
  try {
    const e = await obtener('/api/estado')
    const fechas = [...new Set([...(e.titulados.fechas ?? []), ...(e.empleadores.fechas ?? [])])].sort()
    rangoDatos.value = fechas.length ? { desde: fechas[0], hasta: fechas.at(-1), dias: new Set(fechas) } : null
  } catch { rangoDatos.value = null }
}
// Solo se pueden elegir días con respuestas (de cualquiera de las dos encuestas)
const isoDe = (ts) => { const d = new Date(ts); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}` }
const fueraDeRango = (ts) => (rangoDatos.value ? !rangoDatos.value.dias.has(isoDe(ts)) : false)
// El calendario abre en los dos últimos meses con datos, no en el mes actual
const inicioCalendario = computed(() => {
  if (!rangoDatos.value) return undefined
  const f = aFecha(rangoDatos.value.hasta)
  return new Date(f.getFullYear(), f.getMonth() - 1, 1).getTime()
})
const finCalendario = computed(() => (rangoDatos.value ? aFecha(rangoDatos.value.hasta).getTime() : undefined))
provide('fueraDeRango', fueraDeRango)
const atajos = computed(() => {
  if (!rangoDatos.value) return {}
  const ini = aFecha(rangoDatos.value.desde).getTime(), fin = aFecha(rangoDatos.value.hasta).getTime()
  const anio = aFecha(rangoDatos.value.hasta).getFullYear()
  return {
    'Todo el período': () => [ini, fin],
    [`Gestión ${anio}`]: () => [Math.max(ini, new Date(anio, 0, 1).getTime()), fin],
    'Último mes con respuestas': () => [Math.max(ini, new Date(aFecha(rangoDatos.value.hasta).getFullYear(), aFecha(rangoDatos.value.hasta).getMonth(), 1).getTime()), fin],
  }
})
async function actualizarEstado() {
  try { estado.value = await obtener('/api/estado', parametrosFiltro(filtro)) } catch { estado.value = null }
}
watch(() => [filtro.desde, filtro.hasta], actualizarEstado)
// Cualquier pantalla que cambie datos (importar, editar preguntas o respuestas) llama a esto vía useAccion:
// sube la versión y todas las vistas que la observan vuelven a pedir sus datos
provide('alCambiarDatos', () => { version.value++; actualizarEstado(); cargarRangoDatos() })
actualizarEstado()
cargarRangoDatos()

// Barra superior: de qué encuesta son los datos de la pantalla y de qué meses (ej. «Encuesta a 53 empleadores · sep–oct 2026»)
const MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic']
function meses(periodo) {
  if (!periodo?.desde || !periodo?.hasta) return ''
  const a = aFecha(periodo.desde), b = aFecha(periodo.hasta)
  if (a.getFullYear() === b.getFullYear()) {
    return a.getMonth() === b.getMonth() ? `${MESES[a.getMonth()]} ${a.getFullYear()}` : `${MESES[a.getMonth()]}–${MESES[b.getMonth()]} ${b.getFullYear()}`
  }
  return `${MESES[a.getMonth()]} ${a.getFullYear()} – ${MESES[b.getMonth()]} ${b.getFullYear()}`
}
const textoFuente = computed(() => {
  if (!estado.value) return null
  const t = estado.value.titulados, e = estado.value.empleadores
  return `Encuestas: ${t.n} titulados · ${meses(t.periodo)} | ${e.n} empleadores · ${meses(e.periodo)}`
})

const plegado = ref(localStorage.getItem('menu-plegado') === '1')
// Menú por secciones separadas: los resultados de cada encuesta (tableros), las herramientas y la administración.
// Los íconos (una letra) solo aparecen con la barra plegada, para no ensuciar el menú abierto.
const icono = (letra) => (plegado.value ? () => h('span', { class: 'icono-menu' }, letra) : undefined)
const tablerosDe = (encuesta) => tableros.lista.filter((t) => t.encuesta === encuesta).map((t) => ({ label: t.nombre, key: 'tablero:' + t.id, icon: icono(t.nombre[0]) }))
const opciones = computed(() => [
  { type: 'group', label: 'Titulados', key: 'g-titulados', children: tablerosDe('titulados') },
  { type: 'group', label: 'Empleadores', key: 'g-empleadores', children: tablerosDe('empleadores') },
  { type: 'group', label: 'Herramientas', key: 'g-herramientas', children: [
    { label: 'Análisis', key: 'analisis', icon: icono('A') },
    { label: 'Reporte', key: 'reporte', icon: icono('R') },
    { label: 'Nuevo tablero', key: 'nuevo-tablero', icon: icono('+') },
  ] },
  { type: 'group', label: 'Administración', key: 'g-admin', children: [
    { label: 'Preguntas de la encuesta', key: 'editor', icon: icono('P') },
    { label: 'Respuestas', key: 'respuestas', icon: icono('R') },
    { label: 'Importar y exportar', key: 'datos', icon: icono('I') },
  ] },
])
const vistas = { analisis: Analisis, reporte: Reporte, datos: Datos, editor: Editor, respuestas: RespuestasAdmin }
// Cada pantalla tiene su dirección (#/analisis, #/tablero/panorama...): funciona el botón atrás y se puede compartir el enlace
const inicio = () => 'tablero:' + (tableros.lista[0]?.id ?? '')
const desdeHash = (hs) => {
  const t = hs.match(/^#\/tablero\/([\w-]+)/)?.[1]
  if (t) return 'tablero:' + t
  const k = hs.match(/^#\/([a-z]+)$/)?.[1]
  return k && vistas[k] ? k : inicio()
}
const aHash = (k) => (k.startsWith('tablero:') ? '#/tablero/' + k.slice(8) : '#/' + k)
const actual = ref(desdeHash(location.hash))
watch(hash, (hs) => { if (!encuestaPublica.value && !esImpresion.value) actual.value = desdeHash(hs) })
watch(actual, (k) => { if (location.hash !== aHash(k)) location.hash = aHash(k) })
const vista = computed(() => (actual.value.startsWith('tablero:') ? Tablero : vistas[actual.value]))
const propsVista = computed(() => (actual.value.startsWith('tablero:') ? { id: actual.value.slice(8), key: actual.value } : {}))
const contenido = ref(null)
watch(actual, () => contenido.value?.scrollTo({ top: 0 }))

// Nuevo tablero: nombre y encuesta
const dialogo = ref(null)
const nombreNuevo = ref('')
const encuestaNueva = ref('titulados')
function alElegir(k) {
  if (k !== 'nuevo-tablero') { actual.value = k; return }
  nombreNuevo.value = ''
  dialogo.value = true
}
function crearTablero() {
  if (!nombreNuevo.value.trim()) return
  const t = nuevoTablero(nombreNuevo.value.trim(), encuestaNueva.value)
  dialogo.value = false
  actual.value = 'tablero:' + t.id
}

// Barra lateral: se pliega (solo íconos) y se ajusta el ancho arrastrando su borde
const anchoMenu = ref(Number(localStorage.getItem('menu-ancho')) || 250)
watch(plegado, (v) => localStorage.setItem('menu-plegado', v ? '1' : '0'))
watch(anchoMenu, (v) => localStorage.setItem('menu-ancho', String(v)))
function arrastrar(ev) {
  const x0 = ev.clientX, w0 = anchoMenu.value
  const mover = (e) => { anchoMenu.value = Math.min(420, Math.max(190, w0 + e.clientX - x0)) }
  const soltar = () => { window.removeEventListener('mousemove', mover); window.removeEventListener('mouseup', soltar); document.body.style.userSelect = '' }
  document.body.style.userSelect = 'none'
  window.addEventListener('mousemove', mover)
  window.addEventListener('mouseup', soltar)
}
</script>

<template>
  <!-- Textos internos de los componentes (placeholders, calendario, «Confirmar»...) en español -->
  <n-config-provider :theme-overrides="tema" :locale="esAR" :date-locale="dateEsAR">
    <n-message-provider>
    <n-dialog-provider>
      <EncuestaPublica v-if="encuestaPublica" :codigo="encuestaPublica" :key="encuestaPublica" />
      <ImprimirReporte v-else-if="esImpresion" />
      <n-layout v-else has-sider style="height: 100vh">
        <n-layout-sider bordered collapse-mode="width" :collapsed-width="60" :width="anchoMenu" :collapsed="plegado" show-trigger="arrow-circle"
          content-style="padding: 14px 6px;" :native-scrollbar="false" @collapse="plegado = true" @expand="plegado = false">
          <div class="marca" :class="{ plegada: plegado }">
            <div class="marca-logo">IS</div>
            <div v-if="!plegado">
              <div class="marca-titulo">Observatorio de Titulados</div>
              <div class="marca-sub">Ingeniería de Sistemas · UMSS</div>
            </div>
          </div>
          <n-menu :value="actual" :options="opciones" :indent="14" :collapsed="plegado" :collapsed-width="60" :collapsed-icon-size="18" @update:value="alElegir" />
          <div v-if="!plegado" class="asa-menu" title="Arrastra para cambiar el ancho" @mousedown.prevent="arrastrar" />
        </n-layout-sider>
        <n-layout>
          <div class="barra">
            <div class="barra-datos" v-if="estado">
              <span>{{ textoFuente }}</span>
              <span v-if="filtro.desde || filtro.hasta" class="filtrado">filtrado por fecha</span>
            </div>
            <span v-else class="barra-datos">Sin conexión con el backend</span>
            <n-date-picker v-model:value="rango" type="daterange" clearable size="small" :shortcuts="atajos" :is-date-disabled="fueraDeRango" :default-calendar-start-time="inicioCalendario" :default-calendar-end-time="finCalendario"
              start-placeholder="Desde" end-placeholder="Hasta" style="width: 260px" />
          </div>
          <div ref="contenido" class="contenido">
            <component :is="vista" v-bind="propsVista" @navegar="(k) => (actual = k)" />
          </div>
        </n-layout>
      </n-layout>
      <n-modal v-model:show="dialogo" preset="card" title="Nuevo tablero" style="width: 420px">
        <n-space vertical>
          <n-input v-model:value="nombreNuevo" placeholder="Nombre del tablero" @keyup.enter="crearTablero" />
          <n-radio-group v-model:value="encuestaNueva">
            <n-radio-button value="titulados">Titulados</n-radio-button>
            <n-radio-button value="empleadores">Empleadores</n-radio-button>
          </n-radio-group>
        </n-space>
        <template #footer><n-space justify="end"><n-button type="primary" :disabled="!nombreNuevo.trim()" @click="crearTablero">Crear</n-button></n-space></template>
      </n-modal>
    </n-dialog-provider>
    </n-message-provider>
  </n-config-provider>
</template>

<style scoped>
.marca { display: flex; align-items: center; gap: 10px; padding: 0 10px 18px; }
.marca.plegada { padding: 0 0 18px; justify-content: center; }
.asa-menu { position: absolute; top: 0; right: -3px; width: 6px; height: 100%; cursor: col-resize; z-index: 5; }
.asa-menu:hover { background: var(--acento-borde); }
:deep(.icono-menu) { display: inline-grid; place-items: center; width: 22px; height: 22px; border-radius: 6px; background: var(--borde-suave); color: var(--suave); font-size: 11.5px; font-weight: 600; }
.marca-logo { width: 34px; height: 34px; border-radius: 9px; background: var(--acento); color: var(--sobre-acento); display: grid; place-items: center; font-weight: 700; font-size: 13px; }
.marca-titulo { font-weight: 650; font-size: 13.5px; letter-spacing: -0.01em; }
.marca-sub { color: var(--tenue); font-size: var(--t-etiqueta); }
:deep(.n-menu-item-group-title) { font-size: var(--t-etiqueta) !important; text-transform: uppercase; letter-spacing: 0.07em; font-weight: 600; padding-top: 14px !important; }
.barra { height: 56px; display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 0 32px; border-bottom: 1px solid var(--borde); background: var(--superficie); }
.barra-datos { font-size: var(--t-meta); color: var(--suave); display: flex; align-items: center; gap: 6px; }
.barra-datos b { color: var(--texto); }
.filtrado { margin-left: 8px; font-size: 12px; color: var(--acento); background: var(--acento-suave); padding: 2px 8px; border-radius: 10px; }
.contenido { height: calc(100vh - 56px); overflow-y: auto; background: var(--fondo); }
</style>
