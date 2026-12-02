package com.actividad2;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Análisis exploratorio de 3 o 4 preguntas (fase 3), como en el informe: las dos primeras
 * preguntas forman los grupos (celdas = combinaciones de sus respuestas) y las demás se
 * resumen dentro de cada grupo con un promedio (numéricas y escalas 1..k) o con el porcentaje
 * que eligió una respuesta (las demás preguntas con opciones).
 *
 * Así cada pregunta que se agrega suma una columna y no multiplica las celdas.
 */
public class Multivariable {

    /** Cómo se resume una pregunta dentro de cada grupo. */
    record Medida(String codigo, String texto, String tipo, String respuesta, String etiquetaRespuesta,
                  java.util.function.Function<Map<String, String>, Double> valor) {}

    @SuppressWarnings("unchecked")
    public static Map<String, Object> analizar(List<Map<String, Object>> preguntas, Dataset d,
                                               Map<String, List<Map<String, Object>>> grupos, Map<String, Object> contar) {
        Cruces.Variable x = Cruces.variable(preguntas.get(0), d, grupos.get(preguntas.get(0).get("codigo")));
        Cruces.Variable y = Cruces.variable(preguntas.get(1), d, grupos.get(preguntas.get(1).get("codigo")));
        List<Medida> medidas = new ArrayList<>();
        for (Map<String, Object> p : preguntas.subList(2, preguntas.size())) {
            medidas.add(medida(p, d, contar.get(p.get("codigo")) == null ? null : String.valueOf(contar.get(p.get("codigo")))));
        }

        // Celdas en el orden de las categorías de X e Y
        Map<String, Map<String, List<Map<String, String>>>> celdas = new LinkedHashMap<>();
        for (String a : x.categorias()) {
            Map<String, List<Map<String, String>>> fila = new LinkedHashMap<>();
            for (String b : y.categorias()) fila.put(b, new ArrayList<>());
            celdas.put(a, fila);
        }
        int n = 0;
        for (Map<String, String> f : d.filas) {
            String a = x.categoria().apply(f), b = y.categoria().apply(f);
            if (a == null || b == null) continue;
            celdas.computeIfAbsent(a, k -> new LinkedHashMap<>()).computeIfAbsent(b, k -> new ArrayList<>()).add(f);
            n++;
        }
        if (n < 2) throw new IllegalArgumentException("Muy pocas personas respondieron las dos primeras preguntas con los filtros elegidos.");

        List<Map<String, Object>> filas = new ArrayList<>();
        List<Map<String, Object>> subtotales = new ArrayList<>();
        List<Map<String, String>> todas = new ArrayList<>();
        for (var ea : celdas.entrySet()) {
            List<Map<String, String>> delGrupo = new ArrayList<>();
            for (var eb : ea.getValue().entrySet()) {
                if (eb.getValue().isEmpty()) continue;
                filas.add(celda(ea.getKey(), eb.getKey(), eb.getValue(), medidas));
                delGrupo.addAll(eb.getValue());
            }
            if (!delGrupo.isEmpty()) subtotales.add(celda(ea.getKey(), null, delGrupo, medidas));
            todas.addAll(delGrupo);
        }
        Map<String, Object> total = celda(null, null, todas, medidas);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("x", Map.of("codigo", x.codigo(), "texto", x.texto()));
        r.put("y", Map.of("codigo", y.codigo(), "texto", y.texto()));
        List<Map<String, Object>> ms = new ArrayList<>();
        for (Medida m : medidas) {
            Map<String, Object> mm = new LinkedHashMap<>();
            mm.put("codigo", m.codigo());
            mm.put("texto", m.texto());
            mm.put("tipo", m.tipo());
            mm.put("respuesta", m.respuesta());
            mm.put("etiquetaRespuesta", m.etiquetaRespuesta());
            mm.put("opciones", opciones(preguntas.stream().filter(p -> p.get("codigo").equals(m.codigo())).findFirst().orElseThrow()));
            ms.add(mm);
        }
        r.put("medidas", ms);
        r.put("n", n);
        r.put("celdas", filas);
        r.put("subtotales", subtotales);
        r.put("total", total);
        int combinaciones = x.categorias().size() * y.categorias().size();
        r.put("combinaciones", combinaciones);
        List<String> notas = new ArrayList<>();
        if (x.nota() != null && !x.nota().isBlank()) notas.add("«" + Cruces.corto(x.texto()) + "»: " + x.nota().trim());
        if (y.nota() != null && !y.nota().isBlank()) notas.add("«" + Cruces.corto(y.texto()) + "»: " + y.nota().trim());
        r.put("notas", notas);
        r.put("resumen", resumen(x, y, medidas, filas, subtotales, total, n, combinaciones));
        List<Map<String, Object>> indicadores = new ArrayList<>();
        indicadores.add(Explorar.indicador("Personas", String.valueOf(n), "respondieron las dos primeras preguntas"));
        indicadores.add(Explorar.indicador("Grupos con datos", String.valueOf(filas.size()), "de " + combinaciones + " combinaciones posibles"));
        long chicos = filas.stream().filter(c -> (int) c.get("n") < 5).count();
        indicadores.add(Explorar.indicador("Grupos con menos de 5", String.valueOf(chicos), chicos > 0 ? "sus valores son indicativos" : "todos tienen casos suficientes"));
        r.put("indicadores", indicadores);
        return r;
    }

