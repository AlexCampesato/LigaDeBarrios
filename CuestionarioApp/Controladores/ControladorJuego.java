package Controladores;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import Infraestructura.AppLogger;
import Modelos.Partida;
import Modelos.Pregunta;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorInt;

public class ControladorJuego extends Controlador {

    private final RepositorioPreguntas contenedor;
    private final RepositorioHistorial historial;

    public ControladorJuego(ServiceLocator sl) {
        super(sl);
        this.contenedor = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
        this.historial = getServiceLocator().obtener("historial", RepositorioHistorial.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public String ProcesarMensaje(Mensaje mensajee, Contexto contexto) {
        // Permite jugar a ADMIN, JUGADOR e INVITADO (pero requiere sesion activa)
        SesionUsuario sesion = Autorizador.requerirSesion(contexto);

        switch (mensajee.getAccion()) {
            case "iniciar": {
                String modo = "clasico";
                String paramModo = mensajee.getParametro("modo");
                if (paramModo != null && !paramModo.trim().isEmpty()) {
                    String limpio = paramModo.trim().toLowerCase(Locale.ROOT);
                    if (!"examen".equals(limpio) && !"clasico".equals(limpio)) {
                        throw new ValidadorException("Modo invalido. Opciones validas: clasico, examen");
                    }
                    modo = limpio;
                }

                List<Pregunta> seleccion = "examen".equals(modo)
                        ? contenedor.obtenerAlAzar(5)
                        : contenedor.obtenerUnaPorCategoria();

                if (seleccion.isEmpty()) {
                    return "No hay preguntas disponibles para jugar.";
                }

                contexto.setAtributo("modo", modo);
                contexto.setAtributo("listaPreguntas", seleccion);
                contexto.setAtributo("indicePregunta", 0);
                contexto.setAtributo("puntaje", 0);
                contexto.setAtributo("insignias", new ArrayList<String>());

                String avisoInvitado = sesion.esInvitado() ? " [Modo invitado: no guarda historial]" : "";
                AppLogger.info("ControladorJuego.iniciar", sesion.getUsername(), contexto.getIpCliente(),
                        "Partida iniciada (modo=" + modo + ", rol=" + sesion.getRol() + ", preguntas=" + seleccion.size() + ")");
                return prepararSiguientePregunta(seleccion.get(0), contexto,
                        "Partida iniciada (modo " + modo + ")." + avisoInvitado + "\n");
            }
            case "responder": {
                Pregunta preguntaActual = (Pregunta) contexto.getAtributo("preguntaActual");
                List<String> opciones = (List<String>) contexto.getAtributo("opciones");
                List<Pregunta> listaPreguntas = (List<Pregunta>) contexto.getAtributo("listaPreguntas");
                List<String> insignias = (List<String>) contexto.getAtributo("insignias");
                String modo = (String) contexto.getAtributo("modo");
                Integer indiceObj = (Integer) contexto.getAtributo("indicePregunta");
                Integer puntajeObj = (Integer) contexto.getAtributo("puntaje");

                if (preguntaActual == null || opciones == null || listaPreguntas == null
                        || insignias == null || modo == null || indiceObj == null || puntajeObj == null) {
                    return "No hay partida activa. Inicie una partida para jugar.";
                }

                int indicePregunta = indiceObj;
                int puntaje = puntajeObj;

                int numeroElegido = ValidadorInt.from(mensajee.getParametro("respuesta"))
                        .validarFormato()
                        .validarRango(1, opciones.size())
                        .obtenerValor();

                String respuestaElegida = opciones.get(numeroElegido - 1);
                boolean esCorrecta = preguntaActual.esCorrecta(respuestaElegida);

                String feedback;
                if (esCorrecta) {
                    puntaje++;
                    contenedor.registrarRespuesta(preguntaActual.getId(), true);
                    if ("clasico".equals(modo) && !insignias.contains(preguntaActual.getCategoria())) {
                        insignias.add(preguntaActual.getCategoria());
                    }
                    feedback = "¡Correcto!\n\n";
                } else {
                    contenedor.registrarRespuesta(preguntaActual.getId(), false);
                    feedback = "Incorrecto. La correcta era: " + preguntaActual.getRespuestaCorrecta() + "\n\n";
                }

                indicePregunta++;
                contexto.setAtributo("indicePregunta", indicePregunta);
                contexto.setAtributo("puntaje", puntaje);

                if (indicePregunta < listaPreguntas.size()) {
                    return prepararSiguientePregunta(listaPreguntas.get(indicePregunta), contexto, feedback);
                } else {
                    return feedback + finalizarPartida(contexto, sesion, modo, indicePregunta, puntaje, insignias);
                }
            }
            case "terminar": {
                List<Pregunta> listaPreguntas = (List<Pregunta>) contexto.getAtributo("listaPreguntas");
                List<String> insignias = (List<String>) contexto.getAtributo("insignias");
                String modo = (String) contexto.getAtributo("modo");
                Integer indiceObj = (Integer) contexto.getAtributo("indicePregunta");
                Integer puntajeObj = (Integer) contexto.getAtributo("puntaje");

                if (listaPreguntas == null || insignias == null || modo == null
                        || indiceObj == null || puntajeObj == null) {
                    return "No hay juego activo.";
                }

                return finalizarPartida(contexto, sesion, modo, indiceObj, puntajeObj, insignias);
            }
            default:
                return "Acción no reconocida. Opciones: iniciar, responder, terminar";
        }
    }

    private String prepararSiguientePregunta(Pregunta pregunta, Contexto contexto, String prefijo) {
        List<String> opciones = new ArrayList<>();
        opciones.add(pregunta.getRespuestaCorrecta());
        for (String incorrecta : pregunta.getRespuestasIncorrectas()) {
            opciones.add(incorrecta);
        }
        Collections.shuffle(opciones);

        contexto.setAtributo("opciones", opciones);
        contexto.setAtributo("preguntaActual", pregunta);

        StringBuilder sb = new StringBuilder(prefijo);
        sb.append("[").append(pregunta.getCategoria()).append("] ")
                .append("Pregunta: ").append(pregunta.getEnunciado()).append("\n");
        for (int i = 0; i < opciones.size(); i++) {
            sb.append(i + 1).append(") ").append(opciones.get(i)).append("\n");
        }
        return sb.toString();
    }

    private String finalizarPartida(Contexto contexto, SesionUsuario sesion, String modo,
                                    int respondidas, int aciertos, List<String> insignias) {
        Partida partida = new Partida(
                sesion.getUserId(),
                sesion.getUsername(),
                modo,
                respondidas,
                aciertos,
                aciertos * 10,
                insignias);

        limpiarEstadoPartida(contexto);

        // Las partidas de INVITADO no se persisten ni acumulan historial/insignias personales
        if (sesion.esUsuarioRegistrado()) {
            historial.registrarPartida(partida);
            AppLogger.info("ControladorJuego.finalizar", sesion.getUsername(), contexto.getIpCliente(),
                    "Partida persistida (modo=" + modo + ", aciertos=" + aciertos + "/" + respondidas + ")");
            return "Juego terminado. " + partida.toString();
        }
        AppLogger.info("ControladorJuego.finalizar", sesion.getUsername(), contexto.getIpCliente(),
                "Partida de invitado finalizada sin persistencia (modo=" + modo + ", aciertos=" + aciertos + "/" + respondidas + ")");
        return "Juego terminado (modo invitado - partida no guardada). " + partida.toString();
    }

    private void limpiarEstadoPartida(Contexto contexto) {
        contexto.eliminarAtributo("modo");
        contexto.eliminarAtributo("listaPreguntas");
        contexto.eliminarAtributo("indicePregunta");
        contexto.eliminarAtributo("puntaje");
        contexto.eliminarAtributo("insignias");
        contexto.eliminarAtributo("preguntaActual");
        contexto.eliminarAtributo("opciones");
    }
}
