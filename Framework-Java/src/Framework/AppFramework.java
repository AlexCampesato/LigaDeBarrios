package Framework;
import Builder.BuilderSesion;
import Comunicadores.ComunicadorConsola;
import Comunicadores.ComunicadorSockets;
import Factory.ControladorFactory;
import Parser.MensajeParser;
import Sesiones.Sesion;
import java.util.Map;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class AppFramework implements Runnable {

    private final Map<String, ControladorFactory> factories;
    private final MensajeParser parser;
    private final boolean consola;
    private final int puerto;

    public AppFramework(Map<String, ControladorFactory> factories,
                        MensajeParser parser, boolean consola, int puerto) {
        this.factories = factories;
        this.parser = parser;
        this.consola = consola;
        this.puerto = puerto;
    }
    @Override
    public void run() {
        if (consola) {
            correrConsola();
        } else {
            correrSockets();
        }
    }

    private void correrConsola() {
        Sesion sesion = new BuilderSesion()
                .setComunicador(new ComunicadorConsola())
                .setParser(parser)
                .setFactories(factories)
                .build();
        sesion.run();
    }

private void correrSockets() {
    try (ServerSocket servidor = new ServerSocket(puerto)) {
        System.out.println("Servidor escuchando en el puerto " + puerto);

        while (true) {
            try {
                Socket socket = servidor.accept();
                ComunicadorSockets comunicador = new ComunicadorSockets(socket);

                Sesion sesion = new BuilderSesion()
                        .setComunicador(comunicador)
                        .setParser(parser)
                        .setFactories(factories)
                        .build();

                new Thread(sesion).start();
            } catch (IOException e) {
                System.out.println("Error con un cliente: " + e.getMessage());
            }
        }
    } catch (IOException e) {
        System.out.println("No se pudo abrir el puerto " + puerto + ": " + e.getMessage());
    }
}

}
