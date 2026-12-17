package Contenedores;

import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import Modelos.Pregunta;

public class ContenedorPreguntas {

    private List<Pregunta> preguntas = new ArrayList<>();
    private int siguienteId = 1;

    // Crea la pregunta con el siguiente id disponible, la guarda y la devuelve
    public synchronized Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
            String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        Pregunta nueva = new Pregunta(siguienteId, enunciado, respuestaCorrecta, creadaPor,
                respuestasIncorrectas, categoria, dificultad);
        preguntas.add(nueva);
        siguienteId++;
        return nueva;
    }

    // recorrer preguntas y devolver la que coincida con id (o null si no existe)
    public synchronized Pregunta buscarPorId(int id) {
        for (Pregunta pregunta : preguntas) {
            if (pregunta.getId() == id) {
                return pregunta;
            }
        }
        return null;
    }

    // devuelve listado de preguntas (#id - enunciado - creadaPor)
    public synchronized List<Pregunta> listarPreguntas() {
        return new ArrayList<>(preguntas);
    }

    public synchronized String rankingCincoMejores() {
        // filtrar preguntas con respuestas > 0
        List<Pregunta> ranking = new ArrayList<>();
        for (Pregunta pregunta : preguntas) {
            if (pregunta.getAciertos() + pregunta.getFallos() > 0) {
                ranking.add(pregunta);
            }
        }
        if (ranking.isEmpty()) {
            return "Todavía no hay preguntas respondidas para armar ranking.";
        }
        ranking.sort((a, b) -> Double.compare(b.getPorcentajeAcierto(), a.getPorcentajeAcierto()));
        // Toma 5 o menos si no hay tantas respondidas,
        //para no pedir posiciones que no existen
        int limite = Math.min(5, ranking.size());

        // 5 con mayor cantidad de aciertos
        String resultado = "=== Ranking 5 preguntas ===\n";
        for (int i = 0; i < limite; i++) {
            Pregunta pregunta = ranking.get(i);
            resultado += "#" + pregunta.getId() + " - " + pregunta.getEnunciado()
                    + " | aciertos: " + pregunta.getAciertos()
                    + " | fallos: " + pregunta.getFallos()
                    + " | " + String.format("%.1f", pregunta.getPorcentajeAcierto()) + "%\n";
        }
        return resultado;
    }

    public synchronized String rankingCincoPeores() {
        List<Pregunta> ranking = new ArrayList<>();
        for (Pregunta pregunta : preguntas) {
            if (pregunta.getAciertos() + pregunta.getFallos() > 0) {
                ranking.add(pregunta);
            }
        }
        if (ranking.isEmpty()) {
            return "Todavía no hay preguntas respondidas para armar ranking.";
        }
        ranking.sort((a, b) -> Double.compare(a.getPorcentajeAcierto(), b.getPorcentajeAcierto()));
        int limite = Math.min(5, ranking.size());
        String resultado = "=== Top 5 preguntas PEOR respondidas ===\n";
        for (int i = 0; i < limite; i++) {
            Pregunta pregunta = ranking.get(i);
            resultado += "#" + pregunta.getId() + " - " + pregunta.getEnunciado()
                    + " | aciertos: " + pregunta.getAciertos()
                    + " | fallos: " + pregunta.getFallos()
                    + " | " + String.format("%.1f", pregunta.getPorcentajeAcierto()) + "%\n";
        }
        return resultado;
    }

    //modo clasico
    public synchronized List<Pregunta> obtenerUnaPorCategoria() {
        List<Pregunta> seleccion = new ArrayList<>();
        Random random = new Random();
        for (String categoria : Pregunta.getCategorias()) {
            // Junta las preguntas de esta categoría
            List<Pregunta> deLaCategoria = new ArrayList<>();
            for (Pregunta pregunta : preguntas) {
                if (pregunta.getCategoria().equals(categoria)) {
                    deLaCategoria.add(pregunta);
                }
            }
            // Si hay alguna, elige una al azar. Si no hay, esa categoría queda sin pregunta
            if (!deLaCategoria.isEmpty()) {
                seleccion.add(deLaCategoria.get(random.nextInt(deLaCategoria.size())));
            }
        }
        Collections.shuffle(seleccion); // para que no salgan siempre en el mismo orden de categorías
        return seleccion;
    }

    // Devuelve cantidad preguntas al azar de todas las categorías
    public synchronized List<Pregunta> obtenerAlAzar(int cantidad) {
        List<Pregunta> copia = new ArrayList<>(preguntas);
        Collections.shuffle(copia);
        int limite = Math.min(cantidad, copia.size());
        return new ArrayList<>(copia.subList(0, limite));
    }
}