package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

import Modelos.Partida;
import Modelos.Pregunta;
import Modelos.Rol;
import Modelos.Usuario;
import Seguridad.PasswordHasher;

/**
 * Smoke test end-to-end contra una instancia real de SQL Server.
 * Ejecutar despues de correr 01_schema_y_seed.sql y 02_etapa3_usuarios.sql en SSMS 22
 * y configurar CUESTIONARIO_DB_URL (o CuestionarioApp/config/db.properties).
 */
public class SqlServerSmokeTest {

    public static void main(String[] args) throws Exception {
        ConfiguracionDB config = ConfiguracionDB.cargar();
        if (!config.esSqlServer()) {
            throw new IllegalStateException(
                    "SqlServerSmokeTest requiere modo SQLSERVER. "
                            + "Defina CUESTIONARIO_DB_URL o cree CuestionarioApp/config/db.properties.");
        }

        System.out.println("Conectando con: " + config);
        ConexionSqlServer conexion = new ConexionSqlServer(config);
        conexion.verificarConexionYEsquema();
        System.out.println("[OK] Conexion y esquema verificados (preguntas, partidas, partida_insignias, usuarios).");

        SqlServerRepositorioPreguntas repoPreguntas = new SqlServerRepositorioPreguntas(conexion);
        SqlServerRepositorioHistorial repoHistorial = new SqlServerRepositorioHistorial(conexion);
        SqlServerRepositorioUsuarios repoUsuarios = new SqlServerRepositorioUsuarios(conexion);

        String jugadorPrueba = "__smoke_test_user__";
        Integer idPreguntaCreada = null;
        Integer idUsuarioCreado = null;

        try {
            List<Pregunta> iniciales = repoPreguntas.listarPreguntas();
            System.out.println("[OK] Preguntas existentes en SQL Server: " + iniciales.size());
            if (iniciales.size() < 5) {
                throw new AssertionError("Se esperaban al menos 5 preguntas del seed inicial.");
            }

            // 1. Alta, edicion, estadisticas y borrado de pregunta con caracteres especiales (!, /, =)
            Pregunta creada = repoPreguntas.agregarPregunta(
                    "¡Smoke test! ¿Cuánto es 6/2 = 3?",
                    "3",
                    jugadorPrueba,
                    new String[] { "2", "4", "6" },
                    "ciencia",
                    true);
            idPreguntaCreada = creada.getId();
            System.out.println("[OK] Pregunta insertada con ID #" + idPreguntaCreada);

            Pregunta editada = repoPreguntas.editarPregunta(
                    idPreguntaCreada,
                    "¡Smoke editado! ¿Cuánto es 8/2 = 4?",
                    "4",
                    new String[] { "2", "3", "6" },
                    "ciencia",
                    false);
            if (!editada.getEnunciado().contains("8/2 = 4")) {
                throw new AssertionError("Error al editar pregunta en SQL Server.");
            }
            System.out.println("[OK] Pregunta editada correctamente.");

            repoPreguntas.registrarRespuesta(idPreguntaCreada, true);
            repoPreguntas.registrarRespuesta(idPreguntaCreada, true);
            repoPreguntas.registrarRespuesta(idPreguntaCreada, false);

            Pregunta recargada = repoPreguntas.buscarPorId(idPreguntaCreada);
            if (recargada == null || recargada.getAciertos() != 2 || recargada.getFallos() != 1) {
                throw new AssertionError("No se persistieron correctamente aciertos/fallos: " + recargada);
            }
            System.out.println("[OK] Estadisticas persistidas en SQL Server: " + recargada);

            if (!repoPreguntas.eliminarPregunta(idPreguntaCreada)) {
                throw new AssertionError("No se pudo eliminar la pregunta de prueba.");
            }
            idPreguntaCreada = null;
            System.out.println("[OK] Pregunta de prueba eliminada con eliminarPregunta().");

            // 2. Usuario con PasswordHasher PBKDF2 + unicidad
            String hash = PasswordHasher.hash("ClaveSmoke123!");
            Usuario u = repoUsuarios.crear(jugadorPrueba, hash, Rol.JUGADOR);
            idUsuarioCreado = u.getId();
            Usuario buscado = repoUsuarios.buscarPorUsername(jugadorPrueba.toUpperCase());
            if (buscado == null || !PasswordHasher.verificar("ClaveSmoke123!", buscado.getPasswordHash())
                    || !repoUsuarios.existeUsername(jugadorPrueba)) {
                throw new AssertionError("Error verificando usuario/hash en SQL Server.");
            }
            System.out.println("[OK] Usuario creado y verificado en dbo.usuarios: " + buscado);

            // 3. Seleccion para modo clasico y modo examen
            List<Pregunta> porCategoria = repoPreguntas.obtenerUnaPorCategoria();
            List<Pregunta> alAzar = repoPreguntas.obtenerAlAzar(5);
            if (porCategoria.size() != 5 || alAzar.size() != 5) {
                throw new AssertionError("Seleccion inesperada: porCategoria=" + porCategoria.size()
                        + ", alAzar=" + alAzar.size());
            }
            System.out.println("[OK] Seleccion clasico (5 categorias) y examen (5 al azar) verificada.");

            // 4. Transaccion de partida vinculada a usuario_id + insignias
            Partida partida = new Partida(idUsuarioCreado, jugadorPrueba, "clasico", 5, 4, 40,
                    List.of("ciencia", "historia"));
            repoHistorial.registrarPartida(partida);

            int cant = repoHistorial.cantPartidasDe(jugadorPrueba.toUpperCase());
            String insignias = repoHistorial.cantidadInsigniasDeJugador(jugadorPrueba);
            String ranking = repoHistorial.rankingJugadores(5);
            if (cant != 1 || !insignias.contains("Total: 2") || !ranking.contains(jugadorPrueba)) {
                throw new AssertionError("Error verificando historial/insignias/ranking.");
            }
            System.out.println("[OK] Transaccion partidas (usuario_id=" + idUsuarioCreado
                    + ") + partida_insignias y reportes verificados.");
            System.out.println("SMOKE TEST SQL SERVER (ETAPA 3) APROBADO.");
        } finally {
            try (Connection conn = conexion.abrirConexion()) {
                if (idPreguntaCreada != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.preguntas WHERE id = ?")) {
                        ps.setInt(1, idPreguntaCreada);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.partidas WHERE nombre_jugador = ?")) {
                    ps.setString(1, jugadorPrueba);
                    ps.executeUpdate();
                }
                if (idUsuarioCreado != null) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM dbo.usuarios WHERE id = ?")) {
                        ps.setInt(1, idUsuarioCreado);
                        ps.executeUpdate();
                    }
                }
                System.out.println("[OK] Datos temporales del smoke test eliminados.");
            }
        }
    }
}
