package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import Contenedores.ContenedorBarrios;
import Modelos.Barrio;
import Repositorios.RepositorioBarrios;
import Repositorios.RepositorioException;

public class SqlServerRepositorioBarrios implements RepositorioBarrios {

    private final ConexionSqlServer conexion;

    public SqlServerRepositorioBarrios(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public List<Barrio> listarTodos() {
        String sql = "SELECT id, nombre, zona, escudo_clave FROM dbo.barrios ORDER BY nombre ASC";
        List<Barrio> resultado = new ArrayList<>();

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                resultado.add(mapear(rs));
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al listar barrios en SQL Server.", e);
        }
    }

    @Override
    public List<Barrio> buscarPorNombre(String consulta) {
        List<Barrio> todos = listarTodos();
        if (consulta == null || consulta.trim().isEmpty()) {
            return todos;
        }
        String needle = ContenedorBarrios.normalizar(consulta);
        List<Barrio> filtrados = new ArrayList<>();
        for (Barrio b : todos) {
            if (ContenedorBarrios.normalizar(b.getNombre()).contains(needle)
                    || ContenedorBarrios.normalizar(b.getZona()).contains(needle)) {
                filtrados.add(b);
            }
        }
        return filtrados;
    }

    @Override
    public Barrio buscarPorId(int id) {
        String sql = "SELECT id, nombre, zona, escudo_clave FROM dbo.barrios WHERE id = ?";
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al buscar barrio #" + id + " en SQL Server.", e);
        }
    }

    private Barrio mapear(ResultSet rs) throws SQLException {
        return new Barrio(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("zona"),
                rs.getString("escudo_clave"));
    }
}
