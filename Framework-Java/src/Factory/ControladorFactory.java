package Factory;

import java.util.function.Supplier;

import Controladores.Controlador;

public class ControladorFactory {

    private final Supplier<Controlador> controladorSupplier;

    public ControladorFactory(Supplier<Controlador> controladorSupplier) {
        if (controladorSupplier == null) {
            throw new IllegalArgumentException("El supplier del controlador no puede ser null.");
        }
        this.controladorSupplier = controladorSupplier;
    }

    public Controlador crear() {
        Controlador controlador = controladorSupplier.get();
        if (controlador == null) {
            throw new IllegalStateException("El supplier devolvio un controlador null.");
        }
        return controlador;
    }
}
