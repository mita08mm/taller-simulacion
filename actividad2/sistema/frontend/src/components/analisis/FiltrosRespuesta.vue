<script setup>
// Filtros por respuesta: analizar solo a quienes eligieron ciertas respuestas en otras preguntas
// (por ejemplo, solo a quienes «No trabajan»). v-model: [{ pregunta, valores: [] }]
import { computed } from 'vue'
const props = defineProps({ modelValue: { type: Array, required: true }, secciones: { type: Array, default: () => [] } })
const emit = defineEmits(['update:modelValue'])
// Solo se puede filtrar por preguntas con opciones
const conOpciones = computed(() => props.secciones
  .map((s) => ({ type: 'group', label: s.titulo, key: s.titulo, children: s.preguntas.filter((p) => p.opciones.length).map((p) => ({ label: p.texto, value: p.codigo })) }))
  .filter((g) => g.children.length))
const opcionesDe = (codigo) => {
  for (const s of props.secciones) for (const p of s.preguntas) if (p.codigo === codigo) return p.opciones.map((o) => ({ label: o.etiqueta, value: o.codigo }))
  return []
}
const cambiar = (i, campo, valor) => {
  const lista = props.modelValue.map((f) => ({ ...f }))
  lista[i][campo] = valor
  if (campo === 'pregunta') lista[i].valores = []
  emit('update:modelValue', lista)
}
const agregar = () => emit('update:modelValue', [...props.modelValue, { pregunta: null, valores: [] }])
const quitar = (i) => emit('update:modelValue', props.modelValue.filter((_, k) => k !== i))
</script>

<template>
  <div>
    <div v-for="(f, i) in modelValue" :key="i" class="filtro">
      <n-select :value="f.pregunta" :options="conOpciones" filterable placeholder="Pregunta" style="flex: 3" @update:value="(v) => cambiar(i, 'pregunta', v)" />
      <n-select :value="f.valores" :options="opcionesDe(f.pregunta)" multiple placeholder="Respuestas" :disabled="!f.pregunta" style="flex: 2" @update:value="(v) => cambiar(i, 'valores', v)" />
      <n-button quaternary circle @click="quitar(i)" title="Quitar filtro">✕</n-button>
    </div>
    <n-button size="small" dashed @click="agregar">+ Agregar filtro</n-button>
  </div>
</template>

<style scoped>
.filtro { display: flex; gap: 8px; align-items: center; margin-bottom: 8px; }
</style>
