package Factory;

import java.io.IOException;
import java.net.Socket;
import Comunicadores.ComunicadorConsola;
import Comunicadores.ComunicadorSocket;
import Interfaces.Comunicador;

public class ComunicadorFactory {

    public static Comunicador crearConsola() {
        return new ComunicadorConsola();
    }

    public static Comunicador crearSocket(Socket socket) throws IOException {
        return new ComunicadorSocket(socket);
    }
}
