package Persistencia;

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

import Infraestructura.AppLogger;
import Repositorios.RepositorioException;

public class ConexionSqlServer {

    private static final String DRIVER_CLASS = "com.microsoft.sqlserver.jdbc.SQLServerDriver";
    private static final List<String> TABLAS_REQUERIDAS = List.of("preguntas", "partidas", "partida_insignias", "usuarios");

    private final ConfiguracionDB config;

    public ConexionSqlServer(ConfiguracionDB config) {
        if (config == null || !config.esSqlServer()) {
            throw new IllegalArgumentException("Se requiere una ConfiguracionDB valida en modo SQLSERVER.");
        }
        cargarDriver();
        this.config = config;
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

    public Connection abrirConexion() throws SQLException {
        DriverManager.setLoginTimeout(config.getLoginTimeoutSegundos());

        Properties props = new Properties();
        if (config.getUsuario() != null && !config.getUsuario().isBlank()) {
            props.setProperty("user", config.getUsuario());
            props.setProperty("password", config.getPassword());
        }
        return DriverManager.getConnection(config.getUrl(), props);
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
                                    + " en SQL Server. Ejecute CuestionarioApp/sql/01_schema_y_seed.sql y 02_etapa3_usuarios.sql en SSMS 22.");
                }
            }
            AppLogger.info("ConexionSqlServer.verificar", "Conexion y esquema SQL Server verificados correctamente");
        } catch (SQLException e) {
            AppLogger.error("ConexionSqlServer.verificar", "Fallo al verificar conexion SQL Server: " + e.getMessage(), e);
            throw new RepositorioException(
                    "No se pudo conectar a SQL Server (" + config.getUrl() + "): " + e.getMessage(), e);
        }
    }

    public boolean probarSalud() {
        try (Connection conn = abrirConexion();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (SQLException e) {
            AppLogger.warn("ConexionSqlServer.probarSalud", "Chequeo de salud BD fallido: " + e.getMessage());
            return false;
        }
    }
}
