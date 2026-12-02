# Sistema — Observatorio de Titulados (Actividad 2)

Sistema propio para recolectar y analizar las encuestas a titulados y a
empleadores de Ingeniería de Sistemas (UMSS). Recibe respuestas por su propio
formulario o importa los CSV de Microsoft Forms (titulados) y Google Forms
(empleadores), las guarda en PostgreSQL y responde a los criterios ARCU-SUR
con indicadores, cruces de variables y reportes.

## Estructura

```
sistema/
  backend/    Java 21 puro (com.sun.net.httpserver, sin Maven) + PostgreSQL (driver en backend/lib/)
  frontend/   Vue 3 + Vite + Naive UI (componentes) + ECharts (gráficos)
```

## Cómo correrlo

**1. Base de datos (una sola vez).** Requiere PostgreSQL (probado con la versión 18):
```
psql -U postgres -h localhost -c "CREATE ROLE actividad2 LOGIN PASSWORD 'una_clave_segura';"
psql -U postgres -h localhost -c "CREATE DATABASE actividad2 OWNER actividad2;"
```
Crear `backend/db.properties` (no se sube a git):
```
url=jdbc:postgresql://localhost:5432/actividad2
user=actividad2
password=una_clave_segura
```
Al iniciar, el backend crea las tablas (`src/main/resources/schema.sql`) y carga
la estructura de las dos encuestas (`Semilla.java`) si todavía no existe.

**2. Backend:**
```
cd backend
javac -cp lib/postgresql-42.7.5.jar -d target/classes src/main/java/com/actividad2/*.java
java -cp target/classes:src/main/resources:lib/postgresql-42.7.5.jar com.actividad2.Main
```
Sirve en `http://localhost:7070` (otro puerto: `PUERTO=7071 java ...`). Si sale
`Address already in use`, ya hay un backend corriendo en ese puerto.

**Pruebas unitarias (caja blanca):** `src/test/java/com/actividad2/` tiene
las pruebas de las clases sin dependencia de la base de datos (`Estadistica`,
`Csv`, `Dataset`, y `Cruces`/`Multivariable` con datos armados a mano) con JUnit 5, usando el lanzador independiente en `lib/`
(sin Maven, igual que el resto del proyecto):
```
cd backend
javac -cp "lib/postgresql-42.7.5.jar:lib/junit-platform-console-standalone.jar:target/classes" \
  -d target/test-classes src/test/java/com/actividad2/*.java
java -jar lib/junit-platform-console-standalone.jar execute \
  -cp "target/classes:target/test-classes" --scan-classpath target/test-classes
```
Para agregar pruebas de una clase nueva: crear `NombreTest.java` en esa misma
carpeta con métodos `@Test`, y volver a correr los dos comandos de arriba.

**3. Frontend** (en otra terminal):
```
cd frontend
pnpm install
pnpm run dev
```
Panel: `http://localhost:5173`. Formulario público:
`http://localhost:5173/#/encuesta/titulados` y `…/#/encuesta/empleadores`.
Para usar otro backend: `VITE_API_URL=http://localhost:7071 pnpm run dev`.

**4. Cargar las respuestas reales** (una vez, o cada vez que haya un CSV nuevo de Forms):
en el panel, *Administración → Importar y exportar*, arrastrar el CSV tal como lo
exporta Forms. O por consola:
```
cd backend
# simular (muestra qué texto se tradujo a qué código y qué no se reconoció; no guarda nada):
java -cp target/classes com.actividad2.FormsImport titulados "archivo.csv"
# guardar en la base (reemplaza la importación anterior de esa encuesta, no duplica):
java -cp target/classes:src/main/resources:lib/postgresql-42.7.5.jar com.actividad2.FormsImport titulados "archivo.csv" --guardar
```
Los CSV reales tienen datos personales: se guardan en `backend/src/main/resources/`
y están en `.gitignore`. **No se suben a git.**

## Panel

