package Controladores;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;

import Modelos.Pregunta;
import Modelos.ProgresoCategoria;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Repositorios.RepositorioProgresoCategorias;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;

// Reportes del cuestionario: insignias, progreso por categorias, partidas jugadas y rankings
public class ControladorReportes extends Controlador {

    private static final Gson GSON = new Gson();

    private final RepositorioHistorial historial;
    private final RepositorioPreguntas preguntas;
    private final RepositorioProgresoCategorias progresoCategorias;

    public ControladorReportes(ServiceLocator sl) {
        super(sl);
        this.historial = getServiceLocator().obtener("historial", RepositorioHistorial.class);
        this.preguntas = getServiceLocator().obtener("preguntas", RepositorioPreguntas.class);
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
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        switch (mensaje.getAccion()) {
            case "insignias": {
                SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
                return historial.cantidadInsigniasDeJugador(sesion.getUsername());
            }
            case "progreso":
            case "progreso_categorias": {
                SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
                List<ProgresoCategoria> lista;
                if (progresoCategorias != null) {
                    lista = progresoCategorias.listarProgresoUsuario(sesion.getUserId());
                } else {
                    lista = new ArrayList<>();
                    for (String cat : Pregunta.getCategorias()) {
                        lista.add(new ProgresoCategoria(cat, 0));
                    }
                }
                return GSON.toJson(lista);
            }
            case "partidas": {
                SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
                String jugador = sesion.getUsername();
                return jugador + ", jugaste " + historial.cantPartidasDe(jugador) + " partidas.";
            }
            case "ranking": {
                Autorizador.requerirUsuarioRegistrado(contexto);
                return historial.rankingJugadores(5);
            }
            case "preguntas": {
                Autorizador.requerirAdmin(contexto);
                return preguntas.rankingCincoMejores();
            }
            case "peores": {
                Autorizador.requerirAdmin(contexto);
                return preguntas.rankingCincoPeores();
            }
            default:
                return "Acción no reconocida. Acciones válidas: insignias, progreso, partidas, ranking, preguntas, peores";
        }
    }
}
