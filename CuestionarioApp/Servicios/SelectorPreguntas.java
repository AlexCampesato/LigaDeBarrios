package Servicios;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import Modelos.Pregunta;
import Modelos.VistaPregunta;

/**
 * Selecciona preguntas con antirrepeticion y mezcla gradual de dificultades por nivel:
 *   - Nivel 0 (0-9 aciertos)  : 5 de Dificultad 1
 *   - Nivel 1 (10-24 aciertos): 3 de Dificultad 1 + 2 de Dificultad 2
 *   - Nivel 2 (25-49 aciertos): 2 de Dificultad 2 + 3 de Dificultad 3
 *   - Nivel 3 (50+ aciertos)  : 1 de Dificultad 2 + 4 de Dificultad 3
 *
 * Prioridad dentro de cada cupo:
 *   1) Preguntas nunca vistas (mezcladas aleatoriamente)
 *   2) Preguntas vistas hace mas tiempo (desempatando por fallada_ultima_vez = true y menos veces vista)
 *   3) Fallback a la dificultad adyacente mas cercana si falta volumen
 */
public final class SelectorPreguntas {

    private SelectorPreguntas() {
    }

    public static Map<Integer, Integer> cuposPorNivel(int nivel) {
        Map<Integer, Integer> cupos = new LinkedHashMap<>();
        if (nivel <= 0) {
            cupos.put(1, 5);
        } else if (nivel == 1) {
            cupos.put(1, 3);
            cupos.put(2, 2);
        } else if (nivel == 2) {
            cupos.put(2, 2);
            cupos.put(3, 3);
        } else {
            cupos.put(2, 1);
            cupos.put(3, 4);
        }
        return cupos;
    }

    public static List<Pregunta> seleccionarParaCategoria(List<Pregunta> poolCategoria, int nivel,
                                                          Map<Integer, VistaPregunta> vistas) {
        return seleccionarParaCategoria(poolCategoria, nivel, vistas, ThreadLocalRandom.current());
    }

    public static List<Pregunta> seleccionarParaCategoria(List<Pregunta> poolCategoria, int nivel,
                                                          Map<Integer, VistaPregunta> vistas, Random rnd) {
        if (poolCategoria == null || poolCategoria.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Integer, VistaPregunta> mapaVistas = (vistas != null) ? vistas : Map.of();
        Random random = (rnd != null) ? rnd : ThreadLocalRandom.current();

        // Agrupar candidatas por dificultad (1, 2, 3) ya ordenadas por antirrepeticion
        Map<Integer, List<Pregunta>> porDif = new HashMap<>();
        for (int d = Pregunta.DIFICULTAD_MIN; d <= Pregunta.DIFICULTAD_MAX; d++) {
            porDif.put(d, new ArrayList<>());
        }
        for (Pregunta p : poolCategoria) {
            int d = Math.max(Pregunta.DIFICULTAD_MIN, Math.min(Pregunta.DIFICULTAD_MAX, p.getDificultad()));
            porDif.get(d).add(p);
        }
        for (int d = Pregunta.DIFICULTAD_MIN; d <= Pregunta.DIFICULTAD_MAX; d++) {
            porDif.put(d, ordenarConAntirrepeticion(porDif.get(d), mapaVistas, random));
        }

        Map<Integer, Integer> cupos = cuposPorNivel(nivel);
        List<Pregunta> seleccionadas = new ArrayList<>();
        Set<Integer> usadasIds = new HashSet<>();

        // 1) Satisfacer cada cupo exacto de dificultad primero
        int faltantesPorDif = 0;
        List<Integer> objetivosFaltantes = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : cupos.entrySet()) {
            int difObj = entry.getKey();
            int cupo = entry.getValue();
            int tomadas = tomarDesdeLista(porDif.get(difObj), cupo, usadasIds, seleccionadas);
            int resto = cupo - tomadas;
            for (int i = 0; i < resto; i++) {
                objetivosFaltantes.add(difObj);
                faltantesPorDif++;
            }
        }

        // 2) Fallback a la dificultad adyacente mas cercana para cada slot faltante
        if (faltantesPorDif > 0) {
            for (int difObj : objetivosFaltantes) {
                int[] ordenFallback = ordenDificultadesAdyacentes(difObj);
                for (int difAlt : ordenFallback) {
                    if (tomarDesdeLista(porDif.get(difAlt), 1, usadasIds, seleccionadas) == 1) {
                        break;
                    }
                }
            }
        }

        Collections.shuffle(seleccionadas, random);
        return seleccionadas;
    }

