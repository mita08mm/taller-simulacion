package com.actividad2;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reporte dinámico (fase 4): el usuario junta en el panel los análisis que quiere (de 1 a 4
 * preguntas, con sus filtros, grupos y respuestas elegidas) y los descarga todos juntos.
 * Cada análisis se vuelve a calcular con los datos actuales, así que el reporte se actualiza solo.
 *
 *  - exportar: una planilla (CSV o Excel) con las tablas de cada análisis, una debajo de otra.
 *  - datos: las respuestas individuales de las preguntas elegidas, solo de las personas filtradas.
 */
public class ReporteDinamico {

    /** Vuelve a calcular un análisis guardado en el reporte. */
    static Map<String, Object> calcular(Map<String, Object> a) {
        String encuesta = encuesta(a);
        return Explorar.analizar(encuesta, datos(encuesta, a), a);
    }

    private static String encuesta(Map<String, Object> a) {
        String e = String.valueOf(a.getOrDefault("encuesta", "titulados"));
        if (!e.equals("titulados") && !e.equals("empleadores")) throw new IllegalArgumentException("encuesta debe ser titulados o empleadores");
        return e;
    }

    private static Dataset datos(String encuesta, Map<String, Object> a) {
        return Respuestas.dataset(encuesta).entreFechas(fecha(a.get("desde")), fecha(a.get("hasta")));
    }

    private static LocalDate fecha(Object v) {
        if (v == null || String.valueOf(v).isBlank()) return null;
        try { return LocalDate.parse(String.valueOf(v)); } catch (RuntimeException e) { throw new IllegalArgumentException("Fecha inválida: " + v); }
    }

    // ---------------------------------------------------------------- planilla de análisis

    @SuppressWarnings("unchecked")
    public static String exportar(Map<String, Object> cuerpo, char sep, Locale loc) {
        List<Map<String, Object>> analisis = new ArrayList<>();
        if (cuerpo.get("analisis") instanceof List<?> l) for (Object o : l) if (o instanceof Map<?, ?> m) analisis.add((Map<String, Object>) m);
        if (analisis.isEmpty()) throw new IllegalArgumentException("El reporte no tiene análisis");
        List<List<String>> filas = new ArrayList<>();
        int k = 0;
        for (Map<String, Object> a : analisis) {
            k++;
            Map<String, Object> r = calcular(a);
            filas.add(List.of("Análisis " + k + ": " + (a.get("titulo") == null ? "" : a.get("titulo"))));
            filas.add(List.of("Encuesta", String.valueOf(r.get("encuesta"))));
            filas.add(List.of("Personas analizadas", r.get("nFiltrado") + " de " + r.get("nTotal")));
            if (a.get("desde") != null || a.get("hasta") != null) {
                filas.add(List.of("Período", (a.get("desde") == null ? "inicio" : a.get("desde")) + " a " + (a.get("hasta") == null ? "hoy" : a.get("hasta"))));
            }
            for (Map<String, Object> f : (List<Map<String, Object>>) r.get("filtros")) {
                filas.add(List.of("Filtro", String.valueOf(f.get("texto")), String.join(" o ", (List<String>) f.get("respuestas"))));
            }
            if (r.get("univariable") instanceof Map<?, ?> u) univariable((Map<String, Object>) u, filas, loc);
            if (r.get("bivariable") instanceof Map<?, ?> b) bivariable((Map<String, Object>) b, filas, loc);
            if (r.get("multivariable") instanceof Map<?, ?> m) multivariable((Map<String, Object>) m, filas, loc);
            filas.add(List.of());
        }
        return Csv.escribir(List.of("Reporte de análisis"), filas, sep);
    }

