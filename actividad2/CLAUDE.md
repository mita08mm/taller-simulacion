# Actividad 2 — Análisis de Mercado y Herramienta de Recolección de Datos

> Alcance: todo lo de abajo aplica al trabajo dentro de `actividad2/`.

## Contexto
- **Tema:** Análisis de Mercado sobre perfil, formación continua y empleabilidad
  de los titulados de Ingeniería en Sistemas (UMSS), enfoque ARCUSUR.
- **Uso de IA (actualizado 2026-10-12, indicación del docente):** se permite
  usar IA siempre que quede **documentado**. El informe tiene la sección
  "Declaración de Uso de Inteligencia Artificial" (antes de las Referencias)
  con una tabla tarea → qué hizo la IA → qué revisó/decidió el autor, y la
  herramienta citada en las Referencias (APA 7). Cada vez que la IA haga una
  parte nueva del trabajo, agregar la fila correspondiente. No presentar como
  propio de la IA ni del autor algo que no se pueda verificar: lo que
  dependa del autor queda como `[Completar: ...]` para que lo llene él.
  Reemplaza la regla anterior ("no mencionar IA en el informe").
- **Enunciado:** transcrito completo en `actvidad2.tex` (no tocar ese archivo
  como si fuera el informe — es solo la copia fiel de lo que pidió el docente,
  igual que `Actividad1.tex` en `actividad1/`).
- **Dos entregables distintos:**
  1. Informe escrito con la estructura oficial de 7 puntos (ver
     `actvidad2.tex`, sección "Estructura Oficial del Documento").
  2. Un sistema de software propio (no basta con formularios web + Excel —
     confirmado directamente con el docente) que importa los datos y hace el
     análisis + dashboard.

## Decisiones ya confirmadas con el docente
- **Captura de datos:** dos formularios externos distintos — titulados
  responden por Microsoft Forms (forms.cloud.microsoft), empleadores por
  Google Forms. Ambos instrumentos transcritos en `actvidad2.tex`, Anexos.
- **Empresas a encuestar:** 5 (no 3 como decía el enunciado original).
- **Sistema propio:** sí, obligatorio — Java en el backend (pedido explícito
  del docente, mismo lenguaje que `actividad1/`).
- **Stack elegido:** backend Java puro (`com.sun.net.httpserver`, sin Maven
  ni dependencias externas — se abandonó Javalin por problemas de instalación
  de Maven en la máquina); frontend Vue (Vite + pnpm).
- **Variables a analizar:** las decide el equipo (el docente lo dejó abierto),
  no vienen dadas. Propuesta inicial en `PLAN.md` sección "Variables".
- **Base del análisis (decisión del usuario, 2026-10-12):** todo el análisis
  se hace sobre las preguntas reales de los formularios (Anexos de
  `actvidad2.tex`) y sus respuestas — no sobre lo que piden literalmente las
  Historias de Usuario del enunciado. Donde la HU pide algo que el formulario
  no pregunta (año de egreso → se usa `anios_vida_profesional`; posgrado
  *deseado* y financiamiento *futuro* → solo existe nivel/financiamiento del
  programa *ya cursado*; Likert 1–5 → el formulario usa 4 niveles), manda el
  formulario.
- **Indicaciones del docente sobre el informe (2026-10-12):**
  - ARCU-SUR no se transcribe: se trata de **responder** sus criterios con el
    propio trabajo (análisis + sistema). Eso está en la sección "Respuesta a
    los Criterios ARCU-SUR" (generada en `tex/generado/criterios_arcusur.tex`):
    por criterio, qué pide (una línea), evidencia del estudio y aspectos
    favorables/desfavorables (regla explícita: favorable si > 50%).
  - Todo análisis tiene que decir **para qué se hace y qué aporta**, escrito
    como trabajo de grado (prosa), no como preguntas y respuestas. Nada sin
    justificar ni inventado. Antes de agregar una tabla o prueba nueva,
    escribir su propósito; si no responde a nada, no va.
- **El formulario no se modifica** y solo se envía a titulados de Ingeniería
  de Sistemas de la UMSS (2026-10-12). Los problemas de diseño que tiene se
  resuelven como decisiones de análisis o limitaciones declaradas: ver
  `PLAN.md` sección 5.6. No proponer cambios de preguntas.
