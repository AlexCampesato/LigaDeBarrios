package Repositorios;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

import Modelos.Pregunta;

public interface RepositorioPreguntas {

    Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                             String[] respuestasIncorrectas, String categoria, boolean dificultad);

    default Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                                     String[] respuestasIncorrectas, String categoria, int dificultad) {
        return agregarPregunta(enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas,
                categoria, dificultad >= Pregunta.DIFICULTAD_MAX);
    }

    Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                            String[] respuestasIncorrectas, String categoria, boolean dificultad);

    default Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                                    String[] respuestasIncorrectas, String categoria, int dificultad) {
        return editarPregunta(id, enunciado, respuestaCorrecta, respuestasIncorrectas,
                categoria, dificultad >= Pregunta.DIFICULTAD_MAX);
    }

    boolean eliminarPregunta(int id);

    Pregunta buscarPorId(int id);

    List<Pregunta> listarPreguntas();

    default List<Pregunta> listarPorCategoria(String categoria) {
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
        String cat = categoria.trim().toLowerCase(Locale.ROOT);
        List<Pregunta> resultado = new ArrayList<>();
        for (Pregunta p : listarPreguntas()) {
            if (cat.equals(p.getCategoria())) {
                resultado.add(p);
            }
        }
        return resultado;
    }

    void registrarRespuesta(int preguntaId, boolean esCorrecta);

    String rankingCincoMejores();

    String rankingCincoPeores();

    List<Pregunta> obtenerUnaPorCategoria();

    List<Pregunta> obtenerAlAzar(int cantidad);

    default List<Pregunta> obtenerPorCategoriaYDificultad(String categoria, int dificultadObjetivo, int cantidad) {
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        if (cantidad == 0) {
            return new ArrayList<>();
        }
        int difObj = Math.max(Pregunta.DIFICULTAD_MIN, Math.min(Pregunta.DIFICULTAD_MAX, dificultadObjetivo));
        String cat = categoria.trim().toLowerCase(Locale.ROOT);

        List<Pregunta> candidatas = new ArrayList<>();
        for (Pregunta p : listarPreguntas()) {
            if (p.getCategoria().equals(cat)) {
                candidatas.add(p);
            }
        }
        Collections.shuffle(candidatas, ThreadLocalRandom.current());
        candidatas.sort(Comparator.comparingInt(p -> Math.abs(p.getDificultad() - difObj)));

        int limite = Math.min(cantidad, candidatas.size());
        return new ArrayList<>(candidatas.subList(0, limite));
    }
}
