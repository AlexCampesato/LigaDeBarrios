package Contenedores;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import Modelos.Barrio;
import Modelos.DatosCopa.PosicionBarrio;
import Modelos.DatosCopa.PosicionJugador;
import Modelos.DatosCopa.ResumenSemanaJugador;
import Modelos.Partida;
import Modelos.Usuario;
import Repositorios.RepositorioBarrios;
import Repositorios.RepositorioCopa;
import Repositorios.RepositorioUsuarios;

public class ContenedorCopa implements RepositorioCopa {

    private final ContenedorHistorial historial;
    private final RepositorioUsuarios usuarios;
    private final RepositorioBarrios barrios;

    public ContenedorCopa(ContenedorHistorial historial, RepositorioUsuarios usuarios, RepositorioBarrios barrios) {
        if (historial == null || usuarios == null || barrios == null) {
            throw new IllegalArgumentException("Historial, usuarios y barrios son obligatorios para ContenedorCopa.");
        }
        this.historial = historial;
        this.usuarios = usuarios;
        this.barrios = barrios;
    }

    @Override
    public List<PosicionBarrio> rankingBarrios(Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);

        Map<Integer, AcumuladorBarrio> porBarrio = new HashMap<>();
        for (Barrio b : barrios.listarTodos()) {
            porBarrio.put(b.getId(), new AcumuladorBarrio(b));
        }

        for (Partida p : historial.listarEntre(desdeInclusive, hastaExclusivo)) {
            Usuario u = usuarios.buscarPorUsername(p.getNombreJugador());
            if (u == null || u.getBarrioId() == null) {
                continue;
            }
            AcumuladorBarrio acc = porBarrio.get(u.getBarrioId());
            if (acc != null) {
                acc.puntos += p.getPuntajeTotal();
                acc.partidas++;
                acc.participantes.add(u.getUsername().toLowerCase(Locale.ROOT));
            }
        }

        List<AcumuladorBarrio> ordenados = new ArrayList<>(porBarrio.values());
        ordenados.sort(Comparator
                .comparingInt((AcumuladorBarrio a) -> a.puntos).reversed()
                .thenComparing(Comparator.comparingInt((AcumuladorBarrio a) -> a.participantes.size()).reversed())
                .thenComparing(Comparator.comparingInt((AcumuladorBarrio a) -> a.partidas).reversed())
                .thenComparing(a -> a.barrio.getNombre(), String.CASE_INSENSITIVE_ORDER));

