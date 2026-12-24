package Controladores;

import java.security.SecureRandom;
import java.util.regex.Pattern;

import Infraestructura.AppLogger;
import Modelos.Barrio;
import Modelos.Rol;
import Modelos.SesionUsuario;
import Modelos.Usuario;
import Parser.Mensaje;
import Repositorios.RepositorioBarrios;
import Repositorios.RepositorioUsuarios;
import Seguridad.Autorizador;
import Seguridad.ControladorIntentosLogin;
import Seguridad.PasswordHasher;
import Servicios.ServiceLocator;
import Sesiones.Contexto;
import validador.ValidadorException;
import validador.ValidadorString;

public class ControladorAuth extends Controlador {

    private static final Pattern PATRON_USERNAME = Pattern.compile("^[a-zA-Z0-9_.-]+$");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RepositorioUsuarios usuarios;
    private final RepositorioBarrios barrios;
    private final ControladorIntentosLogin intentosLogin;

    public ControladorAuth(ServiceLocator sl) {
        this(sl, resolverIntentosDesdeLocator(sl));
    }

    public ControladorAuth(ServiceLocator sl, ControladorIntentosLogin intentosLogin) {
        super(sl);
        this.usuarios = getServiceLocator().obtener("usuarios", RepositorioUsuarios.class);
        this.barrios = resolverBarriosDesdeLocator(sl);
        this.intentosLogin = (intentosLogin != null)
                ? intentosLogin
                : new ControladorIntentosLogin(5, 300, 300);
    }

    private static RepositorioBarrios resolverBarriosDesdeLocator(ServiceLocator sl) {
        try {
            return sl.obtener("barrios", RepositorioBarrios.class);
        } catch (IllegalArgumentException ignorada) {
            return null;
        }
    }

    private static ControladorIntentosLogin resolverIntentosDesdeLocator(ServiceLocator sl) {
        try {
            return sl.obtener("intentosLogin", ControladorIntentosLogin.class);
        } catch (IllegalArgumentException ignorada) {
            return new ControladorIntentosLogin(5, 300, 300);
        }
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        switch (mensaje.getAccion()) {
            case "registro":
                return registrar(mensaje, contexto);
            case "login":
                return login(mensaje, contexto);
            case "invitado":
            case "entrarcomoinvitado":
                return entrarComoInvitado(mensaje, contexto);
            case "logout":
                return logout(contexto);
            case "perfil":
                return perfil(contexto);
            case "editar_perfil":
            case "editarperfil":
                return editarPerfil(mensaje, contexto);
            default:
                return "Acción no reconocida. Opciones: registro, login, invitado, logout, perfil, editar_perfil";
        }
    }

    private String registrar(Mensaje mensaje, Contexto contexto) {
        String ip = contexto.getIpCliente();
        String username = validarUsername(mensaje.getParametro("username"));
        String password = validarPassword(mensaje.getParametro("password"));

        if (usuarios.existeUsername(username)) {
            AppLogger.warn("ControladorAuth.registro", username, ip, "Intento de registro con username ya existente");
            throw new ValidadorException("El nombre de usuario ya existe: " + username);
        }

        String hash = PasswordHasher.hash(password);
        // El registro publico siempre crea cuentas con rol JUGADOR (nunca ADMIN)
        Usuario creado = usuarios.crear(username, hash, Rol.JUGADOR);
        SesionUsuario sesion = SesionUsuario.paraUsuarioRegistrado(creado, Autorizador.ahora());
        guardarSesion(contexto, sesion);

        AppLogger.info("ControladorAuth.registro", creado.getUsername(), ip,
                "Cuenta registrada e inicio de sesion exitoso (rol=" + creado.getRol() + ")");
        return formatearAuthOk(sesion);
    }

    private String login(Mensaje mensaje, Contexto contexto) {
        String ip = contexto.getIpCliente();
        String username = ValidadorString.from(mensaje.getParametro("username"))
                .validarLongitud(3, 50)
                .obtenerValor();
        String password = mensaje.getParametro("password");
        if (password == null || password.isEmpty()) {
            throw new ValidadorException("La contraseña no puede estar vacia.");
        }

        try {
            intentosLogin.verificarNoBloqueado(username, ip);
        } catch (ValidadorException bloqueo) {
            AppLogger.warn("ControladorAuth.login", username, ip, "Login rechazado por bloqueo temporal activo");
            throw bloqueo;
        }

        Usuario usuario = usuarios.buscarPorUsername(username);
        if (usuario == null || !PasswordHasher.verificar(password, usuario.getPasswordHash())) {
            boolean recienBloqueado = intentosLogin.registrarFallo(username, ip);
            if (recienBloqueado) {
                AppLogger.warn("ControladorAuth.login", username, ip,
                        "Credenciales invalidas: limite excedido, bloqueo temporal activado");
            } else {
                AppLogger.warn("ControladorAuth.login", username, ip, "Credenciales invalidas");
            }
            throw new ValidadorException("Credenciales invalidas.");
        }

        intentosLogin.registrarExito(username, ip);
        SesionUsuario sesion = SesionUsuario.paraUsuarioRegistrado(usuario, Autorizador.ahora());
        hidratarBarrioEnSesion(usuario, sesion);
        guardarSesion(contexto, sesion);

        AppLogger.info("ControladorAuth.login", usuario.getUsername(), ip,
                "Login exitoso (rol=" + usuario.getRol() + ")");
        return formatearAuthOk(sesion);
    }

