// Reporte dinámico: lista de análisis guardados (pregunta(s), filtros, grupos, período...), compartida por
// todas las pantallas y guardada en el navegador. Cada análisis se vuelve a calcular al mostrarlo o descargarlo.
import { reactive, watch } from 'vue'

const CLAVE = 'reporte-analisis'
const leer = () => { try { return JSON.parse(localStorage.getItem(CLAVE)) ?? [] } catch { return [] } }

export const reporte = reactive({ analisis: leer() })
watch(() => reporte.analisis, (v) => localStorage.setItem(CLAVE, JSON.stringify(v)), { deep: true })
// Si se edita el reporte en otra pestaña (por ejemplo, la de imprimir), se sincroniza
window.addEventListener('storage', (e) => { if (e.key === CLAVE) reporte.analisis = leer() })

export function agregarAlReporte(analisis) {
  reporte.analisis.push({ ...JSON.parse(JSON.stringify(analisis)), id: Date.now() + Math.random() })
}
export const quitarDelReporte = (i) => reporte.analisis.splice(i, 1)
export function mover(i, paso) {
  const j = i + paso
  if (j < 0 || j >= reporte.analisis.length) return
  const [a] = reporte.analisis.splice(i, 1)
  reporte.analisis.splice(j, 0, a)
}
export const vaciarReporte = () => reporte.analisis.splice(0)
