package Controladores;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.Gson;

import Infraestructura.AppLogger;
import Modelos.Partida;
import Modelos.Pregunta;
import Modelos.ProgresoCategoria;
import Modelos.ProgresoCategoria.ResultadoActualizacion;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Repositorios.RepositorioProgresoCategorias;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorInt;

public class ControladorJuego extends Controlador {

    private static final Gson GSON = new Gson();
    private static final String CLAVE_ULTIMO_RESULTADO = "ultimaPartidaConfirmada";

    private final RepositorioPreguntas contenedor;
    private final RepositorioHistorial historial;
    private final RepositorioProgresoCategorias progresoCategorias;

    public ControladorJuego(ServiceLocator sl) {
        super(sl);
        this.contenedor = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
        this.historial = getServiceLocator().obtener("historial", RepositorioHistorial.class);
        this.progresoCategorias = resolverProgresoDesdeLocator(sl);
    }

    private static RepositorioProgresoCategorias resolverProgresoDesdeLocator(ServiceLocator sl) {
        try {
            return sl.obtener("progresoCategorias", RepositorioProgresoCategorias.class);
        } catch (IllegalArgumentException ignorada) {
            return null;
        }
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
                    if (!"examen".equals(limpio) && !"clasico".equals(limpio) && !"categoria".equals(limpio)) {
                        throw new ValidadorException("Modo invalido. Opciones validas: clasico, examen, categoria");
                    }
                    modo = limpio;
                }

                List<Pregunta> seleccion;
                String categoriaElegida = null;
                int dificultadObjetivo = Pregunta.DIFICULTAD_DEFECTO;

                if ("categoria".equals(modo)) {
                    String paramCat = mensajee.getParametro("categoria");
                    if (!Pregunta.esCategoriaValida(paramCat)) {
                        throw new ValidadorException("Categoria invalida. Opciones: " + Pregunta.getCategorias());
                    }
                    categoriaElegida = paramCat.trim().toLowerCase(Locale.ROOT);
                    if (sesion.esUsuarioRegistrado() && progresoCategorias != null) {
                        ProgresoCategoria prog = progresoCategorias.obtenerProgreso(sesion.getUserId(), categoriaElegida);
                        dificultadObjetivo = prog.getDificultadActual();
                    } else {
                        dificultadObjetivo = Pregunta.DIFICULTAD_DEFECTO;
                    }
                    seleccion = contenedor.obtenerPorCategoriaYDificultad(categoriaElegida, dificultadObjetivo, 5);
                } else if ("examen".equals(modo)) {
                    seleccion = contenedor.obtenerAlAzar(5);
                } else {
                    seleccion = contenedor.obtenerUnaPorCategoria();
                }

                if (seleccion.isEmpty()) {
                    return "No hay preguntas disponibles para jugar.";
                }

                contexto.setAtributo("modo", modo);
                contexto.setAtributo("categoriaJuego", categoriaElegida);
                contexto.setAtributo("dificultadJuego", dificultadObjetivo);
                contexto.setAtributo("listaPreguntas", seleccion);
                contexto.setAtributo("indicePregunta", 0);
                contexto.setAtributo("puntaje", 0);
                contexto.setAtributo("insignias", new ArrayList<String>());
                contexto.setAtributo("aciertosPorCategoria", new LinkedHashMap<String, Integer>());

                String avisoInvitado = sesion.esInvitado() ? " [Modo invitado: no guarda historial]" : "";
                String detalleModo = "categoria".equals(modo)
                        ? "modo categoria (" + ProgresoCategoria.nombreLegible(categoriaElegida) + ", dif " + dificultadObjetivo + ")"
                        : "modo " + modo;
                AppLogger.info("ControladorJuego.iniciar", sesion.getUsername(), contexto.getIpCliente(),
                        "Partida iniciada (modo=" + modo
                                + (categoriaElegida != null ? ", categoria=" + categoriaElegida + ", dif=" + dificultadObjetivo : "")
                                + ", rol=" + sesion.getRol() + ", preguntas=" + seleccion.size() + ")");
                return prepararSiguientePregunta(seleccion.get(0), contexto,
                        "Partida iniciada (" + detalleModo + ")." + avisoInvitado + "\n");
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
                    Map<String, Integer> aciertosCat = (Map<String, Integer>) contexto.getAtributo("aciertosPorCategoria");
                    if (aciertosCat != null) {
                        aciertosCat.merge(preguntaActual.getCategoria(), 1, Integer::sum);
                    }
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
            case "ultimo_resultado":
            case "estado": {
                return consultarUltimoResultado(contexto);
            }
            default:
                return "Acción no reconocida. Opciones: iniciar, responder, terminar, ultimo_resultado";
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

