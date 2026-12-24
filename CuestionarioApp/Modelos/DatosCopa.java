package Modelos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * DTOs inmutables para las vistas de Copa Semanal (c1, c2, c3), Mi Barrio (c4)
 * y el resumen semanal en Inicio (b1). Serializables directamente con Gson.
 */
public final class DatosCopa {

    private DatosCopa() {
    }

    public static final class PosicionBarrio {
        private final int posicion;
        private final int barrioId;
        private final String nombre;
        private final String zona;
        private final String escudo;
        private final int puntos;
        private final int participantes;
        private final int partidas;

        public PosicionBarrio(int posicion, int barrioId, String nombre, String zona, String escudo,
                              int puntos, int participantes, int partidas) {
            this.posicion = posicion;
            this.barrioId = barrioId;
            this.nombre = nombre;
            this.zona = zona;
            this.escudo = escudo;
            this.puntos = puntos;
            this.participantes = participantes;
            this.partidas = partidas;
        }

        public int getPosicion() { return posicion; }
        public int getBarrioId() { return barrioId; }
        public String getNombre() { return nombre; }
        public String getZona() { return zona; }
        public String getEscudo() { return escudo; }
        public int getPuntos() { return puntos; }
        public int getParticipantes() { return participantes; }
        public int getPartidas() { return partidas; }
    }

    public static final class PosicionJugador {
        private final int posicion;
        private final String username;
        private final Integer barrioId;
        private final String barrioNombre;
        private final String barrioEscudo;
        private final int puntos;
        private final int partidas;

        public PosicionJugador(int posicion, String username, Integer barrioId, String barrioNombre,
                               String barrioEscudo, int puntos, int partidas) {
            this.posicion = posicion;
            this.username = username;
            this.barrioId = barrioId;
            this.barrioNombre = barrioNombre;
            this.barrioEscudo = barrioEscudo;
            this.puntos = puntos;
            this.partidas = partidas;
        }

        public int getPosicion() { return posicion; }
        public String getUsername() { return username; }
        public Integer getBarrioId() { return barrioId; }
        public String getBarrioNombre() { return barrioNombre; }
        public String getBarrioEscudo() { return barrioEscudo; }
        public int getPuntos() { return puntos; }
        public int getPartidas() { return partidas; }
    }

    public static final class ResumenSemanaJugador {
        private final String username;
        private final int puntosSemana;
        private final int partidasSemana;
        private final int aciertosSemana;

        public ResumenSemanaJugador(String username, int puntosSemana, int partidasSemana, int aciertosSemana) {
            this.username = username;
            this.puntosSemana = puntosSemana;
            this.partidasSemana = partidasSemana;
            this.aciertosSemana = aciertosSemana;
        }

        public String getUsername() { return username; }
        public int getPuntosSemana() { return puntosSemana; }
        public int getPartidasSemana() { return partidasSemana; }
        public int getAciertosSemana() { return aciertosSemana; }
    }

    public static final class ResumenCopa {
        private final String periodo;
        private final String estado;
        private final String etiquetaSemana;
        private final String cuentaRegresiva;
        private final String reglaCalculo;
        private final Integer miBarrioId;
        private final Integer miBarrioPosicion;
        private final List<PosicionBarrio> barrios;

        public ResumenCopa(String periodo, String estado, String etiquetaSemana, String cuentaRegresiva,
                           String reglaCalculo, Integer miBarrioId, Integer miBarrioPosicion,
                           List<PosicionBarrio> barrios) {
            this.periodo = periodo;
            this.estado = estado;
            this.etiquetaSemana = etiquetaSemana;
            this.cuentaRegresiva = cuentaRegresiva;
            this.reglaCalculo = reglaCalculo;
            this.miBarrioId = miBarrioId;
            this.miBarrioPosicion = miBarrioPosicion;
            this.barrios = Collections.unmodifiableList(new ArrayList<>(barrios));
        }

        public String getPeriodo() { return periodo; }
        public String getEstado() { return estado; }
        public String getEtiquetaSemana() { return etiquetaSemana; }
        public String getCuentaRegresiva() { return cuentaRegresiva; }
        public String getReglaCalculo() { return reglaCalculo; }
        public Integer getMiBarrioId() { return miBarrioId; }
        public Integer getMiBarrioPosicion() { return miBarrioPosicion; }
        public List<PosicionBarrio> getBarrios() { return barrios; }
    }

    public static final class ResumenJugadoresCopa {
        private final String periodo;
        private final String estado;
        private final String etiquetaSemana;
        private final String cuentaRegresiva;
        private final List<PosicionJugador> jugadores;
        private final PosicionJugador miPosicion;

