package Sesiones;
import Interfaces.Comunicador;	
import Controladores.Controlador;
import Controladores.ControllerLocator;
import Parser.Mensaje;
import Parser.MensajeParser;


public class Sesion implements Runnable{
	//  datos de sesion- con diccionario 
	private Contexto contexto;
	private Comunicador comunicador ;
	private ControllerLocator locator;
	private MensajeParser parser;
	
	
	
	//constr con dependencias entregadas por el BuilderSesion y se crea nuevo contexto por cada sesion
	public Sesion(Comunicador comunicador,ControllerLocator locator, MensajeParser parser) {
		super();
		this.comunicador = comunicador;
		this.locator = locator;
		this.parser = parser;
		contexto = new Contexto();
	}


	
	//

	
	//
	@Override
	public void run() {
		//2 Bucles 
		while(true)
		{
		
		//ext para iniciar sesion
		//contexto - nombre de usuario 
		comunicador.Envia("Ingrese su nombre");

		String nombre = comunicador.Recibe();// solo lo lee
		
		//ver validadores
		
		if ( nombre== null) {
			return;
			}
		contexto.setAtributo("nombre", nombre);
		comunicador.Envia("Ingresar ruta: este formato recurso=auto!accion=alta!parametros=154fgd/parametros=120");

		//ciclo por solicitud
			while(true)
			{
			try {
				
				comunicador.Envia("Ingrese mensaje");
				String mensajeIngresado = comunicador.Recibe();   // una sola vez

				if (mensajeIngresado == null) {
   				 return ;   // el cliente se desconectó
				}
			
				//ver validadores
				
				if (mensajeIngresado.equalsIgnoreCase("salir")) {
					contexto.limpiarContexto();
					comunicador.Envia("Sesion cerrada.");
					return; // salir del bucle y cerrar la sesión
				}
				Mensaje mensajeParseado = parser.parse(mensajeIngresado);//lo parsea

			    Controlador controlador = locator.obtener(mensajeParseado.getRecurso());
			    if (controlador == null) {
	                comunicador.Envia("Error: recurso no encontrado -> " + mensajeParseado.getRecurso());
	            } else {
	            	
	                String respuesta = controlador.ProcesarMensaje(mensajeParseado, contexto );
	                comunicador.Envia(respuesta);
	            
	            }  
	           
	           
	            
	        } catch (Exception e) {
	            comunicador.Envia("Error: mensaje invalido (" + e.getMessage() + ")");
	        }
				
			}
			
		
					
				
			}
		}
	
}