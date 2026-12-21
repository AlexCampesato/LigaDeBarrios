package Repositorios;

import java.util.List;

import Modelos.Pregunta;

public interface RepositorioPreguntas {

    Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                             String[] respuestasIncorrectas, String categoria, boolean dificultad);

    Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                            String[] respuestasIncorrectas, String categoria, boolean dificultad);

    boolean eliminarPregunta(int id);

    Pregunta buscarPorId(int id);

    List<Pregunta> listarPreguntas();

    void registrarRespuesta(int preguntaId, boolean esCorrecta);

    String rankingCincoMejores();

    String rankingCincoPeores();

    List<Pregunta> obtenerUnaPorCategoria();

    List<Pregunta> obtenerAlAzar(int cantidad);
}
