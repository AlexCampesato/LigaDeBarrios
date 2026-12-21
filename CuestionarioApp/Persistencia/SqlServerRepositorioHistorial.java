package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import Modelos.Partida;
import Modelos.Pregunta;
import Repositorios.RepositorioException;
import Repositorios.RepositorioHistorial;

public class SqlServerRepositorioHistorial implements RepositorioHistorial {

    private final ConexionSqlServer conexion;

    public SqlServerRepositorioHistorial(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public void registrarPartida(Partida partidaNueva) {
        if (partidaNueva == null) {
            throw new IllegalArgumentException("La partida no puede ser null.");
        }

        String sqlPartida = "INSERT INTO dbo.partidas "
                + "(nombre_jugador, modo, cant_respondidas, aciertos, puntaje_total, usuario_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        String sqlInsignia = "INSERT INTO dbo.partida_insignias (partida_id, categoria) VALUES (?, ?)";

        try (Connection conn = conexion.abrirConexion()) {
            boolean autoCommitPrevio = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                int partidaId;
                try (PreparedStatement ps = conn.prepareStatement(sqlPartida, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, partidaNueva.getNombreJugador());
                    ps.setString(2, partidaNueva.getModo());
                    ps.setInt(3, partidaNueva.getCantRespondidas());
                    ps.setInt(4, partidaNueva.getAciertos());
                    ps.setInt(5, partidaNueva.getPuntajeTotal());
                    if (partidaNueva.getUsuarioId() != null) {
                        ps.setInt(6, partidaNueva.getUsuarioId());
                    } else {
                        ps.setNull(6, Types.INTEGER);
                    }
                    ps.executeUpdate();

                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new RepositorioException("SQL Server no devolvio el ID generado para la partida.");
                        }
                        partidaId = keys.getInt(1);
                    }
                }

                Set<String> insigniasUnicas = new LinkedHashSet<>(partidaNueva.getInsignias());
                if (!insigniasUnicas.isEmpty()) {
                    try (PreparedStatement psIns = conn.prepareStatement(sqlInsignia)) {
                        for (String categoria : insigniasUnicas) {
                            psIns.setInt(1, partidaId);
                            psIns.setString(2, categoria);
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }

                conn.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                if (e instanceof RepositorioException) {
                    throw (RepositorioException) e;
                }
                throw new RepositorioException("Error al registrar partida en transaccion SQL Server.", e);
            } finally {
                try {
                    conn.setAutoCommit(autoCommitPrevio);
                } catch (SQLException ignorada) {
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error de conexion al registrar partida en SQL Server.", e);
        }
    }

    @Override
    public int cantPartidasDe(String jugador) {
        if (jugador == null || jugador.trim().isEmpty()) {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM dbo.partidas WHERE LOWER(nombre_jugador) = LOWER(?)";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, jugador.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar cantidad de partidas en SQL Server.", e);
        }
    }

    @Override
    public String cantidadInsigniasDeJugador(String jugador) {
        if (jugador == null || jugador.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del jugador no puede estar vacio.");
        }
        String buscado = jugador.trim();
        Map<String, Integer> conteo = new HashMap<>();

        String sql = "SELECT pi.categoria, COUNT(*) AS cant "
                + "FROM dbo.partida_insignias pi "
                + "INNER JOIN dbo.partidas p ON p.id = pi.partida_id "
                + "WHERE LOWER(p.nombre_jugador) = LOWER(?) "
                + "GROUP BY pi.categoria";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, buscado);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    conteo.put(rs.getString("categoria"), rs.getInt("cant"));
                }
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar insignias del jugador en SQL Server.", e);
        }

        StringBuilder sb = new StringBuilder("Insignias de ").append(buscado).append(":\n");
        int total = 0;
        for (String categoria : Pregunta.getCategorias()) {
            int cantidad = conteo.getOrDefault(categoria, 0);
            sb.append(categoria).append(": ").append(cantidad).append("\n");
            total += cantidad;
        }
        sb.append("Total: ").append(total);
        return sb.toString();
    }

    @Override
    public String rankingJugadores(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del ranking debe ser mayor a 0.");
        }

        String sql = "SELECT TOP (?) MIN(nombre_jugador) AS jugador, SUM(puntaje_total) AS total "
                + "FROM dbo.partidas "
                + "GROUP BY LOWER(nombre_jugador) "
                + "ORDER BY total DESC, jugador ASC";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, cantidad);
            try (ResultSet rs = ps.executeQuery()) {
                StringBuilder sb = new StringBuilder("=== Ranking de Jugadores ===\n");
                int pos = 0;
                while (rs.next()) {
                    pos++;
                    sb.append(pos).append(") ")
                            .append(rs.getString("jugador"))
                            .append(" - ").append(rs.getInt("total"))
                            .append(" pts\n");
                }
                if (pos == 0) {
                    return "Todavía no hay partidas finalizadas.";
                }
                return sb.toString();
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar ranking de jugadores en SQL Server.", e);
        }
    }
}
