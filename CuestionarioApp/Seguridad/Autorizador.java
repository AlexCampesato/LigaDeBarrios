package Seguridad;

import Modelos.Rol;
import Modelos.SesionUsuario;
import Sesiones.Contexto;
import validador.ValidadorException;

public final class Autorizador {

    public static final String CLAVE_SESION_USUARIO = "sesionUsuario";

    private Autorizador() {
    }

    public static SesionUsuario obtenerSesion(Contexto contexto) {
        if (contexto == null) {
            return null;
        }
        Object obj = contexto.getAtributo(CLAVE_SESION_USUARIO);
        return (obj instanceof SesionUsuario) ? (SesionUsuario) obj : null;
    }

    public static SesionUsuario requerirSesion(Contexto contexto) {
        SesionUsuario sesion = obtenerSesion(contexto);
        if (sesion == null) {
            throw new ValidadorException("Acceso denegado: debe iniciar sesion, registrarse o entrar como invitado.");
        }
        return sesion;
    }

    public static SesionUsuario requerirUsuarioRegistrado(Contexto contexto) {
        SesionUsuario sesion = requerirSesion(contexto);
        if (!sesion.esUsuarioRegistrado()) {
            throw new ValidadorException(
                    "Acceso denegado: esta funcion requiere una cuenta registrada (no disponible en modo invitado).");
        }
        return sesion;
    }

    public static SesionUsuario requerirAdmin(Contexto contexto) {
        SesionUsuario sesion = requerirSesion(contexto);
        if (sesion.getRol() != Rol.ADMIN) {
            throw new ValidadorException("Acceso denegado: esta accion requiere rol ADMIN.");
        }
        return sesion;
    }
}
