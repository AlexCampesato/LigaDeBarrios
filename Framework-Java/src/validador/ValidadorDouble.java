package validador;

public class ValidadorDouble {

    private final String valor;

    private ValidadorDouble(String valor) {
        this.valor = valor;
    }

    public static ValidadorDouble from(String valor) {
        return new ValidadorDouble(valor);
    }

    public ValidadorDouble validarFormato() {
        if (valor == null || valor.trim().isEmpty()) {
            throw new ValidadorException("El valor no puede estar vacio");
        }

        try {
            double numero = Double.parseDouble(valor.trim());
            if (!Double.isFinite(numero)) {
                throw new ValidadorException("El valor debe ser un numero decimal finito");
            }
        } catch (NumberFormatException e) {
            throw new ValidadorException("El valor debe ser un numero decimal");
        }

        return this;
    }

    public ValidadorDouble validarRango(double minimo, double maximo) {
        validarFormato();

        double numero = Double.parseDouble(valor.trim());
        if (numero < minimo || numero > maximo) {
            throw new ValidadorException("El numero debe estar entre " + minimo + " y " + maximo);
        }

        return this;
    }

    public double obtenerValor() {
        validarFormato();
        return Double.parseDouble(valor.trim());
    }
}
