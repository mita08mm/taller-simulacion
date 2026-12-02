package com.actividad2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Análisis de dos preguntas cualesquiera (fase 2): tabla de contingencia, mapa de calor,
 * prueba de independencia chi-cuadrada, incidencia y factor de riesgo. La primera
 * pregunta va en las filas (la que podría influir) y la segunda en las columnas.
 *
 * Regla 6 del informe: si alguna frecuencia esperada es menor que 5, se juntan las
 * categorías con menos casos (en las ordinales, con su vecina) hasta que la prueba sea
 * aplicable, y se informa qué se juntó.
 */
public class Cruces {

    /** Una pregunta convertida en categorías: cómo se llama cada una y a cuál pertenece cada persona. */
    record Variable(String codigo, String texto, String escala, List<String> categorias,
                    Function<Map<String, String>, String> categoria, String nota) {}

    /**
     * Categorías de una pregunta para cruzarla. Las numéricas se dividen en la mediana. Si el usuario
     * agrupó respuestas (por ejemplo "Trabaja" = organización + emprendimiento), cada grupo es una categoría.
     */
    static Variable variable(Map<String, Object> p, Dataset d, List<Map<String, Object>> grupos) {
        String codigo = (String) p.get("codigo");
        String tipo = (String) p.get("tipo");
        String texto = (String) p.get("texto");
        String escala = Explorar.escala(p);
        if (tipo.equals("multiple")) {
            throw new IllegalArgumentException("«" + corto(texto) + "» es de elección múltiple: cada persona puede marcar varias opciones, "
                + "y el cruce necesita una sola respuesta por persona. Usa una de sus opciones como filtro.");
        }
        if (tipo.equals("texto")) {
            throw new IllegalArgumentException("«" + corto(texto) + "» es una pregunta abierta y no se puede cruzar con otra.");
        }
        if (tipo.equals("numero")) {
            List<Double> x = new ArrayList<>();
            for (String v : d.valores(codigo)) {
                try { x.add(Double.parseDouble(v.replace(',', '.'))); } catch (NumberFormatException ignorada) { /* no numérico */ }
            }
            if (x.isEmpty()) throw new IllegalArgumentException("«" + corto(texto) + "» no tiene respuestas numéricas.");
            double me = Estadistica.mediana(x);
            String bajo = "Hasta " + Explorar.fmt(me), alto = "Más de " + Explorar.fmt(me);
            return new Variable(codigo, texto, "ordinal", List.of(bajo, alto), fila -> {
                String v = fila.get(codigo);
                if (v == null || v.isBlank()) return null;
                try { return Double.parseDouble(v.trim().replace(',', '.')) <= me ? bajo : alto; } catch (NumberFormatException e) { return null; }
            }, "Es numérica: se dividió en la mediana (" + Explorar.fmt(me) + ") en dos grupos.");
        }
        Map<String, String> etiquetas = new LinkedHashMap<>(Explorar.etiquetas(p));
        List<String> agrupadas = new ArrayList<>();
        if (grupos != null) {
            for (Map<String, Object> g : grupos) {
                String nombreGrupo = String.valueOf(g.get("nombre")).trim();
                if (nombreGrupo.isEmpty() || !(g.get("valores") instanceof List<?> vals) || vals.isEmpty()) continue;
                for (Object v : vals) etiquetas.put(String.valueOf(v), nombreGrupo);
                agrupadas.add("«" + nombreGrupo + "»");
            }
        }
        List<String> categorias = new ArrayList<>();
        etiquetas.forEach((c, e) -> { if (!Explorar.NO_SABE.matcher(c).find() && !categorias.contains(e)) categorias.add(e); });
        boolean hayNoSabe = etiquetas.keySet().stream().anyMatch(c -> Explorar.NO_SABE.matcher(c).find());
        return new Variable(codigo, texto, escala, categorias, fila -> {
            String v = fila.get(codigo);
            if (v == null || v.isBlank() || Explorar.NO_SABE.matcher(v).find()) return null;
            return etiquetas.getOrDefault(v.trim(), v.trim());
        }, (agrupadas.isEmpty() ? "" : "Respuestas agrupadas por el usuario en " + String.join(", ", agrupadas) + ". ")
            + (hayNoSabe ? "La respuesta «No sabe» no entra al cruce." : ""));
    }

