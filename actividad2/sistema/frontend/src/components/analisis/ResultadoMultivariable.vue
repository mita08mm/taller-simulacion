<script setup>
// Resultado de 3 o 4 preguntas: las dos primeras forman los grupos; las demás se resumen en cada grupo
import { ref, computed } from 'vue'
import Kpi from '../Kpi.vue'
import Tarjeta from '../Tarjeta.vue'
import Resumen from './Resumen.vue'
import GraficoBarrasAgrupadas from '../graficos/GraficoBarrasAgrupadas.vue'
import GraficoDispersion from '../graficos/GraficoDispersion.vue'
import { num, pct } from '../../api'
const props = defineProps({ r: { type: Object, required: true }, detalleAbierto: { type: Boolean, default: false }, contar: { type: Object, default: () => ({}) } })
const emit = defineEmits(['update:contar'])

const corto = (t, n = 48) => (t.length > n ? t.slice(0, n - 1) + '…' : t)
const nombreMedida = (m) => (m.tipo === 'promedio' ? `Promedio de «${corto(m.texto)}»` : `% «${m.etiquetaRespuesta}» en «${corto(m.texto, 36)}»`)
const fmt = (m, v) => (v == null ? '—' : m.tipo === 'promedio' ? num(v) : pct(v))
const valor = (celda, m) => celda.medidas[m.codigo]
const elegida = ref(0)
const medida = computed(() => props.r.medidas[elegida.value])
const vista = ref('barras')

// Barras: una barra por respuesta de la segunda pregunta, agrupadas por la primera
const categoriasX = computed(() => [...new Set(props.r.celdas.map((c) => c.x))])
const categoriasY = computed(() => [...new Set(props.r.celdas.map((c) => c.y))])
const series = computed(() => categoriasY.value.map((y) => ({
  nombre: y,
  valores: categoriasX.value.map((x) => {
    const c = props.r.celdas.find((k) => k.x === x && k.y === y)
    const v = c ? valor(c, medida.value).valor : null
    return v == null ? null : medida.value.tipo === 'promedio' ? +v.toFixed(2) : +(v * 100).toFixed(1)
  }),
})))
// Dispersión: cada grupo es un punto; ejes = las dos medidas; tamaño = personas
const puntos = computed(() => props.r.medidas.length < 2 ? [] : props.r.celdas
  .filter((c) => valor(c, props.r.medidas[0]).valor != null && valor(c, props.r.medidas[1]).valor != null)
  .map((c) => ({
    nombre: `${corto(c.x, 22)} · ${corto(c.y, 18)}`, n: c.n,
    x: +(valor(c, props.r.medidas[0]).valor * (props.r.medidas[0].tipo === 'promedio' ? 1 : 100)).toFixed(2),
    y: +(valor(c, props.r.medidas[1]).valor * (props.r.medidas[1].tipo === 'promedio' ? 1 : 100)).toFixed(2),
  })))
const cambiarContar = (codigo, v) => emit('update:contar', { ...props.contar, [codigo]: v })
const verDetalle = ref(props.detalleAbierto ? ['detalle'] : [])
</script>

