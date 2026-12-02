<script setup>
// Un gráfico del tablero: calcula su análisis con los filtros del tablero y lo muestra compacto
// (una frase, un dato y el gráfico). «Abrir» lo lleva a Análisis con todo el detalle.
import { ref, computed, watch, inject, reactive } from 'vue'
import { enviar, pct } from '../../api'
import { parametrosFiltro } from '../../useApi'
import { textoError } from '../../useAccion'
import { corto } from '../../preguntas'
import GraficoBarras from '../graficos/GraficoBarras.vue'
import GraficoTorta from '../graficos/GraficoTorta.vue'
import MapaCalor from '../graficos/MapaCalor.vue'
import GraficoBarrasAgrupadas from '../graficos/GraficoBarrasAgrupadas.vue'
import GraficoRadar from '../graficos/GraficoRadar.vue'

const props = defineProps({ mosaico: { type: Object, required: true }, encuesta: String, filtros: { type: Array, default: () => [] }, editando: Boolean })
const emit = defineEmits(['abrir', 'quitar', 'mover', 'ancho'])
const version = inject('version', ref(0))
const filtroFecha = inject('filtro', reactive({ desde: null, hasta: null }))
const r = ref(null)
const radar = ref(null)
const error = ref(null)
const cargando = ref(false)

async function cargar() {
  cargando.value = true
  error.value = null
  const parametros = { encuesta: props.encuesta, ...parametrosFiltro(filtroFecha) }
  try {
    if (props.mosaico.tipo === 'radar') {
      // Radar: el % de acuerdo de cada pregunta de escala
      const res = await Promise.all(props.mosaico.variables.map((v) => enviar('POST', '/api/analisis', { variables: [v], filtros: props.filtros }, parametros)))
      radar.value = res.map((x) => x.univariable)
      r.value = res[0]
    } else {
      r.value = await enviar('POST', '/api/analisis', { ...props.mosaico, filtros: props.filtros }, parametros)
    }
  } catch (e) {
    error.value = textoError(e)
  } finally {
    cargando.value = false
  }
}
watch([version, () => JSON.stringify(props.filtros), () => JSON.stringify(props.mosaico), () => filtroFecha.desde, () => filtroFecha.hasta], cargar, { immediate: true })

const u = computed(() => r.value?.univariable)
const b = computed(() => r.value?.bivariable)
const mv = computed(() => r.value?.multivariable)
const frase = computed(() => (radar.value ? null : (u.value ?? b.value ?? mv.value)?.resumen?.[0]))
const dato = computed(() => {
  if (u.value) {
    const k = u.value.indicadores?.find((i) => /Puntaje|Promedio|De acuerdo/.test(i.titulo)) ?? u.value.indicadores?.[1]
    return k ? { valor: k.valor, texto: k.titulo } : null
  }
  if (b.value) return { valor: !b.value.aplicable ? '—' : b.value.dependientes ? 'Hay relación' : 'Sin relación', texto: 'prueba de independencia', marca: b.value.dependientes }
  if (mv.value) return { valor: mv.value.n, texto: 'personas en ' + mv.value.celdas.length + ' grupos' }
  return null
})
// Univariable: torta para pocas opciones nominales; si no, barras
const items = computed(() => u.value?.frecuencias ?? (u.value?.tabla ?? []).map((t) => ({ etiqueta: t.etiqueta, frecuencia: t.frecuencia, relativa: t.frecuencia / u.value.n })))
const torta = computed(() => u.value && !u.value.multiple && u.value.escala === 'nominal' && (u.value.frecuencias?.length ?? 9) <= 3)
// Multivariable: primera medida en barras agrupadas
const mvSeries = computed(() => {
  if (!mv.value) return null
  const med = mv.value.medidas[0]
  const xs = [...new Set(mv.value.celdas.map((c) => c.x))], ys = [...new Set(mv.value.celdas.map((c) => c.y))]
  return {
    categorias: xs.map((x) => corto(x, 30)), porcentaje: med.tipo === 'porcentaje', eje: med.tipo === 'promedio' ? 'Promedio de ' + corto(med.texto, 40) : '%',
    series: ys.map((y) => ({ nombre: corto(y, 24), valores: xs.map((x) => { const c = mv.value.celdas.find((k) => k.x === x && k.y === y); const v = c?.medidas[med.codigo]?.valor; return v == null ? null : med.tipo === 'promedio' ? +v.toFixed(2) : +(v * 100).toFixed(1) }) })),
  }
})
const radarDatos = computed(() => radar.value && {
  indicadores: radar.value.map((x) => corto(x.texto, 40)),
  series: [{ nombre: 'De acuerdo (total o parcial)', valores: radar.value.map((x) => +((x.acuerdo?.proporcion ?? 0) * 100).toFixed(1)) }],
})
</script>

