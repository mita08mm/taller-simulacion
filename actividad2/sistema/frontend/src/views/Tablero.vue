<script setup>
// Página de resultados (como una página de Power BI): filtros arriba que se aplican a todos los gráficos
// y una cuadrícula de mosaicos. «Editar» permite reordenar, cambiar el ancho, quitar y renombrar.
import { ref, computed, inject } from 'vue'
import { useDialog } from 'naive-ui'
import { buscarTablero, moverMosaico, abrirEnAnalisis, tableros } from '../tableros'
import { preguntasDe } from '../preguntas'
import Segmentadores from '../components/analisis/Segmentadores.vue'
import Mosaico from '../components/tablero/Mosaico.vue'

const props = defineProps({ id: { type: String, required: true } })
const emit = defineEmits(['navegar'])
const version = inject('version', ref(0))
const dialogo = useDialog()
const t = computed(() => buscarTablero(props.id))
const secciones = computed(() => (t.value ? preguntasDe(t.value.encuesta, version.value) : []))
const editando = ref(false)
const eliminar = () => dialogo.warning({
  title: 'Eliminar tablero', content: `¿Eliminar «${t.value.nombre}»?`, positiveText: 'Eliminar', negativeText: 'Cancelar',
  onPositiveClick: () => { tableros.lista.splice(tableros.lista.indexOf(t.value), 1); emit('navegar', 'analisis') },
})
</script>

<template>
  <div v-if="t" class="pagina ancha">
    <div class="encabezado">
      <div>
        <n-input v-if="editando" v-model:value="t.nombre" size="small" style="max-width: 360px" />
        <h1 v-else class="pagina-titulo">{{ t.nombre }}</h1>
        <div class="sub">Encuesta a {{ t.encuesta }} · {{ t.mosaicos.length }} gráficos</div>
      </div>
      <div class="botones">
        <n-button size="small" quaternary @click="emit('navegar', 'analisis')">+ Agregar gráfico</n-button>
        <n-button size="small" :type="editando ? 'primary' : 'default'" secondary @click="editando = !editando">{{ editando ? 'Listo' : 'Editar' }}</n-button>
        <n-button v-if="editando" size="small" quaternary type="error" @click="eliminar">Eliminar tablero</n-button>
      </div>
    </div>

    <div class="filtros">
      <Segmentadores v-model="t.filtros" :secciones="secciones" />
    </div>

    <div v-if="!t.mosaicos.length" class="vacio">Este tablero está vacío. En «Análisis», arma un gráfico y usa «Agregar a un tablero».</div>
    <div class="cuadricula">
      <Mosaico v-for="(m, i) in t.mosaicos" :key="m.id" :mosaico="m" :encuesta="t.encuesta" :filtros="t.filtros" :editando="editando"
        @abrir="abrirEnAnalisis(t.encuesta, m, t.filtros)" @quitar="t.mosaicos.splice(i, 1)" @mover="(p) => moverMosaico(t, i, p)"
        @ancho="m.ancho = m.ancho === 2 ? 1 : 2" />
    </div>
  </div>
  <div v-else class="pagina"><p class="vacio">Este tablero no existe.</p></div>
</template>

<style scoped>
.ancha { max-width: 1320px; }
.encabezado { display: flex; justify-content: space-between; align-items: flex-end; gap: 12px; margin-bottom: 10px; }
.sub { color: var(--tenue); font-size: var(--t-meta); }
.botones { display: flex; gap: 6px; }
.filtros { position: sticky; top: 0; z-index: 2; background: var(--fondo); padding: 8px 0 12px; border-bottom: 1px solid var(--borde); margin-bottom: 16px; }
.cuadricula { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.vacio { color: var(--suave); padding: 30px 0; }
@media (max-width: 1000px) { .cuadricula { grid-template-columns: 1fr; } :deep(.mosaico.ancho) { grid-column: span 1; } }
</style>
