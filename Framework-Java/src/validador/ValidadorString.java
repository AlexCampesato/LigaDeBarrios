package validador;

import java.util.function.Predicate;

public class ValidadorString {

    private final String valor;

    private ValidadorString(String valor) {
        this.valor = valor;
    }

    public static ValidadorString from(String valor) {
        return new ValidadorString(valor);
    }

    public ValidadorString validarLongitud(int minimo, int maximo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ValidadorException("El valor no puede estar vacio");
        }

        String limpio = valor.trim();
        if (limpio.length() < minimo) {
            throw new ValidadorException("El valor debe tener al menos " + minimo + " caracteres");
        }

        if (limpio.length() > maximo) {
            throw new ValidadorException("El valor no puede superar los " + maximo + " caracteres");
        }

        return this;
    }

    public ValidadorString validar(Predicate<String> condicion, String mensajeError) {
        if (condicion == null) {
            throw new IllegalArgumentException("La condicion de validacion no puede ser null");
        }
        if (valor == null || !condicion.test(valor.trim())) {
            throw new ValidadorException(mensajeError);
        }
        return this;
    }

    public String obtenerValor() {
        return this.valor != null ? this.valor.trim() : null;
    }
}
