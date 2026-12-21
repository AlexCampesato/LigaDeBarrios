package Modelos;

public final class Usuario {

    private final int id;
    private final String username;
    private final String passwordHash;
    private final Rol rol;

    public Usuario(int id, String username, String passwordHash, Rol rol) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username no puede estar vacio.");
        }
        if (passwordHash == null || passwordHash.trim().isEmpty()) {
            throw new IllegalArgumentException("El hash de password no puede estar vacio.");
        }
        if (rol == null || !rol.esPersistible()) {
            throw new IllegalArgumentException("El rol de un usuario registrado debe ser ADMIN o JUGADOR.");
        }
        this.id = id;
        this.username = username.trim();
        this.passwordHash = passwordHash;
        this.rol = rol;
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

    @Override
    public String toString() {
        // Nunca expone passwordHash
        return "Usuario{id=" + id + ", username='" + username + "', rol=" + rol + "}";
    }
}
