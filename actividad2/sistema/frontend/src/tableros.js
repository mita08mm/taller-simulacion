// Tableros de resultados (como páginas de Power BI): cada uno es una lista de gráficos («mosaicos»), cada
// mosaico es un análisis guardado (1 a 4 preguntas, grupos, respuesta desfavorable...). Los filtros del
// tablero se aplican a todos sus mosaicos. Se guardan en el navegador; la primera vez se cargan los del estudio.
import { reactive, watch } from 'vue'

const CLAVE = 'tableros-v2'
const SL = 'situacion_laboral'
const TRABAJA = [{ nombre: 'Trabaja', valores: ['trabajando', 'emprendimiento'] }, { nombre: 'No trabaja', valores: ['no_trabajo'] }]
const ACUERDO = [{ nombre: 'Desacuerdo', valores: ['1', '2'] }, { nombre: 'Acuerdo', valores: ['3', '4'] }]
const PERFIL = [
  'perfil_confianza', 'perfil_titulo_consistente', 'perfil_conoce_perfil', 'perfil_coherente_desempeno', 'perfil_desempeno_destacado',
  'perfil_competencias_laborales', 'perfil_valores', 'perfil_consulta_autoridades', 'perfil_opinion_practicas', 'perfil_participo_retroalimentacion',
  'perfil_vinculos_oportunidades', 'perfil_participo_vinculacion_entorno', 'perfil_participo_difusion', 'perfil_participo_vinculacion_profesionales',
  'perfil_consultado_desempeno', 'perfil_consultada_pertinencia', 'perfil_recurre_umss', 'perfil_consultado_autoevaluacion',
]

let n = 0
const m = (titulo, variables, extra = {}) => ({ id: `m${++n}`, titulo, variables, ancho: 1, ...extra })

export const TABLEROS_INICIALES = () => [
  { id: 'panorama', nombre: 'Panorama general', encuesta: 'titulados', filtros: [], mosaicos: [
    m('Situación laboral', [SL]),
    m('Formación complementaria', ['formacion_complementaria']),
    m('Satisfacción con la formación', ['likert_satisfaccion_global_formacion']),
    m('Años de vida profesional', ['anios_vida_profesional']),
    m('Género', ['genero']),
    m('Edad', ['edad']),
  ] },
  { id: 'insercion', nombre: 'Inserción laboral', encuesta: 'titulados', filtros: [], mosaicos: [
    m('¿La experiencia influye en tener trabajo?', ['anios_vida_profesional', SL], { grupos: { [SL]: TRABAJA }, desfavorable: 'No trabaja' }),
    m('¿La formación complementaria influye en tener trabajo?', ['formacion_complementaria', SL], { grupos: { [SL]: TRABAJA }, desfavorable: 'No trabaja' }),
    m('¿Quienes no trabajan valoran peor la formación?', ['likert_satisfaccion_global_formacion', SL], { grupos: { [SL]: TRABAJA, likert_satisfaccion_global_formacion: ACUERDO }, desfavorable: 'No trabaja' }),
    m('Situación, formación complementaria, años y satisfacción', [SL, 'formacion_complementaria', 'anios_vida_profesional', 'likert_satisfaccion_global_formacion'], { ancho: 2 }),
  ] },
  { id: 'posgrado', nombre: 'Posgrado', encuesta: 'titulados', filtros: [], mosaicos: [
    m('Interés en un posgrado', ['interes_posgrado']),
    m('Área de interés', ['area_interes_posgrado']),
    m('Dónde lo haría', ['organizacion_interes_posgrado']),
    m('¿La FCyT tiene programas afines?', ['likert_oferta_posgrado_fcyt']),
    m('¿El área cambia con la edad?', ['edad', 'area_interes_posgrado'], { ancho: 2 }),
    m('Área y edad: afinidad de la oferta y elección de la FCyT', ['area_interes_posgrado', 'edad', 'likert_oferta_posgrado_fcyt', 'organizacion_interes_posgrado'],
      { ancho: 2, contar: { organizacion_interes_posgrado: 'Direccion_Posgrado_FCyT' } }),
  ] },
  { id: 'empleo', nombre: 'Calidad del empleo', encuesta: 'titulados', filtros: [{ pregunta: SL, valores: ['trabajando'] }], mosaicos: [
    m('Sector', ['sector_publico_privado']),
    m('Remuneración mensual', ['remuneracion_promedio']),
    m('Tiempo hasta el primer trabajo', ['tiempo_primer_trabajo']),
    m('Pertinencia del puesto', ['likert_pertinencia_puesto']),
    m('¿El sueldo depende del sector?', ['sector_publico_privado', 'remuneracion_promedio'], { ancho: 2 }),
  ] },
  { id: 'curriculo', nombre: 'Formación y currículo', encuesta: 'titulados', filtros: [], mosaicos: [
    m('Asignaturas que dieron ventaja', ['asignaturas_ventaja']),
    m('Asignaturas poco útiles', ['asignaturas_poco_utiles']),
    m('Aspectos útiles de la carrera', ['aspectos_utilidad']),
    m('Aspectos a mejorar', ['aspectos_mejorar']),
    m('Concordancia formación–mercado', ['likert_concordancia_requerimientos'], { ancho: 2 }),
  ] },
  { id: 'empleadores', nombre: 'Demanda y valoración', encuesta: 'empleadores', filtros: [], mosaicos: [
    m('Tamaño de la organización', ['tamano']),
    m('¿Piensan contratar?', ['probabilidad_contratacion']),
    m('Contrataron en los últimos 5 años', ['contrato_ultimos_5_anios']),
    m('Nivel de formación que piden', ['nivel_formacion_demandado']),
    m('Valoración del perfil y relación con la carrera', PERFIL, { tipo: 'radar', ancho: 2 }),
    m('Áreas emergentes', ['areas_emergentes']),
    m('Herramientas que piden', ['herramientas']),
    m('Habilidades que piden', ['habilidades'], { ancho: 2 }),
  ] },
]

const leer = () => { try { return JSON.parse(localStorage.getItem(CLAVE)) } catch { return null } }
export const tableros = reactive({ lista: leer() ?? TABLEROS_INICIALES() })
watch(() => tableros.lista, (v) => localStorage.setItem(CLAVE, JSON.stringify(v)), { deep: true })

export const buscarTablero = (id) => tableros.lista.find((t) => t.id === id)
export function nuevoTablero(nombre, encuesta = 'titulados') {
  const t = { id: `t${Date.now()}`, nombre, encuesta, filtros: [], mosaicos: [] }
  tableros.lista.push(t)
  return t
}
export function agregarMosaico(idTablero, analisis) {
  const t = buscarTablero(idTablero)
  if (!t) return
  const { titulo, variables, grupos, desfavorable, agrupar, contar, mostrar } = analisis
  t.mosaicos.push(JSON.parse(JSON.stringify({ id: `m${Date.now()}`, titulo, variables, grupos, desfavorable, agrupar, contar, mostrar, ancho: variables.length > 1 ? 2 : 1 })))
}
export function moverMosaico(t, i, paso) {
  const j = i + paso
  if (j < 0 || j >= t.mosaicos.length) return
  const [x] = t.mosaicos.splice(i, 1)
  t.mosaicos.splice(j, 0, x)
}
export const restaurarTableros = () => { tableros.lista = TABLEROS_INICIALES() }

// Para abrir un mosaico en «Análisis» con su misma configuración
export function abrirEnAnalisis(encuesta, mosaico, filtros) {
  sessionStorage.setItem('abrir-analisis', JSON.stringify({ encuesta, ...mosaico, filtros }))
  location.hash = '#/analisis'
}
