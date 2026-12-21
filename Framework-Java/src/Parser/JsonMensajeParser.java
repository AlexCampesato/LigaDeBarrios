package Parser;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

public class JsonMensajeParser implements ProtocoloParser {

    @Override
    public Mensaje parse(String mensajeCrudo) {
        if (mensajeCrudo == null || mensajeCrudo.trim().isEmpty()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacio.");
        }

        try (JsonReader reader = crearReaderEstricto(mensajeCrudo.trim())) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                throw new IllegalArgumentException("El mensaje JSON debe ser un objeto {...}.");
            }

            String recurso = null;
            String accion = null;
            Map<String, String> parametros = new LinkedHashMap<>();
            Set<String> camposVistos = new HashSet<>();

            reader.beginObject();
            while (reader.hasNext()) {
                String campoRaw = reader.nextName();
                String campo = campoRaw.trim().toLowerCase(Locale.ROOT);
                if (!camposVistos.add(campo)) {
                    throw new IllegalArgumentException("Campo JSON duplicado: '" + campoRaw + "'.");
                }

                switch (campo) {
                    case "recurso":
                        recurso = leerStringObligatorio(reader, "recurso");
                        break;
                    case "accion":
                        accion = leerStringObligatorio(reader, "accion");
                        break;
                    case "parametros":
                        leerParametros(reader, parametros);
                        break;
                    default:
                        throw new IllegalArgumentException(
                                "Campo no soportado: '" + campoRaw + "'. Campos validos: recurso, accion, parametros.");
                }
            }
            reader.endObject();

            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException("Contenido adicional inesperado despues del objeto JSON.");
            }

            if (recurso == null || recurso.isEmpty()) {
                throw new IllegalArgumentException("Falta el campo obligatorio 'recurso'.");
            }
            if (accion == null || accion.isEmpty()) {
                throw new IllegalArgumentException("Falta el campo obligatorio 'accion'.");
            }

            return new Mensaje(recurso, accion, parametros);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException | IllegalStateException e) {
            throw new IllegalArgumentException("JSON malformado: " + e.getMessage(), e);
        }
    }

    @Override
    public String extraerNombre(String entradaCruda) {
        if (entradaCruda == null || entradaCruda.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacio.");
        }

        try (JsonReader reader = crearReaderEstricto(entradaCruda.trim())) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                throw new IllegalArgumentException("Formato invalido para nombre. Use: {\"nombre\":\"TuNombre\"}");
            }

            String nombre = null;
            Set<String> camposVistos = new HashSet<>();

            reader.beginObject();
            while (reader.hasNext()) {
                String campoRaw = reader.nextName();
                String campo = campoRaw.trim().toLowerCase(Locale.ROOT);
                if (!camposVistos.add(campo)) {
                    throw new IllegalArgumentException("Campo JSON duplicado: '" + campoRaw + "'.");
                }
                if ("nombre".equals(campo)) {
                    nombre = leerStringObligatorio(reader, "nombre");
                } else {
                    throw new IllegalArgumentException("Campo no soportado en handshake: '" + campoRaw + "'.");
                }
            }
            reader.endObject();

            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException("Contenido adicional inesperado en el JSON de nombre.");
            }
            if (nombre == null || nombre.isEmpty()) {
                throw new IllegalArgumentException("Falta el campo obligatorio 'nombre'.");
            }
            return nombre;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException | IllegalStateException e) {
            throw new IllegalArgumentException("JSON malformado en nombre: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean esComandoDesconexion(String entradaCruda) {
        if (entradaCruda == null || entradaCruda.trim().isEmpty()) {
            return false;
        }

        try (JsonReader reader = crearReaderEstricto(entradaCruda.trim())) {
            if (reader.peek() != JsonToken.BEGIN_OBJECT) {
                return false;
            }

            String recurso = null;
            String accion = null;
            boolean tieneOtrosCampos = false;

            reader.beginObject();
            while (reader.hasNext()) {
                String campo = reader.nextName().trim().toLowerCase(Locale.ROOT);
                if ("accion".equals(campo) && reader.peek() == JsonToken.STRING) {
                    accion = reader.nextString().trim().toLowerCase(Locale.ROOT);
                } else if ("recurso".equals(campo) && reader.peek() == JsonToken.STRING) {
                    recurso = reader.nextString().trim().toLowerCase(Locale.ROOT);
                } else {
                    tieneOtrosCampos = true;
                    reader.skipValue();
                }
            }
            reader.endObject();

            if (reader.peek() != JsonToken.END_DOCUMENT || tieneOtrosCampos || accion == null) {
                return false;
            }
            boolean recursoValido = (recurso == null || recurso.isEmpty() || "sesion".equals(recurso));
            return recursoValido && ("salir".equals(accion) || "desconectar".equals(accion) || "exit".equals(accion));
        } catch (IOException | IllegalStateException e) {
            return false;
        }
    }

    @Override
    public String descripcionFormato() {
        return "{\"recurso\":\"x\",\"accion\":\"y\",\"parametros\":{\"clave\":\"valor\"}}";
    }

    private JsonReader crearReaderEstricto(String texto) {
        JsonReader reader = new JsonReader(new StringReader(texto));
        reader.setStrictness(Strictness.STRICT);
        return reader;
    }

    private String leerStringObligatorio(JsonReader reader, String campo) throws IOException {
        if (reader.peek() != JsonToken.STRING) {
            throw new IllegalArgumentException("El campo '" + campo + "' debe ser texto.");
        }
        String valor = reader.nextString().trim();
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("El campo '" + campo + "' no puede estar vacio.");
        }
        return valor;
    }

    private void leerParametros(JsonReader reader, Map<String, String> destino) throws IOException {
        JsonToken token = reader.peek();
        if (token == JsonToken.NULL) {
            reader.nextNull();
            return;
        }
        if (token != JsonToken.BEGIN_OBJECT) {
            throw new IllegalArgumentException("El campo 'parametros' debe ser un objeto JSON {...}.");
        }

        reader.beginObject();
        while (reader.hasNext()) {
            String claveRaw = reader.nextName();
            String clave = claveRaw.trim().toLowerCase(Locale.ROOT);
            if (clave.isEmpty()) {
                throw new IllegalArgumentException("Las claves dentro de 'parametros' no pueden estar vacias.");
            }
            if (destino.containsKey(clave)) {
                throw new IllegalArgumentException("Parametro duplicado: '" + claveRaw + "'.");
            }

            JsonToken valorToken = reader.peek();
            String valor;
            if (valorToken == JsonToken.STRING || valorToken == JsonToken.NUMBER) {
                valor = reader.nextString();
            } else if (valorToken == JsonToken.BOOLEAN) {
                valor = String.valueOf(reader.nextBoolean());
            } else {
                throw new IllegalArgumentException(
                        "El parametro '" + claveRaw + "' debe ser un valor simple (texto, numero o booleano).");
            }
            destino.put(clave, valor);
        }
        reader.endObject();
    }
}
