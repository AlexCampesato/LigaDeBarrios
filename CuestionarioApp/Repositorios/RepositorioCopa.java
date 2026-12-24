package Repositorios;

import java.time.Instant;
import java.util.List;

import Modelos.DatosCopa.PosicionBarrio;
import Modelos.DatosCopa.PosicionJugador;
import Modelos.DatosCopa.ResumenSemanaJugador;

public interface RepositorioCopa {

    List<PosicionBarrio> rankingBarrios(Instant desdeInclusive, Instant hastaExclusivo);

    List<PosicionJugador> rankingJugadores(Instant desdeInclusive, Instant hastaExclusivo, int limite);

    PosicionJugador posicionJugador(String username, Instant desdeInclusive, Instant hastaExclusivo);

    List<PosicionJugador> jugadoresDeBarrio(int barrioId, Instant desdeInclusive, Instant hastaExclusivo, int limite);

    ResumenSemanaJugador resumenSemanaJugador(String username, Instant desdeInclusive, Instant hastaExclusivo);
}
