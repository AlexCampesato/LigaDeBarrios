package Repositorios;

import Modelos.Partida;

public interface RepositorioHistorial {

    void registrarPartida(Partida partidaNueva);

    int cantPartidasDe(String jugador);

    String cantidadInsigniasDeJugador(String jugador);

    String rankingJugadores(int cantidad);
}
