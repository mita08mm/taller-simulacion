<script setup>
// Prueba de uniformidad: lo observado (FO) en barras y lo esperado si fuera parejo (FE) como línea
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { frecuenciaEsperada } from '../../graficos'
const props = defineProps({ prueba: { type: Object, required: true } })
const opcion = computed(() => frecuenciaEsperada(props.prueba))
const altura = computed(() => Math.max(200, 36 * props.prueba.categorias.length + 60))
</script>

<template>
  <Grafico :opcion="opcion" :alto="altura" />
</template>
