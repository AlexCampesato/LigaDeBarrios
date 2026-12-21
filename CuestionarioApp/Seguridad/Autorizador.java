package Seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import Infraestructura.AppLogger;
import Modelos.Rol;
import Modelos.SesionUsuario;
import Sesiones.Contexto;
import validador.ValidadorException;

public final class Autorizador {

    public static final String CLAVE_SESION_USUARIO = "sesionUsuario";

    private static volatile Duration timeoutSesion = Duration.ofMinutes(30);
    private static volatile Clock clock = Clock.systemUTC();

    private Autorizador() {
    }

    public static void configurarTimeoutSesion(Duration nuevoTimeout) {
        if (nuevoTimeout == null || nuevoTimeout.isZero() || nuevoTimeout.isNegative()) {
            throw new IllegalArgumentException("El timeout de sesion debe ser positivo.");
        }
        timeoutSesion = nuevoTimeout;
    }

    public static void configurarClock(Clock nuevoClock) {
        if (nuevoClock == null) {
            throw new IllegalArgumentException("El Clock no puede ser null.");
        }
        clock = nuevoClock;
    }

    public static void restaurarPorDefecto() {
        timeoutSesion = Duration.ofMinutes(30);
        clock = Clock.systemUTC();
    }

    public static Instant ahora() {
        return clock.instant();
    }

    public static SesionUsuario obtenerSesion(Contexto contexto) {
        if (contexto == null) {
            return null;
        }
        Object obj = contexto.getAtributo(CLAVE_SESION_USUARIO);
        return (obj instanceof SesionUsuario) ? (SesionUsuario) obj : null;
    }

    public static SesionUsuario requerirSesion(Contexto contexto) {
        String ip = (contexto != null) ? contexto.getIpCliente() : "desconocida";
        SesionUsuario sesion = obtenerSesion(contexto);
        if (sesion == null) {
            AppLogger.warn("Autorizador.requerirSesion", "-", ip, "Intento de acceso sin sesion activa");
            throw new ValidadorException("Acceso denegado: debe iniciar sesion, registrarse o entrar como invitado.");
        }

        Instant instanteActual = clock.instant();
        if (sesion.estaExpirada(timeoutSesion, instanteActual)) {
            String usuarioExpirado = sesion.getUsername();
            contexto.limpiarContexto();
            AppLogger.warn("Autorizador.requerirSesion", usuarioExpirado, ip,
                    "Sesion expirada por inactividad (timeout=" + timeoutSesion.toMinutes() + " min)");
            throw new ValidadorException("La sesion expiro por inactividad. Vuelva a iniciar sesion.");
        }

        sesion.registrarActividad(instanteActual);
        return sesion;
    }

    public static SesionUsuario requerirUsuarioRegistrado(Contexto contexto) {
        SesionUsuario sesion = requerirSesion(contexto);
        if (!sesion.esUsuarioRegistrado()) {
            AppLogger.warn("Autorizador.requerirUsuarioRegistrado", sesion.getUsername(),
                    contexto.getIpCliente(), "Invitado intento acceder a recurso de usuario registrado");
            throw new ValidadorException(
                    "Acceso denegado: esta funcion requiere una cuenta registrada (no disponible en modo invitado).");
        }
        return sesion;
    }

    public static SesionUsuario requerirAdmin(Contexto contexto) {
        SesionUsuario sesion = requerirSesion(contexto);
        if (sesion.getRol() != Rol.ADMIN) {
            AppLogger.warn("Autorizador.requerirAdmin", sesion.getUsername(),
                    contexto.getIpCliente(), "Usuario con rol " + sesion.getRol() + " intento ejecutar accion ADMIN");
            throw new ValidadorException("Acceso denegado: esta accion requiere rol ADMIN.");
        }
        return sesion;
    }
}
