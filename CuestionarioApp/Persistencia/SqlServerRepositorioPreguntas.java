package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import Modelos.Pregunta;
import Repositorios.RepositorioException;
import Repositorios.RepositorioPreguntas;

public class SqlServerRepositorioPreguntas implements RepositorioPreguntas {

    private static final String COLUMNAS_PREGUNTA =
            "id, enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por, aciertos, fallos";

    private final ConexionSqlServer conexion;

    public SqlServerRepositorioPreguntas(ConexionSqlServer conexion) {
        if (conexion == null) {
            throw new IllegalArgumentException("La conexion SQL Server no puede ser null.");
        }
        this.conexion = conexion;
    }

    @Override
    public Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                                    String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        return agregarPregunta(enunciado, respuestaCorrecta, creadaPor, respuestasIncorrectas,
                categoria, dificultad ? Pregunta.DIFICULTAD_MAX : Pregunta.DIFICULTAD_DEFECTO);
    }

    @Override
    public Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor,
                                    String[] respuestasIncorrectas, String categoria, int dificultad) {
        // Valida todas las reglas de dominio antes de abrir conexion a SQL Server
        Pregunta validada = new Pregunta(0, enunciado, respuestaCorrecta, creadaPor,
                respuestasIncorrectas, categoria, dificultad);
        String[] inc = validada.getRespuestasIncorrectas();

        String sql = "INSERT INTO dbo.preguntas "
                + "(enunciado, respuesta_correcta, inc1, inc2, inc3, categoria, dificultad, creada_por, aciertos, fallos) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, 0)";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, validada.getEnunciado());
            ps.setString(2, validada.getRespuestaCorrecta());
            ps.setString(3, inc[0]);
            ps.setString(4, inc[1]);
            ps.setString(5, inc[2]);
            ps.setString(6, validada.getCategoria());
            ps.setInt(7, validada.getDificultad());
            ps.setString(8, validada.getCreadaPor());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new RepositorioException("SQL Server no devolvio el ID generado para la pregunta.");
                }
                int idGenerado = keys.getInt(1);
                return new Pregunta(
                        idGenerado,
                        validada.getEnunciado(),
                        validada.getRespuestaCorrecta(),
                        validada.getCreadaPor(),
                        inc,
                        validada.getCategoria(),
                        validada.getDificultad(),
                        0,
                        0);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al guardar pregunta en SQL Server.", e);
        }
    }

    @Override
    public Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                                   String[] respuestasIncorrectas, String categoria, boolean dificultad) {
        return editarPregunta(id, enunciado, respuestaCorrecta, respuestasIncorrectas,
                categoria, dificultad ? Pregunta.DIFICULTAD_MAX : Pregunta.DIFICULTAD_DEFECTO);
    }

    @Override
    public Pregunta editarPregunta(int id, String enunciado, String respuestaCorrecta,
                                   String[] respuestasIncorrectas, String categoria, int dificultad) {
        // Valida invariantes antes de tocar SQL Server
        Pregunta validada = new Pregunta(id, enunciado, respuestaCorrecta, "Sistema",
                respuestasIncorrectas, categoria, dificultad);
        String[] inc = validada.getRespuestasIncorrectas();

        String sql = "UPDATE dbo.preguntas "
                + "SET enunciado = ?, respuesta_correcta = ?, inc1 = ?, inc2 = ?, inc3 = ?, "
                + "categoria = ?, dificultad = ? "
                + "WHERE id = ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, validada.getEnunciado());
            ps.setString(2, validada.getRespuestaCorrecta());
            ps.setString(3, inc[0]);
            ps.setString(4, inc[1]);
            ps.setString(5, inc[2]);
            ps.setString(6, validada.getCategoria());
            ps.setInt(7, validada.getDificultad());
            ps.setInt(8, id);

            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new IllegalArgumentException("Pregunta no encontrada: #" + id);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al editar pregunta #" + id + " en SQL Server.", e);
        }

        Pregunta actualizada = buscarPorId(id);
        if (actualizada == null) {
            throw new IllegalArgumentException("Pregunta no encontrada tras editar: #" + id);
        }
        return actualizada;
    }

    @Override
    public boolean eliminarPregunta(int id) {
        String sql = "DELETE FROM dbo.preguntas WHERE id = ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RepositorioException("Error al eliminar pregunta #" + id + " en SQL Server.", e);
        }
    }

    @Override
    public Pregunta buscarPorId(int id) {
        String sql = "SELECT " + COLUMNAS_PREGUNTA + " FROM dbo.preguntas WHERE id = ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapearPregunta(rs) : null;
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al buscar pregunta #" + id + " en SQL Server.", e);
        }
    }

    @Override
    public List<Pregunta> listarPreguntas() {
        String sql = "SELECT " + COLUMNAS_PREGUNTA + " FROM dbo.preguntas ORDER BY id ASC";
        List<Pregunta> resultado = new ArrayList<>();

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                resultado.add(mapearPregunta(rs));
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al listar preguntas en SQL Server.", e);
        }
    }

    @Override
    public List<Pregunta> listarPorCategoria(String categoria) {
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
        String sql = "SELECT " + COLUMNAS_PREGUNTA
                + " FROM dbo.preguntas WHERE LOWER(categoria) = LOWER(?) ORDER BY id ASC";
        List<Pregunta> resultado = new ArrayList<>();

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, categoria.trim().toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(mapearPregunta(rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al listar preguntas por categoria en SQL Server.", e);
        }
    }

    @Override
    public void registrarRespuesta(int preguntaId, boolean esCorrecta) {
        String sql = esCorrecta
                ? "UPDATE dbo.preguntas SET aciertos = aciertos + 1 WHERE id = ?"
                : "UPDATE dbo.preguntas SET fallos = fallos + 1 WHERE id = ?";

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, preguntaId);
            int filas = ps.executeUpdate();
            if (filas == 0) {
                throw new IllegalArgumentException("Pregunta no encontrada: #" + preguntaId);
            }
        } catch (SQLException e) {
            throw new RepositorioException("Error al registrar respuesta de la pregunta #" + preguntaId + ".", e);
        }
    }

    @Override
    public String rankingCincoMejores() {
        return consultarRanking("=== Ranking 5 preguntas ===\n", true);
    }

    @Override
    public String rankingCincoPeores() {
        return consultarRanking("=== Top 5 preguntas PEOR respondidas ===\n", false);
    }

    private String consultarRanking(String cabecera, boolean descendente) {
        String orden = descendente
                ? "ORDER BY porcentaje DESC, aciertos DESC, id ASC"
                : "ORDER BY porcentaje ASC, fallos DESC, id ASC";

        String sql = "SELECT TOP 5 id, enunciado, aciertos, fallos, "
                + "(CAST(aciertos AS FLOAT) * 100.0 / (aciertos + fallos)) AS porcentaje "
                + "FROM dbo.preguntas "
                + "WHERE (aciertos + fallos) > 0 "
                + orden;

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            StringBuilder sb = new StringBuilder(cabecera);
            boolean hayFilas = false;
            while (rs.next()) {
                hayFilas = true;
                int id = rs.getInt("id");
                String enunciado = rs.getString("enunciado");
                int aciertos = rs.getInt("aciertos");
                int fallos = rs.getInt("fallos");
                double porcentaje = rs.getDouble("porcentaje");

                sb.append("#").append(id)
                        .append(" - ").append(enunciado)
                        .append(" | aciertos: ").append(aciertos)
                        .append(" | fallos: ").append(fallos)
                        .append(" | ").append(String.format(Locale.US, "%.1f", porcentaje))
                        .append("%\n");
            }

            if (!hayFilas) {
                return "Todavía no hay preguntas respondidas para armar ranking.";
            }
            return sb.toString();
        } catch (SQLException e) {
            throw new RepositorioException("Error al consultar ranking de preguntas en SQL Server.", e);
        }
    }

    @Override
    public List<Pregunta> obtenerUnaPorCategoria() {
        String sql = "WITH Seleccion AS ("
                + "SELECT " + COLUMNAS_PREGUNTA + ", "
                + "ROW_NUMBER() OVER (PARTITION BY categoria ORDER BY NEWID()) AS rn "
                + "FROM dbo.preguntas"
                + ") "
                + "SELECT " + COLUMNAS_PREGUNTA + " "
                + "FROM Seleccion "
                + "WHERE rn = 1 "
                + "ORDER BY NEWID()";

        List<Pregunta> resultado = new ArrayList<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                resultado.add(mapearPregunta(rs));
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al seleccionar preguntas por categoria en SQL Server.", e);
        }
    }

    @Override
    public List<Pregunta> obtenerAlAzar(int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        if (cantidad == 0) {
            return new ArrayList<>();
        }

        String sql = "SELECT TOP (?) " + COLUMNAS_PREGUNTA + " FROM dbo.preguntas ORDER BY NEWID()";
        List<Pregunta> resultado = new ArrayList<>();

        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, cantidad);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(mapearPregunta(rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al obtener preguntas al azar en SQL Server.", e);
        }
    }

    @Override
    public List<Pregunta> obtenerPorCategoriaYDificultad(String categoria, int dificultadObjetivo, int cantidad) {
        if (!Pregunta.esCategoriaValida(categoria)) {
            throw new IllegalArgumentException("Categoria invalida: " + categoria);
        }
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }
        if (cantidad == 0) {
            return new ArrayList<>();
        }
        int difObj = Math.max(Pregunta.DIFICULTAD_MIN, Math.min(Pregunta.DIFICULTAD_MAX, dificultadObjetivo));

        // Prioriza dificultad objetivo y hace fallback automatico a la dificultad mas cercana
        String sql = "SELECT TOP (?) " + COLUMNAS_PREGUNTA
                + " FROM dbo.preguntas "
                + "WHERE LOWER(categoria) = LOWER(?) "
                + "ORDER BY ABS(dificultad - ?) ASC, NEWID()";

        List<Pregunta> resultado = new ArrayList<>();
        try (Connection conn = conexion.abrirConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, cantidad);
            ps.setString(2, categoria.trim().toLowerCase(Locale.ROOT));
            ps.setInt(3, difObj);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(mapearPregunta(rs));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw new RepositorioException("Error al obtener preguntas por categoria y dificultad en SQL Server.", e);
        }
    }

    private Pregunta mapearPregunta(ResultSet rs) throws SQLException {
        int rawDif = rs.getInt("dificultad");
        int difNormalizada = Math.max(Pregunta.DIFICULTAD_MIN, Math.min(Pregunta.DIFICULTAD_MAX, rawDif));
        return new Pregunta(
                rs.getInt("id"),
                rs.getString("enunciado"),
                rs.getString("respuesta_correcta"),
                rs.getString("creada_por"),
                new String[] {
                        rs.getString("inc1"),
                        rs.getString("inc2"),
                        rs.getString("inc3")
                },
                rs.getString("categoria"),
                difNormalizada,
                rs.getInt("aciertos"),
                rs.getInt("fallos"));
    }
}
