package Parser;

public class AutoDetectParser implements ProtocoloParser {

    private final JsonMensajeParser jsonParser;
    private final MensajeParser textoParser;

    public AutoDetectParser() {
        this(new JsonMensajeParser(), new MensajeParser());
    }

    public AutoDetectParser(JsonMensajeParser jsonParser, MensajeParser textoParser) {
        if (jsonParser == null || textoParser == null) {
            throw new IllegalArgumentException("Los parsers internos no pueden ser null.");
        }
        this.jsonParser = jsonParser;
        this.textoParser = textoParser;
    }

    @Override
    public Mensaje parse(String mensajeCrudo) {
        if (mensajeCrudo == null || mensajeCrudo.trim().isEmpty()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacio.");
        }
        return pareceJson(mensajeCrudo)
                ? jsonParser.parse(mensajeCrudo)
                : textoParser.parse(mensajeCrudo);
    }

    @Override
    public String extraerNombre(String entradaCruda) {
        if (entradaCruda == null || entradaCruda.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre no puede estar vacio.");
        }
        return pareceJson(entradaCruda)
                ? jsonParser.extraerNombre(entradaCruda)
                : textoParser.extraerNombre(entradaCruda);
    }

    @Override
    public boolean esComandoDesconexion(String entradaCruda) {
        if (entradaCruda == null || entradaCruda.trim().isEmpty()) {
            return false;
        }
        return pareceJson(entradaCruda)
                ? jsonParser.esComandoDesconexion(entradaCruda)
                : textoParser.esComandoDesconexion(entradaCruda);
    }

    @Override
    public String descripcionFormato() {
        return jsonParser.descripcionFormato() + " o " + textoParser.descripcionFormato();
    }

    private boolean pareceJson(String entrada) {
        return entrada.trim().startsWith("{");
    }
}
