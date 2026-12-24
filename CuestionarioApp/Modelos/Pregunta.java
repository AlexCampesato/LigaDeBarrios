package Modelos;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class Pregunta {

    public static final int DIFICULTAD_MIN = 1;
    public static final int DIFICULTAD_MAX = 3;
    public static final int DIFICULTAD_DEFECTO = 1;

    public static final List<String> CATEGORIAS = List.of(
            "historia", "ciencia", "deporte", "geografia", "arte", "matematica");

    public record EstadisticasSnapshot(int aciertos, int fallos, double porcentajeAcierto) {
        public int totalRespuestas() {
            return aciertos + fallos;
        }
    }

    private final int id;
    private final String enunciado;
    private final String respuestaCorrecta;
    private final String creadaPor;
    private final String[] respuestasIncorrectas;
    private final String categoria;
    private final int dificultad; // 1 = facil, 2 = media, 3 = dificil

    private int aciertos;
    private int fallos;

    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor,
                    String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        this(id, enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas, categoria,
                dificultad ? DIFICULTAD_MAX : DIFICULTAD_DEFECTO, 0, 0);
    }

    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor,
                    String[] respuestasIncorrectas, String categoria, boolean dificultad,
                    int aciertosIniciales, int fallosIniciales) {
        this(id, enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas, categoria,
                dificultad ? DIFICULTAD_MAX : DIFICULTAD_DEFECTO, aciertosIniciales, fallosIniciales);
    }

    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor,
                    String[] respuestasIncorrectas, String categoria, int dificultad) {
        this(id, enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas, categoria, dificultad, 0, 0);
    }

    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor,
                    String[] respuestasIncorrectas, String categoria, int dificultad,
                    int aciertosIniciales, int fallosIniciales) {
        if (enunciado == null || enunciado.trim().isEmpty()) {
            throw new IllegalArgumentException("El enunciado no puede estar vacio.");
        }
        if (respuestaCorrecta == null || respuestaCorrecta.trim().isEmpty()) {
            throw new IllegalArgumentException("La respuesta correcta no puede estar vacia.");
        }
        if (creadaPor == null || creadaPor.trim().isEmpty()) {
            throw new IllegalArgumentException("El autor de la pregunta no puede estar vacio.");
        }
        if (respuestasIncorrectas == null || respuestasIncorrectas.length != 3) {
            throw new IllegalArgumentException("Se necesitan exactamente 3 respuestas incorrectas.");
        }
        if (categoria == null || !CATEGORIAS.contains(categoria.trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Categoria invalida. Use: " + CATEGORIAS);
        }
        if (dificultad < DIFICULTAD_MIN || dificultad > DIFICULTAD_MAX) {
            throw new IllegalArgumentException(
                    "La dificultad debe estar entre " + DIFICULTAD_MIN + " y " + DIFICULTAD_MAX + ".");
        }
        if (aciertosIniciales < 0 || fallosIniciales < 0) {
            throw new IllegalArgumentException("Los contadores de aciertos y fallos no pueden ser negativos.");
        }

        String correctaLimpia = respuestaCorrecta.trim();
        Set<String> opcionesUnicas = new HashSet<>();
        opcionesUnicas.add(correctaLimpia.toLowerCase(Locale.ROOT));

        String[] copiaIncorrectas = new String[3];
        for (int i = 0; i < 3; i++) {
            String inc = respuestasIncorrectas[i];
            if (inc == null || inc.trim().isEmpty()) {
                throw new IllegalArgumentException("La respuesta incorrecta #" + (i + 1) + " no puede estar vacia.");
            }
            String incLimpia = inc.trim();
            if (!opcionesUnicas.add(incLimpia.toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Las respuestas no pueden repetirse entre si: '" + incLimpia + "'.");
            }
            copiaIncorrectas[i] = incLimpia;
        }

        this.id = id;
        this.enunciado = enunciado.trim();
        this.respuestaCorrecta = correctaLimpia;
        this.creadaPor = creadaPor.trim();
        this.respuestasIncorrectas = copiaIncorrectas;
        this.categoria = categoria.trim().toLowerCase(Locale.ROOT);
        this.dificultad = dificultad;
        this.aciertos = aciertosIniciales;
        this.fallos = fallosIniciales;
    }

    public synchronized void registrarRespuesta(boolean esCorrecta) {
        if (esCorrecta) {
            aciertos++;
        } else {
            fallos++;
        }
    }

    public synchronized EstadisticasSnapshot obtenerSnapshot() {
        int total = aciertos + fallos;
        double porcentaje = (total == 0) ? 0.0 : (aciertos * 100.0 / total);
        return new EstadisticasSnapshot(aciertos, fallos, porcentaje);
    }

    public static List<String> getCategorias() {
        return CATEGORIAS;
    }

    public static boolean esCategoriaValida(String categoria) {
        return categoria != null && CATEGORIAS.contains(categoria.trim().toLowerCase(Locale.ROOT));
    }

    public String getCategoria() {
        return categoria;
    }

    public int getDificultad() {
        return dificultad;
    }

    public boolean isDificil() {
        return dificultad >= DIFICULTAD_MAX;
    }

    public synchronized double getPorcentajeAcierto() {
        int total = aciertos + fallos;
        if (total == 0) {
            return 0.0;
        }
        return aciertos * 100.0 / total;
    }

    public boolean esCorrecta(String respuesta) {
        if (respuesta == null) {
            return false;
        }
        return respuestaCorrecta.equalsIgnoreCase(respuesta.trim());
    }

    public String[] getRespuestasIncorrectas() {
        return Arrays.copyOf(respuestasIncorrectas, respuestasIncorrectas.length);
    }

    public int getId() {
        return id;
    }

    public String getEnunciado() {
        return enunciado;
    }

    public String getRespuestaCorrecta() {
        return respuestaCorrecta;
    }

    public String getCreadaPor() {
        return creadaPor;
    }

    public synchronized int getAciertos() {
        return aciertos;
    }

    public synchronized int getFallos() {
        return fallos;
    }

    @Override
    public String toString() {
        EstadisticasSnapshot stats = obtenerSnapshot();
        return "#" + id + " - " + enunciado
                + " (creada por " + creadaPor + ", dif=" + dificultad + ", "
                + String.format(Locale.US, "%.1f", stats.porcentajeAcierto()) + "% de acierto)";
    }
}
