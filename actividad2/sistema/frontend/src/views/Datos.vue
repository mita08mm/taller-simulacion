<script setup>
import { inject, ref } from 'vue'
import { importarCsv, urlExportar } from '../api'
import { useAccion } from '../useAccion'

const filtro = inject('filtro')
const { accion } = useAccion()
const subiendo = ref('')

async function subir(tipo, { file }) {
  subiendo.value = tipo
  await accion(() => importarCsv(tipo, file.file), { exito: (r) => `Se guardaron ${r.importadas} respuestas de ${tipo} en la base de datos` })
  subiendo.value = ''
  return false
}

</script>

<template>
  <div class="pagina">
    <h1 class="pagina-titulo">Importar y exportar</h1>
    <n-alert v-if="filtro.desde || filtro.hasta" type="info" :bordered="false" style="margin-bottom: 14px">
      Las exportaciones respetan el período elegido: {{ filtro.desde ?? 'inicio' }} a {{ filtro.hasta ?? 'hoy' }}.
    </n-alert>
    <p class="pagina-sub">Carga el CSV exportado de Microsoft Forms (titulados) o Google Forms (empleadores). El sistema traduce los textos de las preguntas y opciones a los códigos de la encuesta y guarda las respuestas con origen «importado»; volver a subir el archivo reemplaza la importación anterior (no duplica). Los datos personales (email, teléfono, LinkedIn, correo) se guardan aparte y no entran al análisis. La fecha de cada respuesta se toma de la columna «Hora de finalización» (Microsoft Forms) o «Marca temporal» (Google Forms).</p>

    <n-grid :cols="2" :x-gap="14" :y-gap="14" responsive="screen" item-responsive>
      <n-gi v-for="tipo in ['titulados', 'empleadores']" :key="tipo" span="2 l:1">
        <n-card :title="`Encuesta a ${tipo}`" size="small">
          <n-upload accept=".csv" :max="1" :show-file-list="false" :custom-request="(o) => subir(tipo, o)">
            <n-upload-dragger>
              <div style="font-weight: 600">{{ subiendo === tipo ? 'Importando…' : 'Arrastra el CSV aquí' }}</div>
              <div class="nota">o haz clic para elegir el archivo</div>
            </n-upload-dragger>
          </n-upload>
          <n-space style="margin-top: 12px" :wrap="false">
            <n-button tag="a" :href="urlExportar(tipo, filtro)" secondary>Exportar CSV</n-button>
            <n-button tag="a" :href="urlExportar(tipo, filtro, { formato: 'excel' })" secondary>Exportar para Excel</n-button>
          </n-space>
        </n-card>
      </n-gi>
    </n-grid>

  </div>
</template>