    private String entrarComoInvitado(Mensaje mensaje, Contexto contexto) {
        String ip = contexto.getIpCliente();
        String nombreParam = mensaje.getParametro("nombre");
        String nombreVisible;
        if (nombreParam == null || nombreParam.trim().isEmpty()) {
            nombreVisible = "Invitado-" + (1000 + RANDOM.nextInt(9000));
        } else {
            nombreVisible = ValidadorString.from(nombreParam)
                    .validarLongitud(2, 40)
                    .obtenerValor();
        }

        SesionUsuario sesion = SesionUsuario.paraInvitado(nombreVisible, Autorizador.ahora());
        guardarSesion(contexto, sesion);

        AppLogger.info("ControladorAuth.invitado", sesion.getUsername(), ip, "Ingreso en modo INVITADO");
        return formatearAuthOk(sesion);
    }

    private String logout(Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirSesion(contexto);
        String usuario = sesion.getUsername();
        String ip = contexto.getIpCliente();
        contexto.limpiarContexto();
        AppLogger.info("ControladorAuth.logout", usuario, ip, "Logout completado");
        return "LOGOUT_OK | Sesion de usuario cerrada.";
    }

    private String perfil(Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirSesion(contexto);
        String base = "PERFIL | usuario=" + sesion.getUsername()
                + " | rol=" + sesion.getRol().name()
                + " | registrado=" + sesion.esUsuarioRegistrado()
                + " | nombreVisible=" + sesion.getNombreParaMostrar()
                + " | avatar=" + sesion.getAvatar();
        if (sesion.tieneBarrio()) {
            return base
                    + " | barrioId=" + sesion.getBarrioId()
                    + " | barrio=" + sesion.getBarrioNombre()
                    + " | escudo=" + sesion.getBarrioEscudo();
        }
        return base;
    }

    private String editarPerfil(Mensaje mensaje, Contexto contexto) {
        SesionUsuario sesion = Autorizador.requerirUsuarioRegistrado(contexto);

        String rawNombre = mensaje.getParametro("nombre_visible");
        String rawAvatar = mensaje.getParametro("avatar");

        String nombreFinal;
        String avatarFinal;
        try {
            nombreFinal = (rawNombre == null)
                    ? sesion.getNombreVisible()
                    : Usuario.normalizarNombreVisible(rawNombre);

            if (rawAvatar == null || rawAvatar.trim().isEmpty()) {
                avatarFinal = sesion.getAvatar();
            } else {
                String limpioAvatar = rawAvatar.trim().toLowerCase();
                if (!Usuario.esAvatarValido(limpioAvatar)) {
                    throw new IllegalArgumentException(
                            "Avatar invalido. Opciones: " + String.join(", ", Usuario.AVATARES_PERMITIDOS));
                }
                avatarFinal = limpioAvatar;
            }
            usuarios.actualizarPerfil(sesion.getUserId(), nombreFinal, avatarFinal);
            sesion.actualizarPerfil(nombreFinal, avatarFinal);
        } catch (IllegalArgumentException e) {
            throw new ValidadorException(e.getMessage());
        }

        AppLogger.info("ControladorAuth.editar_perfil", sesion.getUsername(), contexto.getIpCliente(),
                "Perfil actualizado (avatar=" + sesion.getAvatar() + ")");
        return "PERFIL_OK | usuario=" + sesion.getUsername()
                + " | nombreVisible=" + sesion.getNombreParaMostrar()
                + " | avatar=" + sesion.getAvatar();
    }

    private void hidratarBarrioEnSesion(Usuario usuario, SesionUsuario sesion) {
        if (usuario == null || sesion == null || usuario.getBarrioId() == null || barrios == null) {
            return;
        }
        Barrio barrio = barrios.buscarPorId(usuario.getBarrioId());
        if (barrio != null) {
            sesion.asignarBarrio(barrio);
        }
    }

    private void guardarSesion(Contexto contexto, SesionUsuario sesion) {
        contexto.limpiarContexto();
        contexto.setAtributo(Autorizador.CLAVE_SESION_USUARIO, sesion);
        contexto.setNombreCliente(sesion.getUsername());
    }

    private String formatearAuthOk(SesionUsuario sesion) {
        String base = "AUTH_OK | usuario=" + sesion.getUsername()
                + " | rol=" + sesion.getRol().name()
                + " | token=" + sesion.getToken()
                + " | nombreVisible=" + sesion.getNombreParaMostrar()
                + " | avatar=" + sesion.getAvatar();
        if (sesion.tieneBarrio()) {
            return base
                    + " | barrioId=" + sesion.getBarrioId()
                    + " | barrio=" + sesion.getBarrioNombre()
                    + " | escudo=" + sesion.getBarrioEscudo();
        }
        return base;
    }

    private String validarUsername(String username) {
        return ValidadorString.from(username)
                .validarLongitud(3, 50)
                .validar(
                        u -> PATRON_USERNAME.matcher(u).matches(),
                        "El username solo puede contener letras, numeros, '_', '.' o '-' (sin espacios).")
                .obtenerValor();
    }

    private String validarPassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new ValidadorException("La contraseña no puede estar vacia.");
        }
        if (password.length() < 6) {
            throw new ValidadorException("La contraseña debe tener al menos 6 caracteres.");
        }
        if (password.length() > 100) {
            throw new ValidadorException("La contraseña no puede superar los 100 caracteres.");
        }
        return password;
    }
}
