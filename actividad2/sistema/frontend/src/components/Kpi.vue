<script setup>
defineProps({ titulo: String, valor: String, detalle: String })
</script>

<template>
  <div class="kpi">
    <div class="kpi-titulo">{{ titulo }}</div>
    <div class="kpi-valor" :class="{ texto: valor && valor.length > 12 }">{{ valor }}</div>
    <div v-if="detalle" class="kpi-detalle">{{ detalle }}</div>
  </div>
</template>

<style scoped>
.kpi { background: var(--superficie); border: 1px solid var(--borde); border-radius: 8px; padding: 10px 14px; height: 100%; }
.kpi-titulo { color: var(--suave); font-size: var(--t-etiqueta); font-weight: 600; text-transform: uppercase; letter-spacing: 0.06em; }
.kpi-valor { font-size: var(--t-dato); font-weight: 700; letter-spacing: -0.02em; margin-top: 4px; line-height: 1.15; color: var(--texto); }
.kpi-valor.texto { font-size: var(--t-seccion); font-weight: 650; letter-spacing: -0.01em; }
.kpi-detalle { color: var(--tenue); font-size: var(--t-meta); margin-top: 2px; }
</style>
