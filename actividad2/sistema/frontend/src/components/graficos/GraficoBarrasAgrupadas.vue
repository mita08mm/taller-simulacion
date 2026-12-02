<script setup>
// Barras agrupadas: categorías en el eje y una barra por serie [{ nombre, valores }]
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { barrasAgrupadas } from '../../graficos'
const props = defineProps({
  categorias: { type: Array, required: true },
  series: { type: Array, required: true },
  porcentaje: { type: Boolean, default: false },
  eje: { type: String, default: '' },
  alto: { type: Number, default: null },
})
const opcion = computed(() => barrasAgrupadas(props.categorias, props.series, { horizontal: true, porcentaje: props.porcentaje, eje: props.eje }))
const altura = computed(() => props.alto ?? Math.max(240, props.categorias.length * (26 * props.series.length + 24) + 70))
</script>

<template>
  <Grafico :opcion="opcion" :alto="altura" />
</template>
