package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import Modelos.DatosCopa.PosicionBarrio;
import Modelos.DatosCopa.PosicionJugador;
import Modelos.DatosCopa.ResumenSemanaJugador;
import Repositorios.RepositorioCopa;
import Repositorios.RepositorioException;

public class SqlServerRepositorioCopa implements RepositorioCopa {

    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");
    private final ConexionSqlServer conexion;

    public SqlServerRepositorioCopa(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public List<PosicionBarrio> rankingBarrios(Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);

        String sql = "SELECT b.id, b.nombre, b.zona, b.escudo_clave, "
                + "COALESCE(SUM(p.puntaje_total), 0) AS puntos, "
                + "COUNT(DISTINCT p.usuario_id) AS participantes, "
                + "COUNT(p.id) AS partidas "
                + "FROM dbo.barrios b "
                + "LEFT JOIN dbo.usuarios u ON u.barrio_id = b.id "
                + "LEFT JOIN dbo.partidas p ON p.usuario_id = u.id AND p.jugada_en >= ? AND p.jugada_en < ? "
                + "GROUP BY b.id, b.nombre, b.zona, b.escudo_clave "
                + "ORDER BY puntos DESC, participantes DESC, partidas DESC, b.nombre ASC";

        List<PosicionBarrio> resultado = new ArrayList<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            setUtcTimestamp(ps, 1, desdeInclusive);
            setUtcTimestamp(ps, 2, hastaExclusivo);

            try (ResultSet rs = ps.executeQuery()) {
                int pos = 0;
                while (rs.next()) {
                    pos++;
                    resultado.add(new PosicionBarrio(
                            pos,
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getString("zona"),
                            rs.getString("escudo_clave"),
                            rs.getInt("puntos"),
                            rs.getInt("participantes"),
                            rs.getInt("partidas")));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar ranking semanal de barrios en SQL Server.", e);
        }
    }

    @Override
    public List<PosicionJugador> rankingJugadores(Instant desdeInclusive, Instant hastaExclusivo, int limite) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (limite <= 0) {
            throw new IllegalArgumentException("El limite del ranking debe ser mayor a 0.");
        }

        String sql = "SELECT TOP (?) u.username, b.id AS barrio_id, b.nombre AS barrio_nombre, b.escudo_clave AS barrio_escudo, "
                + "SUM(p.puntaje_total) AS puntos, COUNT(p.id) AS partidas "
                + "FROM dbo.partidas p "
                + "INNER JOIN dbo.usuarios u ON u.id = p.usuario_id "
                + "LEFT JOIN dbo.barrios b ON b.id = u.barrio_id "
                + "WHERE p.jugada_en >= ? AND p.jugada_en < ? "
                + "GROUP BY u.id, u.username, b.id, b.nombre, b.escudo_clave "
                + "ORDER BY puntos DESC, partidas DESC, u.username ASC";

        List<PosicionJugador> resultado = new ArrayList<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limite);
            setUtcTimestamp(ps, 2, desdeInclusive);
            setUtcTimestamp(ps, 3, hastaExclusivo);

