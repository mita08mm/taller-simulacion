<script setup>
// Radar: indicadores (nombres de los ejes) y series [{ nombre, valores: [0..100] }]
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { radar } from '../../graficos'
const props = defineProps({ indicadores: { type: Array, required: true }, series: { type: Array, required: true }, alto: { type: Number, default: 420 } })
const opcion = computed(() => radar(props.indicadores, props.series))
</script>

<template>
  <Grafico :opcion="opcion" :alto="alto" />
</template>
