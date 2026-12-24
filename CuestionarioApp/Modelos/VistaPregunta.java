package Modelos;

import java.time.Instant;

/**
 * Registro de historial de visualizacion de una pregunta para un jugador.
 */
public final class VistaPregunta {

    private final int preguntaId;
    private final int vecesVista;
    private final boolean falladaUltimaVez;
    private final Instant ultimaVez;

    public VistaPregunta(int preguntaId, int vecesVista, boolean falladaUltimaVez, Instant ultimaVez) {
        if (preguntaId < 1) {
            throw new IllegalArgumentException("El preguntaId debe ser positivo.");
        }
        if (vecesVista < 1) {
            throw new IllegalArgumentException("vecesVista debe ser al menos 1.");
        }
        this.preguntaId = preguntaId;
        this.vecesVista = vecesVista;
        this.falladaUltimaVez = falladaUltimaVez;
        this.ultimaVez = (ultimaVez != null) ? ultimaVez : Instant.now();
    }

    public int getPreguntaId() { return preguntaId; }
    public int getVecesVista() { return vecesVista; }
    public boolean isFalladaUltimaVez() { return falladaUltimaVez; }
    public Instant getUltimaVez() { return ultimaVez; }

    public VistaPregunta conNuevaVista(boolean acertada, Instant momento) {
        return new VistaPregunta(preguntaId, vecesVista + 1, !acertada, momento);
    }

    public static final class ResultadoPregunta {
        private final int preguntaId;
        private final boolean acertada;

        public ResultadoPregunta(int preguntaId, boolean acertada) {
            if (preguntaId < 1) {
                throw new IllegalArgumentException("El preguntaId debe ser positivo.");
            }
            this.preguntaId = preguntaId;
            this.acertada = acertada;
        }

        public int getPreguntaId() { return preguntaId; }
        public boolean isAcertada() { return acertada; }
    }
}
