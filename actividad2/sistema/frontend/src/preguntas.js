// Preguntas de cada encuesta (con su escala y opciones), pedidas una vez y compartidas por todas las pantallas
import { reactive } from 'vue'
import { obtener } from './api'

const cache = reactive({})
const pendientes = {}
export function preguntasDe(encuesta, version = 0) {
  const clave = `${encuesta}:${version}`
  if (!cache[clave] && !pendientes[clave]) {
    pendientes[clave] = obtener('/api/analisis/preguntas', { encuesta })
      .then((s) => { cache[clave] = s })
      .catch(() => { cache[clave] = [] })
      .finally(() => { delete pendientes[clave] })
  }
  return cache[clave] ?? []
}
export const todas = (secciones) => secciones.flatMap((s) => s.preguntas)
export const corto = (t, n = 60) => { const x = (t ?? '').replace(/^[¿\s]+|[?:\s]+$/g, ''); return x.length > n ? x.slice(0, n - 1) + '…' : x }