    @SuppressWarnings("unchecked")
    private static void univariable(Map<String, Object> u, List<List<String>> filas, Locale loc) {
        filas.add(List.of("Pregunta", String.valueOf(u.get("texto"))));
        resumen(u, filas);
        if (u.get("frecuencias") instanceof List<?> fr) {
            filas.add(List.of("Respuesta", "Personas", "Porcentaje"));
            for (Map<String, Object> f : (List<Map<String, Object>>) fr) {
                filas.add(List.of(String.valueOf(f.get("etiqueta")), String.valueOf(f.get("frecuencia")), p(loc, ((Number) f.get("relativa")).doubleValue())));
            }
            filas.add(List.of("Respondieron", String.valueOf(u.get("n"))));
        }
        if (u.get("estadistica") instanceof Map<?, ?> e) {
            filas.add(List.of("Media", d(loc, e.get("media")), "Mediana", d(loc, e.get("mediana")), "Desviación estándar", d(loc, e.get("desviacion")),
                "CV (%)", d(loc, e.get("cv"))));
            if (e.get("intervalo") instanceof Map<?, ?> ic) filas.add(List.of("IC 95%", d(loc, ic.get("inferior")), d(loc, ic.get("superior"))));
            if (u.get("tabla") instanceof List<?> t) {
                filas.add(List.of("Valor", "Personas"));
                for (Map<String, Object> x : (List<Map<String, Object>>) t) filas.add(List.of(String.valueOf(x.get("etiqueta")), String.valueOf(x.get("frecuencia"))));
            }
        }
        if (u.get("ponderacion") instanceof Map<?, ?> pd) filas.add(List.of("Puntaje promedio (factores de ponderación)", d(loc, pd.get("puntaje"))));
        if (u.get("uniformidad") instanceof Map<?, ?> un && un.get("chiCuadrada") != null) {
            filas.add(List.of("Prueba de uniformidad", "x0^2 = " + d(loc, un.get("chiCuadrada")), "crítico = " + d(loc, un.get("chiTeorico")),
                Boolean.TRUE.equals(un.get("uniforme")) ? "Uniformidad" : "No uniformidad"));
        }
    }

    @SuppressWarnings("unchecked")
    private static void bivariable(Map<String, Object> b, List<List<String>> filas, Locale loc) {
        Map<String, Object> t = (Map<String, Object>) b.get("tabla");
        filas.add(List.of("Filas", String.valueOf(((Map<String, Object>) b.get("x")).get("texto"))));
        filas.add(List.of("Columnas", String.valueOf(((Map<String, Object>) b.get("y")).get("texto"))));
        resumen(b, filas);
        List<String> columnas = (List<String>) t.get("columnas");
        List<String> filasT = (List<String>) t.get("filas");
        int[][] fo = (int[][]) t.get("observada");
        double[][] fe = (double[][]) t.get("esperada");
        double[][] pf = (double[][]) t.get("porcentajeFila");
        List<Integer> totalFila = (List<Integer>) t.get("totalFila");
        List<Integer> totalColumna = (List<Integer>) t.get("totalColumna");
        List<String> enc = new ArrayList<>(List.of("Frecuencia observada (FO)"));
        enc.addAll(columnas);
        enc.add("Total fila");
        filas.add(enc);
        for (int i = 0; i < filasT.size(); i++) {
            List<String> f = new ArrayList<>(List.of(filasT.get(i)));
            for (int j = 0; j < columnas.size(); j++) f.add(String.valueOf(fo[i][j]));
            f.add(String.valueOf(totalFila.get(i)));
            filas.add(f);
        }
        List<String> tot = new ArrayList<>(List.of("Total columna"));
        totalColumna.forEach(c -> tot.add(String.valueOf(c)));
        tot.add(String.valueOf(t.get("n")));
        filas.add(tot);
        tabla(filas, "Porcentaje por fila", filasT, columnas, pf, true, loc);
        tabla(filas, "Frecuencia esperada (FE)", filasT, columnas, fe, false, loc);
        filas.add(List.of("Prueba de independencia", "x0^2 = " + d(loc, t.get("chiCuadrada")), "gl = " + t.get("gradosLibertad"),
            "crítico = " + d(loc, t.get("chiTeorico")),
            !Boolean.TRUE.equals(b.get("aplicable")) ? "No aplicable (FE < 5)" : Boolean.TRUE.equals(b.get("dependientes")) ? "Dependencia" : "Independencia"));
        Map<String, Object> inc = (Map<String, Object>) b.get("incidencia");
        Map<String, Object> mayor = (Map<String, Object>) inc.get("mayor"), menor = (Map<String, Object>) inc.get("menor");
        filas.add(List.of("Incidencia sobre «" + inc.get("columna") + "»", mayor.get("fila") + ": " + p(loc, (double) mayor.get("porcentaje")),
            menor.get("fila") + ": " + p(loc, (double) menor.get("porcentaje")), "diferencia (puntos) = " + d(loc, 100 * (double) inc.get("diferencia")),
            "razón = " + d(loc, inc.get("razon"))));
        if (b.get("factorRiesgo") instanceof Map<?, ?> fr) filas.add(List.of("Factor de riesgo", String.valueOf(fr.get("grupo")), "para «" + fr.get("situacion") + "»"));
    }

