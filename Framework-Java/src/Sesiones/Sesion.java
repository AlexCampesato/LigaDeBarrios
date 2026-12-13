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
				String mensajeIngresado = comunicador.Recibe();// solo lo lee
				
				//ver validadores

				if (mensajeIngresado == null) {
					return;
					}
				
				
				if (mensajeIngresado.equalsIgnoreCase("salir")) {
					contexto.limpiarContexto();
					comunicador.Envia("Sesion cerrada.");
					break;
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
//integrado 
package Sesiones;

import Controladores.Controlador;
import Controladores.ControllerLocator;
import Interfaces.Comunicador;
import Parser.Mensaje;
import Parser.MensajeParser;
import validador.ValidadorException;
import validador.ValidadorString;

public class Sesion implements Runnable {

	// Datos de sesión: diccionario propio de esta sesión
	private Contexto contexto;

	// Dependencias inyectadas por BuilderSesion
	private Comunicador comunicador;
	private ControllerLocator locator;
	private MensajeParser parser;

	public Sesion(Comunicador comunicador, ControllerLocator locator, MensajeParser parser) {
		this.comunicador = comunicador;
		this.locator = locator;
		this.parser = parser;
		this.contexto = new Contexto();
	}

	@Override
	public void run() {
		try {
			// Ciclo externo: una vuelta por cada sesión (pide el nombre)
			while (true) {

				// Si el cliente se desconectó mientras se pedía el nombre, termina
				if (!solicitarNombre()) {
					return;
				}

				comunicador.Envia("Hola " + contexto.getNombreCliente()
						+ ". Formato: recurso=x!accion=y!clave=valor/clave2=valor2. Escriba 'salir' para cerrar sesion.");

				// Ciclo interno: una vuelta por cada solicitud
				while (true) {
					try {
						comunicador.Envia("Ingrese un mensaje:");
						String mensajeIngresado = comunicador.Recibe();

						// El cliente se desconectó: termina el run (el finally cierra el comunicador)
						if (mensajeIngresado == null) {
							return;
						}

						// Cierre de sesión: limpia los datos y vuelve al ciclo externo a pedir otro nombre
						if (mensajeIngresado.trim().equalsIgnoreCase("salir")) {
							contexto.limpiarContexto();
							comunicador.Envia("Sesion cerrada.");
							break;
						}

						Mensaje mensajeParseado = parser.parse(mensajeIngresado);
						Controlador controlador = locator.obtener(mensajeParseado.getRecurso());

						if (controlador == null) {
							comunicador.Envia("Error: recurso no encontrado -> " + mensajeParseado.getRecurso());
						} else {
							String respuesta = controlador.ProcesarMensaje(mensajeParseado, contexto);
							comunicador.Envia(respuesta);
						}

					} catch (ValidadorException e) {
						comunicador.Envia("Error de validacion: " + e.getMessage());
					} catch (Exception e) {
						comunicador.Envia("Error: mensaje invalido (" + e.getMessage() + ")");
					}
				}
			}
		} finally {
			// Se ejecuta siempre al terminar el run: limpia los datos y cierra la conexión si es socket
			contexto.limpiarContexto();
			if (comunicador instanceof AutoCloseable) {
				try {
					((AutoCloseable) comunicador).close();
				} catch (Exception ignorada) {
				}
			}
		}
	}

	// Pide el nombre hasta que sea válido. Devuelve false si el cliente se desconectó.
	private boolean solicitarNombre() {
		comunicador.Envia("Ingrese su nombre:");
		while (true) {
			String entrada = comunicador.Recibe();
			if (entrada == null) {
				return false;
			}
			try {
				ValidadorString.from(entrada.trim()).validarLongitud(2, 40);
				contexto.setNombreCliente(entrada.trim());
				return true;
			} catch (ValidadorException e) {
				comunicador.Envia("Nombre invalido (" + e.getMessage() + "). Intente nuevamente:");
			}
		}
	}
}






//alexis 

import Controladores.Controlador;
import Controladores.ControllerLocator;
import Interfaces.Comunicador;
import Parser.Mensaje;import Parser.Mensaje;
import Parser.MensajeParser;import Parser.MensajeParser;
import validador.ValidadorException;
import validador.ValidadorString;

public class Sesion implements Runnable {
    private final Contexto contexto;
    private final Comunicador comunicador;
    private final ControllerLocator locator;
    private final MensajeParser parser;    private final MensajeParser parser;

    public Sesion(Comunicador comunicador, ControllerLocator locator, MensajeParser parser) {    public Sesion(Comunicador comunicador, ControllerLocator locator, MensajeParser parser) {
        this.comunicador = comunicador;
        this.locator = locator;
        this.parser = parser;
        this.contexto = new Contexto();
    }

    @Override
    public void run() {
        try {
            if (!solicitarNombreCliente()) {
                return;
            }

            comunicador.Envia(
                "Sesión iniciada para: " + contexto.getNombreCliente()
                + ". Envíe su solicitud o escriba 'desconectar' para salir."
            );

            boolean sesionActiva = true;
            while (sesionActiva) {
                try {
                    String mensajeIngresado = comunicador.Recibe();                    String mensajeIngresado = comunicador.Recibe();

                    if (mensajeIngresado == null || esComandoDesconexion(mensajeIngresado)) {                    if (mensajeIngresado == null || esComandoDesconexion(mensajeIngresado)) {
                        comunicador.Envia("Sesión cerrada. ¡Hasta luego, " + contexto.getNombreCliente() + "!");
                        sesionActiva = false;
                        continue;
                    }

                    Mensaje mensajeParseado = parser.parse(mensajeIngresado);                    Mensaje mensajeParseado = parser.parse(mensajeIngresado);
                    Controlador controlador = locator.obtener(mensajeParseado.getRecurso());                    Controlador controlador = locator.obtener(mensajeParseado.getRecurso());

                    if (controlador == null) {
                        comunicador.Envia("Error: recurso no encontrado -> " + mensajeParseado.getRecurso());                        comunicador.Envia("Error: recurso no encontrado -> " + mensajeParseado.getRecurso());
                    } else {
                        String respuesta = controlador.ProcesarMensaje(mensajeParseado, contexto);                        String respuesta = controlador.ProcesarMensaje(mensajeParseado, contexto);
                        comunicador.Envia(respuesta);
                    }
                } catch (ValidadorException e) {
                    comunicador.Envia("Error de validación: " + e.getMessage());
                } catch (Exception e) {
                    comunicador.Envia("Error: mensaje inv�lido (" + e.getMessage() + ")");                    comunicador.Envia("Error: mensaje inválido (" + e.getMessage() + ")");
                }
            }
        } finally {
            contexto.limpiarContexto();
            if (comunicador instanceof AutoCloseable) {
                try {
                    ((AutoCloseable) comunicador).close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private boolean solicitarNombreCliente() {
        comunicador.Envia("=== NUEVA SESIÓN === Ingrese su nombre de cliente:");
        while (true) {
            try {
                String entrada = comunicador.Recibe();
                if (entrada == null) {
                    return false;
                }
                String nombre = ValidadorString.from(entrada)
                        .validarLongitud(2, 40)
                        .obtenerValor()
                        .trim();
                contexto.setNombreCliente(nombre);
                return true;
            } catch (ValidadorException e) {
                comunicador.Envia("Nombre inválido (" + e.getMessage() + "). Intente nuevamente:");
            }
        }
    }

    private boolean esComandoDesconexion(String entrada) {
        String cmd = entrada.trim().toLowerCase();
        return cmd.equals("desconectar") || cmd.equals("salir") || cmd.equals("exit");
    }
}
