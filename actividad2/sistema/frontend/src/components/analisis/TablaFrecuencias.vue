<script setup>
// Tabla de frecuencias: f_i, porcentaje y, si la escala es ordinal, frecuencia acumulada F_i
import { computed } from 'vue'
import { pct } from '../../api'
const props = defineProps({
  filas: { type: Array, required: true },
  acumulada: { type: Boolean, default: false },
  n: { type: Number, default: null },
})
const total = computed(() => props.filas.reduce((a, f) => a + f.frecuencia, 0))
</script>

<template>
  <n-table size="small" :single-line="false" striped>
    <thead>
      <tr><th>Respuesta</th><th class="num">Personas (fᵢ)</th><th class="num">Porcentaje</th><th v-if="acumulada" class="num">Acumulada (Fᵢ)</th></tr>
    </thead>
    <tbody>
      <tr v-for="f in filas" :key="f.codigo">
        <td>{{ f.etiqueta }}</td>
        <td class="num">{{ f.frecuencia }}</td>
        <td class="num">{{ pct(f.relativa) }}</td>
        <td v-if="acumulada" class="num">{{ f.acumulada }}</td>
      </tr>
      <tr v-if="n != null" class="total">
        <td>Total de personas que respondieron</td><td class="num">{{ n }}</td><td class="num">{{ total === n ? '100%' : '' }}</td><td v-if="acumulada" />
      </tr>
    </tbody>
  </n-table>
</template>

<style scoped>
.num { text-align: right; white-space: nowrap; }
.total td { font-weight: 600; }
</style>