    @SuppressWarnings("unchecked")
    private String finalizarPartida(Contexto contexto, SesionUsuario sesion, String modo,
                                    int respondidas, int aciertos, List<String> insignias) {
        Map<String, Integer> aciertosPorCategoria = (Map<String, Integer>) contexto.getAtributo("aciertosPorCategoria");

        Partida partida = new Partida(
                sesion.getUserId(),
                sesion.getUsername(),
                modo,
                respondidas,
                aciertos,
                aciertos * 10,
                insignias,
                Autorizador.ahora());

        limpiarEstadoPartida(contexto);

        // Las partidas de INVITADO no se persisten ni acumulan historial/progreso/insignias personales
        String textoResultado;
        if (sesion.esUsuarioRegistrado()) {
            historial.registrarPartida(partida);

            List<String> subidasNivel = new ArrayList<>();
            if (progresoCategorias != null && aciertosPorCategoria != null) {
                for (Map.Entry<String, Integer> entry : aciertosPorCategoria.entrySet()) {
                    if (entry.getValue() != null && entry.getValue() > 0) {
                        ResultadoActualizacion upd = progresoCategorias.sumarAciertos(
                                sesion.getUserId(), entry.getKey(), entry.getValue());
                        if (upd.isSubioNivel() && upd.getNuevaInsignia() != null) {
                            subidasNivel.add(upd.getNuevaInsignia());
                        }
                    }
                }
            }

            AppLogger.info("ControladorJuego.finalizar", sesion.getUsername(), contexto.getIpCliente(),
                    "Partida persistida (modo=" + modo + ", aciertos=" + aciertos + "/" + respondidas
                            + (subidasNivel.isEmpty() ? "" : ", subidasNivel=" + subidasNivel) + ")");

            String sufijoNivel = subidasNivel.isEmpty()
                    ? ""
                    : " | subidaNivel=" + String.join(", ", subidasNivel);
            textoResultado = "Juego terminado. " + partida.toString() + sufijoNivel;
        } else {
            AppLogger.info("ControladorJuego.finalizar", sesion.getUsername(), contexto.getIpCliente(),
                    "Partida de invitado finalizada sin persistencia (modo=" + modo + ", aciertos=" + aciertos + "/" + respondidas + ")");
            textoResultado = "Juego terminado (modo invitado - partida no guardada). " + partida.toString();
        }

        contexto.setAtributo(CLAVE_ULTIMO_RESULTADO, new EstadoResultadoDto(
                true, false, sesion.esInvitado(), modo, respondidas, respondidas,
                textoResultado, partida.getJugadaEn().toString()));
        return textoResultado;
    }

    @SuppressWarnings("unchecked")
    private String consultarUltimoResultado(Contexto contexto) {
        Object pregActual = contexto.getAtributo("preguntaActual");
        List<Pregunta> lista = (List<Pregunta>) contexto.getAtributo("listaPreguntas");
        Integer indice = (Integer) contexto.getAtributo("indicePregunta");
        String modo = (String) contexto.getAtributo("modo");

        if (pregActual != null && lista != null && indice != null) {
            return GSON.toJson(new EstadoResultadoDto(
                    false, true, false, modo, indice, lista.size(), null, null));
        }

        Object ultimo = contexto.getAtributo(CLAVE_ULTIMO_RESULTADO);
        if (ultimo instanceof EstadoResultadoDto) {
            return GSON.toJson(ultimo);
        }

        return GSON.toJson(new EstadoResultadoDto(
                false, false, false, null, 0, 0, null, null));
    }

    private static final class EstadoResultadoDto {
        final boolean confirmada;
        final boolean enCurso;
        final boolean esInvitado;
        final String modo;
        final int respondidas;
        final int total;
        final String textoFin;
        final String confirmadaEn;

        EstadoResultadoDto(boolean confirmada, boolean enCurso, boolean esInvitado, String modo,
                           int respondidas, int total, String textoFin, String confirmadaEn) {
            this.confirmada = confirmada;
            this.enCurso = enCurso;
            this.esInvitado = esInvitado;
            this.modo = modo;
            this.respondidas = respondidas;
            this.total = total;
            this.textoFin = textoFin;
            this.confirmadaEn = confirmadaEn;
        }
    }

    private void limpiarEstadoPartida(Contexto contexto) {
        contexto.eliminarAtributo("modo");
        contexto.eliminarAtributo("categoriaJuego");
        contexto.eliminarAtributo("dificultadJuego");
        contexto.eliminarAtributo("listaPreguntas");
        contexto.eliminarAtributo("indicePregunta");
        contexto.eliminarAtributo("puntaje");
        contexto.eliminarAtributo("insignias");
        contexto.eliminarAtributo("aciertosPorCategoria");
        contexto.eliminarAtributo("preguntaActual");
        contexto.eliminarAtributo("opciones");
    }
}
