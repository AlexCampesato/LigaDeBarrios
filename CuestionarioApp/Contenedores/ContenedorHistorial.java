package Contenedores;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import Modelos.Partida;
import Modelos.Pregunta;
import Repositorios.RepositorioHistorial;

public class ContenedorHistorial implements RepositorioHistorial {

    private final List<Partida> partidas = new ArrayList<>();
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public void registrarPartida(Partida partidaNueva) {
        if (partidaNueva == null) {
            throw new IllegalArgumentException("La partida no puede ser null.");
        }
        lock.writeLock().lock();
        try {
            partidas.add(partidaNueva);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<Partida> listarEntre(Instant desdeInclusive, Instant hastaExclusivo) {
        if (desdeInclusive == null || hastaExclusivo == null) {
            throw new IllegalArgumentException("Las fechas de inicio y fin no pueden ser null.");
        }
        lock.readLock().lock();
        try {
            List<Partida> resultado = new ArrayList<>();
            for (Partida p : partidas) {
                Instant fecha = p.getJugadaEn();
                if (!fecha.isBefore(desdeInclusive) && fecha.isBefore(hastaExclusivo)) {
                    resultado.add(p);
                }
            }
            return resultado;
        } finally {
            lock.readLock().unlock();
        }
    }

    public int cantPartidasDe(String jugador) {
        if (jugador == null || jugador.trim().isEmpty()) {
            return 0;
        }
        String buscado = jugador.trim();
        lock.readLock().lock();
        try {
            int cont = 0;
            for (Partida partida : partidas) {
                if (partida.getNombreJugador().equalsIgnoreCase(buscado)) {
                    cont++;
                }
            }
            return cont;
        } finally {
            lock.readLock().unlock();
        }
    }

    public String cantidadInsigniasDeJugador(String jugador) {
        if (jugador == null || jugador.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del jugador no puede estar vacio.");
        }
        String buscado = jugador.trim();
        Map<String, Integer> conteo = new HashMap<>();

        lock.readLock().lock();
        try {
            for (Partida partida : partidas) {
                if (partida.getNombreJugador().equalsIgnoreCase(buscado)) {
                    for (String categoria : partida.getInsignias()) {
                        conteo.merge(categoria, 1, Integer::sum);
                    }
                }
            }
        } finally {
            lock.readLock().unlock();
        }

        StringBuilder sb = new StringBuilder("Insignias de ").append(buscado).append(":\n");
        int total = 0;
        for (String categoria : Pregunta.getCategorias()) {
            int cantidad = conteo.getOrDefault(categoria, 0);
            sb.append(categoria).append(": ").append(cantidad).append("\n");
            total += cantidad;
        }
        sb.append("Total: ").append(total);
        return sb.toString();
    }

    public String rankingJugadores(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del ranking debe ser mayor a 0.");
        }

        Map<String, Integer> puntajesPorClave = new HashMap<>();
        Map<String, String> nombreVisiblePorClave = new HashMap<>();

        lock.readLock().lock();
        try {
            if (partidas.isEmpty()) {
                return "Todavía no hay partidas finalizadas.";
            }
            for (Partida p : partidas) {
                String nombre = p.getNombreJugador();
                String clave = nombre.toLowerCase(Locale.ROOT);
                nombreVisiblePorClave.putIfAbsent(clave, nombre);
                puntajesPorClave.merge(clave, p.getPuntajeTotal(), Integer::sum);
            }
        } finally {
            lock.readLock().unlock();
        }

        List<Map.Entry<String, Integer>> lista = new ArrayList<>(puntajesPorClave.entrySet());
        lista.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        int limite = Math.min(cantidad, lista.size());
        StringBuilder sb = new StringBuilder("=== Ranking de Jugadores ===\n");
        for (int i = 0; i < limite; i++) {
            Map.Entry<String, Integer> e = lista.get(i);
            String nombreVisible = nombreVisiblePorClave.get(e.getKey());
            sb.append(i + 1).append(") ").append(nombreVisible)
                    .append(" - ").append(e.getValue()).append(" pts\n");
        }
        return sb.toString();
    }
}
