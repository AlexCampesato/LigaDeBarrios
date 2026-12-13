package validador;

import java.util.function.Predicate;

public class ValidadorString {

    private String valor;

    private ValidadorString(String valor) {
        this.valor = valor;
    }

    public static ValidadorString from(String valor) {
        return new ValidadorString(valor);
    }

    public ValidadorString validarLongitud(int minimo, int maximo) {

        // Rechaza null y también textos vacíos o solo con espacios
        if (valor == null || valor.trim().isEmpty()) {
            throw new ValidadorException("El valor no puede estar vacio");
        }

        if (valor.length() < minimo) {
            throw new ValidadorException("El valor debe tener al menos " + minimo + " caracteres");
        }

        if (valor.length() > maximo) {
            throw new ValidadorException("El valor no puede superar los " + maximo + " caracteres");
        }

        return this;
    }

    // Valida una condición puntual que se pasa como lambda (ej: sin espacios, un modo de juego válido)
    public ValidadorString validar(Predicate<String> condicion, String mensajeError) {
        if (valor == null || !condicion.test(valor)) {
            throw new ValidadorException(mensajeError);
        }
        return this;
    }

    // Devuelve el valor ya validado
    public String obtenerValor() {
        return this.valor;
    }
    
}
//validarLongitud :rechaza vacíos, no solo null
// nuevo: permite validar cualquier condición pasándola como lambda.
//Por ejemplo, validar(v -> !v.contains(" "), "No puede tener espacios").
//Predicate<String> es una interfaz de Java para funciones que reciben un String y devuelven true o false.
//Es opcional: si no lo usan, lo pueden borrar junto con su import.
//obtenerValor(), nuevo: devuelve el texto al final de la cadena de validaciones,
//por ejemplo ValidadorString.from(x).validarLongitud(2, 40).obtenerValor().
