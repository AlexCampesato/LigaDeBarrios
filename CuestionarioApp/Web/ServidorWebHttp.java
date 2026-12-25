package Web;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import Controladores.Controlador;
import Infraestructura.AppLogger;
import Modelos.SesionUsuario;
import Parser.JsonMensajeParser;
import Parser.JsonRespuestaSerializer;
import Parser.Mensaje;
import Parser.Respuesta;
import Seguridad.Autorizador;
import Sesiones.Contexto;
import validador.ValidadorException;

public class ServidorWebHttp {

    private static final int MAX_BYTES_BODY = 16 * 1024;

    private static final Map<String, ArchivoEstatico> ARCHIVOS_PERMITIDOS = Map.of(
            "/", new ArchivoEstatico("index.html", "text/html; charset=UTF-8"),
            "/index.html", new ArchivoEstatico("index.html", "text/html; charset=UTF-8"),
            "/styles.css", new ArchivoEstatico("styles.css", "text/css; charset=UTF-8"),
            "/app.js", new ArchivoEstatico("app.js", "application/javascript; charset=UTF-8"));

    private record ArchivoEstatico(String nombreArchivo, String contentType) {
    }

    private final String host;
    private final int puerto;
    private final Path directorioWeb;
    private final Map<String, Controlador> controladores;
    private final Duration timeoutSesion;
    private final int maxHilos;
    private final int colaEspera;

    private final JsonMensajeParser parser = new JsonMensajeParser();
    private final JsonRespuestaSerializer serializer = new JsonRespuestaSerializer();
    private final GestorSesionesWeb gestorSesiones = new GestorSesionesWeb();

    private HttpServer server;
    private ThreadPoolExecutor pool;

