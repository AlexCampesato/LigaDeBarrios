package App;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ServerSocketFactory;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.SSLSocket;

import Builder.BuilderSesion;
import Comunicadores.ComunicadorConsola;
import Comunicadores.ComunicadorSocket;
import Factory.ControladorFactory;
import Parser.JsonRespuestaSerializer;
import Parser.ProtocoloParser;
import Parser.ProtocoloSerializer;
import Parser.Respuesta;
import Parser.TextoRespuestaSerializer;
import Sesiones.Sesion;

public class OchurusApp implements Runnable {

    private static final String MENSAJE_SERVIDOR_LLENO = "Servidor lleno, intentá en unos segundos";

    private final Map<String, ControladorFactory> factories;
    private final ProtocoloParser parser;
    private final ProtocoloSerializer serializer;
    private final boolean consola;
    private final int puerto;
    private final int maxClientes;
    private final int colaEspera;
    private final int timeoutClienteMs;
    private final int backlog;
    private final boolean requerirNombreInicial;
    private final ServerSocketFactory serverSocketFactory;

    private volatile boolean ejecutando = true;
    private volatile ServerSocket servidorActivo;
    private final Set<Socket> socketsActivos = ConcurrentHashMap.newKeySet();

    public OchurusApp(Map<String, ControladorFactory> factories,
                      ProtocoloParser parser, boolean consola, int puerto) {
        this(
                factories,
                parser,
                consola ? new TextoRespuestaSerializer() : new JsonRespuestaSerializer(),
                consola,
                puerto,
                50,
                20,
                300_000,
                50);
    }

    public OchurusApp(Map<String, ControladorFactory> factories,
                      ProtocoloParser parser,
                      ProtocoloSerializer serializer,
                      boolean consola,
                      int puerto,
                      int maxClientes,
                      int colaEspera,
                      int timeoutClienteMs,
                      int backlog) {
        this(factories, parser, serializer, consola, puerto, maxClientes, colaEspera, timeoutClienteMs, backlog, true);
    }

    public OchurusApp(Map<String, ControladorFactory> factories,
                      ProtocoloParser parser,
                      ProtocoloSerializer serializer,
                      boolean consola,
                      int puerto,
                      int maxClientes,
                      int colaEspera,
                      int timeoutClienteMs,
                      int backlog,
                      boolean requerirNombreInicial) {
        this(factories, parser, serializer, consola, puerto, maxClientes, colaEspera,
                timeoutClienteMs, backlog, requerirNombreInicial, ServerSocketFactory.getDefault());
    }

    public OchurusApp(Map<String, ControladorFactory> factories,
                      ProtocoloParser parser,
                      ProtocoloSerializer serializer,
                      boolean consola,
                      int puerto,
                      int maxClientes,
                      int colaEspera,
                      int timeoutClienteMs,
                      int backlog,
                      boolean requerirNombreInicial,
                      ServerSocketFactory serverSocketFactory) {
        if (factories == null || factories.isEmpty()) {
            throw new IllegalArgumentException("Debe proveer al menos una factory de controlador.");
        }
        if (parser == null) {
            throw new IllegalArgumentException("El parser no puede ser null.");
        }
        if (serializer == null) {
            throw new IllegalArgumentException("El serializer no puede ser null.");
        }
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("Puerto invalido: " + puerto);
        }
        if (maxClientes < 1) {
            throw new IllegalArgumentException("maxClientes debe ser al menos 1.");
        }
        if (colaEspera < 0) {
            throw new IllegalArgumentException("colaEspera no puede ser negativa.");
        }
        if (timeoutClienteMs < 1_000) {
            throw new IllegalArgumentException("timeoutClienteMs debe ser al menos 1000 ms.");
        }
        if (backlog < 1) {
            throw new IllegalArgumentException("backlog debe ser al menos 1.");
        }
        if (serverSocketFactory == null) {
            throw new IllegalArgumentException("El ServerSocketFactory no puede ser null.");
        }