<template>
  <div class="mosaico" :class="{ ancho: mosaico.ancho === 2 }">
    <div class="cabecera">
      <div class="titulo">{{ mosaico.titulo }}</div>
      <div class="acciones">
        <template v-if="editando">
          <button title="Mover antes" @click="emit('mover', -1)">←</button>
          <button title="Mover después" @click="emit('mover', 1)">→</button>
          <button :title="mosaico.ancho === 2 ? 'Medio ancho' : 'Ancho completo'" @click="emit('ancho')">{{ mosaico.ancho === 2 ? '◧' : '▭' }}</button>
          <button title="Quitar" class="peligro" @click="emit('quitar')">×</button>
        </template>
        <button v-else-if="mosaico.tipo !== 'radar'" class="abrir" @click="emit('abrir')">Detalle ›</button>
      </div>
    </div>
    <div v-if="error" class="error">{{ error }}</div>
    <div v-else-if="cargando && !r" class="cargando"><n-spin size="small" /></div>
    <template v-else-if="r">
      <div v-if="dato" class="dato"><span class="valor" :class="{ marca: dato.marca, largo: String(dato.valor).length > 14 }" :title="String(dato.valor)">{{ dato.valor }}</span><span class="texto">{{ dato.texto }}</span></div>
      <p v-if="frase" class="frase">{{ frase }}</p>
      <template v-if="u && items.length">
        <GraficoTorta v-if="torta" :items="items" :alto="220" />
        <GraficoBarras v-else :items="items.slice(0, 12)" :porcentaje="!u.estadistica" :ordenar="u.escala === 'nominal' || u.escala === 'abierta'" />
      </template>
      <MapaCalor v-else-if="b" :cruce="b.tabla" />
      <GraficoBarrasAgrupadas v-else-if="mvSeries" v-bind="mvSeries" />
      <GraficoRadar v-else-if="radarDatos" v-bind="radarDatos" :alto="460" />
      <div class="pie">{{ r.nFiltrado }} de {{ r.nTotal }} respuestas</div>
    </template>
  </div>
</template>

<style scoped>
.mosaico { background: var(--superficie); border: 1px solid var(--borde); border-radius: 10px; padding: 14px 16px 10px; min-width: 0; display: flex; flex-direction: column; }
.mosaico.ancho { grid-column: span 2; }
.cabecera { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; }
.titulo { font-weight: 600; font-size: var(--t-tarjeta); line-height: 1.35; color: var(--texto); }
.acciones { display: flex; gap: 2px; flex-shrink: 0; }
.acciones button { border: 1px solid transparent; background: none; color: var(--suave); border-radius: 6px; padding: 2px 7px; cursor: pointer; font-size: 13px; }
.acciones button:hover { border-color: var(--borde); color: var(--texto); }
.acciones .peligro:hover { color: var(--mal); }
.acciones .abrir { font-size: var(--t-meta); color: var(--acento); }
.dato { display: flex; align-items: baseline; gap: 8px; margin-top: 6px; }
.valor { font-size: var(--t-dato); font-weight: 700; letter-spacing: -0.02em; color: var(--texto); line-height: 1.15; }
.valor.marca { color: var(--acento); }
.valor.largo { font-size: var(--t-seccion); font-weight: 650; max-width: 70%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.texto { color: var(--suave); font-size: var(--t-meta); }
.frase { color: var(--texto-secundario); font-size: var(--t-meta); line-height: 1.45; margin: 4px 0 6px; }
.pie { color: var(--tenue); font-size: var(--t-etiqueta); margin-top: auto; padding-top: 4px; }
.error { color: var(--mal); font-size: 12.5px; padding: 12px 0; }
.cargando { padding: 40px; display: grid; place-items: center; }
</style>
