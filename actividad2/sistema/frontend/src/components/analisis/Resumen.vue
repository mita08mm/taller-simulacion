<script setup>
// Lo que dice el resultado, en frases simples: lo primero que ve el usuario
defineProps({ frases: { type: Array, default: () => [] } })
</script>

<template>
  <div class="resumen">
    <div class="resumen-titulo">Qué dicen los datos</div>
    <ul>
      <li v-for="(f, i) in frases" :key="i">{{ f }}</li>
    </ul>
  </div>
</template>

<style scoped>
.resumen { background: var(--superficie); border: 1px solid var(--borde); border-left: 3px solid var(--acento); border-radius: 8px; padding: 12px 16px; }
.resumen-titulo { font-weight: 600; font-size: var(--t-etiqueta); color: var(--acento); margin-bottom: 4px; text-transform: uppercase; letter-spacing: 0.07em; }
ul { margin: 0; padding-left: 16px; }
li { line-height: 1.5; font-size: var(--t-cuerpo); color: var(--texto); margin: 2px 0; }
</style>
