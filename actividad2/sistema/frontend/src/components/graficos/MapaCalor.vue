<script setup>
// Mapa de calor de una tabla de contingencia: { filas, columnas, observada: [[...]] }
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { mapaCalor } from '../../graficos'
const props = defineProps({ cruce: { type: Object, required: true }, alto: { type: Number, default: null } })
const opcion = computed(() => mapaCalor(props.cruce))
const altura = computed(() => props.alto ?? Math.max(220, 56 * props.cruce.filas.length + 90))
</script>

<template>
  <Grafico :opcion="opcion" :alto="altura" />
</template>
