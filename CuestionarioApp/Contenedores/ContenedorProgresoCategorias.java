package Contenedores;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import Modelos.Pregunta;
import Modelos.ProgresoCategoria;
import Modelos.ProgresoCategoria.ResultadoActualizacion;
import Repositorios.RepositorioProgresoCategorias;

public class ContenedorProgresoCategorias implements RepositorioProgresoCategorias {

    private final Map<Integer, Map<String, Integer>> aciertosPorUsuario = new HashMap<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    @Override
    public ProgresoCategoria obtenerProgreso(int usuarioId, String categoria) {
        validarUsuarioYCategoria(usuarioId, categoria);
        String cat = categoria.trim().toLowerCase(Locale.ROOT);

        lock.readLock().lock();
        try {
            Map<String, Integer> mapa = aciertosPorUsuario.get(usuarioId);
            int aciertos = (mapa != null) ? mapa.getOrDefault(cat, 0) : 0;
            return new ProgresoCategoria(cat, aciertos);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public List<ProgresoCategoria> listarProgresoUsuario(int usuarioId) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        lock.readLock().lock();
        try {
            Map<String, Integer> mapa = aciertosPorUsuario.get(usuarioId);
            List<ProgresoCategoria> lista = new ArrayList<>(Pregunta.getCategorias().size());
            for (String cat : Pregunta.getCategorias()) {
                int aciertos = (mapa != null) ? mapa.getOrDefault(cat, 0) : 0;
                lista.add(new ProgresoCategoria(cat, aciertos));
            }
            return lista;
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public ResultadoActualizacion sumarAciertos(int usuarioId, String categoria, int aciertosNuevos) {
        validarUsuarioYCategoria(usuarioId, categoria);
        if (aciertosNuevos < 0) {
            throw new IllegalArgumentException("Los aciertos nuevos no pueden ser negativos.");
        }
        String cat = categoria.trim().toLowerCase(Locale.ROOT);

        lock.writeLock().lock();
        try {
            Map<String, Integer> mapa = aciertosPorUsuario.computeIfAbsent(usuarioId, k -> new HashMap<>());
            int previos = mapa.getOrDefault(cat, 0);
            int nivelAnterior = ProgresoCategoria.calcularNivel(previos);
            int totalNuevo = previos + aciertosNuevos;
            mapa.put(cat, totalNuevo);
            return new ResultadoActualizacion(new ProgresoCategoria(cat, totalNuevo), nivelAnterior);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private static void validarUsuarioYCategoria(int usuarioId, String categoria) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
    }
}