    public static Map<String, Object> bivariable(Map<String, Object> px, Map<String, Object> py, Dataset d,
                                                 boolean agrupar, String desfavorable, Map<String, List<Map<String, Object>>> grupos) {
        if (px.get("codigo").equals(py.get("codigo"))) throw new IllegalArgumentException("Elija dos preguntas distintas");
        Variable x = variable(px, d, grupos.get(px.get("codigo"))), y = variable(py, d, grupos.get(py.get("codigo")));
        List<String[]> pares = new ArrayList<>();
        for (Map<String, String> fila : d.filas) {
            String a = x.categoria().apply(fila), b = y.categoria().apply(fila);
            if (a != null && b != null) pares.add(new String[]{a, b});
        }
        if (pares.size() < 2) throw new IllegalArgumentException("Muy pocas personas respondieron las dos preguntas con los filtros elegidos.");

        // Cada categoría con datos empieza como su propio grupo
        List<List<String>> gf = grupos(x.categorias(), pares, 0);
        List<List<String>> gc = grupos(y.categorias(), pares, 1);
        if (gf.size() < 2 || gc.size() < 2) {
            throw new IllegalArgumentException("Con los filtros elegidos, una de las preguntas tiene una sola respuesta: no hay nada que comparar.");
        }
        Map<String, Object> original = tabla(pares, gf, gc);
        List<String> uniones = new ArrayList<>();
        Map<String, Object> t = original;
        while (agrupar && menorFe(t) < 5 && (gf.size() > 2 || gc.size() > 2)) {
            boolean enFilas = gf.size() > 2 && (gf.size() >= gc.size() || gc.size() <= 2);
            List<List<String>> g = enFilas ? gf : gc;
            boolean ordinal = !(enFilas ? x : y).escala().equals("nominal");
            @SuppressWarnings("unchecked")
            List<Integer> totales = (List<Integer>) t.get(enFilas ? "totalFila" : "totalColumna");
            int i = indiceMenor(totales, -1);
            int j;
            if (ordinal) {
                j = i == 0 ? 1 : i == g.size() - 1 ? i - 1 : (totales.get(i - 1) <= totales.get(i + 1) ? i - 1 : i + 1);
            } else {
                j = indiceMenor(totales, i);
            }
            int a = Math.min(i, j), b = Math.max(i, j);
            uniones.add("«" + nombre(g.get(a)) + "» y «" + nombre(g.get(b)) + "» (" + (enFilas ? "filas" : "columnas") + ")");
            g.get(a).addAll(g.get(b));
            g.remove(b);
            t = tabla(pares, gf, gc);
        }

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("x", descripcion(x));
        r.put("y", descripcion(y));
        r.put("n", pares.size());
        if (!uniones.isEmpty()) r.put("tablaOriginal", original);
        r.put("tabla", t);
        r.put("agrupaciones", uniones);
        boolean aplicable = menorFe(t) >= 5;
        r.put("aplicable", aplicable);
        Boolean independientes = (Boolean) t.get("independientes");
        boolean dependientes = aplicable && Boolean.FALSE.equals(independientes);
        r.put("dependientes", dependientes);

        Map<String, Object> inc = incidencia(t, desfavorable);
        r.put("incidencia", inc);
        String columna = (String) inc.get("columna");
        @SuppressWarnings("unchecked")
        Map<String, Object> mayor = (Map<String, Object>) inc.get("mayor");
        @SuppressWarnings("unchecked")
        Map<String, Object> menor = (Map<String, Object>) inc.get("menor");
        if (dependientes && desfavorable != null && columna.equals(desfavorable)) {
            Map<String, Object> riesgo = new LinkedHashMap<>();
            riesgo.put("situacion", columna);
            riesgo.put("grupo", mayor.get("fila"));
            riesgo.put("porcentaje", mayor.get("porcentaje"));
            riesgo.put("frente", menor.get("fila"));
            riesgo.put("porcentajeFrente", menor.get("porcentaje"));
            r.put("factorRiesgo", riesgo);
        }

        // ---------------- resumen en frases simples ----------------
        List<String> resumen = new ArrayList<>();
        double x0 = t.get("chiCuadrada") == null ? 0 : (double) t.get("chiCuadrada");
        double teorico = t.get("chiTeorico") == null ? Double.NaN : (double) t.get("chiTeorico");
        resumen.add("«" + columna + "»: lo eligió el " + Explorar.pct((double) mayor.get("porcentaje")) + " de «" + mayor.get("fila")
            + "», frente al " + Explorar.pct((double) menor.get("porcentaje")) + " de «" + menor.get("fila") + "».");
        if (!aplicable) {
            resumen.add("Hay muy pocos casos en algunas combinaciones (frecuencia esperada menor que 5), así que la prueba no es confiable: "
                + "las diferencias solo se describen, no se puede decir si son reales.");
        } else if (dependientes) {
            resumen.add("La diferencia es real y no casualidad: la respuesta a «" + corto(y.texto()) + "» cambia según «" + corto(x.texto()) + "».");
            if (inc.get("razon") != null) {
                resumen.add("Quienes respondieron «" + mayor.get("fila") + "» eligen «" + columna + "» " + Explorar.num((double) inc.get("razon"))
                    + " veces más que quienes respondieron «" + menor.get("fila") + "» (" + Explorar.num((double) inc.get("diferencia") * 100) + " puntos de diferencia).");
            }
            if (r.containsKey("factorRiesgo")) {
                resumen.add("Como «" + columna + "» es la situación desfavorable, pertenecer a «" + mayor.get("fila") + "» es un factor de riesgo.");
            }
        } else {
            resumen.add("La diferencia puede deberse a la casualidad: no se puede afirmar que una pregunta influya en la otra.");
            if (x0 > 0.85 * teorico) resumen.add("El resultado está cerca del límite: conviene volver a revisarlo cuando haya más respuestas.");
        }
        if (!uniones.isEmpty()) {
            resumen.add("Para que la prueba sea válida se juntaron categorías con pocos casos: " + String.join("; ", uniones) + ".");
        }
        r.put("resumen", resumen);

        List<Map<String, Object>> indicadores = new ArrayList<>();
        indicadores.add(Explorar.indicador("Respondieron las dos", String.valueOf(pares.size()), d.n() + " en total"));
        indicadores.add(Explorar.indicador("¿Hay relación?", !aplicable ? "No se puede saber" : dependientes ? "Sí" : "No", "prueba de independencia"));
        if (dependientes && inc.get("razon") != null) {
            indicadores.add(Explorar.indicador("Cuántas veces más", Explorar.num((double) inc.get("razon")), "«" + mayor.get("fila") + "» frente a «" + menor.get("fila") + "»"));
        }
        if (r.containsKey("factorRiesgo")) indicadores.add(Explorar.indicador("Factor de riesgo", (String) mayor.get("fila"), "para «" + columna + "»"));
        r.put("indicadores", indicadores);
        List<String> notas = new ArrayList<>();
        if (x.nota() != null && !x.nota().isBlank()) notas.add("Filas: " + x.nota().trim());
        if (y.nota() != null && !y.nota().isBlank()) notas.add("Columnas: " + y.nota().trim());
        r.put("notas", notas);
        return r;
    }

