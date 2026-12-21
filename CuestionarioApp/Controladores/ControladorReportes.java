package Controladores;

import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;

// Reportes del cuestionario: insignias, partidas jugadas y rankings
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
        switch (mensaje.getAccion()) {
            case "insignias": {
                SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
                return historial.cantidadInsigniasDeJugador(sesion.getUsername());
            }
            case "partidas": {
                SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
                String jugador = sesion.getUsername();
                return jugador + ", jugaste " + historial.cantPartidasDe(jugador) + " partidas.";
            }
            case "ranking": {
                Autorizador.requerirUsuarioRegistrado(contexto);
                return historial.rankingJugadores(5);
            }
            case "preguntas": {
                Autorizador.requerirAdmin(contexto);
                return preguntas.rankingCincoMejores();
            }
            case "peores": {
                Autorizador.requerirAdmin(contexto);
                return preguntas.rankingCincoPeores();
            }
            default:
                return "Acción no reconocida. Acciones válidas: insignias, partidas, ranking, preguntas, peores";
        }
    }
}
