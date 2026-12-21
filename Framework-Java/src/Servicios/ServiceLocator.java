package Servicios;

import java.util.Map;

public class ServiceLocator {

    // Uno solo para toda la app; inmutable para publicacion segura entre hilos
    private final Map<String, Object> servicios;

    public ServiceLocator(Map<String, Object> servicios) {
        if (servicios == null) {
            throw new IllegalArgumentException("El mapa de servicios no puede ser null.");
        }
        this.servicios = Map.copyOf(servicios);
    }

    public Object obtener(String nombreServicio) {
        if (nombreServicio == null || nombreServicio.isBlank()) {
            throw new IllegalArgumentException("El nombre del servicio no puede estar vacio.");
        }
        Object servicio = servicios.get(nombreServicio);
        if (servicio == null) {
            throw new IllegalArgumentException("Servicio no registrado: " + nombreServicio);
        }
        return servicio;
    }

    public <T> T obtener(String nombreServicio, Class<T> tipoEsperado) {
        if (tipoEsperado == null) {
            throw new IllegalArgumentException("El tipo esperado no puede ser null.");
        }
        Object servicio = obtener(nombreServicio);
        if (!tipoEsperado.isInstance(servicio)) {
            throw new IllegalStateException("El servicio '" + nombreServicio + "' no es de tipo "
                    + tipoEsperado.getSimpleName() + " (es " + servicio.getClass().getSimpleName() + ").");
        }
        return tipoEsperado.cast(servicio);
    }
}
