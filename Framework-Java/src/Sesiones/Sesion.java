package Sesiones;

import Interfaces.Comunicador;
import Controladores.Controlador;
import Controladores.ControllerLocator;
import Parser.Mensaje;
import Parser.MensajeParser;
import validador.ValidadorException;
import validador.ValidadorString;

public class Sesion implements Runnable {

	// Datos de sesion - con diccionario
	private Contexto contexto;

	// Dependencias inyectadas por BuilderSesion
	private Comunicador comunicador;
	private ControllerLocator locator;
	private MensajeParser parser;

	// Constructor con dependencias entregadas por el BuilderSesion; se crea un contexto nuevo por cada sesion
	public Sesion(Comunicador comunicador, ControllerLocator locator, MensajeParser parser) {
		this.comunicador = comunicador;
		this.locator = locator;
		this.parser = parser;
		this.contexto = new Contexto();
	}

	@Override
	public void run() {
		try {
			// Ciclo externo: una vuelta por cada sesion (pide el nombre)
			while (true) {

				// Si el cliente se desconecto mientras se pedia el nombre, termina
				if (!solicitarNombre()) {
					return;
				}

				comunicador.Envia("Hola " + contexto.getNombreCliente()
						+ ". Formato: recurso=x!accion=y!clave=valor/clave2=valor2. Escriba 'salir' para cerrar sesion.");

				// Ciclo interno: una vuelta por cada solicitud
				while (true) {
					try {
						comunicador.Envia("Ingrese mensaje");
						String mensajeIngresado = comunicador.Recibe();

						// Si el cliente se desconecto, termina el run (el finally cierra el comunicador)
						if (mensajeIngresado == null) {
							return;
						}

						// Cierre de sesion: limpia los datos y vuelve al ciclo externo a pedir otro nombre
						if (esComandoDesconexion(mensajeIngresado)) {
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
				} // fin ciclo interno
			} // fin ciclo externo

		} finally {
			// Se ejecuta una sola vez, al terminar el run: limpia los datos y cierra la conexion si es socket
			contexto.limpiarContexto();
			if (comunicador instanceof AutoCloseable) {
				try {
					((AutoCloseable) comunicador).close();
				} catch (Exception ignorada) {
				}
			}
		}
	}

	// Pide el nombre hasta que sea valido. Devuelve false si el cliente se desconecto.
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

	// Comandos que cierran la sesion (aporte de Alexis)
	private boolean esComandoDesconexion(String entrada) {
		String cmd = entrada.trim().toLowerCase();
		return cmd.equals("desconectar") || cmd.equals("salir") || cmd.equals("exit");
	}
}