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
        return new SesionUsuario(usuario.getId(), usuario.getUsername(), usuario.getRol(), generarToken(), ahora);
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
}
