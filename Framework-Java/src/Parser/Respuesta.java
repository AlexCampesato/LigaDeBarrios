package Parser;

public final class Respuesta {

    private final boolean ok;
    private final String tipo;
    private final String codigo;
    private final String recurso;
    private final String accion;
    private final String mensaje;

    private Respuesta(boolean ok, String tipo, String codigo, String recurso, String accion, String mensaje) {
        this.ok = ok;
        this.tipo = tipo != null ? tipo : "respuesta";
        this.codigo = codigo != null ? codigo : "OK";
        this.recurso = (recurso != null && !recurso.isBlank()) ? recurso : null;
        this.accion = (accion != null && !accion.isBlank()) ? accion : null;
        this.mensaje = mensaje != null ? mensaje : "";
    }

    public static Respuesta ok(String recurso, String accion, String mensaje) {
        return new Respuesta(true, "respuesta", "OK", recurso, accion, mensaje);
    }

    public static Respuesta prompt(String codigo, String mensaje) {
        return new Respuesta(true, "prompt", codigo, null, null, mensaje);
    }

    public static Respuesta sistema(String codigo, String mensaje) {
        return new Respuesta(true, "sistema", codigo, null, null, mensaje);
    }

    public static Respuesta error(String codigo, String mensaje) {
        return new Respuesta(false, "error", codigo, null, null, mensaje);
    }

    public static Respuesta error(String codigo, String recurso, String accion, String mensaje) {
        return new Respuesta(false, "error", codigo, recurso, accion, mensaje);
    }

    public boolean isOk() {
        return ok;
    }

    public String getTipo() {
        return tipo;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getRecurso() {
        return recurso;
    }

    public String getAccion() {
        return accion;
    }

    public String getMensaje() {
        return mensaje;
    }
}
