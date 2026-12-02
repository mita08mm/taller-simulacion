<script setup>
// Dispersión: puntos [{ x, y, nombre, n }]
import { computed } from 'vue'
import Grafico from './Grafico.vue'
import { dispersion } from '../../graficos'
const props = defineProps({
  puntos: { type: Array, required: true },
  ejeX: { type: String, default: '' },
  ejeY: { type: String, default: '' },
  tamano: { type: Boolean, default: false },
  alto: { type: Number, default: 340 },
})
const opcion = computed(() => dispersion(props.puntos, { ejeX: props.ejeX, ejeY: props.ejeY, tamano: props.tamano }))
</script>

<template>
  <Grafico :opcion="opcion" :alto="alto" />
</template>
