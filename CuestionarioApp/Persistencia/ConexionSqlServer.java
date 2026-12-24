package Persistencia;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import Infraestructura.AppLogger;
import Repositorios.RepositorioException;

public class ConexionSqlServer {

    private static final String DRIVER_CLASS = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    private static final List<String> TABLAS_REQUERIDAS = List.of(
            "preguntas", "partidas", "partida_insignias", "usuarios", "barrios",
            "usuario_categoria_progreso", "usuario_pregunta_vista");

    private static final int TAMANIO_POOL_DEFECTO = 12;
    private static final int TIMEOUT_VALIDACION_SEG = 1;
    private static final long CACHE_SALUD_TTL_NANOS = 8_000_000_000L; // 8 segundos

    // Normaliza "jdbc:sqlserver://localhost:1433..." a "127.0.0.1:1433..." para evitar delay IPv6 (::1) en Windows
    private static final Pattern PATRON_LOCALHOST_PUERTO = Pattern.compile(
            "^(jdbc:sqlserver://)localhost(:\\d+.*)$", Pattern.CASE_INSENSITIVE);

    @FunctionalInterface
    public interface FabricaConexionFisica {
        Connection crear() throws SQLException;
    }

    private final ConfiguracionDB config;
    private final String urlEfectiva;
    private final FabricaConexionFisica fabrica;
    private final ArrayBlockingQueue<Connection> pool;
    private final AtomicBoolean cerrado = new AtomicBoolean(false);

    // Cache corto de salud BD para evitar SELECT 1 repetitivos en ráfagas
    private volatile long ultimoChequeoSaludNanos = 0L;
    private volatile boolean ultimoResultadoSalud = false;

    public ConexionSqlServer(ConfiguracionDB config) {
        if (config == null || !config.esSqlServer()) {
            throw new IllegalArgumentException("Se requiere una ConfiguracionDB valida en modo SQLSERVER.");
        }
        cargarDriver();
        this.config = config;
        this.urlEfectiva = normalizarUrlLocalhost(config.getUrl());
        this.pool = new ArrayBlockingQueue<>(TAMANIO_POOL_DEFECTO);
        this.fabrica = this::crearConexionJdbcFisica;
    }

    // Constructor paquete/tests para inyectar fabrica de conexiones fisicas y tamanio de pool
    public ConexionSqlServer(ConfiguracionDB config, FabricaConexionFisica fabrica, int tamanioPool) {
        if (config == null || !config.esSqlServer()) {
            throw new IllegalArgumentException("Se requiere una ConfiguracionDB valida en modo SQLSERVER.");
        }
        if (fabrica == null) {
            throw new IllegalArgumentException("La fabrica de conexiones no puede ser null.");
        }
        this.config = config;
        this.urlEfectiva = normalizarUrlLocalhost(config.getUrl());
        this.pool = new ArrayBlockingQueue<>(Math.max(1, tamanioPool));
        this.fabrica = fabrica;
    }

    public static String normalizarUrlLocalhost(String url) {
        if (url == null) {
            return null;
        }
        Matcher m = PATRON_LOCALHOST_PUERTO.matcher(url.trim());
        if (m.matches()) {
            return m.group(1) + "127.0.0.1" + m.group(2);
        }
        return url.trim();
    }

    public String getUrlEfectiva() {
        return urlEfectiva;
    }