    @SuppressWarnings("unchecked")
    private static void multivariable(Map<String, Object> m, List<List<String>> filas, Locale loc) {
        filas.add(List.of("Grupos", ((Map<String, Object>) m.get("x")).get("texto") + " × " + ((Map<String, Object>) m.get("y")).get("texto")));
        resumen(m, filas);
        List<Map<String, Object>> medidas = (List<Map<String, Object>>) m.get("medidas");
        List<String> enc = new ArrayList<>(List.of("Primera pregunta", "Segunda pregunta", "Personas"));
        for (Map<String, Object> md : medidas) {
            enc.add(md.get("tipo").equals("promedio") ? "Promedio de: " + md.get("texto") : "% «" + md.get("etiquetaRespuesta") + "» en: " + md.get("texto"));
        }
        filas.add(enc);
        List<Map<String, Object>> todas = new ArrayList<>((List<Map<String, Object>>) m.get("celdas"));
        todas.add((Map<String, Object>) m.get("total"));
        for (Map<String, Object> c : todas) {
            List<String> f = new ArrayList<>(List.of(String.valueOf(c.getOrDefault("x", "Total")), String.valueOf(c.getOrDefault("y", "")), String.valueOf(c.get("n"))));
            for (Map<String, Object> md : medidas) {
                Object v = ((Map<String, Object>) ((Map<String, Object>) c.get("medidas")).get(md.get("codigo"))).get("valor");
                f.add(v == null ? "" : md.get("tipo").equals("promedio") ? d(loc, v) : p(loc, (double) v));
            }
            filas.add(f);
        }
    }

    @SuppressWarnings("unchecked")
    private static void resumen(Map<String, Object> r, List<List<String>> filas) {
        if (r.get("resumen") instanceof List<?> l) for (String s : (List<String>) l) filas.add(List.of("Resultado", s));
    }

    private static void tabla(List<List<String>> filas, String titulo, List<String> f, List<String> c, double[][] v, boolean porcentaje, Locale loc) {
        List<String> enc = new ArrayList<>(List.of(titulo));
        enc.addAll(c);
        filas.add(enc);
        for (int i = 0; i < f.size(); i++) {
            List<String> fila = new ArrayList<>(List.of(f.get(i)));
            for (int j = 0; j < c.size(); j++) fila.add(porcentaje ? p(loc, v[i][j]) : d(loc, v[i][j]));
            filas.add(fila);
        }
    }

    private static String d(Locale loc, Object v) {
        return v == null ? "" : String.format(loc, "%.4f", ((Number) v).doubleValue()).replaceAll("0+$", "").replaceAll("[.,]$", "");
    }

    private static String p(Locale loc, double v) {
        return String.format(loc, "%.1f%%", 100 * v);
    }

    // ---------------------------------------------------------------- respuestas individuales

    /** Respuestas de las preguntas elegidas (con el texto de cada opción), solo de las personas que pasan los filtros. */
    @SuppressWarnings("unchecked")
    public static String datos(Map<String, Object> a, char sep) {
        String encuesta = encuesta(a);
        List<Map<String, Object>> filtros = new ArrayList<>();
        if (a.get("filtros") instanceof List<?> l) for (Object o : l) if (o instanceof Map<?, ?> m) filtros.add((Map<String, Object>) m);
        Dataset d = Explorar.filtrar(datos(encuesta, a), filtros);
        List<String> variables = new ArrayList<>();
        if (a.get("variables") instanceof List<?> l) for (Object o : l) variables.add(String.valueOf(o));
        if (variables.isEmpty()) throw new IllegalArgumentException("Elija al menos una pregunta");
        return Reportes.datosCsv(encuesta, d, variables, sep);
    }
}
