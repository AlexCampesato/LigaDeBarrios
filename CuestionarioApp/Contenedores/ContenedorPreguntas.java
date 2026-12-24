package Contenedores;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import Modelos.Pregunta;
import Repositorios.RepositorioPreguntas;

public class ContenedorPreguntas implements RepositorioPreguntas {

    private record EntradaRanking(Pregunta pregunta, Pregunta.EstadisticasSnapshot stats) {
    }

    private final List<Pregunta> preguntas = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private int siguienteId = 1;

    @Override
    public Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                                    String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        return agregarPregunta(enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas,
                categoria, dificultad ? Pregunta.DIFICULTAD_MAX : Pregunta.DIFICULTAD_DEFECTO);
    }

    @Override
    public Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                                    String[] respuestasIncorrectas, String categoria, int dificultad) {
        lock.writeLock().lock();
        try {
            Pregunta nueva = new Pregunta(siguienteId, enunciado, respuestaCorrecta, creadaPor,
                    respuestasIncorrectas, categoria, dificultad);
            preguntas.add(nueva);
            siguienteId++;
            return nueva;
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                                   String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        return editarPregunta(id, enunciado, respuestaCorrecta, respuestasIncorrectas,
                categoria, dificultad ? Pregunta.DIFICULTAD_MAX : Pregunta.DIFICULTAD_DEFECTO);
    }

    @Override
    public Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                                   String[] respuestasIncorrectas, String categoria, int dificultad) {
        lock.writeLock().lock();
        try {
            for (int i = 0; i < preguntas.size(); i++) {
                Pregunta actual = preguntas.get(i);
                if (actual.getId() == id) {
                    Pregunta.EstadisticasSnapshot stats = actual.obtenerSnapshot();
                    Pregunta actualizada = new Pregunta(
                            id,
                            enunciado,
                            respuestaCorrecta,
                            actual.getCreadaPor(),
                            respuestasIncorrectas,
                            categoria,
                            dificultad,
                            stats.aciertos(),
                            stats.fallos());
                    preguntas.set(i, actualizada);
                    return actualizada;
                }
            }
            throw new IllegalArgumentException("Pregunta no encontrada: #" + id);
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public boolean eliminarPregunta(int id) {
        lock.writeLock().lock();
        try {
            for (int i = 0; i < preguntas.size(); i++) {
                if (preguntas.get(i).getId() == id) {
                    preguntas.remove(i);
                    return true;
                }
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Pregunta buscarPorId(int id) {
        lock.readLock().lock();
        try {
            for (Pregunta pregunta : preguntas) {
                if (pregunta.getId() == id) {
                    return pregunta;
                }
            }
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<Pregunta> listarPreguntas() {
        lock.readLock().lock();
        try {
            return new ArrayList<>(preguntas);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void registrarRespuesta(int preguntaId, boolean esCorrecta) {
        Pregunta pregunta = buscarPorId(preguntaId);
        if (pregunta == null) {
            throw new IllegalArgumentException("Pregunta no encontrada: #" + preguntaId);
        }
        pregunta.registrarRespuesta(esCorrecta);
    }

    public String rankingCincoMejores() {
        return construirRanking("=== Ranking 5 preguntas ===\n", true);
    }

    public String rankingCincoPeores() {
        return construirRanking("=== Top 5 preguntas PEOR respondidas ===\n", false);
    }

    private String construirRanking(String cabecera, boolean descendente) {
        List<Pregunta> snapshotLista = listarPreguntas();

        // Snapshot atómico por pregunta ANTES de ordenar para evitar violación de TimSort y lecturas inconsistentes
        List<EntradaRanking> ranking = new ArrayList<>();
        for (Pregunta pregunta : snapshotLista) {
            Pregunta.EstadisticasSnapshot stats = pregunta.obtenerSnapshot();
            if (stats.totalRespuestas() > 0) {
                ranking.add(new EntradaRanking(pregunta, stats));
            }
        }

        if (ranking.isEmpty()) {
            return "Todavía no hay preguntas respondidas para armar ranking.";
        }

        Comparator<EntradaRanking> comparador = Comparator.comparingDouble(
                e -> e.stats().porcentajeAcierto());
        if (descendente) {
            comparador = comparador.reversed();
        }
        ranking.sort(comparador);

        int limite = Math.min(5, ranking.size());
        StringBuilder sb = new StringBuilder(cabecera);
        for (int i = 0; i < limite; i++) {
            EntradaRanking entrada = ranking.get(i);
            Pregunta p = entrada.pregunta();
            Pregunta.EstadisticasSnapshot stats = entrada.stats();
            sb.append("#").append(p.getId())
                    .append(" - ").append(p.getEnunciado())
                    .append(" | aciertos: ").append(stats.aciertos())
                    .append(" | fallos: ").append(stats.fallos())
                    .append(" | ").append(String.format(Locale.US, "%.1f", stats.porcentajeAcierto()))
                    .append("%\n");
        }
        return sb.toString();
    }

    // Modo clásico: una pregunta al azar por cada categoría disponible
    public List<Pregunta> obtenerUnaPorCategoria() {
        List<Pregunta> snapshotLista = listarPreguntas();
        List<Pregunta> seleccion = new ArrayList<>();
        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (String categoria : Pregunta.getCategorias()) {
            List<Pregunta> deLaCategoria = new ArrayList<>();
            for (Pregunta pregunta : snapshotLista) {
                if (pregunta.getCategoria().equals(categoria)) {
                    deLaCategoria.add(pregunta);
                }
            }
            if (!deLaCategoria.isEmpty()) {
                seleccion.add(deLaCategoria.get(random.nextInt(deLaCategoria.size())));
            }
        }

        Collections.shuffle(seleccion, random);
        return seleccion;
    }

    // Devuelve cantidad preguntas al azar de todas las categorías
    public List<Pregunta> obtenerAlAzar(int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        List<Pregunta> copia = listarPreguntas();
        Collections.shuffle(copia, ThreadLocalRandom.current());
        int limite = Math.min(cantidad, copia.size());
        return new ArrayList<>(copia.subList(0, limite));
    }
}
