package com.actividad2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Análisis dinámico de cualquier pregunta de la encuesta: no hay preguntas fijas en el
 * código, todo sale de la estructura guardada en la base (tablas pregunta y opcion).
 *
 * Cada resultado trae dos niveles: el "resumen" en frases simples para el usuario, y
 * los números de cada cálculo (tablas, FE, aportes, X0^2...) para el botón "Ver detalle".
 *
 * Una pregunta: descriptivo y prueba de uniformidad (aquí). Dos: tabla cruzada, independencia,
 * incidencia y factor de riesgo (Cruces). Tres o cuatro: análisis multivariable (Multivariable).
 * Todo con filtros por respuesta: por ejemplo, analizar solo a quienes respondieron "Sí" en otra pregunta.
 */
public class Explorar {

    private static final Set<String> NO_ANALIZABLES = Set.of("email", "telefono");
    // "No sabe" no es una opción de la escala: se informa, pero no entra a la prueba de uniformidad
    static final Pattern NO_SABE = Pattern.compile("(?i)no[_ ]?sabe");
    private static final Pattern DE_ACUERDO = Pattern.compile("(?i)\\bde acuerdo\\b");
    private static final Pattern DIGITO = Pattern.compile(".*\\d.*");

    // ---------------------------------------------------------------- preguntas

    /** Preguntas que se pueden analizar, agrupadas por sección, con su escala de medición y sus opciones. */
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> preguntas(String encuesta) {
        List<Map<String, Object>> secciones = new ArrayList<>();
        for (Map<String, Object> s : (List<Map<String, Object>>) Encuestas.estructura(encuesta, true).get("secciones")) {
            List<Map<String, Object>> lista = new ArrayList<>();
            for (Map<String, Object> p : (List<Map<String, Object>>) s.get("preguntas")) {
                if (analizable(p)) lista.add(descripcion(p));
            }
            if (lista.isEmpty()) continue;
            Map<String, Object> sec = new LinkedHashMap<>();
            sec.put("titulo", s.get("titulo"));
            sec.put("preguntas", lista);
            secciones.add(sec);
        }
        return secciones;
    }

