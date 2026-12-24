package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Locale;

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
        String sql = "SELECT id, username, password_hash, rol, barrio_id, nombre_visible, avatar "
                + "FROM dbo.usuarios WHERE LOWER(username) = LOWER(?)";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                int bId = rs.getInt("barrio_id");
                Integer barrioId = rs.wasNull() ? null : bId;
                return new Usuario(
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        Rol.fromString(rs.getString("rol")),
                        barrioId,
                        rs.getString("nombre_visible"),
                        rs.getString("avatar"));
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

    @Override
    public void asignarBarrio(int usuarioId, int barrioId) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (barrioId < 1) {
            throw new IllegalArgumentException("El barrioId debe ser positivo.");
        }
        // Actualizacion atomica solo si el usuario todavia no tiene barrio (barrio fijo)
        String sql = "UPDATE dbo.usuarios SET barrio_id = ? WHERE id = ? AND barrio_id IS NULL";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, barrioId);
            ps.setInt(2, usuarioId);
            int filas = ps.executeUpdate();
            if (filas == 1) {
                return;
            }

            // Distinguir entre usuario inexistente o barrio ya asignado
            try (PreparedStatement psCheck = conn.prepareStatement("SELECT barrio_id FROM dbo.usuarios WHERE id = ?")) {
                psCheck.setInt(1, usuarioId);
                try (ResultSet rs = psCheck.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("Usuario no encontrado: #" + usuarioId);
                    }
                    throw new IllegalStateException("Tu cuenta ya tiene un barrio asignado y no se puede cambiar.");
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al asignar barrio al usuario #" + usuarioId + " en SQL Server.", e);
        }
    }

    @Override
    public void actualizarPerfil(int usuarioId, String nombreVisible, String avatar) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        String nv = Usuario.normalizarNombreVisible(nombreVisible);
        String av = (avatar == null || avatar.trim().isEmpty())
                ? Usuario.AVATAR_DEFECTO
                : avatar.trim().toLowerCase(Locale.ROOT);
        if (!Usuario.esAvatarValido(av)) {
            throw new IllegalArgumentException("Avatar invalido: " + avatar);
        }

        String sql = "UPDATE dbo.usuarios SET nombre_visible = ?, avatar = ? WHERE id = ?";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (nv != null) {
                ps.setString(1, nv);
            } else {
                ps.setNull(1, Types.NVARCHAR);
            }
            ps.setString(2, av);
            ps.setInt(3, usuarioId);

            int filas = ps.executeUpdate();
            if (filas != 1) {
                throw new IllegalArgumentException("Usuario no encontrado: #" + usuarioId);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al actualizar perfil del usuario #" + usuarioId + " en SQL Server.", e);
        }
    }
}
