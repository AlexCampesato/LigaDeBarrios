package Contenedores;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import Modelos.Pregunta;
import Modelos.VistaPregunta;
import Modelos.VistaPregunta.ResultadoPregunta;
import Repositorios.RepositorioVistasPreguntas;

public class ContenedorVistasPreguntas implements RepositorioVistasPreguntas {

    private final Map<Integer, Map<Integer, VistaPregunta>> vistasPorUsuario = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    @Override
    public Map<Integer, VistaPregunta> obtenerVistasUsuario(int usuarioId, String categoriaOpcional) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (categoriaOpcional != null && !categoriaOpcional.trim().isEmpty()
                && !Pregunta.esCategoriaValida(categoriaOpcional)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoriaOpcional);
        }
        lock.readLock().lock();
        try {
            Map<Integer, VistaPregunta> delUsuario = vistasPorUsuario.get(usuarioId);
            if (delUsuario == null || delUsuario.isEmpty()) {
                return new HashMap<>();
            }
            return new HashMap<>(delUsuario);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public void registrarVistasLote(int usuarioId, List<ResultadoPregunta> resultados, Instant momento) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (resultados == null || resultados.isEmpty()) {
            return;
        }
        Instant instante = (momento != null) ? momento : Instant.now();

        lock.writeLock().lock();
        try {
            Map<Integer, VistaPregunta> delUsuario = vistasPorUsuario.computeIfAbsent(usuarioId, k -> new HashMap<>());
            for (ResultadoPregunta r : resultados) {
                if (r == null) {
                    continue;
                }
                VistaPregunta previa = delUsuario.get(r.getPreguntaId());
                if (previa == null) {
                    delUsuario.put(r.getPreguntaId(),
                            new VistaPregunta(r.getPreguntaId(), 1, !r.isAcertada(), instante));
                } else {
                    delUsuario.put(r.getPreguntaId(), previa.conNuevaVista(r.isAcertada(), instante));
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }
}
