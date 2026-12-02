package com.actividad2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Análisis dinámico de dos y más preguntas, con datos armados a mano (sin base de datos). */
class CrucesTest {

    private static Map<String, Object> pregunta(String codigo, String tipo, String... codigoEtiqueta) {
        List<Map<String, Object>> ops = new ArrayList<>();
        for (int i = 0; i < codigoEtiqueta.length; i += 2) ops.add(Map.of("codigo", codigoEtiqueta[i], "etiqueta", codigoEtiqueta[i + 1]));
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("codigo", codigo);
        p.put("texto", "Pregunta " + codigo);
        p.put("tipo", tipo);
        p.put("opciones", ops);
        return p;
    }

    /** n filas con los valores dados para fc y sl. */
    private static void agregar(List<Map<String, String>> filas, int n, String fc, String sl, String anios) {
        for (int i = 0; i < n; i++) {
            Map<String, String> f = new LinkedHashMap<>();
            f.put("fc", fc);
            f.put("sl", sl);
            f.put("anios", anios);
            filas.add(f);
        }
    }

    // Tabla del informe (formación complementaria x situación laboral agrupada): 83/15 y 40/10 -> X0^2 = 0.5196
    private Dataset datosInforme() {
        List<Map<String, String>> filas = new ArrayList<>();
        agregar(filas, 73, "SI", "trabajando", "8");
        agregar(filas, 10, "SI", "emprendimiento", "12");
        agregar(filas, 15, "SI", "no_trabajo", "6");
        agregar(filas, 35, "NO", "trabajando", "10");
        agregar(filas, 5, "NO", "emprendimiento", "6");
        agregar(filas, 10, "NO", "no_trabajo", "3");
        return new Dataset("prueba", filas);
    }

    private final Map<String, Object> fc = pregunta("fc", "unica", "SI", "Sí", "NO", "No");
    private final Map<String, Object> sl = pregunta("sl", "unica", "trabajando", "Trabaja", "emprendimiento", "Emprende", "no_trabajo", "No trabaja");

    @Test
    void cruceConGruposDelUsuarioReproduceElInforme() {
        Map<String, List<Map<String, Object>>> grupos = Map.of("sl", List.of(
            Map.of("nombre", "Trabaja", "valores", List.of("trabajando", "emprendimiento")),
            Map.of("nombre", "No trabaja", "valores", List.of("no_trabajo"))));
        Map<String, Object> r = Cruces.bivariable(fc, sl, datosInforme(), true, "No trabaja", grupos);
        Map<?, ?> t = (Map<?, ?>) r.get("tabla");
        assertEquals(0.5196, (double) t.get("chiCuadrada"), 1e-4);
        assertEquals(1, t.get("gradosLibertad"));
        assertFalse((boolean) r.get("dependientes"));
        Map<?, ?> inc = (Map<?, ?>) r.get("incidencia");
        assertEquals("No trabaja", inc.get("columna"));
        assertEquals(10.0 / 50, (double) ((Map<?, ?>) inc.get("mayor")).get("porcentaje"), 1e-9); // 20% de quienes no hicieron formación
    }

    @Test
    void agrupaAutomaticamenteCuandoHayFeMenorQue5() {
        // Sin grupos del usuario: si alguna FE queda bajo 5, el cruce junta categorías hasta que la prueba sea aplicable
        Map<String, Object> r = Cruces.bivariable(fc, sl, datosInforme(), true, null, Map.of());
        assertTrue((double) ((Map<?, ?>) r.get("tabla")).get("menorFe") >= 5 || ((List<?>) r.get("agrupaciones")).size() > 0);
        assertTrue((boolean) r.get("aplicable"));
    }

    @Test
    void numericaSeDivideEnLaMediana() {
        Cruces.Variable v = Cruces.variable(pregunta("anios", "numero"), datosInforme(), null);
        assertEquals(List.of("Hasta 8", "Más de 8"), v.categorias());
    }

    @Test
    void multivariablePromediaDentroDeCadaGrupo() {
        Map<String, Object> r = Multivariable.analizar(List.of(sl, fc, pregunta("anios", "numero")), datosInforme(), Map.of(), Map.of());
        Map<?, ?> total = (Map<?, ?>) r.get("total");
        Map<?, ?> anios = (Map<?, ?>) ((Map<?, ?>) total.get("medidas")).get("anios");
        double esperado = (73 * 8 + 10 * 12 + 15 * 6 + 35 * 10 + 5 * 6 + 10 * 3) / 148.0;
        assertEquals(esperado, (double) anios.get("valor"), 1e-9);
        assertEquals(6, ((List<?>) r.get("celdas")).size());
    }
}