- **Formulario propio y base de datos (2026-10-19, el docente aprobó empezar
  con un formulario):** el sistema tiene su propio formulario público
  (`#/encuesta/titulados`, `#/encuesta/empleadores`), editor de preguntas
  (CRUD) y CRUD de respuestas. Base: **PostgreSQL 18** (instalado en la Mac
  del usuario, `/Library/PostgreSQL/18`) con diseño mixto, elegido por el
  usuario tras analizar los parámetros del problema: estructura de encuestas
  relacional (FK) + respuestas como documentos **JSONB** (dispersas por las
  ramas, con listas, y la forma cambia al editar preguntas). La integridad
  respuesta→opción no la da una FK: se controla con SQL antes de borrar
  (con respuestas → se desactiva). Driver en `sistema/backend/lib/`,
  credenciales en `sistema/backend/db.properties` (gitignored). Única pregunta
  agregada respecto de Forms: `anio_titulacion` (decisión del usuario; conviene
  confirmarla con el docente). El resto replica el formulario de Forms.

- **Informe de Calidad y Validación (2026-10-28):** `referencias/calidad_validacion.tex`
  es **solo una referencia**, no un estándar ni un entregable (su contenido,
  tiempos de espera de clientes, es de otro contexto; aclarado por el
  usuario). Sirve para comparar si a `tex/Informe.tex` le sobran o le
  faltan secciones. No crear un documento nuevo con esa estructura ni
  copiar sus datos.

- **Cruces (tablas de contingencia), 2026-11-04:** siguen el procedimiento
  que el docente resolvió en pizarra (posgrado × financiamiento):
  descripción del problema con $X$ = variable independiente (filas) e $Y$ =
  dependiente (columnas) → hipótesis $H_0$/$H_1$ → datos (T1…T10) → $FO_{ij}$
  → $FE_{ij}$ → $X_0^2$ → teórico $X^2_{(f-1)(c-1),\alpha}$ → relación →
  conclusión Si/Sino → recomendación. Son 13 (C1–C13, `Analisis.CRUCES`);
  C8–C13 agregan patrones demográficos y la experiencia (junior/consolidado,
  corte en la mediana). El panel muestra todos los pasos (el usuario los
  pidió visibles por el ejemplo del docente). En la pizarra el docente anotó
  1.63 como teórico para gl=6 (cola izquierda); el sistema usa la cola
  derecha (12.592), como Coss Bu — pendiente confirmar con el docente.

- **Informe nuevo (2026-11-26):** el informe anterior quedó congelado en
  `tex/anterior_v1/` (con su copia de `generado/`); `tex/Informe.tex` se rehace
  sección por sección. Conceptos de clase ordenados como un solo análisis:
  medición (tipo de variable, subjetividad) → descriptivo → uniformidad →
  contingencia + mapa de calor → independencia → si hay dependencia,
  incidencia ("influencia de otras variables") → factor de riesgo →
  multivariable. **Factores de ponderación = pesos de las escalas de acuerdo**
  (Totalmente en desacuerdo = 1 … Totalmente de acuerdo = 4) para obtener un
  puntaje promedio (decisión del usuario). No se arman índices con pesos
  inventados.
