package Modelos;

import java.util.Locale;

/**
 * Progreso acumulado de un usuario registrado en una categoria especifica.
 * Regla de niveles:
 *   - < 10 aciertos  -> Nivel 0 (dificultad 1)
 *   - 10 a 24        -> Nivel 1 (insignia "<Categoria> 1", dificultad 2)
 *   - 25 a 49        -> Nivel 2 (insignia "<Categoria> 2", dificultad 3)
 *   - >= 50          -> Nivel 3 (insignia "<Categoria> 3", dificultad 3)
 */
public final class ProgresoCategoria {

    public static final int UMBRAL_NIVEL_1 = 10;
    public static final int UMBRAL_NIVEL_2 = 25;
    public static final int UMBRAL_NIVEL_3 = 50;
    public static final int NIVEL_MAXIMO = 3;

    private final String categoria;
    private final String nombre;
    private final int aciertosTotales;
    private final int nivelActual;
    private final int dificultadActual;
    private final int proximoObjetivo;
    private final int nivelMaximo;
    private final String insigniaActual;

    public ProgresoCategoria(String categoria, int aciertosTotales) {
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
        if (aciertosTotales < 0) {
            throw new IllegalArgumentException("Los aciertos acumulados no pueden ser negativos.");
        }
        String cat = categoria.trim().toLowerCase(Locale.ROOT);
        int nivel = calcularNivel(aciertosTotales);
        this.categoria = cat;
        this.nombre = nombreLegible(cat);
        this.aciertosTotales = aciertosTotales;
        this.nivelActual = nivel;
        this.dificultadActual = dificultadParaNivel(nivel);
        this.proximoObjetivo = proximoObjetivoParaAciertos(aciertosTotales);
        this.nivelMaximo = NIVEL_MAXIMO;
        this.insigniaActual = nombreInsignia(cat, nivel);
    }

    public static int calcularNivel(int aciertos) {
        if (aciertos >= UMBRAL_NIVEL_3) {
            return 3;
        }
        if (aciertos >= UMBRAL_NIVEL_2) {
            return 2;
        }
        if (aciertos >= UMBRAL_NIVEL_1) {
            return 1;
        }
        return 0;
    }

    public static int dificultadParaNivel(int nivel) {
        if (nivel <= 0) {
            return 1;
        }
        if (nivel == 1) {
            return 2;
        }
        return 3;
    }

    public static int proximoObjetivoParaAciertos(int aciertos) {
        if (aciertos < UMBRAL_NIVEL_1) {
            return UMBRAL_NIVEL_1;
        }
        if (aciertos < UMBRAL_NIVEL_2) {
            return UMBRAL_NIVEL_2;
        }
        return UMBRAL_NIVEL_3;
    }

    public static String nombreLegible(String categoria) {
        if (categoria == null) {
            return "";
        }
        switch (categoria.trim().toLowerCase(Locale.ROOT)) {
            case "historia": return "Historia";
            case "ciencia": return "Ciencia";
            case "deporte": return "Deporte";
            case "geografia": return "Geografía";
            case "arte": return "Arte";
            case "matematica": return "Matemática";
            default: return categoria;
        }
    }

    public static String nombreInsignia(String categoria, int nivel) {
        if (nivel <= 0) {
            return null;
        }
        return nombreLegible(categoria) + " " + Math.min(nivel, NIVEL_MAXIMO);
    }

    public String getCategoria() { return categoria; }
    public String getNombre() { return nombre; }
    public int getAciertosTotales() { return aciertosTotales; }
    public int getNivelActual() { return nivelActual; }
    public int getDificultadActual() { return dificultadActual; }
    public int getProximoObjetivo() { return proximoObjetivo; }
    public int getNivelMaximo() { return nivelMaximo; }
    public String getInsigniaActual() { return insigniaActual; }

    public static final class ResultadoActualizacion {
        private final ProgresoCategoria progreso;
        private final int nivelAnterior;
        private final boolean subioNivel;
        private final String nuevaInsignia;

        public ResultadoActualizacion(ProgresoCategoria progreso, int nivelAnterior) {
            this.progreso = progreso;
            this.nivelAnterior = nivelAnterior;
            this.subioNivel = progreso.getNivelActual() > nivelAnterior;
            this.nuevaInsignia = this.subioNivel
                    ? nombreInsignia(progreso.getCategoria(), progreso.getNivelActual())
                    : null;
        }

        public ProgresoCategoria getProgreso() { return progreso; }
        public int getNivelAnterior() { return nivelAnterior; }
        public boolean isSubioNivel() { return subioNivel; }
        public String getNuevaInsignia() { return nuevaInsignia; }
    }
}
