<script setup>
// Resultado de dos preguntas: resumen, indicadores, mapa de calor / barras apiladas / tabla y «Ver detalle»
import { ref, computed } from 'vue'
import Kpi from '../Kpi.vue'
import Tarjeta from '../Tarjeta.vue'
import Resumen from './Resumen.vue'
import DetalleBivariable from './DetalleBivariable.vue'
import MapaCalor from '../graficos/MapaCalor.vue'
import GraficoApilado from '../graficos/GraficoApilado.vue'
import { pct } from '../../api'
const props = defineProps({ r: { type: Object, required: true }, detalleAbierto: { type: Boolean, default: false }, desfavorable: { type: String, default: null } })
const emit = defineEmits(['update:desfavorable', 'intercambiar'])
const vista = ref('calor')
const columnas = computed(() => props.r.tabla.columnas.map((c) => ({ label: c, value: c })))
const verDetalle = ref(props.detalleAbierto ? ['detalle'] : [])
</script>

<template>
  <div>
    <div class="cabecera">
      <div>
        <div class="rol">Filas (lo que podría influir)</div>
        <div class="pregunta">{{ r.x.texto }}</div>
        <div class="rol" style="margin-top: 8px">Columnas (lo que podría cambiar)</div>
        <div class="pregunta">{{ r.y.texto }}</div>
      </div>
      <n-button size="small" secondary @click="emit('intercambiar')" title="Intercambiar filas y columnas">⇅ Intercambiar</n-button>
    </div>

    <Resumen :frases="r.resumen" />

    <div class="rejilla kpis" :style="{ gridTemplateColumns: `repeat(${Math.min(4, r.indicadores.length)}, minmax(0, 1fr))` }">
      <Kpi v-for="k in r.indicadores" :key="k.titulo" :titulo="k.titulo" :valor="String(k.valor)" :detalle="k.detalle" />
    </div>

    <Tarjeta titulo="Cómo se combinan las respuestas">
      <template #extra>
        <n-radio-group v-model:value="vista" size="small">
          <n-radio-button value="calor">Mapa de calor</n-radio-button>
          <n-radio-button value="barras">Barras</n-radio-button>
          <n-radio-button value="tabla">Tabla</n-radio-button>
        </n-radio-group>
      </template>
      <MapaCalor v-if="vista === 'calor'" :cruce="r.tabla" />
      <GraficoApilado v-else-if="vista === 'barras'" :cruce="r.tabla" />
      <n-table v-else size="small" striped>
        <thead><tr><th /><th v-for="c in r.tabla.columnas" :key="c" class="num">{{ c }}</th><th class="num">Total</th></tr></thead>
        <tbody>
          <tr v-for="(fi, i) in r.tabla.filas" :key="fi">
            <td>{{ fi }}</td>
            <td v-for="(c, j) in r.tabla.columnas" :key="c" class="num">{{ r.tabla.observada[i][j] }} <span class="pct">({{ pct(r.tabla.porcentajeFila[i][j]) }})</span></td>
            <td class="num">{{ r.tabla.totalFila[i] }}</td>
          </tr>
        </tbody>
      </n-table>
      <p class="nota">El color y los porcentajes son de cada fila: si las filas se ven parecidas, no hay relación; si cambian mucho de una fila a otra, puede haberla.</p>
      <p v-for="n in r.notas" :key="n" class="nota">{{ n }}</p>
    </Tarjeta>

    <div class="riesgo">
      <span>¿Cuál de las respuestas en columnas es una situación desfavorable (por ejemplo, «No trabaja»)?</span>
      <n-select :value="desfavorable" :options="columnas" clearable placeholder="Ninguna" size="small" style="width: 280px" @update:value="(v) => emit('update:desfavorable', v)" />
      <span class="nota" style="margin: 0">Con eso se calcula la incidencia sobre esa respuesta y, si hay relación, el factor de riesgo.</span>
    </div>

    <n-collapse v-model:expanded-names="verDetalle" class="ver-detalle">
      <n-collapse-item title="Ver detalle: de dónde sale cada número" name="detalle">
        <DetalleBivariable :r="r" />
      </n-collapse-item>
    </n-collapse>
  </div>
</template>

<style scoped>
.cabecera { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; margin-bottom: 12px; }
.rol { font-size: var(--t-etiqueta); color: var(--tenue); text-transform: uppercase; letter-spacing: .07em; font-weight: 600; }
.pregunta { font-size: var(--t-seccion); font-weight: 650; line-height: 1.4; color: var(--texto); }
.kpis { margin: 10px 0; }
.num { text-align: right; white-space: nowrap; }
.pct { color: var(--suave); font-size: 12px; }
.riesgo { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-top: 14px; background: var(--superficie); border: 1px solid var(--borde); border-radius: 12px; padding: 12px 16px; font-size: 13.5px; }
.ver-detalle { margin-top: 12px; background: var(--superficie); border: 1px solid var(--borde); border-radius: 8px; padding: 6px 14px; }
</style>