- **Uniformidad e independencia (2026-11-23, corrección del docente "Uniformidad"):**
  los apuntes (cap. 3) separan dos principios. Los cruces chi-cuadrada cubren
  **independencia**; la **uniformidad** se cubre con la prueba de las frecuencias
  ($FE = n/k$, $x_0^2$ vs $x^2_{\alpha,k-1}$, conclusión "Uniformidad"/"No
  uniformidad"), 6 pasos del apunte. 8 pruebas F1–F8 (`Analisis.UNIFORMIDAD`,
  `Estadistica.pruebaFrecuencias`), en el informe (sección "Pruebas de
  Uniformidad", fragmentos `uniformidad_F*.tex` + `resumen_uniformidad.tex`) y en
  el panel ("¿Hay respuestas preferidas?" por criterio). Ejemplo de la
  Formulación: áreas de los 10 titulados del apunte multivariable (3,2,3,2 → 0.4).
  La prueba de los promedios no se aplicó: necesita la media real de la población.
  Otras correcciones del docente aún pendientes: factores de riesgo, mapas de
  calor en el PDF, secciones "Análisis descriptivo"/"Análisis exploratorio",
  incidencia de unas variables sobre otras.
- **Análisis con datos reales (2026-11-27):** la sección 3 tiene cuatro análisis
  de titulados (1 inserción y experiencia, 2 demanda de posgrado, 3 calidad del
  empleo, 4 antes/después de la IA con cohorte = años de vida profesional ≤ 3) y
  la sección 4 el de empleadores, cada uno con pasos 1–7 y la interpretación en
  texto corrido (qué significa, a qué se llega, recomendación), sin etiquetas.
  Números escritos a mano desde la base de datos. `Ejemplo_Completo.tex` y
  `Consulta_Modelamientos.tex` se borraron por no usarse más.

- **Panel dinámico (2026-12-02, pedido del usuario):** se eliminaron las 7 páginas de
  criterios, Inicio y las herramientas fijas. El panel tiene **Análisis** (cualquier
  pregunta, 1 a 4 variables: `Explorar.java`, `Cruces.java`, `Multivariable.java`;
  filtros por respuesta, grupos del usuario, agrupación automática si FE < 5, respuesta
  desfavorable, «mostrar solo» respuestas) y **Reporte** (`ReporteDinamico.java`: lista
  guardada en el navegador, PDF por impresión, Excel/CSV). Vista de usuario primero
  (frases y gráficos), cálculos en «Ver detalle». Gráficos propios en
  `frontend/src/components/graficos/`. `Analisis.java`/`Criterios.java` quedan solo para
  `ReporteTex`, que se corre por consola: el informe LaTeX no está en el panel (pedido del
  usuario: el panel es para el usuario final). Menú: Titulados, Empleadores (tableros),
  Herramientas (Análisis, Reporte, Nuevo tablero), Administración. La regla de consistencia (desempleo > vida
  profesional) se aplica en `Explorar.consistencia`.
- **Informe 100% dinámico (2026-11-04, pedido del usuario: "para que nuestras
  encuestas puedan actualizar"):** ningún número de resultados va escrito a mano
  en `tex/Informe.tex`. Resumen, interpretación de abiertas, conclusiones y
  propuestas se generan en `ReporteTex.java` (frases condicionadas al
  resultado de cada prueba). Solo los ejemplos de la Formulación (5 titulados
  y los 10 de la pizarra) son fijos, por ser ilustrativos. Se regenera por
  consola con `ReporteTex` (ya no hay botón en el panel; ver `sistema/README.md`).

## Archivos clave
- `actvidad2.tex` — enunciado original transcrito (fuente de verdad del
  enunciado, no editar como informe).
- `tex/Informe.tex` — el informe entregable (portada + entornos reutilizables
  de `actividad1/`: `mitabla`, `lstset`, tikz). MVP completo (2026-10-12):
  metodología según ARCU-SUR, herramienta y resultados. El modelo de
  simulación (generador congruencial + Transformada Inversa discreta,
  escenario base vs. modificado) se quitó del informe y del sistema
  (2026-10-19): el docente indicó que implica proyectar/predecir con otras
  variables y datos que no se trabajan en esta actividad (ver `PLAN.md`
  sección 5.4).
  **Datos reales (2026-10-19):** el dataset de prueba se eliminó. Los datos
  son los CSV reales exportados de Forms (148 titulados de Microsoft Forms,
  53 empleadores de Google Forms con 18 ítems de perfil), que se cargan a la
  base con `FormsImport.java` (traduce texto de pregunta/opción a códigos e
  informa lo no reconocido). Los CSV tienen datos personales: viven solo en
  `sistema/backend/src/main/resources/` y están gitignored. El informe ya
  está con los datos reales (2026-10-19): se quitaron `\datosprueba` /
  `\avisoprueba`, se escribieron resumen y conclusiones.
  `Ejemplo_Criterio_323.tex` (borrador aparte para probar el criterio 3.2.3
  antes de meterlo al informe) y `PREGUNTA_DOCENTE_CHI_CUADRADA.md` (ya
  resuelto) se borraron por no usarse más (2026-10-20). Las preguntas
  abiertas de empleadores (10–12) se codifican
  en categorías por palabras clave (`Abiertas.java`; revisar con
  `java ... com.actividad2.Abiertas`, que lista lo que quedó sin categoría);
  la regla se publica en el informe. Las celdas `[Completar]` de la
  declaración de IA las llena el autor. Las secciones 3–5 incluyen con `\input` los fragmentos de
  `tex/generado/`, que genera `sistema/backend/.../ReporteTex.java` con el
  procedimiento paso a paso (formato de `referencias/apuntes_simulacion.tex`,
  pedido del usuario: cada número tiene que mostrar de dónde sale). No editar
  `tex/generado/` a mano; regenerar (ver `sistema/README.md`). El informe va
  en **blanco y negro** (sin colores: marcas en negrita, `hidelinks`).
- `PLAN.md` — plan de arquitectura + explicación detallada de las fórmulas
  estadísticas que se van a usar, con preguntas pendientes para el docente.
- `sistema/` — backend Java (sin Maven, `com.sun.net.httpserver` nativo del
  JDK, sin dependencias externas) + frontend Vue 3 con Naive UI (componentes)
  y ECharts (gráficos: barras, dona, mapas de calor, radar). **Panel organizado
  por criterio ARCU-SUR** (decisión del usuario, 2026-10-19): Inicio (resumen
  de criterios) → una pantalla por criterio (2.1.2, 2.1.7, 2.4.1, 2.4.2, 3.2.1,
  3.2.2, 3.2.3) con la misma estructura: qué pide → valoración (favorable si
  > 50%) → 3 indicadores → máximo 3 gráficos → relaciones entre preguntas
  (chi-cuadrada) → "Más detalle" plegado. Luego "Comparar dos preguntas" y
  Administración. La valoración la calcula `Criterios.java` (`/api/criterios`).
  No mostrar códigos internos (C1–C7, U1…, HU…) en la interfaz: los cruces se
  nombran por su título. Cada pantalla tiene su URL (`#/empleo`, `#/perfil`…).
  Ver `sistema/README.md` para cómo correrlo.
  **Pruebas unitarias (2026-11-11):** `backend/src/test/java/com/actividad2/`
  (JUnit 5, lanzador independiente en `backend/lib/`, sin Maven) — cubren las
  clases sin base de datos: `Estadistica` (IC, chi-cuadrada, con los mismos
  ejemplos de `Informe.tex` 2.5), `Csv` (comillas, separador `;`, BOM) y
  `Dataset` (que de verdad borra los datos personales al construirse, no solo
  que dice hacerlo; normalización de fechas ambiguas). Correr desde
  `sistema/README.md`, sección "Pruebas unitarias".
- `GLOSARIO.md` — glosario personal de términos (estadística, metodología,
  software), no es parte del informe.

## Base teórica (de `referencias/`, libro de Coss Bu)

- **Intervalo de confianza para una media** — `referencias/cap6_analisis_resultados.tex`,
  sección 6.1. Fórmula completa y ejemplo numérico explicado en `PLAN.md`
  sección 2.
- **Chi-cuadrada** — `referencias/cap3_pruebas_estadisticas.tex`, sección 3.2.
  **Importante:** esa sección solo trae la prueba de bondad de ajuste de
  **una** variable ($FE_i = N/n$). La prueba de independencia que
  necesitamos (dos variables cruzadas, tabla de contingencia,
  $FE_{ij} = \text{fila}\times\text{columna}/N$) **no está textual en el
  libro** — es la extensión estándar, pendiente de confirmar con el docente
  si se puede usar (ver `PLAN.md` sección 3 y 4, pregunta A.1).

## Fuentes oficiales de ARCUSUR
Documentos oficiales (arcusur.org) para citar en la sección 7 (Referencias,
formato APA 7) y para fundamentar el Marco Metodológico:
- Criterios de Ingeniería (mayo 2019): https://www.arcusur.org/wp-content/uploads/2024/03/Criterios_de_Ingenieria_Mayo_2019.pdf
  — define las 4 dimensiones (Contexto Institucional, Proyecto Académico,
  Comunidad Universitaria, Infraestructura) y, dentro de la Dimensión 2
  (Proyecto Académico), el criterio de pertinencia: correspondencia entre
  la formación ofrecida y las demandas del contexto social, económico y
  laboral (perfil del egresado, empleabilidad, vinculación con el sector
  productivo). Ya citado en `tex/Informe.tex`, sección 1.3 (Justificación).
- Guía de Autoevaluación de Ingeniería: https://www.arcusur.org/wp-content/uploads/2024/02/Guia_de_Autoevaluacion_Ingenieria.pdf
- Guía de Pares de Ingeniería: https://www.arcusur.org/wp-content/uploads/2024/02/Guia_de_Pares_Ingenieria.pdf

## Reglas de notación / estilo
- Mismas reglas de `act_1`/`actividad1` aplican donde correspondan: no dejar
  líneas en blanco dobles/múltiples seguidas al editar archivos.
- Citar siempre la referencia exacta (archivo + sección) al usar una
  fórmula del libro — no copiar fórmulas sin decir de dónde salen.
- Si una fórmula necesaria no está en las referencias (como el caso de la
  tabla de contingencia arriba), decirlo explícitamente y marcarlo como
  pregunta pendiente para el docente, no presentarla como si viniera del
  libro.

## Fallos / cosas a recordar
- El enunciado original decía fecha de entrega 13 de septiembre — hay que
  confirmar con el docente si sigue vigente (ver `PLAN.md` sección 4,
  pregunta D).
- `actvidad2.tex` compila en la raíz de `actividad2/` (no dentro de `tex/`),
  así que su `build/` queda en `actividad2/build/`, no en `actividad2/tex/build/`
  — el `.gitignore` de esta carpeta ya cubre ambos casos.
- Git: nunca commitear/pushear sin que el usuario lo pida explícitamente, y
  siempre pasarle el comando en vez de ejecutarlo (ver memoria global).
