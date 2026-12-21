package Sesiones;

import Comunicadores.ComunicadorSocket;
import Controladores.Controlador;
import Controladores.ControllerLocator;
import Interfaces.Comunicador;
import Parser.Mensaje;
import Parser.ProtocoloParser;
import Parser.ProtocoloSerializer;
import Parser.Respuesta;
import Parser.TextoRespuestaSerializer;
import validador.ValidadorException;
import validador.ValidadorString;

public class Sesion implements Runnable {

    private final Contexto contexto;
    private final Comunicador comunicador;
    private final ControllerLocator locator;
    private final ProtocoloParser parser;
    private final ProtocoloSerializer serializer;
    private final boolean requerirNombreInicial;

    public Sesion(Comunicador comunicador, ControllerLocator locator, ProtocoloParser parser) {
        this(comunicador, locator, parser, new TextoRespuestaSerializer(), true);
    }

    public Sesion(Comunicador comunicador, ControllerLocator locator,
                  ProtocoloParser parser, ProtocoloSerializer serializer) {
        this(comunicador, locator, parser, serializer, true);
    }

    public Sesion(Comunicador comunicador, ControllerLocator locator,
                  ProtocoloParser parser, ProtocoloSerializer serializer,
                  boolean requerirNombreInicial) {
        if (comunicador == null) {
            throw new IllegalArgumentException("El comunicador no puede ser null.");
        }
        if (locator == null) {
            throw new IllegalArgumentException("El ControllerLocator no puede ser null.");
        }
        if (parser == null) {
            throw new IllegalArgumentException("El ProtocoloParser no puede ser null.");
        }
        if (serializer == null) {
            throw new IllegalArgumentException("El ProtocoloSerializer no puede ser null.");
        }
        this.comunicador = comunicador;
        this.locator = locator;
        this.parser = parser;
        this.serializer = serializer;
        this.requerirNombreInicial = requerirNombreInicial;
        this.contexto = new Contexto();
        this.contexto.setIpCliente(comunicador.obtenerIpRemota());
    }

    @Override
    public void run() {
        try {
            if (!requerirNombreInicial) {
                enviar(Respuesta.sistema(
                        "CONECTADO",
                        "Conectado al servidor. Formato: " + parser.descripcionFormato()
                                + ". Escriba 'salir' para desconectar."));
                procesarCicloComandos();
                return;
            }

            // Ciclo externo: una vuelta por cada sesion de usuario en esta conexion
            while (!Thread.currentThread().isInterrupted()) {
                if (!solicitarNombre()) {
                    return;
                }

                enviar(Respuesta.sistema(
                        "SESION_INICIADA",
                        "Hola " + contexto.getNombreCliente()
                                + ". Formato: " + parser.descripcionFormato()
                                + ". Escriba 'salir' para cerrar sesion."));

                if (!procesarCicloComandos()) {
                    return;
                }
            }
        } catch (ComunicadorSocket.TimeoutException e) {
            try {
                enviar(Respuesta.error("TIMEOUT_INACTIVIDAD", "Sesion cerrada por inactividad."));
            } catch (RuntimeException ignorada) {
                // El cliente ya cerro o no responde
            }
        } catch (ComunicadorSocket.ConexionCerradaException e) {
            // Desconexion durante escritura: salir limpiamente
        } finally {
            contexto.limpiarContexto();
            if (comunicador instanceof AutoCloseable) {
                try {
                    ((AutoCloseable) comunicador).close();
                } catch (Exception ignorada) {
                }
            }
        }
    }

    // Devuelve true si el cliente cerro sesion voluntariamente (salir), false si se desconecto o hubo error fatal
    private boolean procesarCicloComandos() {
        while (!Thread.currentThread().isInterrupted()) {
            enviar(Respuesta.prompt("INGRESE_MENSAJE", "Ingrese mensaje"));

            String mensajeIngresado;
            try {
                mensajeIngresado = comunicador.Recibe();
            } catch (ComunicadorSocket.MensajeMuyLargoException e) {
                enviar(Respuesta.error("FORMATO_INVALIDO", e.getMessage()));
                return false;
            }

            if (mensajeIngresado == null) {
                return false;
            }

            if (parser.esComandoDesconexion(mensajeIngresado)) {
                contexto.limpiarContexto();
                enviar(Respuesta.sistema("SESION_CERRADA", "Sesion cerrada."));
                return true;
            }

            Mensaje mensajeParseado;
            try {
                mensajeParseado = parser.parse(mensajeIngresado);
            } catch (IllegalArgumentException e) {
                enviar(Respuesta.error("FORMATO_INVALIDO", e.getMessage()));
                continue;
            }

            Controlador controlador = locator.obtener(mensajeParseado.getRecurso());
            if (controlador == null) {
                enviar(Respuesta.error(
                        "RECURSO_NO_ENCONTRADO",
                        mensajeParseado.getRecurso(),
                        mensajeParseado.getAccion(),
                        "Recurso no encontrado: " + mensajeParseado.getRecurso()));
                continue;
            }

            try {
                String respuesta = controlador.ProcesarMensaje(mensajeParseado, contexto);
                enviar(Respuesta.ok(
                        mensajeParseado.getRecurso(),
                        mensajeParseado.getAccion(),
                        respuesta != null ? respuesta : ""));
            } catch (ValidadorException | IllegalArgumentException e) {
                enviar(Respuesta.error(
                        "VALIDACION",
                        mensajeParseado.getRecurso(),
                        mensajeParseado.getAccion(),
                        e.getMessage()));
            } catch (Exception e) {
                System.err.println("[Ochurus] Error interno procesando "
                        + mensajeParseado.getRecurso() + "." + mensajeParseado.getAccion() + ":");
                e.printStackTrace(System.err);
                enviar(Respuesta.error(
                        "ERROR_INTERNO",
                        mensajeParseado.getRecurso(),
                        mensajeParseado.getAccion(),
                        "Error interno del servidor."));
            }
        }
        return false;
    }

    private boolean solicitarNombre() {
        enviar(Respuesta.prompt("SOLICITAR_NOMBRE", "Ingrese su nombre:"));
        while (!Thread.currentThread().isInterrupted()) {
            String entrada;
            try {
                entrada = comunicador.Recibe();
            } catch (ComunicadorSocket.MensajeMuyLargoException e) {
                enviar(Respuesta.error("FORMATO_INVALIDO", e.getMessage()));
                return false;
            }

            if (entrada == null) {
                return false;
            }
            if (parser.esComandoDesconexion(entrada)) {
                enviar(Respuesta.sistema("SESION_CERRADA", "Sesion cerrada."));
                return false;
            }

            try {
                String nombreCrudo = parser.extraerNombre(entrada);
                String nombreValidado = ValidadorString.from(nombreCrudo)
                        .validarLongitud(2, 40)
                        .obtenerValor();
                contexto.setNombreCliente(nombreValidado);
                return true;
            } catch (ValidadorException | IllegalArgumentException e) {
                enviar(Respuesta.error(
                        "NOMBRE_INVALIDO",
                        "Nombre invalido (" + e.getMessage() + "). Intente nuevamente:"));
            }
        }
        return false;
    }

    private void enviar(Respuesta respuesta) {
        comunicador.Envia(serializer.serializar(respuesta));
    }
}
