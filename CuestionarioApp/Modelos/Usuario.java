package Modelos;

import java.util.List;
import java.util.Locale;

public final class Usuario {

    public static final String AVATAR_DEFECTO = "clasico";
    public static final List<String> AVATARES_PERMITIDOS = List.of(
            "clasico", "mate", "pelota", "musica", "lectura", "estrella");

    private final int id;
    private final String username;
    private final String passwordHash;
    private final Rol rol;
    private final Integer barrioId; // null hasta que el usuario elija su barrio
    private final String nombreVisible; // opcional; si es null se muestra username
    private final String avatar;

    public Usuario(int id, String username, String passwordHash, Rol rol) {
        this(id, username, passwordHash, rol, null, null, AVATAR_DEFECTO);
    }

    public Usuario(int id, String username, String passwordHash, Rol rol, Integer barrioId) {
        this(id, username, passwordHash, rol, barrioId, null, AVATAR_DEFECTO);
    }

    public Usuario(int id, String username, String passwordHash, Rol rol, Integer barrioId,
                   String nombreVisible, String avatar) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username no puede estar vacio.");
        }
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("El hash de password no puede estar vacio.");
        }
        if (rol == null || !rol.esPersistible()) {
            throw new IllegalArgumentException("El rol de un usuario registrado debe ser ADMIN o JUGADOR.");
        }
        if (barrioId != null && barrioId < 1) {
            throw new IllegalArgumentException("El barrioId debe ser positivo.");
        }

        String nv = normalizarNombreVisible(nombreVisible);
        String av = (avatar == null || avatar.trim().isEmpty())
                ? AVATAR_DEFECTO
                : avatar.trim().toLowerCase(Locale.ROOT);
        if (!esAvatarValido(av)) {
            throw new IllegalArgumentException("Avatar invalido: " + avatar);
        }

        this.id = id;
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.barrioId = barrioId;
        this.nombreVisible = nv;
        this.avatar = av;
    }

    public static boolean esAvatarValido(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return false;
        }
        return AVATARES_PERMITIDOS.contains(clave.trim().toLowerCase(Locale.ROOT));
    }

    public static String normalizarNombreVisible(String nombreVisible) {
        if (nombreVisible == null || nombreVisible.trim().isEmpty()) {
            return null;
        }
        String limpio = nombreVisible.trim();
        if (limpio.length() < 2 || limpio.length() > 40) {
            throw new IllegalArgumentException("El nombre visible debe tener entre 2 y 40 caracteres.");
        }
        if (limpio.indexOf('|') >= 0 || limpio.indexOf('\n') >= 0 || limpio.indexOf('\r') >= 0) {
            throw new IllegalArgumentException("El nombre visible contiene caracteres no permitidos.");
        }
        return limpio;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Rol getRol() {
        return rol;
    }

    public Integer getBarrioId() {
        return barrioId;
    }

    public String getNombreVisible() {
        return nombreVisible;
    }

    public String getNombreParaMostrar() {
        return (nombreVisible != null && !nombreVisible.isEmpty()) ? nombreVisible : username;
    }

    public String getAvatar() {
        return avatar;
    }

    public Usuario conBarrioId(int nuevoBarrioId) {
        return new Usuario(id, username, passwordHash, rol, nuevoBarrioId, nombreVisible, avatar);
    }

    public Usuario conPerfil(String nuevoNombreVisible, String nuevoAvatar) {
        return new Usuario(id, username, passwordHash, rol, barrioId, nuevoNombreVisible, nuevoAvatar);
    }

    @Override
    public String toString() {
        // Nunca expone passwordHash
        return "Usuario{id=" + id + ", username='" + username + "', rol=" + rol
                + ", barrioId=" + barrioId + ", avatar='" + avatar + "'}";
    }
}
