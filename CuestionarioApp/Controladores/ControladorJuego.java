package Controladores;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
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
import Modelos.VistaPregunta;
import Modelos.VistaPregunta.ResultadoPregunta;
import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Repositorios.RepositorioProgresoCategorias;
import Repositorios.RepositorioVistasPreguntas;
import Seguridad.Autorizador;
import Servicios.SelectorPreguntas;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorInt;

public class ControladorJuego extends Controlador {

    private static final Gson GSON = new Gson();
    private static final String CLAVE_ULTIMO_RESULTADO = "ultimaPartidaConfirmada";
    private static final String CLAVE_VISTAS_INVITADO = "vistasInvitado";
    private static final int MAX_VISTAS_INVITADO = 50;

    private final RepositorioPreguntas contenedor;
    private final RepositorioHistorial historial;
    private final RepositorioProgresoCategorias progresoCategorias;
    private final RepositorioVistasPreguntas vistasPreguntas;

    public ControladorJuego(ServiceLocator sl) {
        super(sl);
        this.contenedor = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
        this.historial = getServiceLocator().obtener("historial", RepositorioHistorial.class);
        this.progresoCategorias = resolverProgresoDesdeLocator(sl);
        this.vistasPreguntas = resolverVistasDesdeLocator(sl);
    }

    private static RepositorioProgresoCategorias resolverProgresoDesdeLocator(ServiceLocator sl) {
        try {
            return sl.obtener("progresoCategorias", RepositorioProgresoCategorias.class);
        } catch (IllegalArgumentException ignorada) {
            return null;
        }
    }

    private static RepositorioVistasPreguntas resolverVistasDesdeLocator(ServiceLocator sl) {
        try {
            return sl.obtener("vistasPreguntas", RepositorioVistasPreguntas.class);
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
                int nivelJugador = 0;
                int dificultadObjetivo = Pregunta.DIFICULTAD_DEFECTO;

                if ("categoria".equals(modo)) {
                    String paramCat = mensajee.getParametro("categoria");
                    if (!Pregunta.esCategoriaValida(paramCat)) {
                        throw new ValidadorException("Categoria invalida. Opciones: " + Pregunta.getCategorias());
                    }
                    categoriaElegida = paramCat.trim().toLowerCase(Locale.ROOT);
                    if (sesion.esUsuarioRegistrado() && progresoCategorias != null) {
                        ProgresoCategoria prog = progresoCategorias.obtenerProgreso(sesion.getUserId(), categoriaElegida);
                        nivelJugador = prog.getNivelActual();
                        dificultadObjetivo = prog.getDificultadActual();
                    }
                    Map<Integer, VistaPregunta> vistas = obtenerVistasActuales(sesion, contexto, categoriaElegida);
                    List<Pregunta> poolCategoria = contenedor.listarPorCategoria(categoriaElegida);
                    seleccion = SelectorPreguntas.seleccionarParaCategoria(poolCategoria, nivelJugador, vistas);
                } else if ("examen".equals(modo)) {
                    Map<Integer, VistaPregunta> vistas = obtenerVistasActuales(sesion, contexto, null);
                    seleccion = SelectorPreguntas.seleccionarParaExamen(contenedor.listarPreguntas(), vistas, 5);
                } else {
                    Map<Integer, VistaPregunta> vistas = obtenerVistasActuales(sesion, contexto, null);
                    seleccion = SelectorPreguntas.seleccionarParaClasico(contenedor.listarPreguntas(), vistas);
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
                contexto.setAtributo("resultadosPreguntas", new ArrayList<ResultadoPregunta>());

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

                List<ResultadoPregunta> resultadosPreguntas =
                        (List<ResultadoPregunta>) contexto.getAtributo("resultadosPreguntas");
                if (resultadosPreguntas != null) {
                    resultadosPreguntas.add(new ResultadoPregunta(preguntaActual.getId(), esCorrecta));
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
        List<ResultadoPregunta> resultadosPreguntas =
                (List<ResultadoPregunta>) contexto.getAtributo("resultadosPreguntas");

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

            // Registro en lote (1 sola transaccion y conexion del pool) del historial antirrepeticion
            if (vistasPreguntas != null && resultadosPreguntas != null && !resultadosPreguntas.isEmpty()) {
                vistasPreguntas.registrarVistasLote(sesion.getUserId(), resultadosPreguntas, partida.getJugadaEn());
            }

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
            // Para INVITADO, guardar solo en memoria de sesion (ultimos 50 IDs) sin tocar SQL Server
            if (resultadosPreguntas != null && !resultadosPreguntas.isEmpty()) {
                registrarVistasInvitadoEnSesion(contexto, resultadosPreguntas, partida.getJugadaEn());
            }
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
    private Map<Integer, VistaPregunta> obtenerVistasActuales(SesionUsuario sesion, Contexto contexto,
                                                              String categoriaOpcional) {
        if (sesion.esUsuarioRegistrado()) {
            return (vistasPreguntas != null)
                    ? vistasPreguntas.obtenerVistasUsuario(sesion.getUserId(), categoriaOpcional)
                    : Map.of();
        }
        Object obj = contexto.getAtributo(CLAVE_VISTAS_INVITADO);
        if (obj instanceof Map<?, ?>) {
            return (Map<Integer, VistaPregunta>) obj;
        }
        return Map.of();
    }

    @SuppressWarnings("unchecked")
    private void registrarVistasInvitadoEnSesion(Contexto contexto, List<ResultadoPregunta> resultados, Instant momento) {
        LinkedHashMap<Integer, VistaPregunta> mapa;
        Object existente = contexto.getAtributo(CLAVE_VISTAS_INVITADO);
        if (existente instanceof LinkedHashMap<?, ?>) {
            mapa = (LinkedHashMap<Integer, VistaPregunta>) existente;
        } else {
            mapa = new LinkedHashMap<>();
        }
        for (ResultadoPregunta r : resultados) {
            VistaPregunta previa = mapa.remove(r.getPreguntaId());
            VistaPregunta nueva = (previa == null)
                    ? new VistaPregunta(r.getPreguntaId(), 1, !r.isAcertada(), momento)
                    : previa.conNuevaVista(r.isAcertada(), momento);
            mapa.put(r.getPreguntaId(), nueva);
        }
        while (mapa.size() > MAX_VISTAS_INVITADO) {
            Iterator<Integer> it = mapa.keySet().iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            } else {
                break;
            }
        }
        contexto.setAtributo(CLAVE_VISTAS_INVITADO, mapa);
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
        contexto.eliminarAtributo("resultadosPreguntas");
        contexto.eliminarAtributo("preguntaActual");
        contexto.eliminarAtributo("opciones");
    }
}
