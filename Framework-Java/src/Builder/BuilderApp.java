package Builder;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

import javax.net.ServerSocketFactory;
import javax.net.ssl.SSLContext;

import App.OchurusApp;
import Controladores.Controlador;
import Factory.ControladorFactory;
import Parser.AutoDetectParser;
import Parser.JsonRespuestaSerializer;
import Parser.ProtocoloParser;
import Parser.ProtocoloSerializer;
import Parser.TextoRespuestaSerializer;

public class BuilderApp {

    private final Map<String, ControladorFactory> factories = new HashMap<>();

    private boolean consolaDefault = true;
    private ProtocoloParser parser = new AutoDetectParser();
    private ProtocoloSerializer serializer;
    private int puerto = 5000;
    private int maxClientes = 50;
    private int colaEspera = 20;
    private int timeoutClienteMs = 300_000;
    private int backlog = 50;
    private boolean requerirNombreInicial = true;
    private ServerSocketFactory serverSocketFactory;

    public BuilderApp usarConsola() {
        this.consolaDefault = true;
        return this;
    }

    public BuilderApp usarSockets() {
        this.consolaDefault = false;
        return this;
    }

    public BuilderApp setParser(ProtocoloParser parser) {
        if (parser == null) {
            throw new IllegalArgumentException("El parser no puede ser null.");
        }
        this.parser = parser;
        return this;
    }

    public BuilderApp setSerializer(ProtocoloSerializer serializer) {
        if (serializer == null) {
            throw new IllegalArgumentException("El serializer no puede ser null.");
        }
        this.serializer = serializer;
        return this;
    }

    public BuilderApp setPuerto(int puerto) {
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("Puerto invalido: " + puerto);
        }
        this.puerto = puerto;
        return this;
    }

    public BuilderApp setMaxClientes(int maxClientes) {
        if (maxClientes < 1) {
            throw new IllegalArgumentException("maxClientes debe ser al menos 1.");
        }
        this.maxClientes = maxClientes;
        return this;
    }

    public BuilderApp setColaEspera(int colaEspera) {
        if (colaEspera < 0) {
            throw new IllegalArgumentException("colaEspera no puede ser negativa.");
        }
        this.colaEspera = colaEspera;
        return this;
    }

    public BuilderApp setTimeoutClienteMs(int timeoutClienteMs) {
        if (timeoutClienteMs < 1_000) {
            throw new IllegalArgumentException("timeoutClienteMs debe ser al menos 1000 ms.");
        }
        this.timeoutClienteMs = timeoutClienteMs;
        return this;
    }

    public BuilderApp setBacklog(int backlog) {
        if (backlog < 1) {
            throw new IllegalArgumentException("backlog debe ser al menos 1.");
        }
        this.backlog = backlog;
        return this;
    }

    public BuilderApp sinNombreInicial() {
        this.requerirNombreInicial = false;
        return this;
    }

    public BuilderApp setRequerirNombreInicial(boolean requerirNombreInicial) {
        this.requerirNombreInicial = requerirNombreInicial;
        return this;
    }

    public BuilderApp setServerSocketFactory(ServerSocketFactory serverSocketFactory) {
        if (serverSocketFactory == null) {
            throw new IllegalArgumentException("El ServerSocketFactory no puede ser null.");
        }
        this.serverSocketFactory = serverSocketFactory;
        return this;
    }

    public BuilderApp conSSLContext(SSLContext sslContext) {
        if (sslContext == null) {
            throw new IllegalArgumentException("El SSLContext no puede ser null.");
        }
        return setServerSocketFactory(sslContext.getServerSocketFactory());
    }

    public BuilderApp controlador(String recurso, Supplier<Controlador> controladorSupplier) {
        if (recurso == null || recurso.isBlank()) {
            throw new IllegalArgumentException("El recurso no puede estar vacio.");
        }
        if (controladorSupplier == null) {
            throw new IllegalArgumentException("Falta el supplier del controlador para: " + recurso);
        }

        String clave = recurso.trim().toLowerCase(Locale.ROOT);
        if (factories.containsKey(clave)) {
            throw new IllegalStateException("Ya hay un controlador registrado para: " + clave);
        }

        factories.put(clave, new ControladorFactory(controladorSupplier));
        return this;
    }

    public Map<String, ControladorFactory> getFactories() {
        return Map.copyOf(factories);
    }

    public OchurusApp build() {
        if (parser == null) {
            throw new IllegalStateException("Falta el parser.");
        }
        if (factories.isEmpty()) {
            throw new IllegalStateException("Falta registrar al menos un controlador.");
        }

        ProtocoloSerializer serializerEfectivo = (serializer != null)
                ? serializer
                : (consolaDefault ? new TextoRespuestaSerializer() : new JsonRespuestaSerializer());

        ServerSocketFactory factoryEfectiva = (serverSocketFactory != null)
                ? serverSocketFactory
                : ServerSocketFactory.getDefault();

        return new OchurusApp(
                Map.copyOf(factories),
                parser,
                serializerEfectivo,
                consolaDefault,
                puerto,
                maxClientes,
                colaEspera,
                timeoutClienteMs,
                backlog,
                requerirNombreInicial,
                factoryEfectiva);
    }
}
