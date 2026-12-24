package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import Modelos.Pregunta;
import Modelos.ProgresoCategoria;
import Modelos.ProgresoCategoria.ResultadoActualizacion;
import Repositorios.RepositorioException;
import Repositorios.RepositorioProgresoCategorias;

public class SqlServerRepositorioProgresoCategorias implements RepositorioProgresoCategorias {

    private final ConexionSqlServer conexion;

    public SqlServerRepositorioProgresoCategorias(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public ProgresoCategoria obtenerProgreso(int usuarioId, String categoria) {
        validarUsuarioYCategoria(usuarioId, categoria);
        String cat = categoria.trim().toLowerCase(Locale.ROOT);

        String sql = "SELECT aciertos_totales FROM dbo.usuario_categoria_progreso "
                + "WHERE usuario_id = ? AND categoria = ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuarioId);
            ps.setString(2, cat);
            try (ResultSet rs = ps.executeQuery()) {
                int aciertos = rs.next() ? rs.getInt("aciertos_totales") : 0;
                return new ProgresoCategoria(cat, aciertos);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al obtener progreso de categoria en SQL Server.", e);
        }
    }

    @Override
    public List<ProgresoCategoria> listarProgresoUsuario(int usuarioId) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }

        String sql = "SELECT categoria, aciertos_totales FROM dbo.usuario_categoria_progreso WHERE usuario_id = ?";
        Map<String, Integer> mapa = new HashMap<>();

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuarioId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String cat = rs.getString("categoria");
                    if (cat != null) {
                        mapa.put(cat.trim().toLowerCase(Locale.ROOT), rs.getInt("aciertos_totales"));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al listar progreso de categorias en SQL Server.", e);
        }

        List<ProgresoCategoria> resultado = new ArrayList<>(Pregunta.getCategorias().size());
        for (String cat : Pregunta.getCategorias()) {
            resultado.add(new ProgresoCategoria(cat, mapa.getOrDefault(cat, 0)));
        }
        return resultado;
    }

    @Override
    public ResultadoActualizacion sumarAciertos(int usuarioId, String categoria, int aciertosNuevos) {
        validarUsuarioYCategoria(usuarioId, categoria);
        if (aciertosNuevos < 0) {
            throw new IllegalArgumentException("Los aciertos nuevos no pueden ser negativos.");
        }
        String cat = categoria.trim().toLowerCase(Locale.ROOT);

        String sqlSelect = "SELECT aciertos_totales, nivel_actual "
                + "FROM dbo.usuario_categoria_progreso WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE usuario_id = ? AND categoria = ?";
        String sqlUpdate = "UPDATE dbo.usuario_categoria_progreso "
                + "SET aciertos_totales = ?, nivel_actual = ? "
                + "WHERE usuario_id = ? AND categoria = ?";
        String sqlInsert = "INSERT INTO dbo.usuario_categoria_progreso "
                + "(usuario_id, categoria, aciertos_totales, nivel_actual) VALUES (?, ?, ?, ?)";

        try (Connection conn = conexion.abrirConexion()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                boolean existe = false;
                int aciertosPrevios = 0;
                int nivelAnterior = 0;

                try (PreparedStatement ps = conn.prepareStatement(sqlSelect)) {
                    ps.setInt(1, usuarioId);
                    ps.setString(2, cat);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            existe = true;
                            aciertosPrevios = rs.getInt("aciertos_totales");
                            nivelAnterior = ProgresoCategoria.calcularNivel(aciertosPrevios);
                        }
                    }
                }

                int totalNuevo = aciertosPrevios + aciertosNuevos;
                int nivelNuevo = ProgresoCategoria.calcularNivel(totalNuevo);

                if (existe) {
                    try (PreparedStatement psUpd = conn.prepareStatement(sqlUpdate)) {
                        psUpd.setInt(1, totalNuevo);
                        psUpd.setInt(2, nivelNuevo);
                        psUpd.setInt(3, usuarioId);
                        psUpd.setString(4, cat);
                        psUpd.executeUpdate();
                    }
                } else {
                    try (PreparedStatement psIns = conn.prepareStatement(sqlInsert)) {
                        psIns.setInt(1, usuarioId);
                        psIns.setString(2, cat);
                        psIns.setInt(3, totalNuevo);
                        psIns.setInt(4, nivelNuevo);
                        psIns.executeUpdate();
                    }
                }

                conn.commit();
                return new ResultadoActualizacion(new ProgresoCategoria(cat, totalNuevo), nivelAnterior);
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof RepositorioException) {
                    throw (RepositorioException) e;
                }
                throw new RepositorioException("Error al actualizar progreso de categoria en SQL Server.", e);
            } finally {
                try {
                    conn.setAutoCommit(autoCommitPrevio);
                } catch (SQLException ignorada) {
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error de conexion al actualizar progreso de categoria en SQL Server.", e);
        }
    }

    private static void validarUsuarioYCategoria(int usuarioId, String categoria) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
    }
}
