package Mains;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Supplier;

import App.OchurusApp;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Configuracion.ConfiguracionServidor;
import Contenedores.ContenedorBarrios;
import Contenedores.ContenedorCopa;
import Contenedores.ContenedorHistorial;
import Contenedores.ContenedorPreguntas;
import Contenedores.ContenedorProgresoCategorias;
import Contenedores.ContenedorUsuarios;
import Contenedores.ContenedorVistasPreguntas;
import Controladores.Controlador;
import Controladores.ControladorAuth;
import Controladores.ControladorBarrios;
import Controladores.ControladorCopa;
import Controladores.ControladorJuego;
import Controladores.ControladorPreguntas;
import Controladores.ControladorReportes;
import Controladores.ControladorSistema;
import Infraestructura.AppLogger;
import Modelos.Rol;
import Parser.AutoDetectParser;
import Persistencia.ConexionSqlServer;
import Persistencia.ConfiguracionDB;
import Persistencia.SqlServerRepositorioBarrios;
import Persistencia.SqlServerRepositorioCopa;
import Persistencia.SqlServerRepositorioHistorial;
import Persistencia.SqlServerRepositorioPreguntas;
import Persistencia.SqlServerRepositorioProgresoCategorias;
import Persistencia.SqlServerRepositorioUsuarios;
import Persistencia.SqlServerRepositorioVistasPreguntas;
import Repositorios.RepositorioBarrios;
import Repositorios.RepositorioCopa;
import Repositorios.RepositorioHistorial;
import Repositorios.RepositorioPreguntas;
import Repositorios.RepositorioProgresoCategorias;
import Repositorios.RepositorioUsuarios;
import Repositorios.RepositorioVistasPreguntas;
import Seguridad.Autorizador;
import Seguridad.ControladorIntentosLogin;
import Seguridad.PasswordHasher;
import Seguridad.TlsConfigFactory;
import Servicios.ServiceLocator;
import Web.ServidorWebHttp;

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
        RepositorioBarrios barrios;
        RepositorioCopa copa;
        RepositorioProgresoCategorias progresoCategorias;
        RepositorioVistasPreguntas vistasPreguntas;
        ConexionSqlServer conexionSqlServer = null;
        Supplier<Boolean> chequeoSaludBd;
        String modoPersistencia;

        if (dbConfig.esSqlServer()) {
            conexionSqlServer = new ConexionSqlServer(dbConfig);
            conexionSqlServer.verificarConexionYEsquema();
            historial = new SqlServerRepositorioHistorial(conexionSqlServer);
            preguntas = new SqlServerRepositorioPreguntas(conexionSqlServer);
            usuarios = new SqlServerRepositorioUsuarios(conexionSqlServer);
            barrios = new SqlServerRepositorioBarrios(conexionSqlServer);
            copa = new SqlServerRepositorioCopa(conexionSqlServer);
            progresoCategorias = new SqlServerRepositorioProgresoCategorias(conexionSqlServer);
            vistasPreguntas = new SqlServerRepositorioVistasPreguntas(conexionSqlServer);
            chequeoSaludBd = conexionSqlServer::probarSalud;
            modoPersistencia = "SQLSERVER";
            AppLogger.info("Main.startup", "Persistencia activa: SQL Server (" + dbConfig.getOrigen() + ")");
        } else {
            ContenedorHistorial histMem = new ContenedorHistorial();
            historial = histMem;
            preguntas = new ContenedorPreguntas();
            usuarios = new ContenedorUsuarios();
            barrios = new ContenedorBarrios();
            copa = new ContenedorCopa(histMem, usuarios, barrios);
            progresoCategorias = new ContenedorProgresoCategorias();
            vistasPreguntas = new ContenedorVistasPreguntas();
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
                .agregar("barrios", barrios)
                .agregar("copa", copa)
                .agregar("progresoCategorias", progresoCategorias)
                .agregar("vistasPreguntas", vistasPreguntas)
                .agregar("intentosLogin", intentosLogin)
                .build();

        Duration cacheSaludTtl = Duration.ofSeconds(8);

        BuilderApp builderApp = new BuilderApp()
                .controlador("auth", () -> new ControladorAuth(sl, intentosLogin))
                .controlador("barrio", () -> new ControladorBarrios(sl))
                .controlador("copa", () -> new ControladorCopa(sl))
                .controlador("pregunta", () -> new ControladorPreguntas(sl))
                .controlador("juego", () -> new ControladorJuego(sl))
                .controlador("reporte", () -> new ControladorReportes(sl))
                .controlador("sistema", () -> new ControladorSistema(
                        sl, modoPersistencia, serverConfig.isTlsEnabled(), chequeoSaludBd, inicioServidor, cacheSaludTtl))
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

        ServidorWebHttp servidorWeb = null;
        if (serverConfig.isWebEnabled()) {
            Map<String, Controlador> controladoresWeb = Map.of(
                    "auth", new ControladorAuth(sl, intentosLogin),
                    "barrio", new ControladorBarrios(sl),
                    "copa", new ControladorCopa(sl),
                    "pregunta", new ControladorPreguntas(sl),
                    "juego", new ControladorJuego(sl),
                    "reporte", new ControladorReportes(sl),
                    "sistema", new ControladorSistema(
                            sl, modoPersistencia, serverConfig.isTlsEnabled(), chequeoSaludBd, inicioServidor, cacheSaludTtl));

            servidorWeb = new ServidorWebHttp(
                    serverConfig.getWebHost(),
                    serverConfig.getWebPort(),
                    null,
                    controladoresWeb,
                    Duration.ofMinutes(serverConfig.getSessionTimeoutMinutes()),
                    Math.max(16, Math.min(24, serverConfig.getMaxClientes())),
                    Math.max(32, serverConfig.getColaEspera()));
            servidorWeb.iniciar();
        } else {
            AppLogger.info("Main.startup", "Puente Web HTTP deshabilitado (server.web.enabled=false)");
        }

        final ServidorWebHttp webRef = servidorWeb;
        final ConexionSqlServer sqlRef = conexionSqlServer;
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            AppLogger.info("Main.shutdown", "Deteniendo servidor Ochurus y puente Web...");
            if (webRef != null) {
                webRef.detener();
            }
            app.detener();
            if (sqlRef != null) {
                sqlRef.cerrarPool();
            }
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
        preguntas.agregarPregunta("¿Qué año es?", "2026", "Natali", new String[]{"2022", "2020", "2019"}, "historia", 1);
        preguntas.agregarPregunta("¿Cuál es el símbolo del agua?", "H2O", "Sistema", new String[]{"CO2", "O2", "NaCl"}, "ciencia", 1);
        preguntas.agregarPregunta("¿Cuántos jugadores tiene un equipo de fútbol?", "11", "Sistema", new String[]{"9", "10", "12"}, "deporte", 1);
        preguntas.agregarPregunta("¿Capital de Argentina?", "Buenos Aires", "Sistema", new String[]{"Córdoba", "Rosario", "Mendoza"}, "geografia", 1);
        preguntas.agregarPregunta("¿Quién pintó la Mona Lisa?", "Leonardo da Vinci", "Sistema", new String[]{"Picasso", "Van Gogh", "Dalí"}, "arte", 1);
        preguntas.agregarPregunta("¿Cuánto es 7 x 8?", "56", "Sistema", new String[]{"54", "48", "64"}, "matematica", 1);
    }
}
