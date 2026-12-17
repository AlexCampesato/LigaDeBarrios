package Controladores;

import Contenedores.ContenedorHistorial;
import Contenedores.ContenedorPreguntas;
import Parser.Mensaje;
import Servicios.ServiceLocator;
import Sesiones.Contexto;

//Reportes del cuestionario: insignias, partidas jugadas y ranking de preguntas
public class ControladorReportes extends Controlador {

	private ContenedorHistorial historial;
	private ContenedorPreguntas preguntas;

	//llega el sl de main
	public ControladorReportes(ServiceLocator sl) {
		super(sl);
		this.historial = (ContenedorHistorial) getServiceLocator().obtener("historial");
		this.preguntas = (ContenedorPreguntas) getServiceLocator().obtener("preguntas");
	}

	//recurso=reporte!accion=insignias
	@Override
	public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
		// Nombre de quien consulta: lo guardó la Sesion al iniciar
		String jugador = contexto.getNombreCliente();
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
			return "Accion no reconocida. Acciones validas: insignias, partidas, preguntas, peores, ranking";
		}
	}
}