package Modelos;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Partida terminada de un jugador. Se guarda en el historial y la usan los reportes.
public class Partida {

    private final Integer usuarioId; // null para partidas historicas o sin cuenta asociada
    private final String nombreJugador;
    private final int cantRespondidas;
    private final int aciertos;
    private final int puntajeTotal;
    private final String modo; // "clasico" o "examen"
    private final List<String> insignias;
    private final Instant jugadaEn;

    public Partida(String nombreJugador, String modo, int cantRespondidas, int aciertos,
                   int puntajeTotal, List<String> insignias) {
        this(null, nombreJugador, modo, cantRespondidas, aciertos, puntajeTotal, insignias, Instant.now());
    }

    public Partida(Integer usuarioId, String nombreJugador, String modo, int cantRespondidas, int aciertos,
                   int puntajeTotal, List<String> insignias) {
        this(usuarioId, nombreJugador, modo, cantRespondidas, aciertos, puntajeTotal, insignias, Instant.now());
    }

    public Partida(Integer usuarioId, String nombreJugador, String modo, int cantRespondidas, int aciertos,
                   int puntajeTotal, List<String> insignias, Instant jugadaEn) {
        if (nombreJugador == null || nombreJugador.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del jugador no puede estar vacio.");
        }
        if (modo == null || modo.trim().isEmpty()) {
            throw new IllegalArgumentException("El modo de partida no puede estar vacio.");
        }
        if (cantRespondidas < 0) {
            throw new IllegalArgumentException("La cantidad de respondidas no puede ser negativa.");
        }
        if (aciertos < 0 || aciertos > cantRespondidas) {
            throw new IllegalArgumentException("Los aciertos deben estar entre 0 y " + cantRespondidas + ".");
        }
        if (puntajeTotal < 0) {
            throw new IllegalArgumentException("El puntaje total no puede ser negativo.");
        }

        this.usuarioId = usuarioId;
        this.nombreJugador = nombreJugador.trim();
        this.modo = modo.trim().toLowerCase(Locale.ROOT);
        this.cantRespondidas = cantRespondidas;
        this.aciertos = aciertos;
        this.puntajeTotal = puntajeTotal;

        List<String> copiaInsignias = new ArrayList<>();
        if (insignias != null) {
            for (String ins : insignias) {
                if (ins != null && !ins.trim().isEmpty()) {
                    copiaInsignias.add(ins.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        this.insignias = copiaInsignias;
        this.jugadaEn = (jugadaEn != null) ? jugadaEn : Instant.now();
    }

    public Instant getJugadaEn() {
        return jugadaEn;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public String getNombreJugador() {
        return nombreJugador;
    }

    public int getCantRespondidas() {
        return cantRespondidas;
    }

    public int getAciertos() {
        return aciertos;
    }

    public int getPuntajeTotal() {
        return puntajeTotal;
    }

    public String getModo() {
        return modo;
    }

    public List<String> getInsignias() {
        return new ArrayList<>(insignias);
    }

    public int getCantidadInsignias() {
        return insignias.size();
    }

    public int getErrores() {
        return cantRespondidas - aciertos;
    }

    // Modo examen: aprueba con 60% o más de aciertos
    public boolean aprobo() {
        if (cantRespondidas == 0) {
            return false;
        }
        return aciertos * 100.0 / cantRespondidas >= 60.0;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(nombreJugador).append(" | ").append(modo).append(" | ")
                .append(puntajeTotal).append(" pts | ")
                .append(aciertos).append("/").append(cantRespondidas).append(" aciertos");

        if ("examen".equals(modo)) {
            sb.append(aprobo() ? " | APROBADO" : " | DESAPROBADO");
        } else if (insignias.isEmpty()) {
            sb.append(" | sin insignias");
        } else {
            sb.append(" | insignias: ").append(String.join(", ", insignias));
        }
        return sb.toString();
    }
}
