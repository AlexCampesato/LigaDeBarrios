package Parser;

public class TextoRespuestaSerializer implements ProtocoloSerializer {

    @Override
    public String serializar(Respuesta respuesta) {
        if (respuesta == null) {
            throw new IllegalArgumentException("La respuesta no puede ser null.");
        }
        return respuesta.getMensaje();
    }
}
