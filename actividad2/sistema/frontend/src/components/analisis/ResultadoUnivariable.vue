<script setup>
// Resultado de una pregunta: primero el resumen y el gráfico (vista de usuario); los cálculos, en «Ver detalle»
import { ref, computed } from 'vue'
import Kpi from '../Kpi.vue'
import Tarjeta from '../Tarjeta.vue'
import Resumen from './Resumen.vue'
import TablaFrecuencias from './TablaFrecuencias.vue'
import DetalleUnivariable from './DetalleUnivariable.vue'
import GraficoBarras from '../graficos/GraficoBarras.vue'
import GraficoTorta from '../graficos/GraficoTorta.vue'
const props = defineProps({ r: { type: Object, required: true }, detalleAbierto: { type: Boolean, default: false } })
const ESCALAS = { nominal: 'Nominal', ordinal: 'Ordinal', numerica: 'Numérica', abierta: 'Abierta (texto)' }
// Torta solo para pocas opciones excluyentes; si no, barras. Las escalas ordinales conservan su orden.
const puedeTorta = computed(() => !props.r.multiple && props.r.frecuencias && props.r.frecuencias.length <= 5 && props.r.escala === 'nominal')
const tipoGrafico = ref(null)
const grafico = computed(() => tipoGrafico.value ?? (puedeTorta.value && props.r.frecuencias.length <= 3 ? 'torta' : 'barras'))
const items = computed(() => props.r.frecuencias ?? (props.r.tabla ?? []).map((t) => ({ etiqueta: t.etiqueta, frecuencia: t.frecuencia, relativa: t.frecuencia / props.r.n })))
const ordenar = computed(() => props.r.escala === 'nominal' || props.r.escala === 'abierta')
const verDetalle = ref(props.detalleAbierto ? ['detalle'] : [])
</script>

<template>
  <div>
    <div class="cabecera">
      <div class="pregunta">{{ r.texto }}</div>
      <n-tag size="small" round :bordered="false">{{ ESCALAS[r.escala] }}{{ r.multiple && r.escala !== 'abierta' ? ' · elección múltiple' : '' }}</n-tag>
    </div>

    <Resumen :frases="r.resumen" />

    <div v-if="r.indicadores" class="rejilla kpis" :style="{ gridTemplateColumns: `repeat(${Math.min(4, r.indicadores.length)}, minmax(0, 1fr))` }">
      <Kpi v-for="k in r.indicadores" :key="k.titulo" :titulo="k.titulo" :valor="String(k.valor)" :detalle="k.detalle" />
    </div>

    <Tarjeta v-if="items.length" titulo="Respuestas">
      <template #extra>
        <n-radio-group :value="grafico" size="small" @update:value="(v) => (tipoGrafico = v)">
          <n-radio-button value="barras">Barras</n-radio-button>
          <n-radio-button v-if="puedeTorta" value="torta">Torta</n-radio-button>
          <n-radio-button value="tabla">Tabla</n-radio-button>
        </n-radio-group>
      </template>
      <GraficoBarras v-if="grafico === 'barras'" :items="items" :porcentaje="!r.estadistica" :ordenar="ordenar" :eje="r.estadistica ? 'Personas' : '% de quienes respondieron'" />
      <GraficoTorta v-else-if="grafico === 'torta'" :items="items" />
      <TablaFrecuencias v-else :filas="r.frecuencias ?? items" :acumulada="r.escala === 'ordinal'" :n="r.multiple ? null : r.n" />
      <p v-if="r.nota" class="nota">{{ r.nota }}</p>
    </Tarjeta>

    <n-collapse v-if="r.uniformidad || r.estadistica || r.ponderacion || r.acuerdo || r.mediana" v-model:expanded-names="verDetalle" class="ver-detalle">
      <n-collapse-item title="Ver detalle: de dónde sale cada número" name="detalle">
        <DetalleUnivariable :r="r" />
      </n-collapse-item>
    </n-collapse>
  </div>
</template>

<style scoped>
.cabecera { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; margin-bottom: 12px; }
.pregunta { font-size: var(--t-seccion); font-weight: 650; line-height: 1.4; color: var(--texto); }
.kpis { margin: 10px 0; }
.ver-detalle { margin-top: 12px; background: var(--superficie); border: 1px solid var(--borde); border-radius: 8px; padding: 6px 14px; }
</style>
