<script setup>
// Base de todos los gráficos: un VChart de ECharts con alto configurable.
// En el reporte impreso (provide('impresion', true)) va sin animación ni botón de descarga.
import { computed, inject } from 'vue'
import VChart from 'vue-echarts'
import { paraImprimir } from '../../graficos'
const props = defineProps({ opcion: { type: Object, required: true }, alto: { type: Number, default: 300 } })
const impresion = inject('impresion', false)
const final = computed(() => (impresion ? paraImprimir(props.opcion) : props.opcion))
</script>

<template>
  <v-chart :option="final" :autoresize="!impresion" :style="{ height: alto + 'px', width: '100%' }" />
</template>