    private static boolean analizable(Map<String, Object> p) {
        return !Boolean.TRUE.equals(p.get("esContacto")) && !NO_ANALIZABLES.contains(p.get("tipo"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> descripcion(Map<String, Object> p) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("codigo", p.get("codigo"));
        d.put("texto", p.get("texto"));
        d.put("tipo", p.get("tipo"));
        d.put("escala", escala(p));
        d.put("activa", p.get("activa"));
        List<Map<String, Object>> ops = new ArrayList<>();
        for (Map<String, Object> o : (List<Map<String, Object>>) p.get("opciones")) {
            ops.add(Map.of("codigo", o.get("codigo"), "etiqueta", o.get("etiqueta")));
        }
        d.put("opciones", ops);
        return d;
    }

    /**
     * Escala de medición, deducida del tipo de pregunta: escala -> ordinal, número -> numérica,
     * texto -> abierta. Una pregunta de opción única cuyas opciones son rangos (tienen números,
     * como "23_26" o "1_4_meses") es ordinal; si no, nominal.
     */
    @SuppressWarnings("unchecked")
    static String escala(Map<String, Object> p) {
        String tipo = (String) p.get("tipo");
        return switch (tipo) {
            case "escala" -> "ordinal";
            case "numero" -> "numerica";
            case "texto" -> "abierta";
            case "multiple" -> "nominal";
            default -> {
                List<Map<String, Object>> ops = (List<Map<String, Object>>) p.get("opciones");
                long conNumero = ops.stream().filter(o -> DIGITO.matcher((String) o.get("codigo")).matches()).count();
                yield ops.size() >= 3 && conNumero >= ops.size() - 1 ? "ordinal" : "nominal";
            }
        };
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> pregunta(String encuesta, String codigo) {
        for (Map<String, Object> s : (List<Map<String, Object>>) Encuestas.estructura(encuesta, true).get("secciones")) {
            for (Map<String, Object> p : (List<Map<String, Object>>) s.get("preguntas")) {
                if (codigo.equals(p.get("codigo")) && analizable(p)) return p;
            }
        }
        throw new Encuestas.NoEncontrado("No existe la pregunta " + codigo + " en la encuesta de " + encuesta);
    }

    // ---------------------------------------------------------------- filtros

    /** Deja solo las filas que, en cada pregunta filtrada, eligieron alguna de las respuestas indicadas. */
    static Dataset filtrar(Dataset d, List<Map<String, Object>> filtros) {
        Dataset r = d;
        for (Map<String, Object> f : filtros) {
            String codigo = (String) f.get("pregunta");
            Set<String> elegidas = new HashSet<>(textos(f.get("valores")));
            if (codigo == null || elegidas.isEmpty()) continue;
            r = r.filtrar(fila -> {
                String v = fila.get(codigo);
                if (v == null) return false;
                for (String parte : v.split("\\|")) if (elegidas.contains(parte.trim())) return true;
                return false;
            });
        }
        return r;
    }

    /** Los filtros con el texto de la pregunta y las etiquetas de las respuestas, para mostrarlos. */
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> describirFiltros(String encuesta, List<Map<String, Object>> filtros) {
        List<Map<String, Object>> lista = new ArrayList<>();
        for (Map<String, Object> f : filtros) {
            List<String> valores = textos(f.get("valores"));
            if (f.get("pregunta") == null || valores.isEmpty()) continue;
            Map<String, Object> p = pregunta(encuesta, (String) f.get("pregunta"));
            Map<String, String> etiquetas = etiquetas(p);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("pregunta", p.get("codigo"));
            m.put("texto", p.get("texto"));
            m.put("respuestas", valores.stream().map(v -> etiquetas.getOrDefault(v, v)).toList());
            lista.add(m);
        }
        return lista;
    }

    // ---------------------------------------------------------------- limpieza

    static final String VIDA_PROFESIONAL = "anios_vida_profesional";
    static final String DESEMPLEO = "anios_desempleado";

    /** Regla de consistencia del informe (Sección 2.5): más años de desempleo que de vida profesional es imposible. */
    static boolean inconsistente(Map<String, String> f) {
        try {
            String v = f.get(VIDA_PROFESIONAL), u = f.get(DESEMPLEO);
            if (v == null || u == null || v.isBlank() || u.isBlank()) return false;
            return Double.parseDouble(u.trim().replace(',', '.')) > Double.parseDouble(v.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Deja vacío el dato de vida profesional (y de desempleo) en las respuestas inconsistentes; el resto de la respuesta se conserva. */
    static Dataset consistencia(Dataset d) {
        if (d.filas.stream().noneMatch(Explorar::inconsistente)) return d;
        List<Map<String, String>> filas = new ArrayList<>();
        for (Map<String, String> f : d.filas) {
            if (!inconsistente(f)) { filas.add(f); continue; }
            Map<String, String> copia = new LinkedHashMap<>(f);
            copia.put(VIDA_PROFESIONAL, "");
            copia.put(DESEMPLEO, "");
            filas.add(copia);
        }
        return d.conFilas(filas);
    }

    // ---------------------------------------------------------------- análisis

    /**
     * Cuerpo: {"variables": ["codigo", ...], "filtros": [{"pregunta": "codigo", "valores": ["SI"]}]}.
     * Con una variable devuelve el análisis univariable.
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> analizar(String encuesta, Dataset d, Map<String, Object> cuerpo) {
        List<String> variables = textos(cuerpo.get("variables"));
        if (variables.isEmpty()) throw new IllegalArgumentException("Elija al menos una pregunta para analizar");
        if (variables.size() > 4) throw new IllegalArgumentException("Se pueden analizar hasta 4 preguntas a la vez");
        List<Map<String, Object>> filtros = new ArrayList<>();
        if (cuerpo.get("filtros") instanceof List<?> l) {
            for (Object o : l) if (o instanceof Map<?, ?> m) filtros.add((Map<String, Object>) m);
        }
        Dataset limpio = consistencia(d);
        int inconsistentes = d.n() == 0 ? 0 : (int) d.filas.stream().filter(Explorar::inconsistente).count();
        Dataset filtrado = filtrar(limpio, filtros);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("encuesta", encuesta);
        r.put("nTotal", d.n());
        r.put("nFiltrado", filtrado.n());
        r.put("filtros", describirFiltros(encuesta, filtros));
        if (inconsistentes > 0 && variables.contains(VIDA_PROFESIONAL)) {
            r.put("limpieza", "Se descartaron " + inconsistentes + " respuestas de años de vida profesional porque los años de desempleo eran mayores (regla de consistencia).");
        }
        if (variables.size() == 1) {
            r.put("tipoAnalisis", "univariable");
            Map<String, Object> u = univariable(pregunta(encuesta, variables.get(0)), filtrado);
            mostrarSolo(u, textos(cuerpo.get("mostrar")));
            r.put("univariable", u);
        } else if (variables.size() == 2) {
            r.put("tipoAnalisis", "bivariable");
            boolean agrupar = !Boolean.FALSE.equals(cuerpo.get("agrupar"));
            String desfavorable = cuerpo.get("desfavorable") == null ? null : String.valueOf(cuerpo.get("desfavorable"));
            r.put("bivariable", Cruces.bivariable(pregunta(encuesta, variables.get(0)), pregunta(encuesta, variables.get(1)),
                filtrado, agrupar, desfavorable, grupos(cuerpo)));
        } else {
            r.put("tipoAnalisis", "multivariable");
            List<Map<String, Object>> ps = variables.stream().map(c -> pregunta(encuesta, c)).toList();
            Map<String, Object> contar = cuerpo.get("contar") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
            r.put("multivariable", Multivariable.analizar(ps, filtrado, grupos(cuerpo), contar));
        }
        return r;
    }

    /**
     * Reporte de respuestas específicas: deja en la tabla solo las respuestas elegidas. Los porcentajes
     * siguen siendo sobre todas las personas que respondieron, y la prueba de uniformidad, sobre todas las opciones.
     */
    @SuppressWarnings("unchecked")
    static void mostrarSolo(Map<String, Object> u, List<String> codigos) {
        if (codigos.isEmpty() || !(u.get("frecuencias") instanceof List<?>)) return;
        List<Map<String, Object>> todas = (List<Map<String, Object>>) u.get("frecuencias");
        List<Map<String, Object>> elegidas = todas.stream().filter(f -> codigos.contains(String.valueOf(f.get("codigo")))).toList();
        if (elegidas.isEmpty()) return;
        u.put("frecuencias", elegidas);
        u.put("soloRespuestas", elegidas.stream().map(f -> f.get("etiqueta")).toList());
        int casos = elegidas.stream().mapToInt(f -> ((Number) f.get("frecuencia")).intValue()).sum();
        int n = ((Number) u.get("n")).intValue();
        List<String> resumen = new ArrayList<>((List<String>) u.get("resumen"));
        resumen.add(0, "Se muestran solo " + (elegidas.size() == 1 ? "la respuesta elegida" : "las " + elegidas.size() + " respuestas elegidas") + ": "
            + elegidas.stream().map(f -> "«" + f.get("etiqueta") + "» " + f.get("frecuencia") + " (" + pct(((Number) f.get("relativa")).doubleValue()) + ")").reduce((a, b) -> a + ", " + b).orElse("")
            + (Boolean.TRUE.equals(u.get("multiple")) ? "." : "; juntas suman " + casos + " de " + n + " (" + pct((double) casos / n) + ")."));
        u.put("resumen", resumen);
        String nota = "Se muestran solo las respuestas elegidas; los porcentajes son sobre las " + n + " personas que respondieron la pregunta.";
        u.put("nota", u.get("nota") == null ? nota : u.get("nota") + " " + nota);
    }

    /** Grupos de respuestas definidos por el usuario: {"codigo": [{"nombre": "Trabaja", "valores": ["trabajando", ...]}]}. */
    @SuppressWarnings("unchecked")
    static Map<String, List<Map<String, Object>>> grupos(Map<String, Object> cuerpo) {
        Map<String, List<Map<String, Object>>> r = new LinkedHashMap<>();
        if (cuerpo.get("grupos") instanceof Map<?, ?> m) {
            m.forEach((k, v) -> {
                List<Map<String, Object>> lista = new ArrayList<>();
                if (v instanceof List<?> l) for (Object o : l) if (o instanceof Map<?, ?> g) lista.add((Map<String, Object>) g);
                r.put(String.valueOf(k), lista);
            });
        }
        return r;
    }

    /** Descriptivo y prueba de uniformidad de una pregunta, según su tipo. */
    static Map<String, Object> univariable(Map<String, Object> p, Dataset d) {
        String codigo = (String) p.get("codigo");
        String tipo = (String) p.get("tipo");
        Map<String, Object> v = descripcion(p);
        List<String> respuestas = d.valores(codigo);
        int n = respuestas.size();
        v.put("n", n);
        v.put("sinRespuesta", d.n() - n);
        if (n == 0) {
            v.put("resumen", List.of("Nadie respondió esta pregunta con los filtros elegidos."));
            return v;
        }
        switch (tipo) {
            case "unica", "escala" -> categorica(p, respuestas, n, false, v);
            case "multiple" -> categorica(p, d.valoresMultiples(codigo), n, true, v);
            case "numero" -> numerica(respuestas, v);
            default -> abierta(codigo, respuestas, v);
        }
        return v;
    }

    // ---------------------------------------------------------------- categóricas

    @SuppressWarnings("unchecked")
    private static void categorica(Map<String, Object> p, List<String> valores, int personas, boolean multiple, Map<String, Object> v) {
        String escala = (String) v.get("escala");
        boolean ordinal = escala.equals("ordinal");
        Map<String, String> etiquetas = etiquetas(p);
        Map<String, Integer> conteo = new LinkedHashMap<>();
        etiquetas.keySet().forEach(c -> conteo.put(c, 0));
        for (String x : valores) conteo.merge(x, 1, Integer::sum);

        List<Map<String, Object>> frecuencias = new ArrayList<>();
        int acumulada = 0;
        for (Map.Entry<String, Integer> e : conteo.entrySet()) {
            acumulada += e.getValue();
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("codigo", e.getKey());
            f.put("etiqueta", etiquetas.getOrDefault(e.getKey(), e.getKey()));
            f.put("frecuencia", e.getValue());
            f.put("relativa", (double) e.getValue() / personas);
            f.put("acumulada", acumulada);
            frecuencias.add(f);
        }
        v.put("frecuencias", frecuencias);
        v.put("multiple", multiple);

        int max = conteo.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<String> modas = frecuencias.stream().filter(f -> (int) f.get("frecuencia") == max).map(f -> (String) f.get("etiqueta")).toList();
        v.put("moda", modas);

        List<String> resumen = new ArrayList<>();
        List<Map<String, Object>> indicadores = new ArrayList<>();
        indicadores.add(indicador("Respondieron", String.valueOf(personas), v.get("sinRespuesta") + " sin respuesta"));
        String pctModa = pct((double) max / personas);
        if (multiple) {
            resumen.add("La opción más marcada es «" + String.join("» y «", modas) + "»: la marcó el " + pctModa
                + " de quienes respondieron (" + max + " de " + personas + "). Cada persona podía marcar varias opciones, por eso los porcentajes suman más de 100%.");
        } else {
            resumen.add((modas.size() > 1 ? "Las respuestas más elegidas son «" + String.join("» y «", modas) + "»" : "La respuesta más elegida es «" + modas.get(0) + "»")
                + ": " + max + " de " + personas + " (" + pctModa + ").");
        }
        indicadores.add(indicador(multiple ? "Opción más marcada" : "Respuesta más elegida", modas.get(0), pctModa + " (" + max + " de " + personas + ")"));

        if (ordinal && !multiple) {
            // Mediana: la categoría donde la frecuencia acumulada alcanza la posición (n+1)/2
            double posicion = (personas + 1) / 2.0;
            String mediana = null;
            for (Map<String, Object> f : frecuencias) {
                if ((int) f.get("acumulada") >= posicion) { mediana = (String) f.get("etiqueta"); break; }
            }
            Map<String, Object> med = new LinkedHashMap<>();
            med.put("posicion", posicion);
            med.put("categoria", mediana);
            v.put("mediana", med);
            resumen.add("La respuesta del medio (mediana) es «" + mediana + "»: si se ordenan todas las respuestas según la escala, la del centro es esa.");
            indicadores.add(indicador("Respuesta del medio", mediana, "mediana"));
        }

        if (p.get("tipo").equals("escala")) escalaAcuerdo(frecuencias, personas, v, resumen, indicadores);

        if (!multiple) {
            // Prueba de uniformidad (de las frecuencias), sin la opción "No sabe"
            List<String> categorias = new ArrayList<>();
            List<Integer> fo = new ArrayList<>();
            for (Map<String, Object> f : frecuencias) {
                if (NO_SABE.matcher((String) f.get("codigo")).find()) continue;
                categorias.add((String) f.get("etiqueta"));
                fo.add((Integer) f.get("frecuencia"));
            }
            Map<String, Object> u = Estadistica.pruebaFrecuencias(categorias, fo);
            v.put("uniformidad", u);
            if (u.get("uniforme") != null) {
                boolean uniforme = (boolean) u.get("uniforme");
                String frase = uniforme
                    ? "Las respuestas se reparten de forma pareja entre las opciones: ninguna se prefiere de verdad, las diferencias pueden ser casualidad."
                    : "Las respuestas no se reparten de forma pareja: hay opciones preferidas, y esa preferencia no es casualidad.";
                if (Boolean.TRUE.equals(u.get("feMenor5"))) frase += " Con tan pocas respuestas por opción, esta conclusión es poco confiable.";
                resumen.add(frase);
                indicadores.add(indicador("¿Hay opciones preferidas?", uniforme ? "No" : "Sí", "prueba de uniformidad"));
            }
        } else {
            v.put("nota", "Elección múltiple: cada persona puede marcar varias opciones. El porcentaje es sobre las " + personas
                + " personas que respondieron y la prueba de uniformidad no se aplica, porque las opciones no son excluyentes.");
        }
        v.put("resumen", resumen);
        v.put("indicadores", indicadores);
    }

    /**
     * Escalas de acuerdo. Si los códigos son números 1..k (escala de titulados), se usan como factores de
     * ponderación: puntaje = sum(f_i * w_i) / n. Si no (escala de empleadores, con "No sabe"), los niveles no
     * están igualmente espaciados y solo se informa el porcentaje de acuerdo.
     */
    private static void escalaAcuerdo(List<Map<String, Object>> frecuencias, int personas, Map<String, Object> v,
                                      List<String> resumen, List<Map<String, Object>> indicadores) {
        boolean numerica = frecuencias.stream().allMatch(f -> ((String) f.get("codigo")).matches("\\d+"));
        int deAcuerdo = 0;
        if (numerica) {
            int k = frecuencias.size();
            double suma = 0;
            List<Map<String, Object>> filas = new ArrayList<>();
            for (Map<String, Object> f : frecuencias) {
                int w = Integer.parseInt((String) f.get("codigo"));
                int fi = (int) f.get("frecuencia");
                suma += (double) w * fi;
                if (w > k / 2.0) deAcuerdo += fi;
                Map<String, Object> fila = new LinkedHashMap<>();
                fila.put("etiqueta", f.get("etiqueta"));
                fila.put("peso", w);
                fila.put("frecuencia", fi);
                fila.put("producto", w * fi);
                filas.add(fila);
            }
            double puntaje = suma / personas;
            Map<String, Object> pond = new LinkedHashMap<>();
            pond.put("filas", filas);
            pond.put("suma", suma);
            pond.put("n", personas);
            pond.put("puntaje", puntaje);
            pond.put("maximo", k);
            v.put("ponderacion", pond);
            String cercano = (String) frecuencias.get((int) Math.max(0, Math.min(k - 1, Math.round(puntaje) - 1))).get("etiqueta");
            resumen.add("En la escala de 1 a " + k + ", el puntaje promedio es " + num(puntaje) + ", más cerca de «" + cercano + "».");
            indicadores.add(indicador("Puntaje promedio", num(puntaje) + " de " + k, "más cerca de «" + cercano + "»"));
        } else {
            for (Map<String, Object> f : frecuencias) {
                if (DE_ACUERDO.matcher((String) f.get("etiqueta")).find()) deAcuerdo += (int) f.get("frecuencia");
            }
        }
        double p = (double) deAcuerdo / personas;
        v.put("acuerdo", Map.of("casos", deAcuerdo, "n", personas, "proporcion", p));
        resumen.add("El " + pct(p) + " está de acuerdo (" + deAcuerdo + " de " + personas + "): "
            + (p >= 0.75 ? "una valoración claramente positiva." : p >= 0.5 ? "más de la mitad, pero con reservas." : "menos de la mitad, una valoración desfavorable."));
        indicadores.add(indicador("De acuerdo", pct(p), deAcuerdo + " de " + personas));
    }

    // ---------------------------------------------------------------- numéricas

    private static void numerica(List<String> respuestas, Map<String, Object> v) {
        List<Double> x = new ArrayList<>();
        int invalidas = 0;
        for (String r : respuestas) {
            try { x.add(Double.parseDouble(r.replace(',', '.'))); } catch (NumberFormatException e) { invalidas++; }
        }
        int n = x.size();
        v.put("n", n);
        v.put("noNumericas", invalidas);
        List<String> resumen = new ArrayList<>();
        List<Map<String, Object>> indicadores = new ArrayList<>();
        if (n == 0) {
            v.put("resumen", List.of("Ninguna respuesta es un número válido."));
            return;
        }
        double media = Estadistica.media(x);
        double mediana = Estadistica.mediana(x);
        double s = Estadistica.desviacionEstandar(x);
        double s2 = s * s;
        double min = x.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double max = x.stream().mapToDouble(Double::doubleValue).max().orElse(0);
        TreeMap<Double, Integer> conteo = new TreeMap<>();
        x.forEach(a -> conteo.merge(a, 1, Integer::sum));
        int fMax = conteo.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        List<Double> modas = conteo.entrySet().stream().filter(e -> e.getValue() == fMax).map(Map.Entry::getKey).toList();

        Map<String, Object> est = new LinkedHashMap<>();
        est.put("n", n);
        est.put("suma", x.stream().mapToDouble(Double::doubleValue).sum());
        est.put("media", media);
        est.put("mediana", mediana);
        est.put("moda", modas);
        est.put("frecuenciaModa", fMax);
        est.put("minimo", min);
        est.put("maximo", max);
        est.put("rango", max - min);
        est.put("varianza", s2);
        est.put("desviacion", s);
        est.put("cv", media == 0 ? null : 100 * s / media);
        if (n >= 2) {
            double t = Estadistica.tValor95Aprox(n - 1);
            double margen = s / Math.sqrt(n) * t;
            Map<String, Object> ic = new LinkedHashMap<>();
            ic.put("gl", n - 1);
            ic.put("t", t);
            ic.put("errorEstandar", s / Math.sqrt(n));
            ic.put("margen", margen);
            ic.put("inferior", media - margen);
            ic.put("superior", media + margen);
            est.put("intervalo", ic);
        }
        v.put("estadistica", est);

        // Tabla de cálculo: cada valor distinto con f, F, f*x y f*(x - media)^2 (si hay muchos, por rangos)
        List<Map<String, Object>> tabla = new ArrayList<>();
        double sumaCuadrados = 0;
        if (conteo.size() <= 30) {
            int acum = 0;
            for (Map.Entry<Double, Integer> e : conteo.entrySet()) {
                acum += e.getValue();
                double d2 = (e.getKey() - media) * (e.getKey() - media);
                sumaCuadrados += e.getValue() * d2;
                tabla.add(filaNumerica(fmt(e.getKey()), e.getKey(), e.getValue(), acum, d2));
            }
            v.put("tablaPorRangos", false);
        } else {
            int rangos = 6;
            double ancho = Math.max(1, Math.ceil((max - min + 1) / rangos));
            int[] f = new int[rangos];
            for (double a : x) f[(int) Math.min(rangos - 1, Math.floor((a - min) / ancho))]++;
            int acum = 0;
            for (int i = 0; i < rangos; i++) {
                double li = min + i * ancho, ls = li + ancho;
                double marca = (li + ls) / 2;
                acum += f[i];
                double d2 = (marca - media) * (marca - media);
                tabla.add(filaNumerica(fmt(li) + " a menos de " + fmt(ls), marca, f[i], acum, d2));
            }
            for (double a : x) sumaCuadrados += (a - media) * (a - media);
            v.put("tablaPorRangos", true);
        }
        v.put("tabla", tabla);
        est.put("sumaCuadrados", sumaCuadrados);

        resumen.add("En promedio, el valor es " + num(media) + ". La mitad respondió " + num(mediana) + " o menos (mediana), y lo más repetido es "
            + modas.stream().map(Explorar::fmt).reduce((a, b) -> a + " y " + b).orElse("") + " (" + fMax + " respuestas).");
        if (mediana > 0 && media > mediana * 1.15) {
            resumen.add("El promedio es bastante mayor que la mediana: unos pocos valores altos lo suben, así que la mediana describe mejor el caso típico.");
        } else if (mediana > 0 && media < mediana * 0.85) {
            resumen.add("El promedio es bastante menor que la mediana: unos pocos valores bajos lo bajan, así que la mediana describe mejor el caso típico.");
        }
        Object cv = est.get("cv");
        if (cv != null) {
            double c = (double) cv;
            resumen.add(c > 50 ? "Las respuestas son muy distintas entre sí (variación de " + num(c) + "%): van de " + fmt(min) + " a " + fmt(max) + "."
                : c > 20 ? "Las respuestas varían de forma moderada (variación de " + num(c) + "%)."
                : "Las respuestas son bastante parecidas entre sí (variación de " + num(c) + "%).");
        }
        if (est.get("intervalo") instanceof Map<?, ?> ic) {
            resumen.add("Si se preguntara a todos, el promedio real estaría entre " + num((double) ic.get("inferior")) + " y "
                + num((double) ic.get("superior")) + ", con 95% de confianza.");
        }
        indicadores.add(indicador("Respondieron", String.valueOf(n), v.get("sinRespuesta") + " sin respuesta"));
        indicadores.add(indicador("Promedio", num(media), "media"));
        indicadores.add(indicador("Valor del medio", num(mediana), "mediana"));
        indicadores.add(indicador("Variación", cv == null ? "—" : num((double) cv) + "%", "coeficiente de variación"));
        v.put("resumen", resumen);
        v.put("indicadores", indicadores);
    }

    private static Map<String, Object> filaNumerica(String etiqueta, double x, int f, int acumulada, double d2) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("etiqueta", etiqueta);
        m.put("x", x);
        m.put("frecuencia", f);
        m.put("acumulada", acumulada);
        m.put("producto", f * x);
        m.put("desvio2", d2);
        m.put("productoDesvio2", f * d2);
        return m;
    }

    // ---------------------------------------------------------------- abiertas

    private static void abierta(String codigo, List<String> respuestas, Map<String, Object> v) {
        int n = respuestas.size();
        List<Map<String, Object>> frecuencias;
        if (Abiertas.CATEGORIAS.containsKey(codigo)) {
            frecuencias = Abiertas.codificar(codigo, respuestas);
            v.put("nota", "Respuesta abierta agrupada en categorías por palabras clave. Una respuesta puede mencionar varias categorías, por eso los porcentajes no suman 100%.");
        } else {
            Map<String, Integer> conteo = new LinkedHashMap<>();
            for (String r : respuestas) conteo.merge(r.trim(), 1, Integer::sum);
            frecuencias = new ArrayList<>();
            conteo.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(15).forEach(e -> {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("codigo", e.getKey());
                f.put("etiqueta", e.getKey());
                f.put("frecuencia", e.getValue());
                f.put("relativa", (double) e.getValue() / n);
                frecuencias.add(f);
            });
            v.put("nota", "Respuesta abierta: se muestran las 15 respuestas más repetidas.");
        }
        v.put("frecuencias", frecuencias);
        v.put("multiple", true);
        List<String> resumen = new ArrayList<>();
        frecuencias.stream().max((a, b) -> ((Number) a.get("frecuencia")).intValue() - ((Number) b.get("frecuencia")).intValue()).ifPresent(f ->
            resumen.add("Lo más mencionado es «" + f.get("etiqueta") + "»: aparece en " + f.get("frecuencia") + " de las " + n + " respuestas ("
                + pct(((Number) f.get("frecuencia")).doubleValue() / n) + ")."));
        v.put("resumen", resumen);
        v.put("indicadores", List.of(indicador("Respondieron", String.valueOf(n), v.get("sinRespuesta") + " sin respuesta")));
    }

    // ---------------------------------------------------------------- utilidades

    @SuppressWarnings("unchecked")
    static Map<String, String> etiquetas(Map<String, Object> p) {
        Map<String, String> m = new LinkedHashMap<>();
        for (Map<String, Object> o : (List<Map<String, Object>>) p.get("opciones")) m.put((String) o.get("codigo"), (String) o.get("etiqueta"));
        return m;
    }

    static Map<String, Object> indicador(String titulo, String valor, String detalle) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("titulo", titulo);
        m.put("valor", valor);
        m.put("detalle", detalle);
        return m;
    }

    private static List<String> textos(Object o) {
        List<String> r = new ArrayList<>();
        if (o instanceof List<?> l) for (Object x : l) if (x != null && !String.valueOf(x).isBlank()) r.add(String.valueOf(x));
        return r;
    }

    static String pct(double p) {
        return String.format(Locale.forLanguageTag("es-BO"), "%.1f%%", 100 * p);
    }

    static String num(double x) {
        return String.format(Locale.forLanguageTag("es-BO"), "%.2f", x);
    }

    static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.forLanguageTag("es-BO"), "%s", v).replace('.', ',');
    }
}
