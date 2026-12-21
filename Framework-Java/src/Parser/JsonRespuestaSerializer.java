package Parser;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class JsonRespuestaSerializer implements ProtocoloSerializer {

    private static final Gson GSON = new GsonBuilder()
            .disableHtmlEscaping()
            .create();

    @Override
    public String serializar(Respuesta respuesta) {
        if (respuesta == null) {
            throw new IllegalArgumentException("La respuesta no puede ser null.");
        }
        return GSON.toJson(respuesta);
    }
}
