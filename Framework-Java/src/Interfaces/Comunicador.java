package Interfaces;

public interface Comunicador {

    void Envia(String mensaje);

    String Recibe();

    default String obtenerIpRemota() {
        return "local";
    }
}
