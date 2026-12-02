<script setup>
// Filtros como en Power BI: cada filtro es una etiqueta «Pregunta: respuestas ✕». «+ Filtro» abre un panel
// para elegir la pregunta y marcar las respuestas. v-model: [{ pregunta, valores }]
import { ref, computed } from 'vue'
import { corto, todas } from '../../preguntas'
const props = defineProps({ modelValue: { type: Array, required: true }, secciones: { type: Array, default: () => [] } })
const emit = defineEmits(['update:modelValue'])

const porCodigo = computed(() => Object.fromEntries(todas(props.secciones).map((p) => [p.codigo, p])))
const opcionesPregunta = computed(() => props.secciones
  .map((s) => ({ type: 'group', label: s.titulo, key: 'g' + s.titulo, children: s.preguntas.filter((p) => p.opciones.length).map((p) => ({ label: p.texto, value: p.codigo })) }))
  .filter((g) => g.children.length))
const etiqueta = (f) => {
  const p = porCodigo.value[f.pregunta]
  const resp = f.valores.map((v) => p?.opciones.find((o) => o.codigo === v)?.etiqueta ?? v)
  return { pregunta: corto(p?.texto ?? f.pregunta, 34), respuestas: resp.length > 2 ? `${resp.length} respuestas` : resp.map((r) => corto(r, 26)).join(', ') }
}

const abierto = ref(false)
const editando = ref(-1)
const pregunta = ref(null)
const valores = ref([])
const abrir = (i = -1) => {
  editando.value = i
  pregunta.value = i >= 0 ? props.modelValue[i].pregunta : null
  valores.value = i >= 0 ? [...props.modelValue[i].valores] : []
  abierto.value = true
}
const opciones = computed(() => porCodigo.value[pregunta.value]?.opciones ?? [])
function aplicar() {
  const lista = [...props.modelValue]
  const f = { pregunta: pregunta.value, valores: valores.value }
  if (editando.value >= 0) lista[editando.value] = f
  else lista.push(f)
  emit('update:modelValue', lista)
  abierto.value = false
}
const quitar = (i) => emit('update:modelValue', props.modelValue.filter((_, k) => k !== i))
</script>

<template>
  <div class="segmentadores">
    <span v-for="(f, i) in modelValue" :key="i" class="chip" @click="abrir(i)" :title="porCodigo[f.pregunta]?.texto">
      <span class="chip-p">{{ etiqueta(f).pregunta }}:</span> {{ etiqueta(f).respuestas }}
      <button class="chip-x" title="Quitar filtro" @click.stop="quitar(i)">×</button>
    </span>
    <n-popover v-model:show="abierto" trigger="manual" placement="bottom-start" :style="{ width: '440px' }" @clickoutside="abierto = false">
      <template #trigger>
        <button class="agregar" @click="abrir()">+ Filtro</button>
      </template>
      <div class="panel">
        <div class="titulo-panel">Mostrar solo a quienes respondieron</div>
        <n-select v-model:value="pregunta" :options="opcionesPregunta" filterable placeholder="Elige una pregunta" size="small" @update:value="valores = []" />
        <div v-if="pregunta" class="respuestas">
          <n-checkbox-group v-model:value="valores">
            <div v-for="o in opciones" :key="o.codigo"><n-checkbox :value="o.codigo" :label="o.etiqueta" /></div>
          </n-checkbox-group>
        </div>
        <div class="pie">
          <n-button size="small" quaternary @click="abierto = false">Cancelar</n-button>
          <n-button size="small" type="primary" :disabled="!pregunta || !valores.length" @click="aplicar">Aplicar</n-button>
        </div>
      </div>
    </n-popover>
  </div>
</template>

<style scoped>
.segmentadores { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; }
.chip { display: inline-flex; align-items: center; gap: 4px; background: var(--superficie); color: var(--texto); border: 1px solid var(--borde); border-radius: 999px; padding: 3px 4px 3px 10px; font-size: var(--t-meta); cursor: pointer; max-width: 420px; }
.chip:hover { border-color: var(--acento-borde); }
.chip-p { color: var(--suave); }
.chip-x { border: 0; background: none; cursor: pointer; color: var(--suave); font-size: 15px; line-height: 1; padding: 0 4px; border-radius: 50%; }
.chip-x:hover { color: var(--mal); }
.agregar { border: 1px dashed var(--tenue); background: none; border-radius: 999px; padding: 3px 12px; font-size: var(--t-meta); color: var(--suave); cursor: pointer; }
.agregar:hover { border-color: var(--acento); color: var(--acento); }
.panel { display: grid; gap: 10px; }
.titulo-panel { font-weight: 600; font-size: 13px; }
.respuestas { max-height: 260px; overflow-y: auto; padding: 4px 2px; display: grid; gap: 4px; font-size: 13px; }
.pie { display: flex; justify-content: flex-end; gap: 6px; }
</style>