<template>
  <div>
    <div class="cabecera">
      <div><span class="rol">Grupos:</span> «{{ r.x.texto }}» × «{{ r.y.texto }}»</div>
      <div v-for="m in r.medidas" :key="m.codigo"><span class="rol">{{ m.tipo === 'promedio' ? 'Promedio en cada grupo:' : 'Porcentaje en cada grupo:' }}</span> «{{ m.texto }}»
        <n-select v-if="m.tipo === 'porcentaje'" :value="m.respuesta" :options="m.opciones.map((o) => ({ label: o.etiqueta, value: o.codigo }))" size="tiny" style="width: 240px; display: inline-block; margin-left: 6px"
          @update:value="(v) => cambiarContar(m.codigo, v)" />
      </div>
    </div>

    <Resumen :frases="r.resumen" />

    <div class="rejilla rejilla-3 kpis">
      <Kpi v-for="k in r.indicadores" :key="k.titulo" :titulo="k.titulo" :valor="String(k.valor)" :detalle="k.detalle" />
    </div>

    <Tarjeta titulo="Comparación de los grupos">
      <template #extra>
        <n-space size="small">
          <n-select v-if="vista === 'barras' && r.medidas.length > 1" v-model:value="elegida" :options="r.medidas.map((m, i) => ({ label: nombreMedida(m), value: i }))" size="small" style="width: 260px" />
          <n-radio-group v-model:value="vista" size="small">
            <n-radio-button value="barras">Barras</n-radio-button>
            <n-radio-button v-if="r.medidas.length >= 2" value="dispersion">Dispersión</n-radio-button>
            <n-radio-button value="tabla">Tabla</n-radio-button>
          </n-radio-group>
        </n-space>
      </template>
      <GraficoBarrasAgrupadas v-if="vista === 'barras'" :categorias="categoriasX" :series="series" :porcentaje="medida.tipo === 'porcentaje'" :eje="nombreMedida(medida)" />
      <template v-else-if="vista === 'dispersion'">
        <GraficoDispersion :puntos="puntos" :eje-x="nombreMedida(r.medidas[0])" :eje-y="nombreMedida(r.medidas[1])" tamano />
        <p class="nota">Cada punto es un grupo; su tamaño indica cuántas personas tiene. Los grupos que quedan lejos del resto son los que tienen un perfil distinto.</p>
      </template>
      <div v-else class="tabla-scroll">
        <n-table size="small" striped>
          <thead><tr><th>{{ corto(r.x.texto, 30) }}</th><th>{{ corto(r.y.texto, 30) }}</th><th class="num">Personas</th><th v-for="m in r.medidas" :key="m.codigo" class="num">{{ nombreMedida(m) }}</th></tr></thead>
          <tbody>
            <tr v-for="c in r.celdas" :key="c.x + c.y" :class="{ chico: c.n < 5 }">
              <td>{{ c.x }}</td><td>{{ c.y }}</td><td class="num">{{ c.n }}</td>
              <td v-for="m in r.medidas" :key="m.codigo" class="num">{{ fmt(m, valor(c, m).valor) }}</td>
            </tr>
            <tr class="total"><td colspan="2">Total</td><td class="num">{{ r.total.n }}</td><td v-for="m in r.medidas" :key="m.codigo" class="num">{{ fmt(m, valor(r.total, m).valor) }}</td></tr>
          </tbody>
        </n-table>
        <p class="nota">En gris, los grupos con menos de 5 personas: sus valores son indicativos.</p>
      </div>
      <p v-for="n in r.notas" :key="n" class="nota">{{ n }}</p>
    </Tarjeta>

    <n-collapse v-model:expanded-names="verDetalle" class="ver-detalle">
      <n-collapse-item title="Ver detalle: de dónde sale cada número" name="detalle">
        <p class="explica">En cada grupo, el promedio es la suma de las respuestas válidas dividida entre cuántas personas respondieron esa pregunta; el porcentaje es cuántas eligieron la respuesta indicada dividido entre quienes respondieron. Por eso el divisor puede ser menor que el número de personas del grupo.</p>
        <div class="tabla-scroll">
          <n-table size="small" striped>
            <thead><tr><th>Grupo</th><th class="num">Personas</th><th v-for="m in r.medidas" :key="m.codigo" class="num">{{ nombreMedida(m) }}</th></tr></thead>
            <tbody>
              <tr v-for="c in r.celdas" :key="c.x + c.y">
                <td>{{ c.x }} · {{ c.y }}</td><td class="num">{{ c.n }}</td>
                <td v-for="m in r.medidas" :key="m.codigo" class="num">{{ num(valor(c, m).suma, m.tipo === 'promedio' ? 1 : 0) }} / {{ valor(c, m).n }} = <b>{{ fmt(m, valor(c, m).valor) }}</b></td>
              </tr>
              <tr v-for="s in r.subtotales" :key="'s' + s.x" class="subtotal">
                <td>Todo «{{ s.x }}»</td><td class="num">{{ s.n }}</td>
                <td v-for="m in r.medidas" :key="m.codigo" class="num">{{ num(valor(s, m).suma, m.tipo === 'promedio' ? 1 : 0) }} / {{ valor(s, m).n }} = <b>{{ fmt(m, valor(s, m).valor) }}</b></td>
              </tr>
              <tr class="total"><td>Total</td><td class="num">{{ r.total.n }}</td>
                <td v-for="m in r.medidas" :key="m.codigo" class="num">{{ num(valor(r.total, m).suma, m.tipo === 'promedio' ? 1 : 0) }} / {{ valor(r.total, m).n }} = <b>{{ fmt(m, valor(r.total, m).valor) }}</b></td></tr>
            </tbody>
          </n-table>
        </div>
      </n-collapse-item>
    </n-collapse>
  </div>
</template>

<style scoped>
.cabecera { display: grid; gap: 6px; margin-bottom: 12px; font-size: var(--t-seccion); font-weight: 600; line-height: 1.4; color: var(--texto); }
.rol { font-size: var(--t-etiqueta); color: var(--tenue); text-transform: uppercase; letter-spacing: .07em; font-weight: 600; margin-right: 4px; }
.kpis { margin: 10px 0; }
.num { text-align: right; white-space: nowrap; }
.chico td { color: var(--tenue); }
.subtotal td { font-style: italic; }
.total td { font-weight: 600; }
.tabla-scroll { overflow-x: auto; }
.explica { font-size: 13.5px; color: var(--texto-secundario); line-height: 1.55; margin-top: 0; }
.ver-detalle { margin-top: 12px; background: var(--superficie); border: 1px solid var(--borde); border-radius: 8px; padding: 6px 14px; }
</style>