        this.factories = Map.copyOf(factories);
        this.parser = parser;
        this.serializer = serializer;
        this.consola = consola;
        this.puerto = puerto;
        this.maxClientes = maxClientes;
        this.colaEspera = colaEspera;
        this.timeoutClienteMs = timeoutClienteMs;
        this.backlog = backlog;
        this.requerirNombreInicial = requerirNombreInicial;
        this.serverSocketFactory = serverSocketFactory;
    }

    @Override
    public void run() {
        if (consola) {
            correrConsola();
        } else {
            correrSockets();
        }
    }

    public void detener() {
        ejecutando = false;
        ServerSocket servidor = this.servidorActivo;
        if (servidor != null && !servidor.isClosed()) {
            try {
                servidor.close();
            } catch (IOException ignorada) {
            }
        }
    }

    private void correrConsola() {
        Sesion sesion = new BuilderSesion()
                .setComunicador(new ComunicadorConsola())
                .setParser(parser)
                .setSerializer(serializer)
                .setFactories(factories)
                .setRequerirNombreInicial(requerirNombreInicial)
                .build();
        sesion.run();
    }

    private void correrSockets() {
        AtomicInteger contadorHilos = new AtomicInteger(1);
        ThreadFactory threadFactory = tarea -> {
            Thread hilo = new Thread(tarea, "ochurus-cliente-" + contadorHilos.getAndIncrement());
            hilo.setDaemon(false);
            hilo.setUncaughtExceptionHandler((t, ex) -> {
                System.err.println("[Ochurus] Error no controlado en " + t.getName() + ":");
                ex.printStackTrace(System.err);
            });
            return hilo;
        };

        BlockingQueue<Runnable> cola = (colaEspera == 0)
                ? new SynchronousQueue<>()
                : new ArrayBlockingQueue<>(colaEspera);

        ThreadPoolExecutor pool = new ThreadPoolExecutor(
                maxClientes,
                maxClientes,
                60L,
                TimeUnit.SECONDS,
                cola,
                threadFactory,
                new ThreadPoolExecutor.AbortPolicy());
        pool.allowCoreThreadTimeOut(true);

        try (ServerSocket servidor = serverSocketFactory.createServerSocket(puerto, backlog)) {
            configurarProtocolosTlsSiAplica(servidor);
            this.servidorActivo = servidor;
            String transporte = (servidor instanceof SSLServerSocket) ? "TLS" : "TCP";
            System.out.println("Servidor escuchando en el puerto " + puerto
                    + " (transporte=" + transporte
                    + ", maxClientes=" + maxClientes
                    + ", colaEspera=" + colaEspera
                    + ", timeoutMs=" + timeoutClienteMs + ")");

            while (ejecutando) {
                Socket socket = null;
                try {
                    socket = servidor.accept();
                    socket.setSoTimeout(timeoutClienteMs);

                    Socket clienteAceptado = socket;
                    socketsActivos.add(clienteAceptado);

                    pool.execute(() -> atenderCliente(clienteAceptado));
                    socket = null; // Propiedad transferida al worker del pool
                } catch (RejectedExecutionException e) {
                    System.err.println("[Ochurus] Capacidad maxima alcanzada ("
                            + maxClientes + " activos + " + colaEspera + " en cola). Rechazando cliente.");
                    if (socket != null) {
                        socketsActivos.remove(socket);
                        rechazarYCerrar(socket);
                    }
                } catch (IOException e) {
                    if (ejecutando) {
                        System.err.println("[Ochurus] Error con un cliente: " + e.getMessage());
                    }
                    limpiarSocket(socket);
                } catch (RuntimeException e) {
                    System.err.println("[Ochurus] Error inesperado al aceptar cliente: " + e.getMessage());
                    e.printStackTrace(System.err);
                    limpiarSocket(socket);
                }
            }
        } catch (IOException e) {
            System.err.println("No se pudo abrir el puerto " + puerto + ": " + e.getMessage());
        } finally {
            this.servidorActivo = null;
            apagarPool(pool);
        }
    }

    private void atenderCliente(Socket socket) {
        try {
            if (socket instanceof SSLSocket) {
                ((SSLSocket) socket).startHandshake();
            }
            try (ComunicadorSocket comunicador = new ComunicadorSocket(socket)) {
                Sesion sesion = new BuilderSesion()
                        .setComunicador(comunicador)
                        .setParser(parser)
                        .setSerializer(serializer)
                        .setFactories(factories)
                        .setRequerirNombreInicial(requerirNombreInicial)
                        .build();
                sesion.run();
            }
        } catch (Exception e) {
            System.err.println("[Ochurus] Error en sesion de cliente: " + e.getMessage());
        } finally {
            limpiarSocket(socket);
        }
    }

    private void configurarProtocolosTlsSiAplica(ServerSocket servidor) {
        if (servidor instanceof SSLServerSocket) {
            SSLServerSocket sslServer = (SSLServerSocket) servidor;
            Set<String> soportados = Set.of(sslServer.getSupportedProtocols());
            List<String> habilitados = new ArrayList<>();
            if (soportados.contains("TLSv1.3")) {
                habilitados.add("TLSv1.3");
            }
            if (soportados.contains("TLSv1.2")) {
                habilitados.add("TLSv1.2");
            }
            if (!habilitados.isEmpty()) {
                sslServer.setEnabledProtocols(habilitados.toArray(new String[0]));
            }
        }
    }

    private void rechazarYCerrar(Socket socket) {
        try {
            socket.setSoTimeout(2_000);
            if (socket instanceof SSLSocket) {
                ((SSLSocket) socket).startHandshake();
            }
            String payload = serializer.serializar(
                    Respuesta.error("SERVIDOR_LLENO", MENSAJE_SERVIDOR_LLENO)) + "\r\n";
            OutputStream out = socket.getOutputStream();
            out.write(payload.getBytes(StandardCharsets.UTF_8));
            out.flush();
        } catch (IOException ignorada) {
        } finally {
            cerrarSilencioso(socket);
        }
    }

    private void limpiarSocket(Socket socket) {
        if (socket != null) {
            socketsActivos.remove(socket);
            cerrarSilencioso(socket);
        }
    }

    private void cerrarSilencioso(Socket socket) {
        if (socket != null && !socket.isClosed()) {
            try {
                socket.close();
            } catch (IOException ignorada) {
            }
        }
    }

    private void apagarPool(ExecutorService pool) {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                for (Socket socket : socketsActivos) {
                    cerrarSilencioso(socket);
                }
                pool.shutdownNow();
                pool.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            for (Socket socket : socketsActivos) {
                cerrarSilencioso(socket);
            }
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        } finally {
            socketsActivos.clear();
        }
    }
}
