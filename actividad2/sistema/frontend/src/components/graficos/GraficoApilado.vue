<script setup>
// Barras apiladas al 100% por fila de una tabla de contingencia: { filas, columnas, porcentajeFila }
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { apiladoFila } from '../../graficos'
const props = defineProps({ cruce: { type: Object, required: true }, alto: { type: Number, default: null } })
const opcion = computed(() => apiladoFila(props.cruce))
const altura = computed(() => props.alto ?? Math.max(200, 52 * props.cruce.filas.length + 80))
</script>

<template>
  <Grafico :opcion="opcion" :alto="altura" />
</template>
