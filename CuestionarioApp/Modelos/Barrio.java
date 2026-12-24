package Modelos;

public final class Barrio {

    private final int id;
    private final String nombre;
    private final String zona;
    private final String escudoClave;

    public Barrio(int id, String nombre, String zona, String escudoClave) {
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del barrio no puede estar vacio.");
        }
        if (zona == null || zona.trim().isEmpty()) {
            throw new IllegalArgumentException("La zona del barrio no puede estar vacia.");
        }
        if (escudoClave == null || escudoClave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave de escudo del barrio no puede estar vacia.");
        }
        this.id = id;
        this.nombre = nombre.trim();
        this.zona = zona.trim();
        this.escudoClave = escudoClave.trim().toLowerCase();
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getZona() {
        return zona;
    }

    public String getEscudoClave() {
        return escudoClave;
    }

    @Override
    public String toString() {
        return nombre + " (" + zona + ")";
    }
}
