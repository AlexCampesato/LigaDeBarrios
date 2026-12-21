package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import Modelos.Rol;
import Modelos.Usuario;
import Repositorios.RepositorioException;
import Repositorios.RepositorioUsuarios;

public class SqlServerRepositorioUsuarios implements RepositorioUsuarios {

    private static final int SQLSERVER_UNIQUE_KEY_VIOLATION = 2627;
    private static final int SQLSERVER_UNIQUE_INDEX_VIOLATION = 2601;

    private final ConexionSqlServer conexion;

    public SqlServerRepositorioUsuarios(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public Usuario crear(String username, String passwordHash, Rol rol) {
        // Valida invariantes antes de abrir conexion a SQL Server
        Usuario validado = new Usuario(0, username, passwordHash, rol);

        String sql = "INSERT INTO dbo.usuarios (username, password_hash, rol) VALUES (?, ?, ?)";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, validado.getUsername());
            ps.setString(2, validado.getPasswordHash());
            ps.setString(3, validado.getRol().name());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new RepositorioException("SQL Server no devolvio el ID generado para el usuario.");
                }
                int idGenerado = keys.getInt(1);
                return new Usuario(idGenerado, validado.getUsername(), validado.getPasswordHash(), validado.getRol());
            }
        } catch (SQLException e) {
            int code = e.getErrorCode();
            if (code == SQLSERVER_UNIQUE_KEY_VIOLATION || code == SQLSERVER_UNIQUE_INDEX_VIOLATION) {
                throw new IllegalArgumentException("El nombre de usuario ya existe: " + validado.getUsername());
            }
            throw new RepositorioException("Error al crear usuario en SQL Server.", e);
        }
    }

    @Override
    public Usuario buscarPorUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        String sql = "SELECT id, username, password_hash, rol FROM dbo.usuarios WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new Usuario(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        Rol.fromString(rs.getString("rol")));
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al buscar usuario en SQL Server.", e);
        }
    }

    @Override
    public boolean existeUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        String sql = "SELECT 1 FROM dbo.usuarios WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al verificar existencia de usuario en SQL Server.", e);
        }
    }
}
