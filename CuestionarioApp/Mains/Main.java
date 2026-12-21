package Mains;

import App.OchurusApp;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Contenedores.ContenedorHistorial;
import Contenedores.ContenedorPreguntas;
import Contenedores.ContenedorUsuarios;
import Controladores.ControladorAuth;
import Controladores.ControladorJuego;
import Controladores.ControladorPreguntas;
import Controladores.ControladorReportes;
import Modelos.Rol;
import Parser.AutoDetectParser;
import Persistencia.ConexionSqlServer;
import Persistencia.ConfiguracionDB;
import Persistencia.SqlServerRepositorioHistorial;
import Persistencia.SqlServerRepositorioPreguntas;
import Persistencia.SqlServerRepositorioUsuarios;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Repositorios.RepositorioUsuarios;
import Seguridad.PasswordHasher;
import Servicios.ServiceLocator;

public class Main {

    public static final String ENV_ADMIN_USER = "CUESTIONARIO_ADMIN_USER";
    public static final String ENV_ADMIN_PASSWORD = "CUESTIONARIO_ADMIN_PASSWORD";

    public static void main(String[] args) {

        ConfiguracionDB config = ConfiguracionDB.cargar();
        RepositorioHistorial historial;
        RepositorioPreguntas preguntas;
        RepositorioUsuarios usuarios;

        if (config.esSqlServer()) {
            ConexionSqlServer conexion = new ConexionSqlServer(config);
            conexion.verificarConexionYEsquema();
            historial = new SqlServerRepositorioHistorial(conexion);
            preguntas = new SqlServerRepositorioPreguntas(conexion);
            usuarios = new SqlServerRepositorioUsuarios(conexion);
            System.out.println("[CuestionarioApp] Persistencia activa: SQL Server (" + config.getOrigen() + ")");
        } else {
            historial = new ContenedorHistorial();
            preguntas = new ContenedorPreguntas();
            usuarios = new ContenedorUsuarios();
            cargarPreguntasDePrueba(preguntas);
            System.out.println("[CuestionarioApp] Persistencia activa: MEMORIA ("
                    + "defina CUESTIONARIO_DB_URL o CuestionarioApp/config/db.properties para usar SQL Server)");
        }

        asegurarAdminInicialDesdeEntorno(usuarios);

        ServiceLocator sl = new BuilderServiceLocator()
                .agregar("historial", historial)
                .agregar("preguntas", preguntas)
                .agregar("usuarios", usuarios)
                .build();

        OchurusApp app = new BuilderApp()
                .controlador("auth", () -> new ControladorAuth(sl))
                .controlador("pregunta", () -> new ControladorPreguntas(sl))
                .controlador("juego", () -> new ControladorJuego(sl))
                .controlador("reporte", () -> new ControladorReportes(sl))
                .setParser(new AutoDetectParser())
                .sinNombreInicial()
                .usarSockets()
                .setPuerto(8080)
                .setMaxClientes(50)
                .setColaEspera(20)
                .setTimeoutClienteMs(300_000)
                .build();

        Runtime.getRuntime().addShutdownHook(new Thread(app::detener, "ochurus-shutdown"));
        app.run();
    }

    private static void asegurarAdminInicialDesdeEntorno(RepositorioUsuarios usuarios) {
        String adminUser = System.getenv(ENV_ADMIN_USER);
        String adminPass = System.getenv(ENV_ADMIN_PASSWORD);

        if (adminUser == null || adminUser.isBlank() || adminPass == null || adminPass.isEmpty()) {
            return;
        }
        String limpio = adminUser.trim();
        if (adminPass.length() < 6) {
            System.err.println("[CuestionarioApp] Se ignoro " + ENV_ADMIN_USER
                    + ": la contrasena en " + ENV_ADMIN_PASSWORD + " debe tener al menos 6 caracteres.");
            return;
        }
        if (!usuarios.existeUsername(limpio)) {
            usuarios.crear(limpio, PasswordHasher.hash(adminPass), Rol.ADMIN);
            System.out.println("[CuestionarioApp] Usuario ADMIN inicial creado: " + limpio);
        }
    }

    private static void cargarPreguntasDePrueba(RepositorioPreguntas preguntas) {
        preguntas.agregarPregunta("¿Qué año es?", "2026", "Natali", new String[]{"2022", "2020", "2019"}, "historia", false);
        preguntas.agregarPregunta("¿Cuál es el símbolo del agua?", "H2O", "Sistema", new String[]{"CO2", "O2", "NaCl"}, "ciencia", false);
        preguntas.agregarPregunta("¿Cuántos jugadores tiene un equipo de fútbol?", "11", "Sistema", new String[]{"9", "10", "12"}, "deporte", false);
        preguntas.agregarPregunta("¿Capital de Argentina?", "Buenos Aires", "Sistema", new String[]{"Córdoba", "Rosario", "Mendoza"}, "geografia", false);
        preguntas.agregarPregunta("¿Quién pintó la Mona Lisa?", "Leonardo da Vinci", "Sistema", new String[]{"Picasso", "Van Gogh", "Dalí"}, "arte", false);
    }
}
