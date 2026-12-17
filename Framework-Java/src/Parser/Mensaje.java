package Parser;

public class Mensaje {
    private final String recurso;
    private final String accion;
    private final String[] parametros;

    public Mensaje(String recurso, String accion, String[] parametros) {
        this.recurso = recurso != null ? recurso.trim().toLowerCase() : "";
        this.accion = accion != null ? accion.trim().toLowerCase() : "";
        this.parametros = parametros != null ? parametros : new String[0];
    }

    public String getRecurso() {
        return recurso;
    }

    public String getAccion() {
        return accion;
    }

    public String[] getParametros() {
        return parametros;
    }

    public String getParametro(String clave) {
        for (String param : parametros) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && kv[0].trim().equalsIgnoreCase(clave)) {
                return kv[1].trim();
            }
        }
        return null;
    }
}