    /** Medida de una pregunta: promedio (numéricas, escalas 1..k) o porcentaje de una respuesta (el resto). */
    static Medida medida(Map<String, Object> p, Dataset d, String respuesta) {
        String codigo = (String) p.get("codigo");
        String tipo = (String) p.get("tipo");
        String texto = (String) p.get("texto");
        if (tipo.equals("texto")) throw new IllegalArgumentException("«" + Cruces.corto(texto) + "» es una pregunta abierta y no se puede promediar.");
        Map<String, String> etiquetas = Explorar.etiquetas(p);
        boolean ponderable = tipo.equals("escala") && !etiquetas.isEmpty() && etiquetas.keySet().stream().allMatch(c -> c.matches("\\d+"));
        if (tipo.equals("numero") || ponderable) {
            return new Medida(codigo, texto, "promedio", null, null, f -> {
                String v = f.get(codigo);
                if (v == null || v.isBlank()) return null;
                try { return Double.parseDouble(v.trim().replace(',', '.')); } catch (NumberFormatException e) { return null; }
            });
        }
        // Pregunta con opciones: porcentaje de quienes eligieron una respuesta (por defecto la más frecuente)
        String elegida = respuesta;
        if (elegida == null || !etiquetas.containsKey(elegida)) {
            Map<String, Integer> conteo = new LinkedHashMap<>();
            for (String v : tipo.equals("multiple") ? d.valoresMultiples(codigo) : d.valores(codigo)) conteo.merge(v, 1, Integer::sum);
            elegida = conteo.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        }
        if (elegida == null) throw new IllegalArgumentException("«" + Cruces.corto(texto) + "» no tiene respuestas.");
        String buscada = elegida;
        return new Medida(codigo, texto, "porcentaje", elegida, etiquetas.getOrDefault(elegida, elegida), f -> {
            String v = f.get(codigo);
            if (v == null || v.isBlank()) return null;
            for (String parte : v.split("\\|")) if (parte.trim().equals(buscada)) return 1.0;
            return 0.0;
        });
    }

    private static Map<String, Object> celda(String a, String b, List<Map<String, String>> filas, List<Medida> medidas) {
        Map<String, Object> c = new LinkedHashMap<>();
        if (a != null) c.put("x", a);
        if (b != null) c.put("y", b);
        c.put("n", filas.size());
        Map<String, Object> valores = new LinkedHashMap<>();
        for (Medida m : medidas) {
            double suma = 0;
            int validos = 0;
            for (Map<String, String> f : filas) {
                Double v = m.valor().apply(f);
                if (v == null) continue;
                suma += v;
                validos++;
            }
            Map<String, Object> v = new LinkedHashMap<>();
            v.put("suma", suma);
            v.put("n", validos);
            v.put("valor", validos == 0 ? null : suma / validos);
            valores.put(m.codigo(), v);
        }
        c.put("medidas", valores);
        return c;
    }

