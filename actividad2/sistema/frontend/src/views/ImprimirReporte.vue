<script setup>
// Vista para imprimir o guardar en PDF el reporte (#/imprimir, sin el menú). Recalcula cada análisis
// con los datos actuales y lo muestra como en «Análisis», sin los controles. ?detalle=1 incluye los cálculos.
import { ref, provide, onMounted, nextTick } from 'vue'
import { enviar } from '../api'
import { textoError } from '../useAccion'
import { reporte } from '../reporte'
import ResultadoUnivariable from '../components/analisis/ResultadoUnivariable.vue'
import ResultadoBivariable from '../components/analisis/ResultadoBivariable.vue'
import ResultadoMultivariable from '../components/analisis/ResultadoMultivariable.vue'

provide('impresion', true)
const conDetalle = new URLSearchParams(location.hash.split('?')[1] ?? '').get('detalle') === '1'
const resultados = ref([])
const listo = ref(false)
const imprimir = () => window.print()
const fecha = new Date().toLocaleDateString('es-BO', { day: 'numeric', month: 'long', year: 'numeric' })

onMounted(async () => {
  for (const a of reporte.analisis) {
    try {
      const r = await enviar('POST', '/api/analisis', a, { encuesta: a.encuesta, desde: a.desde, hasta: a.hasta })
      resultados.value.push({ a, r })
    } catch (e) {
      resultados.value.push({ a, error: textoError(e) })
    }
  }
  listo.value = true
  await nextTick()
  // Espera a que los gráficos terminen de dibujarse antes de abrir el diálogo de impresión
  setTimeout(() => window.print(), 800)
})
</script>

<template>
  <div class="hoja impresion" :class="{ 'sin-detalle': !conDetalle }">
    <div class="portada">
      <h1>Reporte de análisis</h1>
      <div>Observatorio de Titulados · Ingeniería de Sistemas · UMSS · {{ fecha }}</div>
      <div v-if="!listo" class="nota">Calculando {{ resultados.length + 1 }} de {{ reporte.analisis.length }}…</div>
      <n-button v-else class="no-imprimir" size="small" @click="imprimir">Imprimir de nuevo</n-button>
    </div>
    <section v-for="(x, i) in resultados" :key="x.a.id" class="analisis">
      <h2>{{ i + 1 }}. {{ x.a.titulo }}</h2>
      <div class="meta">
        Encuesta a {{ x.a.encuesta }}<template v-if="x.r"> · {{ x.r.nFiltrado }} de {{ x.r.nTotal }} respuestas</template>
        <template v-if="x.a.desde || x.a.hasta"> · período {{ x.a.desde ?? 'inicio' }} a {{ x.a.hasta ?? 'hoy' }}</template>
        <template v-if="x.r?.filtros.length"> · solo
          <template v-for="(f, k) in x.r.filtros" :key="k">{{ k ? '; ' : '' }}«{{ f.texto }}» = {{ f.respuestas.join(' o ') }}</template></template>
      </div>
      <p v-if="x.r?.limpieza" class="meta">{{ x.r.limpieza }}</p>
      <p v-if="x.error" class="error">{{ x.error }}</p>
      <template v-else>
        <ResultadoUnivariable v-if="x.r.univariable" :r="x.r.univariable" :detalle-abierto="conDetalle" />
        <ResultadoBivariable v-else-if="x.r.bivariable" :r="x.r.bivariable" :detalle-abierto="conDetalle" :desfavorable="x.a.desfavorable" />
        <ResultadoMultivariable v-else-if="x.r.multivariable" :r="x.r.multivariable" :detalle-abierto="conDetalle" :contar="x.a.contar" />
      </template>
    </section>
  </div>
</template>

<style scoped>
.hoja { max-width: 900px; margin: 0 auto; padding: 28px 32px; background: #fff; }
.portada { border-bottom: 2px solid var(--texto); padding-bottom: 12px; margin-bottom: 20px; }
.portada h1 { margin: 0 0 4px; font-size: 24px; }
.analisis { margin-bottom: 36px; break-inside: avoid-page; }
.analisis + .analisis { break-before: page; }
h2 { font-size: 18px; margin: 0 0 4px; }
.meta { color: var(--suave); font-size: 12.5px; margin-bottom: 12px; }
.error { color: var(--mal); }
</style>

<style>
/* En el reporte impreso no van los controles (cambiar gráfico, intercambiar, elegir respuestas...) */
.impresion .n-radio-group, .impresion .n-button:not(.no-imprimir), .impresion .riesgo, .impresion .n-select { display: none !important; }
.sin-detalle .ver-detalle { display: none !important; }
@media print {
  .no-imprimir { display: none !important; }
  body { background: #fff; }
  .impresion .n-collapse-item__header .n-collapse-item-arrow { display: none; }
}
</style>
