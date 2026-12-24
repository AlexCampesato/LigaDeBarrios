package Controladores;

import java.util.List;

import com.google.gson.Gson;

import Modelos.DatosCopa.DetalleBarrio;
import Modelos.DatosCopa.PosicionBarrio;
import Modelos.DatosCopa.PosicionJugador;
import Modelos.DatosCopa.ResumenCopa;
import Modelos.DatosCopa.ResumenInicioCopa;
import Modelos.DatosCopa.ResumenJugadoresCopa;
import Modelos.DatosCopa.ResumenSemanaJugador;
import Modelos.SesionUsuario;
import Parser.Mensaje;
import Repositorios.RepositorioCopa;
import Seguridad.Autorizador;
import Servicios.ServiceLocator;
import Servicios.VentanaCopa;
import Sesiones.Contexto;
import validador.ValidadorException;

public class ControladorCopa extends Controlador {

    private static final Gson GSON = new Gson();
    private static final String REGLA_CALCULO =
            "Cada partido registrado suma puntos personales (10 pts por acierto) al total semanal de tu barrio. "
            + "La Copa corre de lunes 00:00 a domingo 23:59 (hora Argentina).";

    private final RepositorioCopa copa;

    public ControladorCopa(ServiceLocator sl) {
        super(sl);
        this.copa = getServiceLocator().obtener("copa", RepositorioCopa.class);
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        switch (mensaje.getAccion()) {
            case "barrios":
                return rankingBarrios(mensaje, contexto);
            case "jugadores":
                return rankingJugadores(mensaje, contexto);
            case "mi_barrio":
                return miBarrio(mensaje, contexto);
            case "mi_semana":
                return miSemana(contexto);
            default:
                return "Acción no reconocida. Opciones: barrios, jugadores, mi_barrio, mi_semana";
        }
    }

    private String rankingBarrios(Mensaje mensaje, Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
        VentanaCopa ventana = resolverVentana(mensaje);

        List<PosicionBarrio> tabla = copa.rankingBarrios(ventana.getInicioUtc(), ventana.getFinUtc());
        Integer miBarrioId = sesion.getBarrioId();
        Integer miPos = null;
        if (miBarrioId != null) {
            for (PosicionBarrio pb : tabla) {
                if (pb.getBarrioId() == miBarrioId) {
                    miPos = pb.getPosicion();
                    break;
                }
            }
        }

        ResumenCopa resumen = new ResumenCopa(
                ventana.getPeriodo(),
                ventana.getEstado(),
                ventana.getEtiquetaSemana(),
                ventana.getCuentaRegresiva(),
                REGLA_CALCULO,
                miBarrioId,
                miPos,
                tabla);
        return GSON.toJson(resumen);
    }

    private String rankingJugadores(Mensaje mensaje, Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
        VentanaCopa ventana = resolverVentana(mensaje);
        int limite = parsearLimite(mensaje.getParametro("limite"), 15, 50);

        List<PosicionJugador> top = copa.rankingJugadores(ventana.getInicioUtc(), ventana.getFinUtc(), limite);
        PosicionJugador miPos = copa.posicionJugador(sesion.getUsername(), ventana.getInicioUtc(), ventana.getFinUtc());

        ResumenJugadoresCopa resumen = new ResumenJugadoresCopa(
                ventana.getPeriodo(),
                ventana.getEstado(),
                ventana.getEtiquetaSemana(),
                ventana.getCuentaRegresiva(),
                top,
                miPos);
        return GSON.toJson(resumen);
    }

