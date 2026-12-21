package Builder;

import java.util.HashMap;
import java.util.Map;

import Servicios.ServiceLocator;

public class BuilderServiceLocator {

    private final Map<String, Object> servicios = new HashMap<>();

    public BuilderServiceLocator agregar(String clave, Object servicio) {
        if (clave == null || clave.isBlank()) {
            throw new IllegalArgumentException("La clave del servicio no puede estar vacia.");
        }
        if (servicio == null) {
            throw new IllegalArgumentException("El servicio para '" + clave + "' no puede ser null.");
        }
        String claveLimpia = clave.trim();
        if (servicios.containsKey(claveLimpia)) {
            throw new IllegalStateException("Ya hay un servicio registrado para: " + claveLimpia);
        }
        servicios.put(claveLimpia, servicio);
        return this;
    }

    public ServiceLocator build() {
        return new ServiceLocator(servicios);
    }
}
