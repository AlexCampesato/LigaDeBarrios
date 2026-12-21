package Controladores;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ControllerLocator {

    private final Map<String, Controlador> controladores;

    public ControllerLocator() {
        this.controladores = new HashMap<>();
    }

    public void registrar(String recurso, Controlador controlador) {
        if (recurso == null || recurso.isBlank()) {
            throw new IllegalArgumentException("El recurso no puede estar vacio.");
        }
        if (controlador == null) {
            throw new IllegalArgumentException("El controlador para '" + recurso + "' no puede ser null.");
        }
        controladores.put(recurso.trim().toLowerCase(Locale.ROOT), controlador);
    }

    public Controlador obtener(String recurso) {
        if (recurso == null || recurso.isBlank()) {
            return null;
        }
        return controladores.get(recurso.trim().toLowerCase(Locale.ROOT));
    }
}