    public static void cargarDriver() {
        try {
            Class.forName(DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            throw new RepositorioException(
                    "No se encontro el driver JDBC de SQL Server (" + DRIVER_CLASS
                            + "). Verifique que mssql-jdbc este en CuestionarioApp/lib y en el classpath.", e);
        }
    }

    private Connection crearConexionJdbcFisica() throws SQLException {
        DriverManager.setLoginTimeout(config.getLoginTimeoutSegundos());

        Properties props = new Properties();
        if (config.getUsuario() != null && !config.getUsuario().isBlank()) {
            props.setProperty("user", config.getUsuario());
            props.setProperty("password", config.getPassword());
        }
        return DriverManager.getConnection(urlEfectiva, props);
    }

    /**
     * Obtiene una conexion valida del pool liviano o abre una nueva si el pool esta vacio.
     * Al llamar close() sobre la conexion devuelta (try-with-resources), retorna al pool.
     */
    public Connection abrirConexion() throws SQLException {
        if (cerrado.get()) {
            throw new SQLException("El pool de conexiones SQL Server fue cerrado.");
        }

        Connection candidata;
        while ((candidata = pool.poll()) != null) {
            if (esConexionSana(candidata)) {
                return envolverParaPool(candidata);
            }
            cerrarSilenciosamente(candidata);
        }

        Connection nueva = fabrica.crear();
        return envolverParaPool(nueva);
    }

    public int cantidadEnPool() {
        return pool.size();
    }

    public void cerrarPool() {
        cerrado.set(true);
        Connection conn;
        while ((conn = pool.poll()) != null) {
            cerrarSilenciosamente(conn);
        }
    }

    private boolean esConexionSana(Connection conn) {
        try {
            return conn != null && !conn.isClosed() && conn.isValid(TIMEOUT_VALIDACION_SEG);
        } catch (SQLException e) {
            return false;
        }
    }

    private void devolverAlPool(Connection fisica) {
        if (fisica == null) {
            return;
        }
        if (cerrado.get()) {
            cerrarSilenciosamente(fisica);
            return;
        }
        try {
            if (fisica.isClosed()) {
                return;
            }
            if (!fisica.getAutoCommit()) {
                try {
                    fisica.rollback();
                } catch (SQLException ignorada) {
                }
                fisica.setAutoCommit(true);
            }
            if (!pool.offer(fisica)) {
                cerrarSilenciosamente(fisica);
            }
        } catch (SQLException e) {
            cerrarSilenciosamente(fisica);
        }
    }

    private Connection envolverParaPool(Connection fisica) {
        AtomicBoolean handleCerrado = new AtomicBoolean(false);
        InvocationHandler handler = new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                String nombre = method.getName();
                if ("close".equals(nombre) && (args == null || args.length == 0)) {
                    if (handleCerrado.compareAndSet(false, true)) {
                        devolverAlPool(fisica);
                    }
                    return null;
                }
                if ("isClosed".equals(nombre) && (args == null || args.length == 0)) {
                    return handleCerrado.get() || fisica.isClosed();
                }
                if (handleCerrado.get() && !"toString".equals(nombre) && !"hashCode".equals(nombre)
                        && !"equals".equals(nombre)) {
                    throw new SQLException("La conexion ya fue devuelta al pool.");
                }
                try {
                    return method.invoke(fisica, args);
                } catch (InvocationTargetException e) {
                    throw e.getTargetException();
                }
            }
        };
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                handler);
    }

    private static void cerrarSilenciosamente(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.close();
        } catch (SQLException ignorada) {
        }
    }

    public void verificarConexionYEsquema() {
        try (Connection conn = abrirConexion()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1");
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new RepositorioException("La prueba SELECT 1 no devolvio resultados.");
                }
            }

            Set<String> tablasEncontradas = new HashSet<>();
            String sqlTablas = "SELECT LOWER(TABLE_NAME) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'dbo'";
            try (PreparedStatement ps = conn.prepareStatement(sqlTablas);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tablasEncontradas.add(rs.getString(1).toLowerCase(Locale.ROOT));
                }
            }

            for (String requerida : TABLAS_REQUERIDAS) {
                if (!tablasEncontradas.contains(requerida)) {
                    throw new RepositorioException(
                            "Falta la tabla dbo." + requerida
                                    + " en SQL Server. Ejecute los scripts 01 a 08 en SSMS 22.");
                }
            }
            ultimoResultadoSalud = true;
            ultimoChequeoSaludNanos = System.nanoTime();
            AppLogger.info("ConexionSqlServer.verificar",
                    "Conexion y esquema SQL Server verificados correctamente (pool activo, url=" + urlEfectiva + ")");
        } catch (SQLException e) {
            AppLogger.error("ConexionSqlServer.verificar", "Fallo al verificar conexion SQL Server: " + e.getMessage(), e);
            throw new RepositorioException(
                    "No se pudo conectar a SQL Server (" + urlEfectiva + "): " + e.getMessage(), e);
        }
    }

    public boolean probarSalud() {
        long ahora = System.nanoTime();
        long ultimo = ultimoChequeoSaludNanos;
        if (ultimo != 0L && (ahora - ultimo) < CACHE_SALUD_TTL_NANOS) {
            return ultimoResultadoSalud;
        }
        return probarSaludSinCache();
    }

    public boolean probarSaludSinCache() {
        boolean ok;
        try (Connection conn = abrirConexion();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            ok = rs.next();
        } catch (SQLException e) {
            AppLogger.warn("ConexionSqlServer.probarSalud", "Chequeo de salud BD fallido: " + e.getMessage());
            ok = false;
        }
        ultimoResultadoSalud = ok;
        ultimoChequeoSaludNanos = System.nanoTime();
        return ok;
    }
}
