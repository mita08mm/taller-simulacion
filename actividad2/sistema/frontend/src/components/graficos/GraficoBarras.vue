<script setup>
// Barras de frecuencias. items: [{ etiqueta, frecuencia, relativa }]
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { barras } from '../../graficos'
const props = defineProps({
  items: { type: Array, required: true },
  horizontal: { type: Boolean, default: null },
  porcentaje: { type: Boolean, default: false },
  ordenar: { type: Boolean, default: false },
  eje: { type: String, default: '' },
  alto: { type: Number, default: null },
})
// Con muchas opciones o etiquetas largas, las barras van horizontales para que se lean
const horiz = computed(() => props.horizontal ?? (props.items.length > 5 || props.items.some((i) => String(i.etiqueta).length > 18)))
const altura = computed(() => props.alto ?? (horiz.value ? Math.max(220, 36 * props.items.length + 40) : 300))
const opcion = computed(() => barras(props.items, { horizontal: horiz.value, porcentaje: props.porcentaje, ordenar: props.ordenar, eje: props.eje }))
</script>

<template>
  <Grafico :opcion="opcion" :alto="altura" />
</template>