    @SuppressWarnings("unchecked")
    private static List<String> resumen(Cruces.Variable x, Cruces.Variable y, List<Medida> medidas, List<Map<String, Object>> celdas,
                                        List<Map<String, Object>> subtotales, Map<String, Object> total, int n, int combinaciones) {
        List<String> r = new ArrayList<>();
        Map<String, Object> grande = celdas.stream().max((p, q) -> (int) p.get("n") - (int) q.get("n")).orElseThrow();
        r.add("El grupo más numeroso es «" + grande.get("x") + "» con «" + grande.get("y") + "» (" + grande.get("n") + " de " + n + " personas).");
        for (Medida m : medidas) {
            Double general = valor(total, m);
            if (general == null) continue;
            // Solo se comparan grupos con al menos 5 casos válidos; los demás son indicativos
            List<Map<String, Object>> confiables = celdas.stream().filter(c -> valor(c, m) != null && nValido(c, m) >= 5).toList();
            if (confiables.size() >= 2) {
                Map<String, Object> alto = confiables.stream().max((p, q) -> Double.compare(valor(p, m), valor(q, m))).orElseThrow();
                Map<String, Object> bajo = confiables.stream().min((p, q) -> Double.compare(valor(p, m), valor(q, m))).orElseThrow();
                r.add(nombreMedida(m) + ": el valor más alto está en «" + alto.get("x") + "» con «" + alto.get("y") + "» (" + formato(m, valor(alto, m))
                    + ") y el más bajo en «" + bajo.get("x") + "» con «" + bajo.get("y") + "» (" + formato(m, valor(bajo, m)) + "); el general es " + formato(m, general) + ".");
            }
            for (Map<String, Object> s : subtotales) {
                Double v = valor(s, m);
                if (v == null || nValido(s, m) < 5 || general == 0) continue;
                double rel = (v - general) / Math.abs(general);
                if (Math.abs(rel) >= 0.15) {
                    r.add("Quienes respondieron «" + s.get("x") + "» tienen " + minuscula(nombreMedida(m)) + " " + (rel > 0 ? "por encima" : "por debajo")
                        + " del general (" + formato(m, v) + " frente a " + formato(m, general) + ").");
                }
            }
        }
        long chicos = celdas.stream().filter(c -> (int) c.get("n") < 5).count();
        if (chicos > 0) r.add(chicos + " de los " + celdas.size() + " grupos tienen menos de 5 personas: sus valores son indicativos y no se usan para comparar.");
        r.add("Hay " + combinaciones + " combinaciones posibles para " + n + " personas. Por eso las dos primeras preguntas forman los grupos y las demás entran como "
            + "promedio o porcentaje: agregar otra pregunta como grupo multiplicaría las combinaciones y dejaría muchos grupos casi vacíos.");
        return r;
    }

    @SuppressWarnings("unchecked")
    private static Double valor(Map<String, Object> celda, Medida m) {
        return (Double) ((Map<String, Object>) ((Map<String, Object>) celda.get("medidas")).get(m.codigo())).get("valor");
    }

    @SuppressWarnings("unchecked")
    private static int nValido(Map<String, Object> celda, Medida m) {
        return (int) ((Map<String, Object>) ((Map<String, Object>) celda.get("medidas")).get(m.codigo())).get("n");
    }

    private static String nombreMedida(Medida m) {
        return m.tipo().equals("promedio") ? "El promedio de «" + Cruces.corto(m.texto()) + "»"
            : "El porcentaje que respondió «" + m.etiquetaRespuesta() + "» en «" + Cruces.corto(m.texto()) + "»";
    }

    private static String minuscula(String s) {
        return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    private static String formato(Medida m, double v) {
        return m.tipo().equals("promedio") ? Explorar.num(v) : Explorar.pct(v);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> opciones(Map<String, Object> p) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (Map<String, Object> o : (List<Map<String, Object>>) p.get("opciones")) r.add(Map.of("codigo", o.get("codigo"), "etiqueta", o.get("etiqueta")));
        return r;
    }
}