    /**
     * Porcentaje por fila de la columna de interés: la que el usuario marcó como desfavorable o,
     * si no marcó ninguna, la que más cambia de una fila a otra.
     */
    @SuppressWarnings("unchecked")
    static Map<String, Object> incidencia(Map<String, Object> t, String desfavorable) {
        List<String> filas = (List<String>) t.get("filas");
        List<String> columnas = (List<String>) t.get("columnas");
        int[][] fo = (int[][]) t.get("observada");
        List<Integer> totalFila = (List<Integer>) t.get("totalFila");
        List<Integer> totalColumna = (List<Integer>) t.get("totalColumna");
        int elegida = desfavorable == null ? -1 : columnas.indexOf(desfavorable);
        if (elegida < 0) {
            double mejor = -1;
            for (int j = 0; j < columnas.size(); j++) {
                double max = 0, min = 1;
                for (int i = 0; i < filas.size(); i++) {
                    double p = (double) fo[i][j] / totalFila.get(i);
                    max = Math.max(max, p);
                    min = Math.min(min, p);
                }
                double rango = max - min;
                // empate: la columna con menos casos, que suele ser la situación que se quiere explicar
                if (rango > mejor + 1e-12 || (Math.abs(rango - mejor) <= 1e-12 && totalColumna.get(j) < totalColumna.get(elegida))) {
                    mejor = rango;
                    elegida = j;
                }
            }
        }
        List<Map<String, Object>> lista = new ArrayList<>();
        Map<String, Object> mayor = null, menor = null;
        for (int i = 0; i < filas.size(); i++) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("fila", filas.get(i));
            f.put("casos", fo[i][elegida]);
            f.put("total", totalFila.get(i));
            f.put("porcentaje", (double) fo[i][elegida] / totalFila.get(i));
            lista.add(f);
            if (mayor == null || (double) f.get("porcentaje") > (double) mayor.get("porcentaje")) mayor = f;
            if (menor == null || (double) f.get("porcentaje") < (double) menor.get("porcentaje")) menor = f;
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("columna", columnas.get(elegida));
        r.put("elegidaPorUsuario", desfavorable != null && columnas.get(elegida).equals(desfavorable));
        r.put("filas", lista);
        r.put("mayor", mayor);
        r.put("menor", menor);
        r.put("diferencia", (double) mayor.get("porcentaje") - (double) menor.get("porcentaje"));
        r.put("razon", (double) menor.get("porcentaje") == 0 ? null : (double) mayor.get("porcentaje") / (double) menor.get("porcentaje"));
        return r;
    }

