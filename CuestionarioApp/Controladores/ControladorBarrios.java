package Controladores;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;

import Infraestructura.AppLogger;
import Modelos.Barrio;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioBarrios;
import Repositorios.RepositorioUsuarios;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;

public class ControladorBarrios extends Controlador {

    private static final Gson GSON = new Gson();

    private final RepositorioBarrios barrios;
    private final RepositorioUsuarios usuarios;

    public ControladorBarrios(ServiceLocator sl) {
        super(sl);
        this.barrios = getServiceLocator().obtener("barrios", RepositorioBarrios.class);
        this.usuarios = getServiceLocator().obtener("usuarios", RepositorioUsuarios.class);
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        switch (mensaje.getAccion()) {
            case "listar":
                return listar(mensaje, contexto);
            case "elegir":
                return elegir(mensaje, contexto);
            case "actual":
                return actual(contexto);
            default:
                return "Acción no reconocida. Opciones: listar, elegir, actual";
        }
    }

    private String listar(Mensaje mensaje, Contexto contexto) {
        Autorizador.requerirSesion(contexto);

        String consulta = mensaje.getParametro("q");
        if (consulta == null) {
            consulta = mensaje.getParametro("filtro");
        }

        List<Barrio> encontrados = (consulta == null || consulta.trim().isEmpty())
                ? barrios.listarTodos()
                : barrios.buscarPorNombre(consulta);

        List<BarrioDto> dtoList = new ArrayList<>(encontrados.size());
        for (Barrio b : encontrados) {
            dtoList.add(new BarrioDto(b.getId(), b.getNombre(), b.getZona(), b.getEscudoClave()));
        }
        return GSON.toJson(dtoList);
    }

    private String elegir(Mensaje mensaje, Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);

        if (sesion.tieneBarrio()) {
            throw new ValidadorException(
                    "Tu cuenta ya tiene un barrio asignado (" + sesion.getBarrioNombre() + ") y no se puede cambiar.");
        }

        String rawId = mensaje.getParametro("barrio_id");
        if (rawId == null || rawId.trim().isEmpty()) {
            throw new ValidadorException("Debes seleccionar un barrio valido.");
        }

        int barrioId;
        try {
            barrioId = Integer.parseInt(rawId.trim());
        } catch (NumberFormatException e) {
            throw new ValidadorException("El identificador de barrio debe ser numerico.");
        }
        if (barrioId <= 0) {
            throw new ValidadorException("El identificador de barrio debe ser positivo.");
        }

        Barrio barrio = barrios.buscarPorId(barrioId);
        if (barrio == null) {
            throw new ValidadorException("No se encontro el barrio seleccionado.");
        }

        try {
            usuarios.asignarBarrio(sesion.getUserId(), barrio.getId());
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new ValidadorException(e.getMessage());
        }

        sesion.asignarBarrio(barrio);
        AppLogger.info("ControladorBarrios.elegir", sesion.getUsername(), contexto.getIpCliente(),
                "Barrio asignado: " + barrio.getNombre() + " (id=" + barrio.getId() + ")");

        return "BARRIO_OK | barrioId=" + barrio.getId()
                + " | barrio=" + barrio.getNombre()
                + " | zona=" + barrio.getZona()
                + " | escudo=" + barrio.getEscudoClave();
    }

    private String actual(Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirSesion(contexto);
        if (!sesion.tieneBarrio()) {
            return "BARRIO_ACTUAL | sin_barrio=true";
        }
        return "BARRIO_ACTUAL | barrioId=" + sesion.getBarrioId()
                + " | barrio=" + sesion.getBarrioNombre()
                + " | escudo=" + sesion.getBarrioEscudo();
    }

    private static final class BarrioDto {
        final int id;
        final String nombre;
        final String zona;
        final String escudo;

        BarrioDto(int id, String nombre, String zona, String escudo) {
            this.id = id;
            this.nombre = nombre;
            this.zona = zona;
            this.escudo = escudo;
        }
    }
}
