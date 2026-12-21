package Sesiones;

import java.util.HashMap;
import java.util.Map;

public class Contexto {

    public static final String CLAVE_NOMBRE_CLIENTE = "nombreCliente";

    private final Map<String, Object> contextos;

    public Contexto() {
        this.contextos = new HashMap<>();
    }

    public void setNombreCliente(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del cliente no puede estar vacio.");
        }
        contextos.put(CLAVE_NOMBRE_CLIENTE, nombre.trim());
    }

    public String getNombreCliente() {
        Object nombre = contextos.get(CLAVE_NOMBRE_CLIENTE);
        return nombre != null ? nombre.toString() : null;
    }

    public void setAtributo(String clave, Object valor) {
        if (clave == null || clave.isBlank()) {
            throw new IllegalArgumentException("La clave del atributo no puede estar vacia.");
        }
        if (valor == null) {
            contextos.remove(clave);
        } else {
            contextos.put(clave, valor);
        }
    }

    public Object getAtributo(String clave) {
        if (clave == null) {
            return null;
        }
        return contextos.get(clave);
    }

    public void eliminarAtributo(String clave) {
        if (clave != null) {
            contextos.remove(clave);
        }
    }

    public void limpiarContexto() {
        contextos.clear();
    }
}