        public ResumenJugadoresCopa(String periodo, String estado, String etiquetaSemana, String cuentaRegresiva,
                                    List<PosicionJugador> jugadores, PosicionJugador miPosicion) {
            this.periodo = periodo;
            this.estado = estado;
            this.etiquetaSemana = etiquetaSemana;
            this.cuentaRegresiva = cuentaRegresiva;
            this.jugadores = Collections.unmodifiableList(new ArrayList<>(jugadores));
            this.miPosicion = miPosicion;
        }

        public String getPeriodo() { return periodo; }
        public String getEstado() { return estado; }
        public String getEtiquetaSemana() { return etiquetaSemana; }
        public String getCuentaRegresiva() { return cuentaRegresiva; }
        public List<PosicionJugador> getJugadores() { return jugadores; }
        public PosicionJugador getMiPosicion() { return miPosicion; }
    }

    public static final class DetalleBarrio {
        private final String periodo;
        private final String estado;
        private final String etiquetaSemana;
        private final String cuentaRegresiva;
        private final int barrioId;
        private final String nombre;
        private final String zona;
        private final String escudo;
        private final int posicion;
        private final int totalBarrios;
        private final int puntos;
        private final int participantes;
        private final int partidas;
        private final Integer diferenciaArriba;
        private final String barrioArriba;
        private final Integer ventajaAbajo;
        private final String barrioAbajo;
        private final int miAporte;
        private final int porcentajeAporte;
        private final List<PosicionJugador> topJugadores;

        public DetalleBarrio(String periodo, String estado, String etiquetaSemana, String cuentaRegresiva,
                             int barrioId, String nombre, String zona, String escudo,
                             int posicion, int totalBarrios, int puntos, int participantes, int partidas,
                             Integer diferenciaArriba, String barrioArriba, Integer ventajaAbajo, String barrioAbajo,
                             int miAporte, int porcentajeAporte, List<PosicionJugador> topJugadores) {
            this.periodo = periodo;
            this.estado = estado;
            this.etiquetaSemana = etiquetaSemana;
            this.cuentaRegresiva = cuentaRegresiva;
            this.barrioId = barrioId;
            this.nombre = nombre;
            this.zona = zona;
            this.escudo = escudo;
            this.posicion = posicion;
            this.totalBarrios = totalBarrios;
            this.puntos = puntos;
            this.participantes = participantes;
            this.partidas = partidas;
            this.diferenciaArriba = diferenciaArriba;
            this.barrioArriba = barrioArriba;
            this.ventajaAbajo = ventajaAbajo;
            this.barrioAbajo = barrioAbajo;
            this.miAporte = miAporte;
            this.porcentajeAporte = porcentajeAporte;
            this.topJugadores = Collections.unmodifiableList(new ArrayList<>(topJugadores));
        }

        public int getBarrioId() { return barrioId; }
        public String getNombre() { return nombre; }
        public int getPosicion() { return posicion; }
        public int getPuntos() { return puntos; }
        public int getParticipantes() { return participantes; }
        public int getMiAporte() { return miAporte; }
        public int getPorcentajeAporte() { return porcentajeAporte; }
        public List<PosicionJugador> getTopJugadores() { return topJugadores; }
    }

    public static final class ResumenInicioCopa {
        private final String etiquetaSemana;
        private final String cuentaRegresiva;
        private final int puntosSemana;
        private final int partidasSemana;
        private final int aciertosSemana;
        private final String miBarrioNombre;
        private final String miBarrioEscudo;
        private final Integer miBarrioPosicion;
        private final int miBarrioPuntos;

        public ResumenInicioCopa(String etiquetaSemana, String cuentaRegresiva,
                                 int puntosSemana, int partidasSemana, int aciertosSemana,
                                 String miBarrioNombre, String miBarrioEscudo,
                                 Integer miBarrioPosicion, int miBarrioPuntos) {
            this.etiquetaSemana = etiquetaSemana;
            this.cuentaRegresiva = cuentaRegresiva;
            this.puntosSemana = puntosSemana;
            this.partidasSemana = partidasSemana;
            this.aciertosSemana = aciertosSemana;
            this.miBarrioNombre = miBarrioNombre;
            this.miBarrioEscudo = miBarrioEscudo;
            this.miBarrioPosicion = miBarrioPosicion;
            this.miBarrioPuntos = miBarrioPuntos;
        }

        public int getPuntosSemana() { return puntosSemana; }
        public int getPartidasSemana() { return partidasSemana; }
        public Integer getMiBarrioPosicion() { return miBarrioPosicion; }
        public int getMiBarrioPuntos() { return miBarrioPuntos; }
    }
}