| Menú | Pantalla | Qué muestra |
|---|---|---|
| Titulados / Empleadores | Tableros (Panorama general, Inserción laboral, Posgrado, Calidad del empleo, Formación y currículo; Demanda y valoración; y los que se creen) | Como páginas de Power BI: filtros arriba que se aplican a todos los gráficos y una cuadrícula de gráficos; cada uno muestra una frase, un dato y el gráfico, y «Detalle» lo abre en Análisis. «Editar» reordena, cambia el ancho, quita y renombra; «Nuevo tablero» crea otro. Se guardan en el navegador. |
| Herramientas | Análisis | Se elige la encuesta, de 1 a 4 preguntas y, si se quiere, filtros por respuesta («solo quienes no trabajan»). Con **una** pregunta: resumen en frases, indicadores y gráfico (barras, torta o tabla). Con **dos**: tabla cruzada, mapa de calor o barras apiladas, prueba de independencia, incidencia y factor de riesgo (se marca qué respuesta es desfavorable); las respuestas se pueden agrupar a mano («Trabaja» = organización + emprendimiento) y, si alguna frecuencia esperada es menor que 5, se agrupan solas. Con **tres o cuatro**: las dos primeras forman los grupos y las demás se promedian (o se cuenta una respuesta) en cada grupo, con barras agrupadas, dispersión y tabla. En todos los casos, «Ver detalle» muestra los cálculos. Funciona con cualquier pregunta de la encuesta, también las que se agreguen en el editor. |
| Herramientas | Reporte | Los análisis agregados desde «Análisis» (con sus filtros, grupos y respuestas elegidas), en el orden que se quiera. Se imprimen o guardan en PDF (con o sin los cálculos) o se descargan en Excel o CSV; cada análisis se recalcula con los datos actuales. También descarga las respuestas individuales de cada análisis. |
| Administración | Preguntas de la encuesta | Editor de secciones, preguntas y opciones (el orden de las preguntas y opciones se cambia arrastrando desde el asa de 6 puntos, con `vue-draggable-plus`) |
| Administración | Respuestas | Enlaces del formulario, listado y detalle, revisión de calidad (casi vacías, nombres sin sentido, duplicados) |
| Administración | Importar y exportar | Carga de CSV de Forms y descarga de los datos limpios |

Los gráficos son componentes propios sobre ECharts, en `frontend/src/components/graficos/`
(`GraficoBarras`, `GraficoTorta`, `GraficoRadar`, `MapaCalor`, `GraficoDispersion`,
`GraficoUniformidad`); los del análisis, en `frontend/src/components/analisis/`.

La barra lateral se pliega (solo íconos) y se ajusta el ancho arrastrando su borde. La barra superior tiene el filtro de período (solo deja elegir días con respuestas y abre en el mes del último dato): todos los indicadores se recalculan
solo con las respuestas de ese período. Cada gráfico tiene un botón para bajarlo
como imagen PNG. Cada pantalla tiene su propia dirección (`#/empleo`, `#/perfil`, ...).

## Base de datos

PostgreSQL con un diseño mixto (justificación en el informe):

| Tabla | Contenido |
|---|---|
| `encuesta`, `seccion`, `pregunta`, `opcion` | Estructura de las encuestas, relacional con claves foráneas. La edita el panel. |
| `respuesta` | Una fila por persona; sus respuestas en la columna `datos` (JSONB): `{"codigo_pregunta": valor o [valores]}`. Guarda `origen` (formulario o importado), `fecha` y la `version` de la encuesta respondida. |
| `contacto` | Email, teléfono y LinkedIn, separados de las respuestas; nunca entran al análisis. |

Reglas: una pregunta u opción con respuestas no se borra (se desactiva) y no se
le cambia el código ni el tipo; cada cambio sube la versión de la encuesta.

## Servicios (API)

Todos los GET de análisis y las exportaciones aceptan `?desde=aaaa-mm-dd&hasta=aaaa-mm-dd`.

| Uso | Endpoints |
|---|---|
| Formulario público | `GET /api/encuestas/{titulados\|empleadores}`, `POST /api/respuestas/{titulados\|empleadores}` |
| Editor de la encuesta | `GET /api/admin/encuestas[/{encuesta}]`, `POST/PUT/DELETE /api/admin/secciones[/{id}]`, `…/preguntas[/{id}]`, `…/opciones[/{id}]`; orden por arrastre: `PUT /api/admin/encuestas/{encuesta}/orden`, `PUT /api/admin/preguntas/{id}/opciones/orden` |
| Respuestas | `GET /api/admin/respuestas`, `GET/PUT/DELETE /api/admin/respuestas/{id}`, `GET /api/admin/respuestas/revisar?encuesta=…`, `GET /api/admin/respuestas-por-dia` |
| Análisis dinámico | `GET /api/analisis/preguntas?encuesta=…` (preguntas con su escala y opciones), `POST /api/analisis?encuesta=…` con `{"variables": ["a", "b", …], "filtros": [{"pregunta": "codigo", "valores": ["SI"]}], "grupos": {"codigo": [{"nombre": "Trabaja", "valores": ["trabajando", "emprendimiento"]}]}, "desfavorable": "No trabaja", "agrupar": true, "contar": {"codigo": "valor"}}` (1 pregunta: univariable; 2: cruce; 3–4: multivariable) |
| Reporte dinámico | `POST /api/reporte/exportar?formato=excel` con `{"analisis": [ … mismos cuerpos de /api/analisis con "encuesta", "desde", "hasta", "titulo" … ]}`; `POST /api/reporte/datos?formato=excel` con `{"encuesta", "variables", "filtros", "desde", "hasta"}` (respuestas individuales) |
| Importar / exportar | `POST /api/importar?tipo=…`, `GET /api/exportar?que=titulados\|empleadores` |

