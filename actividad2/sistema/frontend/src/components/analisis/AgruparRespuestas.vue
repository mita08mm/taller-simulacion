<script setup>
// Agrupar respuestas de una pregunta (por ejemplo «Trabaja» = organización + emprendimiento) antes de cruzarla.
// v-model: [{ nombre, valores: [códigos] }]. Las respuestas que no estén en ningún grupo se quedan solas.
import { ref, computed, watch } from 'vue'
const props = defineProps({ modelValue: { type: Array, default: () => [] }, pregunta: { type: Object, required: true } })
const emit = defineEmits(['update:modelValue'])
const abierto = ref(false)
const borrador = ref([])
watch(abierto, (a) => { if (a) borrador.value = props.modelValue.length ? props.modelValue.map((g) => ({ ...g, valores: [...g.valores] })) : [{ nombre: '', valores: [] }, { nombre: '', valores: [] }] })
// Una respuesta solo puede estar en un grupo
const opcionesPara = (i) => props.pregunta.opciones.map((o) => ({
  label: o.etiqueta, value: o.codigo,
  disabled: borrador.value.some((g, k) => k !== i && g.valores.includes(o.codigo)),
}))
const validos = computed(() => borrador.value.filter((g) => g.nombre.trim() && g.valores.length))
const guardar = () => { emit('update:modelValue', validos.value.map((g) => ({ nombre: g.nombre.trim(), valores: g.valores }))); abierto.value = false }
const quitarTodo = () => { emit('update:modelValue', []); abierto.value = false }
const resumen = computed(() => props.modelValue.map((g) => g.nombre).join(', '))
</script>

<template>
  <span>
    <n-button size="tiny" :type="modelValue.length ? 'primary' : 'default'" secondary @click="abierto = true">
      {{ modelValue.length ? `Agrupada: ${resumen}` : 'Agrupar respuestas' }}
    </n-button>
    <n-modal v-model:show="abierto" preset="card" :title="'Agrupar respuestas'" style="width: 640px">
      <p class="nota" style="margin-top: 0">{{ pregunta.texto }}</p>
      <p class="nota">Junta respuestas parecidas en un grupo con nombre (por ejemplo, «Trabaja» = trabaja en una organización + emprendimiento propio). Sirve para que el cruce se lea mejor y para tener suficientes casos en cada combinación.</p>
      <div v-for="(g, i) in borrador" :key="i" class="grupo">
        <n-input v-model:value="g.nombre" placeholder="Nombre del grupo" style="flex: 1" />
        <n-select v-model:value="g.valores" :options="opcionesPara(i)" multiple placeholder="Respuestas del grupo" style="flex: 2" />
        <n-button quaternary circle @click="borrador.splice(i, 1)">✕</n-button>
      </div>
      <n-button size="small" dashed @click="borrador.push({ nombre: '', valores: [] })">+ Otro grupo</n-button>
      <template #footer>
        <n-space justify="end">
          <n-button v-if="modelValue.length" @click="quitarTodo">Quitar agrupación</n-button>
          <n-button type="primary" :disabled="!validos.length" @click="guardar">Aplicar</n-button>
        </n-space>
      </template>
    </n-modal>
  </span>
</template>

<style scoped>
.grupo { display: flex; gap: 8px; align-items: center; margin-bottom: 8px; }
</style>
