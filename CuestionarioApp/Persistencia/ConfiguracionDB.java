package Persistencia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import Repositorios.RepositorioException;

public final class ConfiguracionDB {

    public enum ModoAlmacenamiento {
        MEMORIA,
        SQLSERVER
    }

    public static final String ENV_STORAGE = "CUESTIONARIO_STORAGE";
    public static final String ENV_DB_URL = "CUESTIONARIO_DB_URL";
    public static final String ENV_DB_USER = "CUESTIONARIO_DB_USER";
    public static final String ENV_DB_PASSWORD = "CUESTIONARIO_DB_PASSWORD";
    public static final String ENV_DB_TIMEOUT = "CUESTIONARIO_DB_TIMEOUT_SEG";

    private static final int TIMEOUT_DEFECTO_SEG = 10;

    private final ModoAlmacenamiento modo;
    private final String url;
    private final String usuario;
    private final String password;
    private final int loginTimeoutSegundos;
    private final String origen;

    private ConfiguracionDB(ModoAlmacenamiento modo, String url, String usuario,
                            String password, int loginTimeoutSegundos, String origen) {
        this.modo = modo;
        this.url = url;
        this.usuario = usuario;
        this.password = password;
        this.loginTimeoutSegundos = loginTimeoutSegundos;
        this.origen = origen;
    }

    public static ConfiguracionDB cargar() {
        Path archivo = resolverArchivoPorDefecto();
        return cargar(System.getenv(), archivo);
    }

    public static ConfiguracionDB cargar(Map<String, String> env, Path archivoProperties) {
        Properties props = new Properties();
        String origenArchivo = null;

        if (archivoProperties != null && Files.isRegularFile(archivoProperties)) {
            try (InputStream in = Files.newInputStream(archivoProperties)) {
                props.load(in);
                origenArchivo = archivoProperties.toAbsolutePath().normalize().toString();
            } catch (IOException e) {
                throw new RepositorioException(
                        "No se pudo leer el archivo de configuracion: " + archivoProperties, e);
            }
        }

        String modoTexto = obtenerValor(env, ENV_STORAGE, props, "storage.mode");
        String url = obtenerValor(env, ENV_DB_URL, props, "db.url");
        String usuario = obtenerValor(env, ENV_DB_USER, props, "db.user");
        String password = obtenerValor(env, ENV_DB_PASSWORD, props, "db.password");
        String timeoutTexto = obtenerValor(env, ENV_DB_TIMEOUT, props, "db.loginTimeoutSeconds");

        int timeoutSeg = parsearTimeout(timeoutTexto);

        ModoAlmacenamiento modo;
        if (modoTexto == null || modoTexto.isBlank()) {
            modo = (url != null && !url.isBlank()) ? ModoAlmacenamiento.SQLSERVER : ModoAlmacenamiento.MEMORIA;
        } else {
            String normalizado = modoTexto.trim().toLowerCase(Locale.ROOT);
            if ("sqlserver".equals(normalizado)) {
                modo = ModoAlmacenamiento.SQLSERVER;
            } else if ("memoria".equals(normalizado)) {
                modo = ModoAlmacenamiento.MEMORIA;
            } else {
                throw new IllegalArgumentException(
                        "Valor invalido para storage mode: '" + modoTexto + "'. Use 'sqlserver' o 'memoria'.");
            }
        }

        if (modo == ModoAlmacenamiento.SQLSERVER && (url == null || url.isBlank())) {
            throw new IllegalStateException(
                    "Falta configurar la cadena JDBC de SQL Server. "
                            + "Defina la variable de entorno " + ENV_DB_URL
                            + " o cree CuestionarioApp/config/db.properties (vea db.properties.example).");
        }

        String origen = (env != null && tieneValor(env.get(ENV_DB_URL)))
                ? "variables de entorno"
                : (origenArchivo != null ? origenArchivo : "valores por defecto (memoria)");

        return new ConfiguracionDB(
                modo,
                limpiarOpcional(url),
                limpiarOpcional(usuario),
                password != null ? password : "",
                timeoutSeg,
                origen);
    }

    private static Path resolverArchivoPorDefecto() {
        Path candidatoLocal = Path.of("config", "db.properties");
        if (Files.isRegularFile(candidatoLocal)) {
            return candidatoLocal;
        }
        Path candidatoRaiz = Path.of("CuestionarioApp", "config", "db.properties");
        if (Files.isRegularFile(candidatoRaiz)) {
            return candidatoRaiz;
        }
        return null;
    }

    private static String obtenerValor(Map<String, String> env, String envKey, Properties props, String propKey) {
        if (env != null && tieneValor(env.get(envKey))) {
            return env.get(envKey);
        }
        String deArchivo = props.getProperty(propKey);
        return tieneValor(deArchivo) ? deArchivo : null;
    }

    private static boolean tieneValor(String v) {
        return v != null && !v.trim().isEmpty();
    }

    private static String limpiarOpcional(String v) {
        return tieneValor(v) ? v.trim() : null;
    }

    private static int parsearTimeout(String timeoutTexto) {
        if (timeoutTexto == null || timeoutTexto.isBlank()) {
            return TIMEOUT_DEFECTO_SEG;
        }
        try {
            int seg = Integer.parseInt(timeoutTexto.trim());
            if (seg < 1) {
                throw new IllegalArgumentException("db.loginTimeoutSeconds debe ser >= 1.");
            }
            return seg;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("db.loginTimeoutSeconds invalido: '" + timeoutTexto + "'.", e);
        }
    }

    public ModoAlmacenamiento getModo() {
        return modo;
    }

    public boolean esSqlServer() {
        return modo == ModoAlmacenamiento.SQLSERVER;
    }

    public String getUrl() {
        return url;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getPassword() {
        return password;
    }

    public int getLoginTimeoutSegundos() {
        return loginTimeoutSegundos;
    }

    public String getOrigen() {
        return origen;
    }

    @Override
    public String toString() {
        return "ConfiguracionDB{modo=" + modo
                + ", url='" + (url != null ? url : "") + '\''
                + ", usuario='" + (usuario != null ? usuario : "(integrada)") + '\''
                + ", password='***'"
                + ", loginTimeoutSegundos=" + loginTimeoutSegundos
                + ", origen='" + origen + '\'' + '}';
    }
}