    public ServidorWebHttp(String host, int puerto, Path directorioWeb,
                           Map<String, Controlador> controladores,
                           Duration timeoutSesion, int maxHilos, int colaEspera) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("El host web no puede estar vacio.");
        }
        if (puerto < 1 || puerto > 65535) {
            throw new IllegalArgumentException("Puerto web invalido: " + puerto);
        }
        if (controladores == null || controladores.isEmpty()) {
            throw new IllegalArgumentException("Debe proveer al menos un controlador para el servidor web.");
        }
        this.host = host.trim();
        this.puerto = puerto;
        this.directorioWeb = (directorioWeb != null) ? directorioWeb : resolverDirectorioWebPorDefecto();
        this.controladores = Map.copyOf(controladores);
        this.timeoutSesion = (timeoutSesion != null) ? timeoutSesion : Duration.ofMinutes(30);
        this.maxHilos = Math.max(8, maxHilos);
        this.colaEspera = Math.max(20, colaEspera);
    }

    public void iniciar() {
        try {
            AtomicInteger contador = new AtomicInteger(1);
            ThreadFactory tf = r -> {
                Thread t = new Thread(r, "cuestionario-web-" + contador.getAndIncrement());
                t.setDaemon(false);
                return t;
            };

            pool = new ThreadPoolExecutor(
                    maxHilos,
                    maxHilos,
                    60L,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(colaEspera),
                    tf,
                    new ThreadPoolExecutor.AbortPolicy());
            pool.allowCoreThreadTimeOut(true);

            server = HttpServer.create(new InetSocketAddress(host, puerto), 50);
            server.createContext("/api/health", this::manejarHealth);
            server.createContext("/api/comando", this::manejarComando);
            server.createContext("/", this::manejarEstaticos);
            server.setExecutor(pool);
            server.start();

            AppLogger.info("ServidorWebHttp.iniciar",
                    "Puente Web HTTP activo en http://" + host + ":" + puerto
                            + " (webDir=" + directorioWeb.toAbsolutePath().normalize() + ")");
        } catch (IOException e) {
            detener();
            throw new IllegalStateException(
                    "No se pudo iniciar el servidor web HTTP en " + host + ":" + puerto + ": " + e.getMessage(), e);
        }
    }

    public void detener() {
        if (server != null) {
            server.stop(1);
            server = null;
        }
        if (pool != null) {
            pool.shutdown();
            try {
                if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
            pool = null;
        }
    }

    public GestorSesionesWeb getGestorSesiones() {
        return gestorSesiones;
    }

    private void manejarHealth(HttpExchange exchange) throws IOException {
        String ip = obtenerIpRemota(exchange);
        try {
            agregarHeadersSeguridad(exchange.getResponseHeaders(), true);
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                enviarJson(exchange, 405, Respuesta.error("METODO_NO_PERMITIDO", "Use GET para /api/health."));
                return;
            }

            Controlador ctrlSistema = controladores.get("sistema");
            if (ctrlSistema == null) {
                enviarJson(exchange, 503, Respuesta.error("SERVICIO_NO_DISPONIBLE", "Controlador de sistema no registrado."));
                return;
            }

            Contexto ctx = new Contexto();
            ctx.setIpCliente(ip);
            String resultado = ctrlSistema.ProcesarMensaje(new Mensaje("sistema", "health", Map.of()), ctx);
            boolean up = resultado != null && resultado.contains("estado=UP");
            enviarJson(exchange, up ? 200 : 503, Respuesta.ok("sistema", "health", resultado));
        } catch (Exception e) {
            AppLogger.error("ServidorWebHttp.health", "-", ip, "Error en /api/health", e);
            enviarJson(exchange, 500, Respuesta.error("ERROR_INTERNO", "Error interno al consultar estado."));
        } finally {
            exchange.close();
        }
    }

    private void manejarComando(HttpExchange exchange) throws IOException {
        String ip = obtenerIpRemota(exchange);
        try {
            agregarHeadersSeguridad(exchange.getResponseHeaders(), true);
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                enviarJson(exchange, 405, Respuesta.error("METODO_NO_PERMITIDO", "Use POST para /api/comando."));
                return;
            }

            String cuerpo = leerCuerpoConLimite(exchange.getRequestBody());
            if (cuerpo == null) {
                enviarJson(exchange, 413, Respuesta.error(
                        "FORMATO_INVALIDO", "El cuerpo supera el limite maximo de " + MAX_BYTES_BODY + " bytes."));
                return;
            }

            Mensaje mensaje;
            try {
                mensaje = parser.parse(cuerpo);
            } catch (IllegalArgumentException e) {
                enviarJson(exchange, 400, Respuesta.error("FORMATO_INVALIDO", e.getMessage()));
                return;
            }

            Controlador controlador = controladores.get(mensaje.getRecurso());
            if (controlador == null) {
                enviarJson(exchange, 404, Respuesta.error(
                        "RECURSO_NO_ENCONTRADO",
                        mensaje.getRecurso(),
                        mensaje.getAccion(),
                        "Recurso no encontrado: " + mensaje.getRecurso()));
                return;
            }

            String tokenRecibido = extraerBearerToken(exchange.getRequestHeaders());
            GestorSesionesWeb.EntradaSesion entradaExistente = gestorSesiones.obtener(tokenRecibido);
            GestorSesionesWeb.EntradaSesion entrada = (entradaExistente != null)
                    ? entradaExistente
                    : new GestorSesionesWeb.EntradaSesion(new Contexto());

            if (esComandoSoloLectura(mensaje)) {
                procesarComandoSoloLectura(exchange, controlador, mensaje, ip, tokenRecibido, entrada);
            } else {
                synchronized (entrada.getLock()) {
                    Contexto ctx = entrada.getContexto();
                    ctx.setIpCliente(ip);
                    ejecutarYResponder(exchange, controlador, mensaje, ip, tokenRecibido, entrada, ctx, true);
                }
            }
        } finally {
            exchange.close();
        }
    }

    /**
     * Comandos de solo lectura que no mutan el Contexto compartido de la sesion:
     * pueden ejecutarse en paralelo sobre un Contexto snapshot por request,
     * evitando que consultas simultaneas (Promise.all) queden en Pending.
     */
    private boolean esComandoSoloLectura(Mensaje mensaje) {
        String recurso = mensaje.getRecurso();
        String accion = mensaje.getAccion();
        if ("copa".equals(recurso) || "reporte".equals(recurso) || "sistema".equals(recurso)) {
            return true;
        }
        if ("barrio".equals(recurso)) {
            return "listar".equals(accion) || "actual".equals(accion);
        }
        if ("auth".equals(recurso)) {
            return "perfil".equals(accion);
        }
        if ("pregunta".equals(recurso)) {
            return "listar".equals(accion);
        }
        return false;
    }

    private void procesarComandoSoloLectura(HttpExchange exchange, Controlador controlador, Mensaje mensaje,
                                            String ip, String tokenRecibido,
                                            GestorSesionesWeb.EntradaSesion entrada) throws IOException {
        Contexto ctxLectura = new Contexto();
        ctxLectura.setIpCliente(ip);
        synchronized (entrada.getLock()) {
            SesionUsuario sesionSnapshot = Autorizador.obtenerSesion(entrada.getContexto());
            if (sesionSnapshot != null) {
                ctxLectura.setAtributo(Autorizador.CLAVE_SESION_USUARIO, sesionSnapshot);
                ctxLectura.setNombreCliente(sesionSnapshot.getUsername());
            }
        }
        ejecutarYResponder(exchange, controlador, mensaje, ip, tokenRecibido, entrada, ctxLectura, false);
    }

    private void ejecutarYResponder(HttpExchange exchange, Controlador controlador, Mensaje mensaje,
                                    String ip, String tokenRecibido, GestorSesionesWeb.EntradaSesion entrada,
                                    Contexto ctx, boolean actualizarSesion) throws IOException {
        try {
            String resultado = controlador.ProcesarMensaje(mensaje, ctx);
            if (actualizarSesion) {
                actualizarEstadoSesionWeb(mensaje, tokenRecibido, entrada);
            }
            enviarJson(exchange, 200, Respuesta.ok(
                    mensaje.getRecurso(),
                    mensaje.getAccion(),
                    resultado != null ? resultado : ""));
        } catch (ValidadorException e) {
            if (tokenRecibido != null && Autorizador.obtenerSesion(ctx) == null) {
                if (!actualizarSesion) {
                    synchronized (entrada.getLock()) {
                        entrada.getContexto().limpiarContexto();
                    }
                }
                gestorSesiones.eliminar(tokenRecibido);
            }
            int status = mapearStatusValidacion(e.getMessage());
            enviarJson(exchange, status, Respuesta.error(
                    "VALIDACION",
                    mensaje.getRecurso(),
                    mensaje.getAccion(),
                    e.getMessage()));
        } catch (IllegalArgumentException e) {
            enviarJson(exchange, 400, Respuesta.error(
                    "VALIDACION",
                    mensaje.getRecurso(),
                    mensaje.getAccion(),
                    e.getMessage()));
        } catch (Exception e) {
            AppLogger.error("ServidorWebHttp.comando",
                    ctx.getNombreCliente() != null ? ctx.getNombreCliente() : "-",
                    ip,
                    "Error interno procesando " + mensaje.getRecurso() + "." + mensaje.getAccion(),
                    e);
            enviarJson(exchange, 500, Respuesta.error(
                    "ERROR_INTERNO",
                    mensaje.getRecurso(),
                    mensaje.getAccion(),
                    "Error interno del servidor."));
        }
    }

    private void actualizarEstadoSesionWeb(Mensaje mensaje, String tokenAnterior,
                                           GestorSesionesWeb.EntradaSesion entrada) {
        if (!"auth".equals(mensaje.getRecurso())) {
            return;
        }
        String accion = mensaje.getAccion();
        if ("logout".equals(accion)) {
            gestorSesiones.eliminar(tokenAnterior);
            return;
        }
        if ("login".equals(accion) || "registro".equals(accion)
                || "invitado".equals(accion) || "entrarcomoinvitado".equals(accion)) {
            if (tokenAnterior != null) {
                gestorSesiones.eliminar(tokenAnterior);
            }
            SesionUsuario nueva = Autorizador.obtenerSesion(entrada.getContexto());
            if (nueva != null) {
                gestorSesiones.registrar(nueva.getToken(), entrada, timeoutSesion);
            }
        }
    }

    private int mapearStatusValidacion(String mensajeError) {
        if (mensajeError == null) {
            return 400;
        }
        String lower = mensajeError.toLowerCase(Locale.ROOT);
        if (lower.contains("demasiados intentos fallidos")) {
            return 429;
        }
        if (lower.contains("debe iniciar sesion")
                || lower.contains("expiro por inactividad")
                || lower.contains("credenciales invalidas")) {
            return 401;
        }
        if (lower.contains("acceso denegado") || lower.contains("requiere rol admin")) {
            return 403;
        }
        return 400;
    }

    private void manejarEstaticos(HttpExchange exchange) throws IOException {
        try {
            agregarHeadersSeguridad(exchange.getResponseHeaders(), false);
            String metodo = exchange.getRequestMethod();
            if (!"GET".equalsIgnoreCase(metodo) && !"HEAD".equalsIgnoreCase(metodo)) {
                enviarTexto(exchange, 405, "text/plain; charset=UTF-8", "Metodo no permitido.");
                return;
            }

            String ruta = exchange.getRequestURI().getPath();
            ArchivoEstatico recurso = ARCHIVOS_PERMITIDOS.get(ruta);
            if (recurso == null) {
                enviarTexto(exchange, 404, "text/plain; charset=UTF-8", "Recurso no encontrado.");
                return;
            }

            Path archivo = directorioWeb.resolve(recurso.nombreArchivo()).normalize();
            if (!archivo.startsWith(directorioWeb.normalize()) || !Files.isRegularFile(archivo)) {
                enviarTexto(exchange, 404, "text/plain; charset=UTF-8", "Archivo web no disponible.");
                return;
            }

            byte[] contenido = Files.readAllBytes(archivo);
            exchange.getResponseHeaders().set("Content-Type", recurso.contentType());
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            if ("HEAD".equalsIgnoreCase(metodo)) {
                exchange.sendResponseHeaders(200, -1);
            } else {
                exchange.sendResponseHeaders(200, contenido.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(contenido);
                }
            }
        } finally {
            exchange.close();
        }
    }

    private void agregarHeadersSeguridad(Headers headers, boolean esApi) {
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "no-referrer");
        if (esApi) {
            headers.set("Cache-Control", "no-store");
        }
    }

    private void enviarJson(HttpExchange exchange, int status, Respuesta respuesta) throws IOException {
        byte[] bytes = serializer.serializar(respuesta).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private void enviarTexto(HttpExchange exchange, int status, String contentType, String texto) throws IOException {
        byte[] bytes = texto.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private String leerCuerpoConLimite(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[2048];
        int leidos;
        int total = 0;
        while ((leidos = in.read(chunk)) != -1) {
            total += leidos;
            if (total > MAX_BYTES_BODY) {
                return null;
            }
            buffer.write(chunk, 0, leidos);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private String extraerBearerToken(Headers headers) {
        String auth = headers.getFirst("Authorization");
        if (auth == null) {
            return null;
        }
        String trimmed = auth.trim();
        if (trimmed.length() > 7 && trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = trimmed.substring(7).trim();
            return token.isEmpty() ? null : token;
        }
        return null;
    }

    private String obtenerIpRemota(HttpExchange exchange) {
        if (exchange == null) {
            return "desconocida";
        }
        return resolverIpCliente(exchange.getRemoteAddress(), exchange.getRequestHeaders());
    }

    /**
     * Resuelve la IP real del cliente HTTP:
     * - Si la conexion TCP entra desde loopback (ej. Cloudflare Quick Tunnel local en 127.0.0.1 o ::1),
     *   prioriza CF-Connecting-IP (si es una IP valida) y luego la primera IP valida de X-Forwarded-For.
     * - Si la conexion NO entra desde loopback (ej. trafico directo por WiFi/LAN), ignora esos headers
     *   para evitar falsificacion de IP (spoofing) en rate limiting y logs.
     */
    public static String resolverIpCliente(InetSocketAddress remoteAddress, Headers requestHeaders) {
        if (remoteAddress == null || remoteAddress.getAddress() == null) {
            return "desconocida";
        }
        return resolverIpCliente(remoteAddress.getAddress().getHostAddress(), requestHeaders);
    }

    public static String resolverIpCliente(String ipRemota, Headers requestHeaders) {
        if (ipRemota == null || ipRemota.isBlank()) {
            return "desconocida";
        }
        String ipRemotaLimpia = ipRemota.trim();
        if (!esIpLoopback(ipRemotaLimpia) || requestHeaders == null) {
            return ipRemotaLimpia;
        }

        String cfConnectingIp = normalizarIpValida(requestHeaders.getFirst("CF-Connecting-IP"));
        if (cfConnectingIp != null) {
            return cfConnectingIp;
        }

        List<String> xffValores = requestHeaders.get("X-Forwarded-For");
        if (xffValores != null) {
            for (String headerValor : xffValores) {
                if (headerValor == null || headerValor.isBlank()) {
                    continue;
                }
                String[] candidatos = headerValor.split(",");
                for (String candidato : candidatos) {
                    String ipValida = normalizarIpValida(candidato);
                    if (ipValida != null) {
                        return ipValida;
                    }
                }
            }
        }

        return ipRemotaLimpia;
    }

    public static boolean esIpLoopback(String ip) {
        if (ip == null || ip.isBlank()) {
            return false;
        }
        String limpia = ip.trim();
        int idxZona = limpia.indexOf('%');
        if (idxZona > 0) {
            limpia = limpia.substring(0, idxZona);
        }
        if ("127.0.0.1".equals(limpia)
                || "::1".equals(limpia)
                || "0:0:0:0:0:0:0:1".equals(limpia)) {
            return true;
        }
        String normalizada = normalizarIpValida(limpia);
        if (normalizada == null) {
            return false;
        }
        try {
            return InetAddress.getByName(normalizada).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    public static String normalizarIpValida(String valor) {
        if (valor == null) {
            return null;
        }
        String limpia = valor.trim();
        if (limpia.isEmpty() || limpia.length() > 45) {
            return null;
        }
        if (esIpv4Valida(limpia)) {
            return limpia;
        }
        if (esIpv6Valida(limpia)) {
            return limpia.toLowerCase(Locale.ROOT);
        }
        return null;
    }

    private static boolean esIpv4Valida(String s) {
        int len = s.length();
        if (len < 7 || len > 15) {
            return false;
        }
        int octetos = 0;
        int inicio = 0;
        for (int i = 0; i <= len; i++) {
            if (i == len || s.charAt(i) == '.') {
                int segLen = i - inicio;
                if (segLen < 1 || segLen > 3) {
                    return false;
                }
                if (segLen > 1 && s.charAt(inicio) == '0') {
                    return false;
                }
                int valor = 0;
                for (int j = inicio; j < i; j++) {
                    char c = s.charAt(j);
                    if (c < '0' || c > '9') {
                        return false;
                    }
                    valor = valor * 10 + (c - '0');
                }
                if (valor > 255) {
                    return false;
                }
                octetos++;
                inicio = i + 1;
            }
        }
        return octetos == 4;
    }

    private static boolean esIpv6Valida(String s) {
        int len = s.length();
        if (len < 2 || len > 45 || s.indexOf(':') < 0) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            boolean hex = (c >= '0' && c <= '9')
                    || (c >= 'a' && c <= 'f')
                    || (c >= 'A' && c <= 'F');
            if (!hex && c != ':' && c != '.') {
                return false;
            }
        }
        if (s.contains(":::")) {
            return false;
        }
        if ((s.charAt(0) == ':' && !s.startsWith("::"))
                || (s.charAt(len - 1) == ':' && !s.endsWith("::"))) {
            return false;
        }

        String hexSolo = s;
        if (s.indexOf('.') >= 0) {
            int ultimoColon = s.lastIndexOf(':');
            if (ultimoColon < 0) {
                return false;
            }
            String parteIpv4 = s.substring(ultimoColon + 1);
            if (!esIpv4Valida(parteIpv4)) {
                return false;
            }
            hexSolo = s.substring(0, ultimoColon + 1) + "0:0";
        }

        int primeraCompresion = hexSolo.indexOf("::");
        if (primeraCompresion >= 0) {
            if (hexSolo.indexOf("::", primeraCompresion + 2) >= 0) {
                return false;
            }
            String izquierda = hexSolo.substring(0, primeraCompresion);
            String derecha = hexSolo.substring(primeraCompresion + 2);
            int gruposIzq = contarGruposHexIpv6(izquierda);
            int gruposDer = contarGruposHexIpv6(derecha);
            if (gruposIzq < 0 || gruposDer < 0) {
                return false;
            }
            return (gruposIzq + gruposDer) <= 7;
        }

        return contarGruposHexIpv6(hexSolo) == 8;
    }

    private static int contarGruposHexIpv6(String parte) {
        if (parte.isEmpty()) {
            return 0;
        }
        String[] grupos = parte.split(":", -1);
        for (String grupo : grupos) {
            int gLen = grupo.length();
            if (gLen < 1 || gLen > 4) {
                return -1;
            }
            for (int i = 0; i < gLen; i++) {
                char c = grupo.charAt(i);
                boolean hex = (c >= '0' && c <= '9')
                        || (c >= 'a' && c <= 'f')
                        || (c >= 'A' && c <= 'F');
                if (!hex) {
                    return -1;
                }
            }
        }
        return grupos.length;
    }

    public static Path resolverDirectorioWebPorDefecto() {
        Path local = Path.of("frontend");
        if (Files.isDirectory(local)) {
            return local;
        }
        Path desdeRaiz = Path.of("CuestionarioApp", "frontend");
        if (Files.isDirectory(desdeRaiz)) {
            return desdeRaiz;
        }
        return desdeRaiz;
    }
}