            try (ResultSet rs = ps.executeQuery()) {
                int pos = 0;
                while (rs.next()) {
                    pos++;
                    resultado.add(mapearJugador(pos, rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar ranking semanal de jugadores en SQL Server.", e);
        }
    }

    @Override
    public PosicionJugador posicionJugador(String username, Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (username == null || username.trim().isEmpty()) {
            return null;
        }

        String sql = "WITH RankingSemanal AS ("
                + "SELECT u.username, b.id AS barrio_id, b.nombre AS barrio_nombre, b.escudo_clave AS barrio_escudo, "
                + "SUM(p.puntaje_total) AS puntos, COUNT(p.id) AS partidas, "
                + "ROW_NUMBER() OVER (ORDER BY SUM(p.puntaje_total) DESC, COUNT(p.id) DESC, u.username ASC) AS pos "
                + "FROM dbo.partidas p "
                + "INNER JOIN dbo.usuarios u ON u.id = p.usuario_id "
                + "LEFT JOIN dbo.barrios b ON b.id = u.barrio_id "
                + "WHERE p.jugada_en >= ? AND p.jugada_en < ? "
                + "GROUP BY u.id, u.username, b.id, b.nombre, b.escudo_clave"
                + ") "
                + "SELECT pos, username, barrio_id, barrio_nombre, barrio_escudo, puntos, partidas "
                + "FROM RankingSemanal WHERE LOWER(username) = LOWER(?)";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            setUtcTimestamp(ps, 1, desdeInclusive);
            setUtcTimestamp(ps, 2, hastaExclusivo);
            ps.setString(3, username.trim());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearJugador(rs.getInt("pos"), rs) : null;
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar posicion semanal del jugador en SQL Server.", e);
        }
    }

    @Override
    public List<PosicionJugador> jugadoresDeBarrio(int barrioId, Instant desdeInclusive, Instant hastaExclusivo, int limite) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (barrioId < 1) {
            throw new IllegalArgumentException("El barrioId debe ser positivo.");
        }
        if (limite <= 0) {
            throw new IllegalArgumentException("El limite debe ser mayor a 0.");
        }

        String sql = "SELECT TOP (?) u.username, b.id AS barrio_id, b.nombre AS barrio_nombre, b.escudo_clave AS barrio_escudo, "
                + "SUM(p.puntaje_total) AS puntos, COUNT(p.id) AS partidas "
                + "FROM dbo.partidas p "
                + "INNER JOIN dbo.usuarios u ON u.id = p.usuario_id "
                + "INNER JOIN dbo.barrios b ON b.id = u.barrio_id "
                + "WHERE b.id = ? AND p.jugada_en >= ? AND p.jugada_en < ? "
                + "GROUP BY u.id, u.username, b.id, b.nombre, b.escudo_clave "
                + "ORDER BY puntos DESC, partidas DESC, u.username ASC";

        List<PosicionJugador> resultado = new ArrayList<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, limite);
            ps.setInt(2, barrioId);
            setUtcTimestamp(ps, 3, desdeInclusive);
            setUtcTimestamp(ps, 4, hastaExclusivo);

            try (ResultSet rs = ps.executeQuery()) {
                int pos = 0;
                while (rs.next()) {
                    pos++;
                    resultado.add(mapearJugador(pos, rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar jugadores destacados del barrio en SQL Server.", e);
        }
    }

    @Override
    public ResumenSemanaJugador resumenSemanaJugador(String username, Instant desdeInclusive, Instant hastaExclusivo) {
        validarVentana(desdeInclusive, hastaExclusivo);
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("El username no puede estar vacio.");
        }

        String sql = "SELECT COALESCE(SUM(p.puntaje_total), 0) AS puntos, "
                + "COUNT(p.id) AS partidas, "
                + "COALESCE(SUM(p.aciertos), 0) AS aciertos "
                + "FROM dbo.partidas p "
                + "WHERE LOWER(p.nombre_jugador) = LOWER(?) AND p.jugada_en >= ? AND p.jugada_en < ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, username.trim());
            setUtcTimestamp(ps, 2, desdeInclusive);
            setUtcTimestamp(ps, 3, hastaExclusivo);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new ResumenSemanaJugador(
                            username.trim(),
                            rs.getInt("puntos"),
                            rs.getInt("partidas"),
                            rs.getInt("aciertos"));
                }
                return new ResumenSemanaJugador(username.trim(), 0, 0, 0);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar resumen semanal del jugador en SQL Server.", e);
        }
    }

    private static PosicionJugador mapearJugador(int posicion, ResultSet rs) throws SQLException {
        int bIdVal = rs.getInt("barrio_id");
        Integer barrioId = rs.wasNull() ? null : bIdVal;
        return new PosicionJugador(
                posicion,
                rs.getString("username"),
                barrioId,
                rs.getString("barrio_nombre"),
                rs.getString("barrio_escudo"),
                rs.getInt("puntos"),
                rs.getInt("partidas"));
    }

    private static void setUtcTimestamp(PreparedStatement ps, int index, Instant instant) throws SQLException {
        ps.setTimestamp(index, Timestamp.from(instant), Calendar.getInstance(UTC));
    }

    private static void validarVentana(Instant desde, Instant hasta) {
        if (desde == null || hasta == null || !desde.isBefore(hasta)) {
            throw new IllegalArgumentException("La ventana de fechas de Copa es invalida.");
        }
    }
}
