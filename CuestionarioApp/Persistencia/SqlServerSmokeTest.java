package Persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import Modelos.Barrio;
import Modelos.DatosCopa.PosicionBarrio;
import Modelos.DatosCopa.PosicionJugador;
import Modelos.Partida;
import Modelos.Pregunta;
import Modelos.ProgresoCategoria.ResultadoActualizacion;
import Modelos.Rol;
import Modelos.Usuario;
import Modelos.VistaPregunta;
import Modelos.VistaPregunta.ResultadoPregunta;
import Seguridad.PasswordHasher;
import Servicios.VentanaCopa;

/**
 * Smoke test end-to-end contra una instancia real de SQL Server.
 * Ejecutar despues de correr 01_schema_y_seed.sql, 02_etapa3_usuarios.sql y 03_etapa6_barrios.sql en SSMS 22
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
        System.out.println("[OK] Conexion y esquema verificados (preguntas, partidas, partida_insignias, usuarios, barrios).");

        SqlServerRepositorioPreguntas repoPreguntas = new SqlServerRepositorioPreguntas(conexion);
        SqlServerRepositorioHistorial repoHistorial = new SqlServerRepositorioHistorial(conexion);
        SqlServerRepositorioUsuarios repoUsuarios = new SqlServerRepositorioUsuarios(conexion);
        SqlServerRepositorioBarrios repoBarrios = new SqlServerRepositorioBarrios(conexion);
        SqlServerRepositorioCopa repoCopa = new SqlServerRepositorioCopa(conexion);
        SqlServerRepositorioProgresoCategorias repoProgreso = new SqlServerRepositorioProgresoCategorias(conexion);
        SqlServerRepositorioVistasPreguntas repoVistas = new SqlServerRepositorioVistasPreguntas(conexion);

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

            // 2b. Catalogo de barrios y asignacion fija al usuario
            List<Barrio> barrios = repoBarrios.listarTodos();
            if (barrios.size() < 8) {
                throw new AssertionError("Se esperaban al menos 8 barrios en dbo.barrios, encontrados: " + barrios.size());
            }
            List<Barrio> busquedaMoron = repoBarrios.buscarPorNombre("moron");
            if (busquedaMoron.isEmpty() || !busquedaMoron.get(0).getNombre().equalsIgnoreCase("Morón")) {
                throw new AssertionError("La busqueda sin tildes de 'moron' no devolvio Morón.");
            }
            Barrio elegido = busquedaMoron.get(0);
            repoUsuarios.asignarBarrio(idUsuarioCreado, elegido.getId());
            Usuario conBarrio = repoUsuarios.buscarPorUsername(jugadorPrueba);
            if (conBarrio == null || !Integer.valueOf(elegido.getId()).equals(conBarrio.getBarrioId())) {
                throw new AssertionError("No se persistio barrio_id en dbo.usuarios.");
            }
            boolean bloqueoCambio = false;
            try {
                repoUsuarios.asignarBarrio(idUsuarioCreado, barrios.get(0).getId());
            } catch (IllegalStateException esperada) {
                bloqueoCambio = true;
            }
            if (!bloqueoCambio) {
                throw new AssertionError("Se esperaba bloqueo al intentar cambiar un barrio ya asignado.");
            }
            System.out.println("[OK] Catalogo de barrios (" + barrios.size() + ") y asignacion fija (" + elegido.getNombre() + ") verificados.");

            // 2c. Edicion de perfil (nombre_visible y avatar)
            repoUsuarios.actualizarPerfil(idUsuarioCreado, "Jugador Smoke", "mate");
            Usuario perfilAct = repoUsuarios.buscarPorUsername(jugadorPrueba);
            if (perfilAct == null || !"Jugador Smoke".equals(perfilAct.getNombreVisible())
                    || !"mate".equals(perfilAct.getAvatar())) {
                throw new AssertionError("No se persistieron nombre_visible/avatar en dbo.usuarios.");
            }
            System.out.println("[OK] Edicion de perfil (nombre_visible y avatar) verificada en dbo.usuarios.");

            // 3. Seleccion para modo clasico, examen y categoria con dificultad progresiva
            List<Pregunta> porCategoria = repoPreguntas.obtenerUnaPorCategoria();
            List<Pregunta> alAzar = repoPreguntas.obtenerAlAzar(5);
            List<Pregunta> deMate = repoPreguntas.obtenerPorCategoriaYDificultad("matematica", 2, 5);
            if (porCategoria.size() < 5 || alAzar.size() != 5 || deMate.isEmpty()) {
                throw new AssertionError("Seleccion inesperada: porCategoria=" + porCategoria.size()
                        + ", alAzar=" + alAzar.size() + ", matematica=" + deMate.size());
            }
            System.out.println("[OK] Seleccion clasico (" + porCategoria.size()
                    + " categorias), examen (5) y categoria matematica (" + deMate.size() + ") verificada.");

            // 3b. Progreso por categorias y subida de nivel en SQL Server
            ResultadoActualizacion updNivel = repoProgreso.sumarAciertos(idUsuarioCreado, "matematica", 10);
            if (!updNivel.isSubioNivel() || updNivel.getProgreso().getNivelActual() != 1
                    || !"Matemática 1".equals(updNivel.getNuevaInsignia())) {
                throw new AssertionError("Error verificando progreso/subida de nivel en dbo.usuario_categoria_progreso.");
            }
            System.out.println("[OK] Progreso por categoria verificado en SQL Server: " + updNivel.getNuevaInsignia());

            // 3c. Antirrepeticion batch en dbo.usuario_pregunta_vista
            Pregunta primeraMate = deMate.get(0);
            repoVistas.registrarVistasLote(
                    idUsuarioCreado,
                    List.of(new ResultadoPregunta(primeraMate.getId(), false)),
                    Instant.now());
            Map<Integer, VistaPregunta> vistasMate = repoVistas.obtenerVistasUsuario(idUsuarioCreado, "matematica");
            VistaPregunta vp = vistasMate.get(primeraMate.getId());
            if (vp == null || vp.getVecesVista() != 1 || !vp.isFalladaUltimaVez()) {
                throw new AssertionError("Error verificando registro batch en dbo.usuario_pregunta_vista.");
            }
            System.out.println("[OK] Antirrepeticion batch en dbo.usuario_pregunta_vista verificada.");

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

            // 5. Consultas semanales de Copa (ranking barrios, jugadores y mi barrio)
            VentanaCopa ventana = VentanaCopa.actual(Instant.now());
            List<PosicionBarrio> rBarrios = repoCopa.rankingBarrios(ventana.getInicioUtc(), ventana.getFinUtc());
            List<PosicionJugador> rJugs = repoCopa.rankingJugadores(ventana.getInicioUtc(), ventana.getFinUtc(), 10);
            List<PosicionJugador> rVecinos = repoCopa.jugadoresDeBarrio(elegido.getId(), ventana.getInicioUtc(), ventana.getFinUtc(), 10);
            boolean barrioConPuntos = rBarrios.stream()
                    .anyMatch(b -> b.getBarrioId() == elegido.getId() && b.getPuntos() >= 40 && b.getParticipantes() >= 1);
            boolean jugadorEnRanking = rJugs.stream()
                    .anyMatch(j -> jugadorPrueba.equalsIgnoreCase(j.getUsername()) && j.getPuntos() >= 40);
            if (!barrioConPuntos || !jugadorEnRanking || rVecinos.isEmpty()) {
                throw new AssertionError("Error verificando consultas semanales de SqlServerRepositorioCopa.");
            }
            System.out.println("[OK] Copa semanal SQL Server verificada (barrios=" + rBarrios.size()
                    + ", jugadores=" + rJugs.size() + ", vecinos=" + rVecinos.size() + ").");
            System.out.println("SMOKE TEST SQL SERVER (ETAPA 12 / ANTIRREPETICION) APROBADO.");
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
