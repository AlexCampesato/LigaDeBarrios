package validador;

public class ValidadorInt {

    private final String valor;

    private ValidadorInt(String valor) {
        this.valor = valor;
    }

    public static ValidadorInt from(String valor) {
        return new ValidadorInt(valor);
    }

    public ValidadorInt validarFormato() {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ValidadorException("El valor no puede estar vacio");
        }

        try {
            Integer.parseInt(valor.trim());
        } catch (NumberFormatException error) {
            throw new ValidadorException("El valor debe ser un numero entero");
        }

        return this;
    }

    public ValidadorInt validarRango(int minimo, int maximo) {
        validarFormato();

        int numero = Integer.parseInt(valor.trim());
        if (numero < minimo || numero > maximo) {
            throw new ValidadorException("El numero debe estar entre " + minimo + " y " + maximo);
        }

        return this;
    }

    public int obtenerValor() {
        validarFormato();
        return Integer.parseInt(valor.trim());
    }
}
