<script setup>
// Torta (dona) de frecuencias. items: [{ etiqueta, frecuencia }]
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { dona } from '../../graficos'
const props = defineProps({ items: { type: Array, required: true }, alto: { type: Number, default: 300 } })
const opcion = computed(() => dona(props.items))
</script>

<template>
  <Grafico :opcion="opcion" :alto="alto" />
</template>
