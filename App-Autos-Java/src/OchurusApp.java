package App;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import Builder.BuilderSesion;
import Controladores.Controlador;
import Factory.ComunicadorFactory;
import Factory.ControladorFactory;
import Interfaces.Comunicador;
import Parser.MensajeParser;
import Sesiones.Sesion;

public class OchurusApp {

    private final Map<String, ControladorFactory> factories;
    private final MensajeParser parser;
    private final boolean usarSockets;
    private final int puerto;

    // Privado: solo se puede crear desde el Builder
    private OchurusApp(Builder builder) {
        this.factories = Map.copyOf(builder.factories);
        this.parser = builder.parser;
        this.usarSockets = builder.usarSockets;
        this.puerto = builder.puerto;
    }

    public void iniciar() {
        if (usarSockets) {
            iniciarServidorSockets();
        } else {
            iniciarModoConsola();
        }
    }

    private void iniciarModoConsola() {
        System.out.println("[Ochurus] Iniciando en modo CONSOLA...");
        Comunicador comunicador = ComunicadorFactory.crearConsola();
        while (true) {
            Sesion sesion = new BuilderSesion()
                    .setComunicador(comunicador)
                    .setParser(parser)
                    .setFactories(factories)
                    .build();
            sesion.run();
        }
    }

    private void iniciarServidorSockets() {
        System.out.println("[Ochurus] Servidor escuchando en el puerto " + puerto + "...");
        try (ServerSocket server = new ServerSocket(puerto)) {
            while (true) {
                Socket cliente = server.accept();
                System.out.println("[Ochurus] Cliente conectado desde: " + cliente.getRemoteSocketAddress());

                Comunicador comunicador = ComunicadorFactory.crearSocket(cliente);
                Sesion sesion = new BuilderSesion()
                        .setComunicador(comunicador)
                        .setParser(parser)
                        .setFactories(factories)
                        .build();

                // Cada sesión corre en su propio hilo
                new Thread(sesion).start();
            }
        } catch (IOException e) {
            System.err.println("[Ochurus] Error en el servidor: " + e.getMessage());
        }
    }

    // ==================== BUILDER + FLUENT API ====================
    public static class Builder {
        private final Map<String, ControladorFactory> factories = new HashMap<>();
        private MensajeParser parser = new MensajeParser();
        private boolean usarSockets = false;
        private int puerto = 8080;

        public Builder agregarControlador(String recurso, Supplier<Controlador> supplier) {
            this.factories.put(recurso.trim().toLowerCase(), new ControladorFactory(supplier));
            return this;
        }

        public Builder usarSockets() {
            this.usarSockets = true;
            return this;
        }

        public Builder usarConsola() {
            this.usarSockets = false;
            return this;
        }

        public Builder conPuerto(int puerto) {
            if (puerto <= 0 || puerto > 65535) {
                throw new IllegalArgumentException("Puerto invalido: " + puerto);
            }
            this.puerto = puerto;
            return this;
        }

        public Builder conParser(MensajeParser parser) {
            this.parser = parser;
            return this;
        }

        public OchurusApp build() {
            return new OchurusApp(this);
        }
    }
}
