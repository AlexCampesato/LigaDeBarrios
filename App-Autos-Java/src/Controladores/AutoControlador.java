package Controladores;
import Servicios.ServiceLocator;
import Controladores.Controlador;
import Modelos.Auto;
import Contenedores.ContenedorAutos;
import Parser.Mensaje;
import Sesiones.Contexto;

public class AutoControlador extends Controlador {

	private ContenedorAutos contenedor;

	public AutoControlador(ServiceLocator sl) {
		super(sl);
		this.contenedor = (ContenedorAutos) getServiceLocator().obtener("autos"); 
	}

	public String ProcesarMensaje(Mensaje mensajee, Contexto contextoSesion) {
		String[] parametros = mensajee.getParametros();
		
		//devuelve nombre del contexto y castea a string
		String nombre = (String) contextoSesion.getAtributo("nombre");
		

		switch (mensajee.getAccion()) {
		case "alta": {
			String patente = parametros[0].split("=")[1];
			int velocidad = Integer.parseInt(parametros[1].split("=")[1]);

			contenedor.AgregarAuto(new Auto(patente, velocidad,nombre));
			return "Auto agregado";
		}
		case "editar": {
			String patenteEditar = parametros[0].split("=")[1];
			int velocidadNueva = Integer.parseInt(parametros[1].split("=")[1]);

			contenedor.EditarVelocidadAuto(velocidadNueva, patenteEditar);
			return "Auto editado";
		}
		case "mostrar": {
			contenedor.Mostrar();
			//listado completo?
			return "Listado completo";
		}
		default:
			return "error";
		}

	}

}
