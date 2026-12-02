<script setup>
// «Ver detalle» del cruce: tabla de contingencia con totales, FE de cada celda, aportes, X0², decisión e incidencia
import { computed } from 'vue'
import { num, pct } from '../../api'
const props = defineProps({ r: { type: Object, required: true } })
const t = computed(() => props.r.tabla)
const f = (x, d = 2) => num(x, d)
const inc = computed(() => props.r.incidencia)
</script>

<template>
  <div class="detalle">
    <section>
      <h4>1. Tabla de contingencia (frecuencias observadas, FO)</h4>
      <p>Cada celda cuenta cuántas personas dieron esa combinación de respuestas. Filas: «{{ r.x.texto }}»; columnas: «{{ r.y.texto }}».</p>
      <div class="tabla-scroll">
        <n-table size="small" striped>
          <thead><tr><th /><th v-for="c in t.columnas" :key="c" class="num">{{ c }}</th><th class="num">Total fila</th></tr></thead>
          <tbody>
            <tr v-for="(fi, i) in t.filas" :key="fi"><td>{{ fi }}</td><td v-for="(c, j) in t.columnas" :key="c" class="num">{{ t.observada[i][j] }}</td><td class="num"><b>{{ t.totalFila[i] }}</b></td></tr>
            <tr class="total"><td>Total columna</td><td v-for="(c, j) in t.columnas" :key="c" class="num">{{ t.totalColumna[j] }}</td><td class="num">N = {{ t.n }}</td></tr>
          </tbody>
        </n-table>
      </div>
      <p v-if="r.agrupaciones.length">Para que todas las frecuencias esperadas sean al menos 5 (regla de la prueba), se juntaron: {{ r.agrupaciones.join('; ') }}.</p>
    </section>

    <section>
      <h4>2. Frecuencia esperada si no hubiera relación (FE) y aporte de cada celda</h4>
      <p>H₀: las dos preguntas son independientes. Si lo fueran, cada celda tendría FE = (total de su fila × total de su columna) / N. Cada celda aporta (FO − FE)² / FE.</p>
      <div class="tabla-scroll">
        <n-table size="small" striped>
          <thead><tr><th>Celda</th><th class="num">FO</th><th class="num">FE</th><th class="num">(FO − FE)² / FE</th></tr></thead>
          <tbody>
            <template v-for="(fi, i) in t.filas" :key="fi">
              <tr v-for="(c, j) in t.columnas" :key="c">
                <td>{{ fi }} · {{ c }}</td><td class="num">{{ t.observada[i][j] }}</td>
                <td class="num">{{ t.totalFila[i] }} × {{ t.totalColumna[j] }} / {{ t.n }} = {{ f(t.esperada[i][j]) }}</td>
                <td class="num">{{ f(t.aportes[i][j], 4) }}</td>
              </tr>
            </template>
            <tr class="total"><td colspan="3">x₀² = Σ (FO − FE)² / FE</td><td class="num">{{ f(t.chiCuadrada, 4) }}</td></tr>
          </tbody>
        </n-table>
      </div>
    </section>

    <section>
      <h4>3. Decisión</h4>
      <p class="formula">
        Grados de libertad: gl = (filas − 1)(columnas − 1) = ({{ t.filas.length }} − 1)({{ t.columnas.length }} − 1) = {{ t.gradosLibertad }}.
        Valor crítico con α = 0,05: x²<sub>{{ t.gradosLibertad }}; 0,05</sub> = {{ f(t.chiTeorico, 3) }}.
      </p>
      <p class="formula" v-if="r.aplicable">
        Como {{ f(t.chiCuadrada, 4) }} {{ t.independientes ? '<' : '>' }} {{ f(t.chiTeorico, 3) }}, se {{ t.independientes ? 'acepta' : 'rechaza' }} H₀:
        <b>{{ t.independientes ? 'independencia' : 'dependencia' }}</b>.
      </p>
      <p v-else class="aviso">La menor frecuencia esperada es {{ f(t.menorFe) }}, menor que 5: la prueba no es aplicable y el resultado no se interpreta.</p>
    </section>

    <section>
      <h4>4. Incidencia</h4>
      <p>Porcentaje de cada fila que eligió «{{ inc.columna }}» (casos de la celda / total de la fila):</p>
      <n-table size="small" striped>
        <thead><tr><th>Fila</th><th class="num">Cálculo</th><th class="num">Porcentaje</th></tr></thead>
        <tbody>
          <tr v-for="x in inc.filas" :key="x.fila"><td>{{ x.fila }}</td><td class="num">{{ x.casos }} / {{ x.total }}</td><td class="num">{{ pct(x.porcentaje) }}</td></tr>
        </tbody>
      </n-table>
      <p class="formula">
        Diferencia: {{ pct(inc.mayor.porcentaje) }} − {{ pct(inc.menor.porcentaje) }} = <b>{{ f(inc.diferencia * 100, 1) }} puntos</b>.
        <template v-if="inc.razon != null"> Razón: {{ pct(inc.mayor.porcentaje) }} / {{ pct(inc.menor.porcentaje) }} = <b>{{ f(inc.razon) }} veces</b>.</template>
      </p>
      <p v-if="!r.dependientes" class="aviso">Como no se confirmó dependencia, esta diferencia no se interpreta como influencia: puede deberse al azar.</p>
      <p v-if="r.factorRiesgo" class="formula">Factor de riesgo: la situación desfavorable es «{{ r.factorRiesgo.situacion }}» y el grupo con mayor proporción es «{{ r.factorRiesgo.grupo }}» ({{ pct(r.factorRiesgo.porcentaje) }} frente a {{ pct(r.factorRiesgo.porcentajeFrente) }}).</p>
    </section>
  </div>
</template>

<style scoped>
.detalle section { margin-bottom: 22px; }
h4 { margin: 0 0 6px; font-size: 14px; }
p { margin: 6px 0; line-height: 1.55; font-size: 13.5px; color: var(--texto-secundario); }
.formula { color: var(--texto); }
.aviso { color: var(--aviso); }
.num { text-align: right; white-space: nowrap; }
.total td { font-weight: 600; }
.tabla-scroll { overflow-x: auto; }
</style>
