package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import Modelos.Pregunta;
import Modelos.VistaPregunta;
import Modelos.VistaPregunta.ResultadoPregunta;
import Repositorios.RepositorioException;
import Repositorios.RepositorioVistasPreguntas;

public class SqlServerRepositorioVistasPreguntas implements RepositorioVistasPreguntas {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private final ConexionSqlServer conexion;

    public SqlServerRepositorioVistasPreguntas(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public Map<Integer, VistaPregunta> obtenerVistasUsuario(int usuarioId, String categoriaOpcional) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        boolean filtrarCat = categoriaOpcional != null && !categoriaOpcional.trim().isEmpty();
        if (filtrarCat && !Pregunta.esCategoriaValida(categoriaOpcional)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoriaOpcional);
        }

        String sql = filtrarCat
                ? "SELECT v.pregunta_id, v.veces_vista, v.fallada_ultima_vez, v.ultima_vez "
                        + "FROM dbo.usuario_pregunta_vista v "
                        + "INNER JOIN dbo.preguntas p ON p.id = v.pregunta_id "
                        + "WHERE v.usuario_id = ? AND LOWER(p.categoria) = LOWER(?)"
                : "SELECT v.pregunta_id, v.veces_vista, v.fallada_ultima_vez, v.ultima_vez "
                        + "FROM dbo.usuario_pregunta_vista v "
                        + "WHERE v.usuario_id = ?";

        Map<Integer, VistaPregunta> resultado = new HashMap<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, usuarioId);
            if (filtrarCat) {
                ps.setString(2, categoriaOpcional.trim().toLowerCase(Locale.ROOT));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("ultima_vez", Calendar.getInstance(UTC));
                    Instant ultima = (ts != null) ? ts.toInstant() : Instant.EPOCH;
                    int pregId = rs.getInt("pregunta_id");
                    resultado.put(pregId, new VistaPregunta(
                            pregId,
                            Math.max(1, rs.getInt("veces_vista")),
                            rs.getBoolean("fallada_ultima_vez"),
                            ultima));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar preguntas vistas del usuario en SQL Server.", e);
        }
    }

    @Override
    public void registrarVistasLote(int usuarioId, List<ResultadoPregunta> resultados, Instant momento) {
        if (usuarioId < 1) {
            throw new IllegalArgumentException("El usuarioId debe ser positivo.");
        }
        if (resultados == null || resultados.isEmpty()) {
            return;
        }
        Instant instante = (momento != null) ? momento : Instant.now();
        Timestamp tsUtc = Timestamp.from(instante);

        // Upsert atomico en lote dentro de una unica transaccion y conexion del pool
        String sqlUpsert = "UPDATE dbo.usuario_pregunta_vista "
                + "SET veces_vista = veces_vista + 1, fallada_ultima_vez = ?, ultima_vez = ? "
                + "WHERE usuario_id = ? AND pregunta_id = ?; "
                + "IF @@ROWCOUNT = 0 "
                + "INSERT INTO dbo.usuario_pregunta_vista (usuario_id, pregunta_id, veces_vista, fallada_ultima_vez, ultima_vez) "
                + "VALUES (?, ?, 1, ?, ?);";

        try (Connection conn = conexion.abrirConexion()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sqlUpsert)) {
                Calendar calUtc = Calendar.getInstance(UTC);
                for (ResultadoPregunta r : resultados) {
                    if (r == null) {
                        continue;
                    }
                    boolean fallada = !r.isAcertada();
                    ps.setBoolean(1, fallada);
                    ps.setTimestamp(2, tsUtc, calUtc);
                    ps.setInt(3, usuarioId);
                    ps.setInt(4, r.getPreguntaId());

                    ps.setInt(5, usuarioId);
                    ps.setInt(6, r.getPreguntaId());
                    ps.setBoolean(7, fallada);
                    ps.setTimestamp(8, tsUtc, calUtc);
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new RepositorioException("Error al registrar lote de preguntas vistas en SQL Server.", e);
            } finally {
                try {
                    conn.setAutoCommit(autoCommitPrevio);
                } catch (SQLException ignorada) {
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error de conexion al registrar vistas en SQL Server.", e);
        }
    }
}
