package Configuracion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class ConfiguracionServidor {

    public static final String ENV_PORT = "CUESTIONARIO_SERVER_PORT";
    public static final String ENV_MAX_CLIENTES = "CUESTIONARIO_MAX_CLIENTES";
    public static final String ENV_COLA_ESPERA = "CUESTIONARIO_COLA_ESPERA";
    public static final String ENV_SOCKET_TIMEOUT_MS = "CUESTIONARIO_SOCKET_TIMEOUT_MS";
    public static final String ENV_TLS_ENABLED = "CUESTIONARIO_TLS_ENABLED";
    public static final String ENV_TLS_KEYSTORE_PATH = "CUESTIONARIO_TLS_KEYSTORE_PATH";
    public static final String ENV_TLS_KEYSTORE_PASSWORD = "CUESTIONARIO_TLS_KEYSTORE_PASSWORD";
    public static final String ENV_AUTH_MAX_INTENTOS = "CUESTIONARIO_AUTH_MAX_INTENTOS";
    public static final String ENV_AUTH_VENTANA_SEG = "CUESTIONARIO_AUTH_VENTANA_SEG";
    public static final String ENV_AUTH_BLOQUEO_SEG = "CUESTIONARIO_AUTH_BLOQUEO_SEG";
    public static final String ENV_SESSION_TIMEOUT_MIN = "CUESTIONARIO_SESSION_TIMEOUT_MIN";
    public static final String ENV_LOGS_DIR = "CUESTIONARIO_LOGS_DIR";
    public static final String ENV_LOGS_LEVEL = "CUESTIONARIO_LOGS_LEVEL";
    public static final String ENV_WEB_ENABLED = "CUESTIONARIO_WEB_ENABLED";
    public static final String ENV_WEB_HOST = "CUESTIONARIO_WEB_HOST";
    public static final String ENV_WEB_PORT = "CUESTIONARIO_WEB_PORT";

    private final int puerto;
    private final int maxClientes;
    private final int colaEspera;
    private final int socketTimeoutMs;
    private final boolean tlsEnabled;
    private final String tlsKeystorePath;
    private final String tlsKeystorePassword;
    private final int authMaxIntentosFallidos;
    private final int authVentanaSegundos;
    private final int authBloqueoSegundos;
    private final int sessionTimeoutMinutes;
    private final String logsDir;
    private final String logsLevel;
    private final boolean webEnabled;
    private final String webHost;
    private final int webPort;
    private final String origen;

    private ConfiguracionServidor(
            int puerto,
            int maxClientes,
            int colaEspera,
            int socketTimeoutMs,
            boolean tlsEnabled,
            String tlsKeystorePath,
            String tlsKeystorePassword,
            int authMaxIntentosFallidos,
            int authVentanaSegundos,
            int authBloqueoSegundos,
            int sessionTimeoutMinutes,
            String logsDir,
            String logsLevel,
            boolean webEnabled,
            String webHost,
            int webPort,
            String origen) {
        this.puerto = puerto;
        this.maxClientes = maxClientes;
        this.colaEspera = colaEspera;
        this.socketTimeoutMs = socketTimeoutMs;
        this.tlsEnabled = tlsEnabled;
        this.tlsKeystorePath = tlsKeystorePath;
        this.tlsKeystorePassword = tlsKeystorePassword;
        this.authMaxIntentosFallidos = authMaxIntentosFallidos;
        this.authVentanaSegundos = authVentanaSegundos;
        this.authBloqueoSegundos = authBloqueoSegundos;
        this.sessionTimeoutMinutes = sessionTimeoutMinutes;
        this.logsDir = logsDir;
        this.logsLevel = logsLevel;
        this.webEnabled = webEnabled;
        this.webHost = webHost;
        this.webPort = webPort;
        this.origen = origen;
    }

    public static ConfiguracionServidor cargar() {
        return cargar(System.getenv(), resolverArchivoPorDefecto());
    }

    public static ConfiguracionServidor cargar(Map<String, String> env, Path archivoProperties) {
        Properties props = new Properties();
        String origenArchivo = null;

        if (archivoProperties != null && Files.isRegularFile(archivoProperties)) {
            try (InputStream in = Files.newInputStream(archivoProperties)) {
                props.load(in);
                origenArchivo = archivoProperties.toAbsolutePath().normalize().toString();
            } catch (IOException e) {
                throw new IllegalStateException(
                        "No se pudo leer el archivo de configuracion del servidor: " + archivoProperties, e);
            }
        }

        int puerto = leerInt(env, ENV_PORT, props, "server.port", 8080, 1, 65535);
        int maxClientes = leerInt(env, ENV_MAX_CLIENTES, props, "server.maxClientes", 50, 1, 10_000);
        int colaEspera = leerInt(env, ENV_COLA_ESPERA, props, "server.colaEspera", 20, 0, 10_000);
        int socketTimeoutMs = leerInt(env, ENV_SOCKET_TIMEOUT_MS, props, "server.socket.timeoutMs", 300_000, 1_000, 3_600_000);

        boolean tlsEnabled = leerBoolean(env, ENV_TLS_ENABLED, props, "server.tls.enabled", false);
        String tlsKeystorePath = obtenerValor(env, ENV_TLS_KEYSTORE_PATH, props, "server.tls.keystore.path");
        String tlsKeystorePassword = obtenerValorSinTrim(env, ENV_TLS_KEYSTORE_PASSWORD, props, "server.tls.keystore.password");

        if (tlsEnabled) {
            if (tlsKeystorePath == null || tlsKeystorePath.isBlank()) {
                throw new IllegalStateException(
                        "TLS esta habilitado pero falta configurar 'server.tls.keystore.path' o " + ENV_TLS_KEYSTORE_PATH + ".");
            }
            if (tlsKeystorePassword == null || tlsKeystorePassword.isEmpty()) {
                throw new IllegalStateException(
                        "TLS esta habilitado pero falta configurar 'server.tls.keystore.password' o " + ENV_TLS_KEYSTORE_PASSWORD + ".");
            }
        }

        int authMaxIntentos = leerInt(env, ENV_AUTH_MAX_INTENTOS, props, "server.auth.maxIntentosFallidos", 5, 1, 100);
        int authVentanaSeg = leerInt(env, ENV_AUTH_VENTANA_SEG, props, "server.auth.ventanaSegundos", 300, 1, 86_400);
        int authBloqueoSeg = leerInt(env, ENV_AUTH_BLOQUEO_SEG, props, "server.auth.bloqueoSegundos", 300, 1, 86_400);
        int sessionTimeoutMin = leerInt(env, ENV_SESSION_TIMEOUT_MIN, props, "server.session.timeoutMinutes", 30, 1, 1_440);

        String logsDir = obtenerValor(env, ENV_LOGS_DIR, props, "server.logs.dir");
        if (logsDir == null || logsDir.isBlank()) {
            logsDir = "logs";
        }
        String logsLevel = obtenerValor(env, ENV_LOGS_LEVEL, props, "server.logs.level");
        logsLevel = (logsLevel == null || logsLevel.isBlank()) ? "INFO" : logsLevel.trim().toUpperCase(Locale.ROOT);
        if (!"INFO".equals(logsLevel) && !"WARN".equals(logsLevel) && !"ERROR".equals(logsLevel)) {
            throw new IllegalArgumentException("Nivel de log invalido: '" + logsLevel + "'. Use INFO, WARN o ERROR.");
        }

        boolean webEnabled = leerBoolean(env, ENV_WEB_ENABLED, props, "server.web.enabled", true);
        String webHost = obtenerValor(env, ENV_WEB_HOST, props, "server.web.host");
        if (webHost == null || webHost.isBlank()) {
            webHost = "0.0.0.0";
        }
        int webPort = leerInt(env, ENV_WEB_PORT, props, "server.web.port", 8081, 1, 65535);
        if (webEnabled && webPort == puerto) {
            throw new IllegalArgumentException(
                    "server.web.port no puede coincidir con server.port (" + puerto + ").");
        }

        String origen = (origenArchivo != null) ? origenArchivo : "defaults / variables de entorno";

        return new ConfiguracionServidor(
                puerto,
                maxClientes,
                colaEspera,
                socketTimeoutMs,
                tlsEnabled,
                tlsKeystorePath != null ? tlsKeystorePath.trim() : null,
                tlsKeystorePassword != null ? tlsKeystorePassword : "",
                authMaxIntentos,
                authVentanaSeg,
                authBloqueoSeg,
                sessionTimeoutMin,
                logsDir.trim(),
                logsLevel,
                webEnabled,
                webHost.trim(),
                webPort,
                origen);
    }

    private static Path resolverArchivoPorDefecto() {
        Path candidatoLocal = Path.of("config", "server.properties");
        if (Files.isRegularFile(candidatoLocal)) {
            return candidatoLocal;
        }
        Path candidatoRaiz = Path.of("CuestionarioApp", "config", "server.properties");
        if (Files.isRegularFile(candidatoRaiz)) {
            return candidatoRaiz;
        }
        return null;
    }

    private static String obtenerValor(Map<String, String> env, String envKey, Properties props, String propKey) {
        if (env != null && tieneValor(env.get(envKey))) {
            return env.get(envKey).trim();
        }
        String deArchivo = props.getProperty(propKey);
        return tieneValor(deArchivo) ? deArchivo.trim() : null;
    }

    private static String obtenerValorSinTrim(Map<String, String> env, String envKey, Properties props, String propKey) {
        if (env != null && env.get(envKey) != null && !env.get(envKey).isEmpty()) {
            return env.get(envKey);
        }
        String deArchivo = props.getProperty(propKey);
        return (deArchivo != null && !deArchivo.isEmpty()) ? deArchivo : null;
    }

    private static boolean tieneValor(String v) {
        return v != null && !v.trim().isEmpty();
    }

    private static int leerInt(Map<String, String> env, String envKey, Properties props, String propKey,
                               int defecto, int min, int max) {
        String raw = obtenerValor(env, envKey, props, propKey);
        if (raw == null) {
            return defecto;
        }
        try {
            int val = Integer.parseInt(raw);
            if (val < min || val > max) {
                throw new IllegalArgumentException(
                        propKey + " fuera de rango (" + min + ".." + max + "): " + val);
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(propKey + " debe ser un numero entero: '" + raw + "'.", e);
        }
    }

    private static boolean leerBoolean(Map<String, String> env, String envKey, Properties props, String propKey,
                                       boolean defecto) {
        String raw = obtenerValor(env, envKey, props, propKey);
        if (raw == null) {
            return defecto;
        }
        String limpio = raw.toLowerCase(Locale.ROOT);
        if ("true".equals(limpio)) {
            return true;
        }
        if ("false".equals(limpio)) {
            return false;
        }
        throw new IllegalArgumentException(propKey + " debe ser 'true' o 'false': '" + raw + "'.");
    }

    public int getPuerto() {
        return puerto;
    }

    public int getMaxClientes() {
        return maxClientes;
    }

    public int getColaEspera() {
        return colaEspera;
    }

    public int getSocketTimeoutMs() {
        return socketTimeoutMs;
    }

    public boolean isTlsEnabled() {
        return tlsEnabled;
    }

    public String getTlsKeystorePath() {
        return tlsKeystorePath;
    }

    public String getTlsKeystorePassword() {
        return tlsKeystorePassword;
    }

    public int getAuthMaxIntentosFallidos() {
        return authMaxIntentosFallidos;
    }

    public int getAuthVentanaSegundos() {
        return authVentanaSegundos;
    }

    public int getAuthBloqueoSegundos() {
        return authBloqueoSegundos;
    }

    public int getSessionTimeoutMinutes() {
        return sessionTimeoutMinutes;
    }

    public String getLogsDir() {
        return logsDir;
    }

    public String getLogsLevel() {
        return logsLevel;
    }

    public boolean isWebEnabled() {
        return webEnabled;
    }

    public String getWebHost() {
        return webHost;
    }

    public int getWebPort() {
        return webPort;
    }

    public String getOrigen() {
        return origen;
    }

    @Override
    public String toString() {
        return "ConfiguracionServidor{puerto=" + puerto
                + ", maxClientes=" + maxClientes
                + ", colaEspera=" + colaEspera
                + ", socketTimeoutMs=" + socketTimeoutMs
                + ", tlsEnabled=" + tlsEnabled
                + ", tlsKeystorePath='" + (tlsKeystorePath != null ? tlsKeystorePath : "") + '\''
                + ", tlsKeystorePassword='***'"
                + ", authMaxIntentosFallidos=" + authMaxIntentosFallidos
                + ", authVentanaSegundos=" + authVentanaSegundos
                + ", authBloqueoSegundos=" + authBloqueoSegundos
                + ", sessionTimeoutMinutes=" + sessionTimeoutMinutes
                + ", logsDir='" + logsDir + '\''
                + ", logsLevel='" + logsLevel + '\''
                + ", webEnabled=" + webEnabled
                + ", webHost='" + webHost + '\''
                + ", webPort=" + webPort
                + ", origen='" + origen + '\'' + '}';
    }
}