    private String miBarrio(Mensaje mensaje, Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
        if (!sesion.tieneBarrio()) {
            throw new ValidadorException("Todavia no elegiste un barrio para tu cuenta.");
        }

        VentanaCopa ventana = resolverVentana(mensaje);
        int barrioId = sesion.getBarrioId();

        List<PosicionBarrio> tabla = copa.rankingBarrios(ventana.getInicioUtc(), ventana.getFinUtc());
        PosicionBarrio actual = null;
        int idxActual = -1;
        for (int i = 0; i < tabla.size(); i++) {
            if (tabla.get(i).getBarrioId() == barrioId) {
                actual = tabla.get(i);
                idxActual = i;
                break;
            }
        }
        if (actual == null) {
            throw new ValidadorException("No se encontro el barrio asignado en la tabla de la Copa.");
        }

        Integer diferenciaArriba = null;
        String barrioArriba = null;
        if (idxActual > 0) {
            PosicionBarrio arriba = tabla.get(idxActual - 1);
            diferenciaArriba = Math.max(0, arriba.getPuntos() - actual.getPuntos());
            barrioArriba = arriba.getNombre();
        }

        Integer ventajaAbajo = null;
        String barrioAbajo = null;
        if (idxActual >= 0 && idxActual + 1 < tabla.size()) {
            PosicionBarrio abajo = tabla.get(idxActual + 1);
            ventajaAbajo = Math.max(0, actual.getPuntos() - abajo.getPuntos());
            barrioAbajo = abajo.getNombre();
        }

        ResumenSemanaJugador miResumen = copa.resumenSemanaJugador(
                sesion.getUsername(), ventana.getInicioUtc(), ventana.getFinUtc());
        int miAporte = miResumen.getPuntosSemana();
        int pctAporte = (actual.getPuntos() > 0)
                ? Math.min(100, Math.round((miAporte * 100.0f) / actual.getPuntos()))
                : 0;

        List<PosicionJugador> topBarrio = copa.jugadoresDeBarrio(
                barrioId, ventana.getInicioUtc(), ventana.getFinUtc(), 10);

        DetalleBarrio detalle = new DetalleBarrio(
                ventana.getPeriodo(),
                ventana.getEstado(),
                ventana.getEtiquetaSemana(),
                ventana.getCuentaRegresiva(),
                actual.getBarrioId(),
                actual.getNombre(),
                actual.getZona(),
                actual.getEscudo(),
                actual.getPosicion(),
                tabla.size(),
                actual.getPuntos(),
                actual.getParticipantes(),
                actual.getPartidas(),
                diferenciaArriba,
                barrioArriba,
                ventajaAbajo,
                barrioAbajo,
                miAporte,
                pctAporte,
                topBarrio);
        return GSON.toJson(detalle);
    }

    private String miSemana(Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);
        VentanaCopa ventana = VentanaCopa.actual(Autorizador.ahora());

        ResumenSemanaJugador semana = copa.resumenSemanaJugador(
                sesion.getUsername(), ventana.getInicioUtc(), ventana.getFinUtc());

        Integer miBarrioPos = null;
        int miBarrioPts = 0;
        if (sesion.tieneBarrio()) {
            List<PosicionBarrio> tabla = copa.rankingBarrios(ventana.getInicioUtc(), ventana.getFinUtc());
            for (PosicionBarrio pb : tabla) {
                if (pb.getBarrioId() == sesion.getBarrioId()) {
                    miBarrioPos = pb.getPosicion();
                    miBarrioPts = pb.getPuntos();
                    break;
                }
            }
        }

        ResumenInicioCopa resumen = new ResumenInicioCopa(
                ventana.getEtiquetaSemana(),
                ventana.getCuentaRegresiva(),
                semana.getPuntosSemana(),
                semana.getPartidasSemana(),
                semana.getAciertosSemana(),
                sesion.getBarrioNombre(),
                sesion.getBarrioEscudo(),
                miBarrioPos,
                miBarrioPts);
        return GSON.toJson(resumen);
    }

    private VentanaCopa resolverVentana(Mensaje mensaje) {
        String periodo = mensaje.getParametro("periodo");
        if (periodo != null && !periodo.trim().isEmpty()) {
            String limpio = periodo.trim().toLowerCase();
            if (!"actual".equals(limpio) && !"anterior".equals(limpio)) {
                throw new ValidadorException("Periodo invalido. Opciones: actual, anterior");
            }
        }
        return VentanaCopa.paraPeriodo(periodo, Autorizador.ahora());
    }

    private int parsearLimite(String raw, int defecto, int maximo) {
        if (raw == null || raw.trim().isEmpty()) {
            return defecto;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < 1 || val > maximo) {
                throw new ValidadorException("El limite debe estar entre 1 y " + maximo + ".");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new ValidadorException("El limite debe ser numerico.");
        }
    }
}
