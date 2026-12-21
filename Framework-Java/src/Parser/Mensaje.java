package Parser;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class Mensaje {
    private final String recurso;
    private final String accion;
    private final Map<String, String> parametros;

    public Mensaje(String recurso, String accion, Map<String, String> parametros) {
        this.recurso = recurso != null ? recurso.trim().toLowerCase(Locale.ROOT) : "";
        this.accion = accion != null ? accion.trim().toLowerCase(Locale.ROOT) : "";

        Map<String, String> copia = new LinkedHashMap<>();
        if (parametros != null) {
            for (Map.Entry<String, String> entry : parametros.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) {
                    continue;
                }
                String clave = entry.getKey().trim().toLowerCase(Locale.ROOT);
                if (!clave.isEmpty()) {
                    copia.put(clave, entry.getValue());
                }
            }
        }
        this.parametros = Collections.unmodifiableMap(copia);
    }

    public Mensaje(String recurso, String accion, String[] parametros) {
        this(recurso, accion, parsearArrayLegacy(parametros));
    }

    private static Map<String, String> parsearArrayLegacy(String[] parametros) {
        Map<String, String> mapa = new LinkedHashMap<>();
        if (parametros == null) {
            return mapa;
        }
        for (String param : parametros) {
            if (param == null) {
                continue;
            }
            String[] kv = param.split("=", 2);
            if (kv.length == 2) {
                String clave = kv[0].trim().toLowerCase(Locale.ROOT);
                if (!clave.isEmpty()) {
                    mapa.put(clave, kv[1].trim());
                }
            }
        }
        return mapa;
    }

    public String getRecurso() {
        return recurso;
    }

    public String getAccion() {
        return accion;
    }

    public Map<String, String> getParametrosMap() {
        return parametros;
    }

    public boolean tieneParametro(String clave) {
        if (clave == null) {
            return false;
        }
        return parametros.containsKey(clave.trim().toLowerCase(Locale.ROOT));
    }

    public String getParametro(String clave) {
        if (clave == null) {
            return null;
        }
        return parametros.get(clave.trim().toLowerCase(Locale.ROOT));
    }

    @Deprecated
    public String[] getParametros() {
        String[] resultado = new String[parametros.size()];
        int i = 0;
        for (Map.Entry<String, String> entry : parametros.entrySet()) {
            resultado[i++] = entry.getKey() + "=" + entry.getValue();
        }
        return resultado;
    }
}