    public static List<Pregunta> seleccionarParaClasico(List<Pregunta> todas, Map<Integer, VistaPregunta> vistas) {
        return seleccionarParaClasico(todas, vistas, ThreadLocalRandom.current());
    }

    public static List<Pregunta> seleccionarParaClasico(List<Pregunta> todas, Map<Integer, VistaPregunta> vistas,
                                                        Random rnd) {
        if (todas == null || todas.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Integer, VistaPregunta> mapaVistas = (vistas != null) ? vistas : Map.of();
        Random random = (rnd != null) ? rnd : ThreadLocalRandom.current();

        List<Pregunta> seleccion = new ArrayList<>();
        for (String cat : Pregunta.getCategorias()) {
            List<Pregunta> deCat = new ArrayList<>();
            for (Pregunta p : todas) {
                if (cat.equals(p.getCategoria())) {
                    deCat.add(p);
                }
            }
            if (!deCat.isEmpty()) {
                List<Pregunta> ordenadas = ordenarConAntirrepeticion(deCat, mapaVistas, random);
                seleccion.add(ordenadas.get(0));
            }
        }
        Collections.shuffle(seleccion, random);
        return seleccion;
    }

    public static List<Pregunta> seleccionarParaExamen(List<Pregunta> todas, Map<Integer, VistaPregunta> vistas,
                                                       int cantidad) {
        return seleccionarParaExamen(todas, vistas, cantidad, ThreadLocalRandom.current());
    }

    public static List<Pregunta> seleccionarParaExamen(List<Pregunta> todas, Map<Integer, VistaPregunta> vistas,
                                                       int cantidad, Random rnd) {
        if (todas == null || todas.isEmpty() || cantidad <= 0) {
            return new ArrayList<>();
        }
        Map<Integer, VistaPregunta> mapaVistas = (vistas != null) ? vistas : Map.of();
        Random random = (rnd != null) ? rnd : ThreadLocalRandom.current();

        List<Pregunta> ordenadas = ordenarConAntirrepeticion(todas, mapaVistas, random);
        int limite = Math.min(cantidad, ordenadas.size());
        List<Pregunta> elegidas = new ArrayList<>(ordenadas.subList(0, limite));
        Collections.shuffle(elegidas, random);
        return elegidas;
    }

    public static List<Pregunta> ordenarConAntirrepeticion(List<Pregunta> candidatas,
                                                           Map<Integer, VistaPregunta> vistas,
                                                           Random random) {
        if (candidatas == null || candidatas.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Integer, VistaPregunta> mapaVistas = (vistas != null) ? vistas : Map.of();

        List<Pregunta> nuncaVistas = new ArrayList<>();
        List<Pregunta> yaVistas = new ArrayList<>();
        for (Pregunta p : candidatas) {
            if (mapaVistas.containsKey(p.getId())) {
                yaVistas.add(p);
            } else {
                nuncaVistas.add(p);
            }
        }

        // Aleatoriedad real dentro de las nunca vistas y en empates de ya vistas
        Collections.shuffle(nuncaVistas, random);
        Collections.shuffle(yaVistas, random);

        yaVistas.sort(Comparator
                .comparing((Pregunta p) -> mapaVistas.get(p.getId()).getUltimaVez())
                .thenComparing((Pregunta p) -> !mapaVistas.get(p.getId()).isFalladaUltimaVez())
                .thenComparingInt(p -> mapaVistas.get(p.getId()).getVecesVista()));

        List<Pregunta> resultado = new ArrayList<>(nuncaVistas.size() + yaVistas.size());
        resultado.addAll(nuncaVistas);
        resultado.addAll(yaVistas);
        return resultado;
    }

    private static int tomarDesdeLista(List<Pregunta> candidatas, int cantidad,
                                       Set<Integer> usadasIds, List<Pregunta> destino) {
        if (candidatas == null || candidatas.isEmpty() || cantidad <= 0) {
            return 0;
        }
        int tomadas = 0;
        for (Pregunta p : candidatas) {
            if (tomadas >= cantidad) {
                break;
            }
            if (usadasIds.add(p.getId())) {
                destino.add(p);
                tomadas++;
            }
        }
        return tomadas;
    }

    private static int[] ordenDificultadesAdyacentes(int difObj) {
        if (difObj <= 1) {
            return new int[] { 2, 3 };
        }
        if (difObj == 2) {
            return new int[] { 1, 3 };
        }
        return new int[] { 2, 1 };
    }
}
