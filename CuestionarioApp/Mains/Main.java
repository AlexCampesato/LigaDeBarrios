package Mains;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

import App.OchurusApp;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Configuracion.ConfiguracionServidor;
import Contenedores.ContenedorHistorial;
import Contenedores.ContenedorPreguntas;
import Contenedores.ContenedorUsuarios;
import Controladores.ControladorAuth;
import Controladores.ControladorJuego;
import Controladores.ControladorPreguntas;
import Controladores.ControladorReportes;
import Controladores.ControladorSistema;
import Infraestructura.AppLogger;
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
import Seguridad.Autorizador;
import Seguridad.ControladorIntentosLogin;
import Seguridad.PasswordHasher;
import Seguridad.TlsConfigFactory;
import Servicios.ServiceLocator;

public class Main {

    public static final String ENV_ADMIN_USER = "CUESTIONARIO_ADMIN_USER";
    public static final String ENV_ADMIN_PASSWORD = "CUESTIONARIO_ADMIN_PASSWORD";

    public static void main(String[] args) {
        Instant inicioServidor = Instant.now();

        ConfiguracionServidor serverConfig = ConfiguracionServidor.cargar();
        AppLogger.configurar(Path.of(serverConfig.getLogsDir()), serverConfig.getLogsLevel());
        AppLogger.info("Main.startup", "Configuracion del servidor cargada: " + serverConfig);

        Autorizador.configurarTimeoutSesion(Duration.ofMinutes(serverConfig.getSessionTimeoutMinutes()));

        ControladorIntentosLogin intentosLogin = new ControladorIntentosLogin(
                serverConfig.getAuthMaxIntentosFallidos(),
                serverConfig.getAuthVentanaSegundos(),
                serverConfig.getAuthBloqueoSegundos());

        ConfiguracionDB dbConfig = ConfiguracionDB.cargar();
        RepositorioHistorial historial;
        RepositorioPreguntas preguntas;
        RepositorioUsuarios usuarios;
        Supplier<Boolean> chequeoSaludBd;
        String modoPersistencia;

        if (dbConfig.esSqlServer()) {
            ConexionSqlServer conexion = new ConexionSqlServer(dbConfig);
            conexion.verificarConexionYEsquema();
            historial = new SqlServerRepositorioHistorial(conexion);
            preguntas = new SqlServerRepositorioPreguntas(conexion);
            usuarios = new SqlServerRepositorioUsuarios(conexion);
            chequeoSaludBd = conexion::probarSalud;
            modoPersistencia = "SQLSERVER";
            AppLogger.info("Main.startup", "Persistencia activa: SQL Server (" + dbConfig.getOrigen() + ")");
        } else {
            historial = new ContenedorHistorial();
            preguntas = new ContenedorPreguntas();
            usuarios = new ContenedorUsuarios();
            cargarPreguntasDePrueba(preguntas);
            chequeoSaludBd = () -> true;
            modoPersistencia = "MEMORIA";
            AppLogger.info("Main.startup", "Persistencia activa: MEMORIA "
                    + "(configure CUESTIONARIO_DB_URL o CuestionarioApp/config/db.properties para usar SQL Server)");
        }

        asegurarAdminInicialDesdeEntorno(usuarios);

        ServiceLocator sl = new BuilderServiceLocator()
                .agregar("historial", historial)
                .agregar("preguntas", preguntas)
                .agregar("usuarios", usuarios)
                .agregar("intentosLogin", intentosLogin)
                .build();

        BuilderApp builderApp = new BuilderApp()
                .controlador("auth", () -> new ControladorAuth(sl, intentosLogin))
                .controlador("pregunta", () -> new ControladorPreguntas(sl))
                .controlador("juego", () -> new ControladorJuego(sl))
                .controlador("reporte", () -> new ControladorReportes(sl))
                .controlador("sistema", () -> new ControladorSistema(
                        sl, modoPersistencia, serverConfig.isTlsEnabled(), chequeoSaludBd, inicioServidor))
                .setParser(new AutoDetectParser())
                .sinNombreInicial()
                .usarSockets()
                .setPuerto(serverConfig.getPuerto())
                .setMaxClientes(serverConfig.getMaxClientes())
                .setColaEspera(serverConfig.getColaEspera())
                .setTimeoutClienteMs(serverConfig.getSocketTimeoutMs());

        if (serverConfig.isTlsEnabled()) {
            builderApp.conSSLContext(TlsConfigFactory.crearSSLContext(serverConfig));
            AppLogger.info("Main.startup", "Transporte TLS habilitado (KeyStore: "
                    + serverConfig.getTlsKeystorePath() + ")");
        } else {
            AppLogger.info("Main.startup", "Transporte TCP plano activo (habilite server.tls.enabled=true para TLS)");
        }

        OchurusApp app = builderApp.build();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            AppLogger.info("Main.shutdown", "Deteniendo servidor Ochurus...");
            app.detener();
            AppLogger.cerrar();
        }, "ochurus-shutdown"));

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
            AppLogger.warn("Main.bootstrapAdmin", limpio, "-",
                    "Se ignoro " + ENV_ADMIN_USER + ": la contrasena debe tener al menos 6 caracteres.");
            return;
        }
        if (!usuarios.existeUsername(limpio)) {
            usuarios.crear(limpio, PasswordHasher.hash(adminPass), Rol.ADMIN);
            AppLogger.info("Main.bootstrapAdmin", limpio, "-", "Usuario ADMIN inicial creado correctamente");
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
