package Modelos;

import java.util.Locale;

public enum Rol {
    ADMIN,
    JUGADOR,
    INVITADO;

    public static Rol fromString(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El rol no puede estar vacio.");
        }
        String normalizado = valor.trim().toUpperCase(Locale.ROOT);
        try {
            return Rol.valueOf(normalizado);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Rol invalido: '" + valor + "'. Valores validos: ADMIN, JUGADOR, INVITADO.");
        }
    }

    public boolean esPersistible() {
        return this == ADMIN || this == JUGADOR;
    }
}