        List<PosicionBarrio> resultado = new ArrayList<>(ordenados.size());
        for (int i = 0; i < ordenados.size(); i++) {
            AcumuladorBarrio a = ordenados.get(i);
            resultado.add(new PosicionBarrio(
                    i + 1,
                    a.barrio.getId(),
                    a.barrio.getNombre(),
                    a.barrio.getZona(),
                    a.barrio.getEscudoClave(),
                    a.puntos,
                    a.participantes.size(),
                    a.partidas));
        }
        return resultado;
    }

    @Override
    public List<PosicionJugador> rankingJugadores(Instant desdeInclusive, Instant hastaExclusivo, int limite) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (limite <= 0) {
            throw new IllegalArgumentException("El limite del ranking debe ser mayor a 0.");
        }
        List<PosicionJugador> todos = calcularRankingJugadores(desdeInclusive, hastaExclusivo, null);
        int tope = Math.min(limite, todos.size());
        return new ArrayList<>(todos.subList(0, tope));
    }

    @Override
    public PosicionJugador posicionJugador(String username, Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String buscado = username.trim();
        for (PosicionJugador pj : calcularRankingJugadores(desdeInclusive, hastaExclusivo, null)) {
            if (pj.getUsername().equalsIgnoreCase(buscado)) {
                return pj;
            }
        }
        return null;
    }

    @Override
    public List<PosicionJugador> jugadoresDeBarrio(int barrioId, Instant desdeInclusive, Instant hastaExclusivo, int limite) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (barrioId < 1) {
            throw new IllegalArgumentException("El barrioId debe ser positivo.");
        }
        if (limite <= 0) {
            throw new IllegalArgumentException("El limite debe ser mayor a 0.");
        }
        List<PosicionJugador> todos = calcularRankingJugadores(desdeInclusive, hastaExclusivo, barrioId);
        int tope = Math.min(limite, todos.size());
        return new ArrayList<>(todos.subList(0, tope));
    }

    @Override
    public ResumenSemanaJugador resumenSemanaJugador(String username, Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username no puede estar vacio.");
        }
        String buscado = username.trim();
        int puntos = 0;
        int partidas = 0;
        int aciertos = 0;
        for (Partida p : historial.listarEntre(desdeInclusive, hastaExclusivo)) {
            if (p.getNombreJugador().equalsIgnoreCase(buscado)) {
                puntos += p.getPuntajeTotal();
                partidas++;
                aciertos += p.getAciertos();
            }
        }
        return new ResumenSemanaJugador(buscado, puntos, partidas, aciertos);
    }

    private List<PosicionJugador> calcularRankingJugadores(Instant desdeInclusive, Instant hastaExclusivo, Integer filtroBarrioId) {
        Map<Integer, Barrio> mapaBarrios = new HashMap<>();
        for (Barrio b : barrios.listarTodos()) {
            mapaBarrios.put(b.getId(), b);
        }

        Map<String, AcumuladorJugador> porJugador = new HashMap<>();
        for (Partida p : historial.listarEntre(desdeInclusive, hastaExclusivo)) {
            Usuario u = usuarios.buscarPorUsername(p.getNombreJugador());
            Integer bId = (u != null) ? u.getBarrioId() : null;
            if (filtroBarrioId != null && !filtroBarrioId.equals(bId)) {
                continue;
            }
            String visible = (u != null) ? u.getUsername() : p.getNombreJugador();
            String clave = visible.toLowerCase(Locale.ROOT);
            Barrio b = (bId != null) ? mapaBarrios.get(bId) : null;

            AcumuladorJugador acc = porJugador.computeIfAbsent(clave, k -> new AcumuladorJugador(visible, b));
            acc.puntos += p.getPuntajeTotal();
            acc.partidas++;
        }

        List<AcumuladorJugador> ordenados = new ArrayList<>(porJugador.values());
        ordenados.sort(Comparator
                .comparingInt((AcumuladorJugador a) -> a.puntos).reversed()
                .thenComparing(Comparator.comparingInt((AcumuladorJugador a) -> a.partidas).reversed())
                .thenComparing(a -> a.username, String.CASE_INSENSITIVE_ORDER));

        List<PosicionJugador> resultado = new ArrayList<>(ordenados.size());
        for (int i = 0; i < ordenados.size(); i++) {
            AcumuladorJugador a = ordenados.get(i);
            resultado.add(new PosicionJugador(
                    i + 1,
                    a.username,
                    a.barrio != null ? a.barrio.getId() : null,
                    a.barrio != null ? a.barrio.getNombre() : null,
                    a.barrio != null ? a.barrio.getEscudoClave() : null,
                    a.puntos,
                    a.partidas));
        }
        return resultado;
    }

    private static void validarVentana(Instant desde, Instant hasta) {
        if (desde == null || hasta == null || !desde.isBefore(hasta)) {
            throw new IllegalArgumentException("La ventana de fechas de Copa es invalida.");
        }
    }

    private static final class AcumuladorBarrio {
        final Barrio barrio;
        int puntos;
        int partidas;
        final Set<String> participantes = new HashSet<>();

        AcumuladorBarrio(Barrio barrio) {
            this.barrio = barrio;
        }
    }

    private static final class AcumuladorJugador {
        final String username;
        final Barrio barrio;
        int puntos;
        int partidas;

        AcumuladorJugador(String username, Barrio barrio) {
            this.username = username;
            this.barrio = barrio;
        }
    }
}
