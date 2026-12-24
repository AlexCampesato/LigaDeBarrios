package Modelos;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

public final class SesionUsuario {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 24;

    private final Integer userId; // null para INVITADO
    private final String username;
    private final Rol rol;
    private final String token;
    private volatile Instant ultimaActividad;
    private volatile Integer barrioId;
    private volatile String barrioNombre;
    private volatile String barrioEscudo;
    private volatile String nombreVisible;
    private volatile String avatar = Usuario.AVATAR_DEFECTO;

    public SesionUsuario(Integer userId, String username, Rol rol, String token) {
        this(userId, username, rol, token, Instant.now());
    }

    public SesionUsuario(Integer userId, String username, Rol rol, String token, Instant inicio) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username de la sesion no puede estar vacio.");
        }
        if (rol == null) {
            throw new IllegalArgumentException("El rol de la sesion no puede ser null.");
        }
        if (rol == Rol.INVITADO && userId != null) {
            throw new IllegalArgumentException("Una sesion de INVITADO no debe tener userId.");
        }
        if (rol != Rol.INVITADO && userId == null) {
            throw new IllegalArgumentException("Una sesion registrada debe tener userId.");
        }
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalArgumentException("El token de sesion no puede estar vacio.");
        }

        this.userId = userId;
        this.username = username.trim();
        this.rol = rol;
        this.token = token;
        this.ultimaActividad = (inicio != null) ? inicio : Instant.now();
    }

    public static SesionUsuario paraUsuarioRegistrado(Usuario usuario) {
        return paraUsuarioRegistrado(usuario, Instant.now());
    }

    public static SesionUsuario paraUsuarioRegistrado(Usuario usuario, Instant ahora) {
        if (usuario == null) {
            throw new IllegalArgumentException("El usuario no puede ser null.");
        }
        SesionUsuario sesion = new SesionUsuario(
                usuario.getId(), usuario.getUsername(), usuario.getRol(), generarToken(), ahora);
        if (usuario.getBarrioId() != null) {
            sesion.barrioId = usuario.getBarrioId();
        }
        sesion.nombreVisible = usuario.getNombreVisible();
        sesion.avatar = usuario.getAvatar();
        return sesion;
    }

    public static SesionUsuario paraInvitado(String nombreVisible) {
        return paraInvitado(nombreVisible, Instant.now());
    }

    public static SesionUsuario paraInvitado(String nombreVisible, Instant ahora) {
        return new SesionUsuario(null, nombreVisible, Rol.INVITADO, generarToken(), ahora);
    }

    private static String generarToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public Integer getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public Rol getRol() {
        return rol;
    }

    public String getToken() {
        return token;
    }

    public Instant getUltimaActividad() {
        return ultimaActividad;
    }

    public void registrarActividad(Instant ahora) {
        if (ahora != null) {
            this.ultimaActividad = ahora;
        }
    }

    public boolean estaExpirada(Duration timeout, Instant ahora) {
        if (timeout == null || timeout.isZero() || timeout.isNegative() || ahora == null) {
            return false;
        }
        return Duration.between(this.ultimaActividad, ahora).compareTo(timeout) >= 0;
    }

    public boolean esInvitado() {
        return rol == Rol.INVITADO;
    }

    public boolean esAdmin() {
        return rol == Rol.ADMIN;
    }

    public boolean esUsuarioRegistrado() {
        return rol != Rol.INVITADO && userId != null;
    }

    public Integer getBarrioId() {
        return barrioId;
    }

    public String getBarrioNombre() {
        return barrioNombre;
    }

    public String getBarrioEscudo() {
        return barrioEscudo;
    }

    public boolean tieneBarrio() {
        return barrioId != null;
    }

    public void asignarBarrio(Barrio barrio) {
        if (barrio == null) {
            return;
        }
        this.barrioId = barrio.getId();
        this.barrioNombre = barrio.getNombre();
        this.barrioEscudo = barrio.getEscudoClave();
    }

    public String getNombreVisible() {
        return nombreVisible;
    }

    public String getNombreParaMostrar() {
        return (nombreVisible != null && !nombreVisible.isEmpty()) ? nombreVisible : username;
    }

    public String getAvatar() {
        return (avatar != null && !avatar.isEmpty()) ? avatar : Usuario.AVATAR_DEFECTO;
    }

    public void actualizarPerfil(String nuevoNombreVisible, String nuevoAvatar) {
        this.nombreVisible = Usuario.normalizarNombreVisible(nuevoNombreVisible);
        if (nuevoAvatar != null && !nuevoAvatar.trim().isEmpty()) {
            if (!Usuario.esAvatarValido(nuevoAvatar)) {
                throw new IllegalArgumentException("Avatar invalido: " + nuevoAvatar);
            }
            this.avatar = nuevoAvatar.trim().toLowerCase();
        }
    }
}
