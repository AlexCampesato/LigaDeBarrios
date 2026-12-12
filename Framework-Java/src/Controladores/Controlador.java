package Controladores;
import Parser.Mensaje;
import Servicios.ServiceLocator;
import Sesiones.Contexto;

public abstract class Controlador{
	
	private ServiceLocator sl;
	
	public Controlador(ServiceLocator sl) {
		this.sl=sl;
	}
	public abstract String ProcesarMensaje(Mensaje mensajee, Contexto contextoSesion);

	
	protected ServiceLocator getServiceLocator() {
		return this.sl;
	}
	
}

