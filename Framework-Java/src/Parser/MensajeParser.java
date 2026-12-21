package Parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MensajeParser implements ProtocoloParser {

    // Formato: recurso=modelo!accion=metodo!clave=valor/clave2=valor2
    // Escapes soportados dentro de valores: \! \/ \= \\ \n \r

    @Override
    public Mensaje parse(String mensaje) {
        if (mensaje == null || mensaje.trim().isEmpty()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacio.");
        }

        String limpio = mensaje.trim();
        List<String> segmentos = dividirSinEscapar(limpio, '!');

        if (segmentos.size() < 2) {
            throw new IllegalArgumentException("Formato invalido. Use: " + descripcionFormato());
        }
        if (segmentos.size() > 3) {
            throw new IllegalArgumentException(
                    "Formato invalido: se encontraron segmentos extra con '!'. Use '\\!' para incluir '!' en un valor.");
        }

        String[] parteRecurso = dividirPrimeroSinEscapar(segmentos.get(0), '=');
        if (parteRecurso == null || !desescapar(parteRecurso[0]).trim().equalsIgnoreCase("recurso")) {
            throw new IllegalArgumentException("Falta el segmento 'recurso=...' al inicio.");
        }
        String recurso = desescapar(parteRecurso[1]).trim();
        if (recurso.isEmpty()) {
            throw new IllegalArgumentException("El valor de 'recurso' no puede estar vacio.");
        }

        String[] parteAccion = dividirPrimeroSinEscapar(segmentos.get(1), '=');
        if (parteAccion == null || !desescapar(parteAccion[0]).trim().equalsIgnoreCase("accion")) {
            throw new IllegalArgumentException("Falta el segmento 'accion=...' en segundo lugar.");
        }
        String accion = desescapar(parteAccion[1]).trim();
        if (accion.isEmpty()) {
            throw new IllegalArgumentException("El valor de 'accion' no puede estar vacio.");
        }

        Map<String, String> parametros = new LinkedHashMap<>();
        if (segmentos.size() == 3 && !segmentos.get(2).trim().isEmpty()) {
            List<String> pares = dividirSinEscapar(segmentos.get(2), '/');
            for (String par : pares) {
                String[] kv = dividirPrimeroSinEscapar(par, '=');
                if (kv == null) {
                    throw new IllegalArgumentException(
                            "Parametro malformado (falta '=' o hay un '/' sin escapar): '" + par + "'.");
                }
                String clave = desescapar(kv[0]).trim().toLowerCase(Locale.ROOT);
                if (clave.isEmpty()) {
                    throw new IllegalArgumentException("Clave de parametro vacia en: '" + par + "'.");
                }
                if (parametros.containsKey(clave)) {
                    throw new IllegalArgumentException("Parametro duplicado: '" + clave + "'.");
                }
                String valor = desescapar(kv[1]).trim();
                parametros.put(clave, valor);
            }
        }

        return new Mensaje(recurso, accion, parametros);
    }

    @Override
    public String extraerNombre(String entradaCruda) {
        if (entradaCruda == null) {
            return null;
        }
        return entradaCruda.trim();
    }

    @Override
    public boolean esComandoDesconexion(String entradaCruda) {
        if (entradaCruda == null) {
            return false;
        }
        String cmd = entradaCruda.trim().toLowerCase(Locale.ROOT);
        return cmd.equals("desconectar") || cmd.equals("salir") || cmd.equals("exit");
    }

    @Override
    public String descripcionFormato() {
        return "recurso=x!accion=y!clave=valor/clave2=valor2";
    }

    private List<String> dividirSinEscapar(String texto, char delimitador) {
        List<String> partes = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean escapado = false;

        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (escapado) {
                actual.append('\\').append(c);
                escapado = false;
            } else if (c == '\\') {
                escapado = true;
            } else if (c == delimitador) {
                partes.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }

        if (escapado) {
            throw new IllegalArgumentException("Secuencia de escape incompleta al final del mensaje.");
        }
        partes.add(actual.toString());
        return partes;
    }

    private String[] dividirPrimeroSinEscapar(String texto, char delimitador) {
        boolean escapado = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (escapado) {
                escapado = false;
            } else if (c == '\\') {
                escapado = true;
            } else if (c == delimitador) {
                return new String[] { texto.substring(0, i), texto.substring(i + 1) };
            }
        }
        if (escapado) {
            throw new IllegalArgumentException("Secuencia de escape incompleta en: '" + texto + "'.");
        }
        return null;
    }

    private String desescapar(String texto) {
        StringBuilder sb = new StringBuilder(texto.length());
        boolean escapado = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (escapado) {
                switch (c) {
                    case '!':
                    case '/':
                    case '=':
                    case '\\':
                        sb.append(c);
                        break;
                    case 'n':
                        sb.append('\n');
                        break;
                    case 'r':
                        sb.append('\r');
                        break;
                    default:
                        throw new IllegalArgumentException("Secuencia de escape no soportada: '\\" + c + "'.");
                }
                escapado = false;
            } else if (c == '\\') {
                escapado = true;
            } else {
                sb.append(c);
            }
        }
        if (escapado) {
            throw new IllegalArgumentException("Secuencia de escape incompleta al final del texto.");
        }
        return sb.toString();
    }
}