    // ---------------------------------------------------------------- tabla

    /** Tabla de contingencia con los grupos dados: FO, FE, aportes, porcentajes por fila y la prueba. */
    static Map<String, Object> tabla(List<String[]> pares, List<List<String>> gf, List<List<String>> gc) {
        Map<String, String> aFila = new LinkedHashMap<>(), aColumna = new LinkedHashMap<>();
        List<String> nombresF = new ArrayList<>(), nombresC = new ArrayList<>();
        for (List<String> g : gf) { nombresF.add(nombre(g)); g.forEach(c -> aFila.put(c, nombre(g))); }
        for (List<String> g : gc) { nombresC.add(nombre(g)); g.forEach(c -> aColumna.put(c, nombre(g))); }
        List<String[]> agrupados = new ArrayList<>();
        for (String[] p : pares) agrupados.add(new String[]{aFila.get(p[0]), aColumna.get(p[1])});
        Map<String, Object> t = Estadistica.chiCuadrada(agrupados, nombresF, nombresC);
        int[][] fo = (int[][]) t.get("observada");
        double[][] fe = (double[][]) t.get("esperada");
        @SuppressWarnings("unchecked")
        List<Integer> totalFila = (List<Integer>) t.get("totalFila");
        double[][] porcentaje = new double[fo.length][];
        double[][] aportes = new double[fo.length][];
        for (int i = 0; i < fo.length; i++) {
            porcentaje[i] = new double[fo[i].length];
            aportes[i] = new double[fo[i].length];
            for (int j = 0; j < fo[i].length; j++) {
                porcentaje[i][j] = (double) fo[i][j] / totalFila.get(i);
                aportes[i][j] = (fo[i][j] - fe[i][j]) * (fo[i][j] - fe[i][j]) / fe[i][j];
            }
        }
        t.put("porcentajeFila", porcentaje);
        t.put("aportes", aportes);
        t.put("menorFe", menorFe(t));
        return t;
    }

    static double menorFe(Map<String, Object> t) {
        double min = Double.MAX_VALUE;
        for (double[] fila : (double[][]) t.get("esperada")) for (double v : fila) min = Math.min(min, v);
        return min;
    }

    private static List<List<String>> grupos(List<String> categorias, List<String[]> pares, int lado) {
        List<List<String>> g = new ArrayList<>();
        for (String c : categorias) {
            if (pares.stream().anyMatch(p -> p[lado].equals(c))) g.add(new ArrayList<>(List.of(c)));
        }
        // respuestas que no están entre las opciones (por ejemplo, de una versión anterior de la encuesta)
        for (String[] p : pares) {
            if (g.stream().noneMatch(x -> x.contains(p[lado]))) g.add(new ArrayList<>(List.of(p[lado])));
        }
        return g;
    }

    private static int indiceMenor(List<Integer> totales, int excepto) {
        int k = -1;
        for (int i = 0; i < totales.size(); i++) {
            if (i == excepto) continue;
            if (k < 0 || totales.get(i) < totales.get(k)) k = i;
        }
        return k;
    }

    static String nombre(List<String> grupo) {
        return String.join(" + ", grupo);
    }

    private static Map<String, Object> descripcion(Variable v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("codigo", v.codigo());
        m.put("texto", v.texto());
        m.put("escala", v.escala());
        return m;
    }

    static String corto(String texto) {
        String t = texto.replaceAll("^[¿¡\\s]+", "").replaceAll("[?!:.\\s]+$", "").trim();
        return t.length() <= 70 ? t : t.substring(0, t.lastIndexOf(' ', 68) > 30 ? t.lastIndexOf(' ', 68) : 68) + "…";
    }
}
