package Tests;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.LogRecord;

import com.sun.net.httpserver.Headers;

import Builder.BuilderServiceLocator;
import Contenedores.ContenedorUsuarios;
import Controladores.Controlador;
import Controladores.ControladorAuth;
import Controladores.ControladorSistema;
import Infraestructura.AppLogger;
import Modelos.Rol;
import Seguridad.ControladorIntentosLogin;
import Seguridad.PasswordHasher;
import Servicios.ServiceLocator;
import Web.ServidorWebHttp;

public class Etapa13Tests {

    private static int pasadas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== Etapa13Tests: Resolucion segura de IP (Cloudflare Tunnel / Loopback) ===");

        probarLoopbackCfConnectingIp();
        probarLoopbackXForwardedFor();
        probarFallbackLoopbackYValoresInvalidos();
        probarNoLoopbackIgnoraHeadersFalsos();
        probarValidacionIps();
        probarIntegracionHttpRateLimitYLogs();

        System.out.println();
        System.out.println("Resultado Etapa13Tests: " + pasadas + "/" + (pasadas + fallidas) + " aserciones OK.");
        if (fallidas > 0) {
            throw new AssertionError("Fallaron " + fallidas + " aserciones en Etapa13Tests.");
        }
    }

    private static void probarLoopbackCfConnectingIp() throws Exception {
        Headers h1 = new Headers();
        h1.add("CF-Connecting-IP", "198.51.100.25");
        assertEquals("198.51.100.25",
                ServidorWebHttp.resolverIpCliente("127.0.0.1", h1),
                "127.0.0.1 debe leer CF-Connecting-IP IPv4");

        Headers hPrioridad = new Headers();
        hPrioridad.add("CF-Connecting-IP", "198.51.100.25");
        hPrioridad.add("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        assertEquals("198.51.100.25",
                ServidorWebHttp.resolverIpCliente("127.0.0.1", hPrioridad),
                "CF-Connecting-IP debe tener prioridad sobre X-Forwarded-For desde loopback");

        Headers hIpv6 = new Headers();
        hIpv6.add("cf-connecting-ip", " 2001:DB8::42 ");
        assertEquals("2001:db8::42",
                ServidorWebHttp.resolverIpCliente("::1", hIpv6),
                "::1 debe aceptar CF-Connecting-IP IPv6 (case-insensitive y normalizado)");

        Headers hExpandido = new Headers();
        hExpandido.add("CF-Connecting-IP", "203.0.113.77");
        assertEquals("203.0.113.77",
                ServidorWebHttp.resolverIpCliente("0:0:0:0:0:0:0:1", hExpandido),
                "0:0:0:0:0:0:0:1 debe tratarse como loopback y leer CF-Connecting-IP");

        Headers hZona = new Headers();
        hZona.add("CF-Connecting-IP", "198.51.100.9");
        assertEquals("198.51.100.9",
                ServidorWebHttp.resolverIpCliente("0:0:0:0:0:0:0:1%0", hZona),
                "Loopback IPv6 con zone id (%0) debe tratarse como loopback");

        InetSocketAddress addrLoopback = new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 54321);
        assertEquals("198.51.100.25",
                ServidorWebHttp.resolverIpCliente(addrLoopback, h1),
                "InetSocketAddress loopback debe resolver CF-Connecting-IP");
    }

    private static void probarLoopbackXForwardedFor() {
        Headers hXff = new Headers();
        hXff.add("X-Forwarded-For", "203.0.113.10, 198.51.100.1, 127.0.0.1");
        assertEquals("203.0.113.10",
                ServidorWebHttp.resolverIpCliente("127.0.0.1", hXff),
                "Sin CF-Connecting-IP debe tomar la primera IP valida de X-Forwarded-For");

        Headers hCfVacio = new Headers();
        hCfVacio.add("CF-Connecting-IP", "   ");
        hCfVacio.add("X-Forwarded-For", "2001:db8::99, 198.51.100.4");
        assertEquals("2001:db8::99",
                ServidorWebHttp.resolverIpCliente("::1", hCfVacio),
                "Con CF-Connecting-IP vacio debe usar X-Forwarded-For");

        Headers hCfInvalido = new Headers();
        hCfInvalido.add("CF-Connecting-IP", "no-es-una-ip.local");
        hCfInvalido.add("X-Forwarded-For", "unknown, 999.1.1.1, 198.51.100.88, 203.0.113.1");
        assertEquals("198.51.100.88",
                ServidorWebHttp.resolverIpCliente("0:0:0:0:0:0:0:1", hCfInvalido),
                "Con CF-Connecting-IP invalido debe tomar la primera IP valida de X-Forwarded-For");

        Headers hMultiplesLineas = new Headers();
        hMultiplesLineas.add("X-Forwarded-For", "invalida");
        hMultiplesLineas.add("X-Forwarded-For", "198.51.100.55, 198.51.100.56");
        assertEquals("198.51.100.55",
                ServidorWebHttp.resolverIpCliente("127.0.0.1", hMultiplesLineas),
                "Con multiples headers X-Forwarded-For debe tomar la primera IP valida");
    }

    private static void probarFallbackLoopbackYValoresInvalidos() {
        assertEquals("127.0.0.1",
                ServidorWebHttp.resolverIpCliente("127.0.0.1", new Headers()),
                "Sin headers de proxy desde 127.0.0.1 debe hacer fallback a 127.0.0.1");

        Headers hTodosInvalidos = new Headers();
        hTodosInvalidos.add("CF-Connecting-IP", "256.0.0.1");
        hTodosInvalidos.add("X-Forwarded-For", "unknown, 1.2.3.4:8080, 01.2.3.4, localhost");
        assertEquals("::1",
                ServidorWebHttp.resolverIpCliente("::1", hTodosInvalidos),
                "Con headers invalidos debe hacer fallback a la IP remota (::1)");

        assertEquals("0:0:0:0:0:0:0:1",
                ServidorWebHttp.resolverIpCliente("0:0:0:0:0:0:0:1", null),
                "Con headers null debe hacer fallback a la IP remota");

        assertEquals("desconocida",
                ServidorWebHttp.resolverIpCliente((InetSocketAddress) null, new Headers()),
                "RemoteAddress null debe devolver desconocida");
    }

    private static void probarNoLoopbackIgnoraHeadersFalsos() throws Exception {
        Headers spoof = new Headers();
        spoof.add("CF-Connecting-IP", "203.0.113.5");
        spoof.add("X-Forwarded-For", "198.51.100.7");

        assertEquals("192.168.1.50",
                ServidorWebHttp.resolverIpCliente("192.168.1.50", spoof),
                "IP de WiFi local (192.168.1.50) debe ignorar CF-Connecting-IP y X-Forwarded-For");

        assertEquals("10.0.0.15",
                ServidorWebHttp.resolverIpCliente("10.0.0.15", spoof),
                "IP LAN 10.x debe ignorar headers de proxy falsificados");

        assertEquals("172.16.4.8",
                ServidorWebHttp.resolverIpCliente("172.16.4.8", spoof),
                "IP LAN 172.16.x debe ignorar headers de proxy falsificados");

        Headers spoofLoopback = new Headers();
        spoofLoopback.add("CF-Connecting-IP", "127.0.0.1");
        spoofLoopback.add("X-Forwarded-For", "::1");
        assertEquals("203.0.113.200",
                ServidorWebHttp.resolverIpCliente("203.0.113.200", spoofLoopback),
                "IP publica debe ignorar intentos de spoofing hacia loopback");

        assertEquals("fe80::1234",
                ServidorWebHttp.resolverIpCliente("fe80::1234", spoof),
                "IPv6 link-local no loopback debe ignorar headers de proxy");

        InetSocketAddress addrWifi = new InetSocketAddress(InetAddress.getByName("192.168.1.42"), 50123);
        assertEquals("192.168.1.42",
                ServidorWebHttp.resolverIpCliente(addrWifi, spoof),
                "InetSocketAddress no loopback debe devolver su getHostAddress real");
    }

    private static void probarValidacionIps() {
        assertTrue(ServidorWebHttp.esIpLoopback("127.0.0.1"), "127.0.0.1 es loopback");
        assertTrue(ServidorWebHttp.esIpLoopback("::1"), "::1 es loopback");
        assertTrue(ServidorWebHttp.esIpLoopback("0:0:0:0:0:0:0:1"), "0:0:0:0:0:0:0:1 es loopback");
        assertFalse(ServidorWebHttp.esIpLoopback("192.168.1.1"), "192.168.1.1 no es loopback");
        assertFalse(ServidorWebHttp.esIpLoopback("localhost"), "hostname localhost no es IP loopback valida");

        assertEquals("0.0.0.0", ServidorWebHttp.normalizarIpValida("0.0.0.0"), "0.0.0.0 valida");
        assertEquals("255.255.255.255", ServidorWebHttp.normalizarIpValida("255.255.255.255"), "255.255.255.255 valida");
        assertEquals("::ffff:192.0.2.128", ServidorWebHttp.normalizarIpValida("::FFFF:192.0.2.128"), "IPv4-mapped IPv6 valida");
        assertEquals("2001:db8:85a3::8a2e:370:7334",
                ServidorWebHttp.normalizarIpValida("2001:db8:85a3::8a2e:370:7334"), "IPv6 comprimida valida");

        assertNull(ServidorWebHttp.normalizarIpValida("256.1.1.1"), "Octeto > 255 invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("01.2.3.4"), "Cero a la izquierda en IPv4 invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("1.2.3"), "IPv4 incompleta invalida");
        assertNull(ServidorWebHttp.normalizarIpValida("1.2.3.4:80"), "IPv4 con puerto invalida");
        assertNull(ServidorWebHttp.normalizarIpValida("1.2.3.4\r\nX-Test: 1"), "Inyeccion CRLF invalida");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8::1::2"), "Doble compresion :: invalida");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8:::1"), "Triple colon ::: invalido");
        assertNull(ServidorWebHttp.normalizarIpValida(":2001:db8::1"), "Colon inicial simple invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8::1:"), "Colon final simple invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8::12345"), "Grupo IPv6 > 4 hex invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8::g1"), "Caracter no hex en IPv6 invalido");
        assertNull(ServidorWebHttp.normalizarIpValida("[2001:db8::1]"), "IPv6 con corchetes invalida");
        assertNull(ServidorWebHttp.normalizarIpValida("2001:db8::1%eth0"), "IPv6 con zone id en header invalida");
    }

    private static void probarIntegracionHttpRateLimitYLogs() throws Exception {
        int puerto = buscarPuertoLibre();
        ContenedorUsuarios usuarios = new ContenedorUsuarios();
        usuarios.crear("jugador1", PasswordHasher.hash("claveSegura123"), Rol.JUGADOR);
        usuarios.crear("jugador2", PasswordHasher.hash("claveSegura456"), Rol.JUGADOR);

        ControladorIntentosLogin intentosLogin = new ControladorIntentosLogin(3, 300, 300);
        ServiceLocator sl = new BuilderServiceLocator()
                .agregar("usuarios", usuarios)
                .agregar("intentosLogin", intentosLogin)
                .build();

        Map<String, Controlador> controladores = Map.of(
                "auth", new ControladorAuth(sl, intentosLogin),
                "sistema", new ControladorSistema(sl, "MEMORIA", false, () -> true, Instant.now(), Duration.ZERO));

        List<String> logsCapturados = Collections.synchronizedList(new ArrayList<>());
        Handler handlerMemoria = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (record != null && record.getMessage() != null) {
                    logsCapturados.add(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };

        ServidorWebHttp servidor = new ServidorWebHttp(
                "127.0.0.1",
                puerto,
                ServidorWebHttp.resolverDirectorioWebPorDefecto(),
                controladores,
                Duration.ofMinutes(15),
                8,
                20);

        AppLogger.agregarHandler(handlerMemoria);
        servidor.iniciar();
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(5))
                    .build();
            String baseUrl = "http://127.0.0.1:" + puerto;

            // 1. Cliente A (CF-Connecting-IP: 198.51.100.11) falla 3 veces -> 4to intento bloqueado (429)
            String bodyFalloA = "{\"recurso\":\"auth\",\"accion\":\"login\",\"parametros\":{\"username\":\"jugador1\",\"password\":\"incorrecta\"}}";
            for (int i = 0; i < 3; i++) {
                HttpResponse<String> r = postComando(client, baseUrl, bodyFalloA,
                        Map.of("CF-Connecting-IP", "198.51.100.11"));
                assertEquals(401, r.statusCode(), "Intento fallido #" + (i + 1) + " debe devolver 401");
            }
            HttpResponse<String> rBloqueado = postComando(client, baseUrl, bodyFalloA,
                    Map.of("CF-Connecting-IP", "198.51.100.11"));
            assertEquals(429, rBloqueado.statusCode(), "4to intento de la misma CF-Connecting-IP debe devolver 429");

            // 2. Cliente B (CF-Connecting-IP: 198.51.100.22) entra por el MISMO loopback 127.0.0.1
            // y puede loguearse normalmente (no quedo bloqueado por Cliente A)
            String bodyOkB = "{\"recurso\":\"auth\",\"accion\":\"login\",\"parametros\":{\"username\":\"jugador1\",\"password\":\"claveSegura123\"}}";
            HttpResponse<String> rOkB = postComando(client, baseUrl, bodyOkB,
                    Map.of("CF-Connecting-IP", "198.51.100.22"));
            assertEquals(200, rOkB.statusCode(), "Otro cliente con distinta CF-Connecting-IP no debe quedar bloqueado");
            assertTrue(rOkB.body().contains("AUTH_OK"), "Login de Cliente B debe devolver AUTH_OK");

            // 3. Cliente C via X-Forwarded-For sin CF-Connecting-IP
            String bodyOkC = "{\"recurso\":\"auth\",\"accion\":\"login\",\"parametros\":{\"username\":\"jugador2\",\"password\":\"claveSegura456\"}}";
            HttpResponse<String> rOkC = postComando(client, baseUrl, bodyOkC,
                    Map.of("X-Forwarded-For", "203.0.113.33, 198.51.100.99"));
            assertEquals(200, rOkC.statusCode(), "Login con X-Forwarded-For desde loopback debe responder 200");

            // 4. Healthcheck con CF-Connecting-IP
            HttpRequest healthReq = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/health"))
                    .header("CF-Connecting-IP", "203.0.113.44")
                    .GET()
                    .build();
            HttpResponse<String> rHealth = client.send(healthReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, rHealth.statusCode(), "GET /api/health debe responder 200");

            // 5. Request directa desde loopback sin headers de proxy -> fallback a 127.0.0.1 en logs
            HttpResponse<String> rDirecto = postComando(client, baseUrl, bodyOkC, Map.of());
            assertEquals(200, rDirecto.statusCode(), "Login directo por loopback sin headers debe responder 200");

            // Verificar que los logs registraron cada IP real resuelta
            assertTrue(algunLogContiene(logsCapturados, "ip=198.51.100.11"),
                    "AppLogger debe registrar la IP de CF-Connecting-IP en intentos fallidos/bloqueo");
            assertTrue(algunLogContiene(logsCapturados, "ip=198.51.100.22"),
                    "AppLogger debe registrar la IP de CF-Connecting-IP en login exitoso");
            assertTrue(algunLogContiene(logsCapturados, "ip=203.0.113.33"),
                    "AppLogger debe registrar la primera IP valida de X-Forwarded-For");
            assertTrue(algunLogContiene(logsCapturados, "ip=203.0.113.44"),
                    "AppLogger debe registrar la IP de CF-Connecting-IP en /api/health");
            assertTrue(algunLogContiene(logsCapturados, "ip=127.0.0.1"),
                    "AppLogger debe registrar 127.0.0.1 cuando no hay headers de proxy");
        } finally {
            servidor.detener();
            AppLogger.removerHandler(handlerMemoria);
        }
    }

    private static HttpResponse<String> postComando(HttpClient client, String baseUrl, String jsonBody,
                                                    Map<String, String> headers) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/comando"))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            builder.header(entry.getKey(), entry.getValue());
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static boolean algunLogContiene(List<String> logs, String fragmento) {
        synchronized (logs) {
            for (String log : logs) {
                if (log != null && log.contains(fragmento)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int buscarPuertoLibre() throws Exception {
        try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            return socket.getLocalPort();
        }
    }

    private static void assertEquals(Object esperado, Object actual, String mensaje) {
        if (esperado == null ? actual == null : esperado.equals(actual)) {
            pasadas++;
        } else {
            fallidas++;
            System.err.println("[FAIL] " + mensaje + " | esperado=" + esperado + " actual=" + actual);
        }
    }

    private static void assertTrue(boolean condicion, String mensaje) {
        if (condicion) {
            pasadas++;
        } else {
            fallidas++;
            System.err.println("[FAIL] " + mensaje + " | esperado=true actual=false");
        }
    }

    private static void assertFalse(boolean condicion, String mensaje) {
        assertTrue(!condicion, mensaje);
    }

    private static void assertNull(Object valor, String mensaje) {
        if (valor == null) {
            pasadas++;
        } else {
            fallidas++;
            System.err.println("[FAIL] " + mensaje + " | esperado=null actual=" + valor);
        }
    }
}