`formato=excel` en `/api/exportar` usa separador `;`, decimales con coma y BOM UTF-8,
para que Excel en español lo abra en columnas.

## Backend (`backend/src/main/java/com/actividad2/`)

| Archivo | Qué hace |
|---|---|
| `Main.java` | Servidor HTTP (un hilo virtual por petición) y rutas |
| `Db.java` | Conexión a PostgreSQL con pool de conexiones y transacciones; crea el esquema |
| `Semilla.java` | Estructura inicial de las dos encuestas (réplica de los formularios de Forms + año de titulación) |
| `Encuestas.java` | Estructura de las encuestas y su edición (con caché del formulario) |
| `Respuestas.java` | Envío y validación del formulario, gestión de respuestas y conversión al `Dataset` del análisis |
| `FormsImport.java` | Importa los CSV de Microsoft/Google Forms: traduce el texto de preguntas y opciones a códigos e informa lo no reconocido |
| `Revision.java` | Revisión de calidad: respuestas casi vacías, nombres de organización sin sentido y posibles duplicados |
| `Dataset.java` | Respuestas de una encuesta en forma de tabla; filtro por fecha |
| `Catalogo.java` | Etiquetas, agrupaciones de los cruces, punto medio de los rangos de tiempo, homologación de cargos |
| `Estadistica.java` | Media, mediana, desviación, IC 95% (Coss Bu cap. 6), frecuencias, prueba de las frecuencias / uniformidad ($FE = n/k$) y chi-cuadrada de tabla de contingencia / independencia (α = 0.05) |
| `Explorar.java` | Análisis dinámico de cualquier pregunta (escala de medición, filtros por respuesta, descriptivo, ponderación, uniformidad) con resumen en frases y detalle de cálculos |
| `Cruces.java` | Cruce de dos preguntas cualesquiera: agrupación (del usuario o automática si FE < 5), chi-cuadrada, incidencia y factor de riesgo |
| `Multivariable.java` | Tres o cuatro preguntas: grupos con las dos primeras y promedio o porcentaje de las demás en cada grupo |
| `ReporteDinamico.java` | Reporte armado por el usuario: recalcula cada análisis y lo exporta (CSV/Excel), y las respuestas individuales filtradas |
| `Analisis.java` | Indicadores y los 7 cruces fijos; no los usa el panel, solo `ReporteTex` (informe) |
| `Criterios.java` | Valoración de cada criterio ARCU-SUR (solo la usa el informe) |
| `Abiertas.java` | Codificación de las preguntas abiertas de empleadores en categorías por palabras clave |
| `Reportes.java` | Tablas de frecuencia y CSV de respuestas por pregunta (base del reporte dinámico de la fase 4) |
| `ReporteTex.java` | Escribe los desarrollos paso a paso del informe en `../tex/generado/` |
| `Csv.java`, `Json.java` | Lectura y escritura de CSV y JSON |

Las decisiones de procesamiento (punto medio de los rangos, ramas que no
responden una pregunta, escala de empleadores sin media, etc.) están en
`../PLAN.md` sección 5.6 y en comentarios del código.

## Actualizar el informe con respuestas nuevas

El informe LaTeX no es parte del panel (el panel es para quien consulta los datos). Para
regenerar los fragmentos de `../tex/generado/` con las respuestas actuales de la base, se
corre `ReporteTex` desde la consola y luego se compila el informe:
```
cd backend
java -cp "target/classes:src/main/resources:lib/postgresql-42.7.5.jar" com.actividad2.ReporteTex ../../tex/generado
cd ../../tex && latexmk -pdf -outdir=pdf -auxdir=build -interaction=nonstopmode Informe.tex
```

## Generar los desarrollos del informe

`ReporteTex.java` escribe en `../tex/generado/` los desarrollos paso a paso
(Paso 1 … Paso 6, con cada suma y división a la vista) con los mismos
cálculos del sistema, leyendo las respuestas de la base. `Informe.tex` los
incluye con `\input`. No editar a mano esos archivos: se sobrescriben.

```
cd backend
java -cp target/classes:src/main/resources:lib/postgresql-42.7.5.jar com.actividad2.ReporteTex ../../tex/generado
# solo un período (aaaa-mm-dd; "-" = sin límite):
java -cp target/classes:src/main/resources:lib/postgresql-42.7.5.jar com.actividad2.ReporteTex ../../tex/generado - 2026-01-01 2026-12-31
```
Después, compilar el informe con `latexmk -pdf Informe.tex` desde `../tex/`.

Para revisar la codificación de las preguntas abiertas (qué respuestas quedaron
sin categoría):
```
java -cp target/classes:src/main/resources:lib/postgresql-42.7.5.jar com.actividad2.Abiertas
```
