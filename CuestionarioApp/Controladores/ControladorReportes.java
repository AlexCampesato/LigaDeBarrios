package Controladores;

import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;

// Reportes del cuestionario: insignias, partidas jugadas y ranking de preguntas
public class ControladorReportes extends Controlador {

    private final RepositorioHistorial historial;
    private final RepositorioPreguntas preguntas;

    public ControladorReportes(ServiceLocator sl) {
        super(sl);
        this.historial = getServiceLocator().obtener("historial", RepositorioHistorial.class);
        this.preguntas = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        String jugador = contexto.getNombreCliente();
        if (jugador == null || jugador.isBlank()) {
            throw new ValidadorException("No hay un jugador identificado en la sesion.");
        }

        switch (mensaje.getAccion()) {
            case "insignias":
                return historial.cantidadInsigniasDeJugador(jugador);
            case "partidas":
                return jugador + ", jugaste " + historial.cantPartidasDe(jugador) + " partidas.";
            case "preguntas":
                return preguntas.rankingCincoMejores();
            case "peores":
                return preguntas.rankingCincoPeores();
            case "ranking":
                return historial.rankingJugadores(5);
            default:
                return "Acción no reconocida. Acciones válidas: insignias, partidas, preguntas, peores, ranking";
        }
    }
}
