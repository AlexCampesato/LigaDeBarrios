package Parser;

public interface ProtocoloParser {

    Mensaje parse(String mensajeCrudo);

    String extraerNombre(String entradaCruda);

    boolean esComandoDesconexion(String entradaCruda);

    String descripcionFormato();
}
