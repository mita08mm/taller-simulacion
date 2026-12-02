<script setup>
// "Ver detalle": de dónde sale cada número (fórmulas y tablas de cálculo, como en los apuntes de clase)
import { computed } from 'vue'
import { num, pct } from '../../api'
import GraficoUniformidad from '../graficos/GraficoUniformidad.vue'
const props = defineProps({ r: { type: Object, required: true } })
const u = computed(() => props.r.uniformidad)
const e = computed(() => props.r.estadistica)
const f = (x, d = 2) => num(x, d)
const sumaFx = computed(() => props.r.tabla?.reduce((a, t) => a + t.producto, 0))
</script>

<template>
  <div class="detalle">
    <!-- Categóricas: factores de ponderación -->
    <section v-if="r.ponderacion">
      <h4>Puntaje promedio con factores de ponderación</h4>
      <p>Cada nivel de la escala recibe un peso (wᵢ), de 1 para el más bajo a {{ r.ponderacion.maximo }} para el más alto. Se multiplica cada peso por cuántas personas lo eligieron y se divide entre el total.</p>
      <n-table size="small" striped>
        <thead><tr><th>Nivel</th><th class="num">Peso wᵢ</th><th class="num">fᵢ</th><th class="num">fᵢ · wᵢ</th></tr></thead>
        <tbody>
          <tr v-for="p in r.ponderacion.filas" :key="p.etiqueta"><td>{{ p.etiqueta }}</td><td class="num">{{ p.peso }}</td><td class="num">{{ p.frecuencia }}</td><td class="num">{{ p.producto }}</td></tr>
          <tr class="total"><td>Total</td><td /><td class="num">{{ r.ponderacion.n }}</td><td class="num">{{ r.ponderacion.suma }}</td></tr>
        </tbody>
      </n-table>
      <p class="formula">x̄ = Σ fᵢ·wᵢ / n = {{ r.ponderacion.suma }} / {{ r.ponderacion.n }} = <b>{{ f(r.ponderacion.puntaje) }}</b></p>
    </section>

    <section v-if="r.mediana">
      <h4>Mediana</h4>
      <p>Con {{ r.n }} respuestas ordenadas según la escala, la del centro ocupa la posición (n + 1) / 2 = {{ f(r.mediana.posicion, 1) }}. En la columna acumulada (Fᵢ), esa posición cae en <b>{{ r.mediana.categoria }}</b>.</p>
    </section>

    <!-- Prueba de uniformidad -->
    <section v-if="u && u.chiCuadrada != null">
      <h4>Prueba de uniformidad (prueba de las frecuencias)</h4>
      <p>Pregunta: ¿las respuestas se reparten por igual entre las {{ u.k }} opciones? Si así fuera, cada opción tendría la frecuencia esperada FE = n / k = {{ u.n }} / {{ u.k }} = <b>{{ f(u.esperada) }}</b>.</p>
      <GraficoUniformidad :prueba="u" />
      <n-table size="small" striped>
        <thead><tr><th>Opción</th><th class="num">FO</th><th class="num">FE</th><th class="num">(FE − FO)²</th><th class="num">(FE − FO)² / FE</th></tr></thead>
        <tbody>
          <tr v-for="(c, i) in u.categorias" :key="c">
            <td>{{ c }}</td><td class="num">{{ u.observada[i] }}</td><td class="num">{{ f(u.esperada) }}</td>
            <td class="num">{{ f((u.esperada - u.observada[i]) ** 2) }}</td><td class="num">{{ f(u.aportes[i], 3) }}</td>
          </tr>
          <tr class="total"><td colspan="4">x₀² = Σ (FE − FO)² / FE</td><td class="num">{{ f(u.chiCuadrada, 3) }}</td></tr>
        </tbody>
      </n-table>
      <p class="formula">
        Valor crítico con k − 1 = {{ u.gradosLibertad }} grados de libertad y α = 0,05: x²<sub>0,05; {{ u.gradosLibertad }}</sub> = {{ f(u.chiTeorico, 3) }}.
        Como {{ f(u.chiCuadrada, 3) }} {{ u.uniforme ? '<' : '>' }} {{ f(u.chiTeorico, 3) }}, se concluye <b>{{ u.uniforme ? 'uniformidad' : 'no uniformidad' }}</b>.
      </p>
      <p v-if="u.feMenor5" class="aviso">La frecuencia esperada es menor que 5: con tan pocos casos por opción, la prueba es poco confiable.</p>
    </section>

    <!-- Numéricas -->
    <section v-if="e">
      <h4>Tabla de cálculo</h4>
      <p v-if="r.tablaPorRangos">Hay muchos valores distintos, así que se agrupan en rangos y cada rango se representa por su punto medio (xᵢ). La media, la varianza y la desviación se calculan con los datos originales.</p>
      <n-table size="small" striped>
        <thead><tr><th>Valor</th><th class="num">fᵢ</th><th class="num">Fᵢ</th><th class="num">fᵢ · xᵢ</th><th class="num">(xᵢ − x̄)²</th><th class="num">fᵢ · (xᵢ − x̄)²</th></tr></thead>
        <tbody>
          <tr v-for="t in r.tabla" :key="t.etiqueta">
            <td>{{ t.etiqueta }}</td><td class="num">{{ t.frecuencia }}</td><td class="num">{{ t.acumulada }}</td>
            <td class="num">{{ f(t.producto, 1) }}</td><td class="num">{{ f(t.desvio2) }}</td><td class="num">{{ f(t.productoDesvio2) }}</td>
          </tr>
          <tr class="total"><td>Total</td><td class="num">{{ e.n }}</td><td /><td class="num">{{ f(r.tablaPorRangos ? sumaFx : e.suma, 1) }}</td><td /><td class="num">{{ f(e.sumaCuadrados) }}</td></tr>
        </tbody>
      </n-table>
      <ol class="pasos">
        <li><b>Media:</b> x̄ = Σ xᵢ / n = {{ f(e.suma, 1) }} / {{ e.n }} = <b>{{ f(e.media) }}</b></li>
        <li><b>Varianza:</b> s² = Σ (xᵢ − x̄)² / (n − 1) = {{ f(e.sumaCuadrados) }} / {{ e.n - 1 }} = <b>{{ f(e.varianza) }}</b></li>
        <li><b>Desviación estándar:</b> s = √s² = √{{ f(e.varianza) }} = <b>{{ f(e.desviacion) }}</b></li>
        <li v-if="e.cv != null"><b>Coeficiente de variación:</b> CV = s / x̄ × 100 = {{ f(e.desviacion) }} / {{ f(e.media) }} × 100 = <b>{{ f(e.cv, 1) }}%</b></li>
        <li><b>Mediana:</b> el dato del centro de los {{ e.n }} valores ordenados = <b>{{ f(e.mediana) }}</b></li>
        <li><b>Moda:</b> el valor más repetido = <b>{{ e.moda.map((m) => f(m, 1)).join(' y ') }}</b> ({{ e.frecuenciaModa }} veces). <b>Rango:</b> {{ f(e.maximo, 1) }} − {{ f(e.minimo, 1) }} = {{ f(e.rango, 1) }}</li>
        <li v-if="e.intervalo"><b>Intervalo de confianza del 95%:</b> con t<sub>{{ e.intervalo.gl }}; 0,025</sub> = {{ f(e.intervalo.t, 3) }},
          el margen es s / √n × t = {{ f(e.desviacion) }} / √{{ e.n }} × {{ f(e.intervalo.t, 3) }} = {{ f(e.intervalo.margen) }},
          y el intervalo es {{ f(e.media) }} ± {{ f(e.intervalo.margen) }} → <b>{{ f(e.intervalo.inferior) }} ≤ μ ≤ {{ f(e.intervalo.superior) }}</b></li>
      </ol>
    </section>

    <section v-if="r.acuerdo && !r.ponderacion">
      <h4>Porcentaje de acuerdo</h4>
      <p>Esta escala no tiene niveles igualmente espaciados (incluye «No sabe»), así que no se calcula un puntaje promedio: se suman los niveles de acuerdo.
        {{ r.acuerdo.casos }} / {{ r.acuerdo.n }} = <b>{{ pct(r.acuerdo.proporcion) }}</b>.</p>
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
.pasos { padding-left: 20px; font-size: 13.5px; line-height: 1.8; }
</style>
