package Infraestructura;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.regex.Pattern;

public final class AppLogger {

    private static final Logger LOGGER = Logger.getLogger("CuestionarioApp");
    private static final int MAX_BYTES_ARCHIVO = 5 * 1024 * 1024; // 5 MB por archivo
    private static final int CANTIDAD_ARCHIVOS = 5;

    private static final Pattern PATRON_PASSWORD_KV = Pattern.compile(
            "(?i)(password|passwd|clave|secret|keystorePassword)\\s*[:=]\\s*[^\\s,;}\"]+");
    private static final Pattern PATRON_PASSWORD_JSON = Pattern.compile(
            "(?i)\"(password|passwd|clave|secret)\"\\s*:\\s*\"(?:\\\\.|[^\"\\\\])*\"");
    private static final Pattern PATRON_TOKEN = Pattern.compile(
            "(?i)(token)\\s*[:=]\\s*[A-Za-z0-9_\\-+/=.]+");
    private static final Pattern PATRON_PBKDF2_HASH = Pattern.compile(
            "[A-Za-z0-9+/]{20,}=*\\$[A-Za-z0-9+/]{30,}=*");

    private static FileHandler fileHandlerActivo;
    private static boolean inicializado = false;

    static {
        inicializarConsolaPorDefecto();
    }

    private AppLogger() {
    }

    private static synchronized void inicializarConsolaPorDefecto() {
        if (inicializado) {
            return;
        }
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.INFO);
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.ALL);
        console.setFormatter(new FormatoEstructurado());
        try {
            console.setEncoding(StandardCharsets.UTF_8.name());
        } catch (Exception ignorada) {
        }
        LOGGER.addHandler(console);
        inicializado = true;
    }

    public static synchronized void configurar(Path directorioLogs, String nivelTexto) {
        inicializarConsolaPorDefecto();

        Level nivel = mapearNivel(nivelTexto);
        LOGGER.setLevel(nivel);

        if (fileHandlerActivo != null) {
            LOGGER.removeHandler(fileHandlerActivo);
            fileHandlerActivo.close();
            fileHandlerActivo = null;
        }

        if (directorioLogs != null) {
            try {
                Files.createDirectories(directorioLogs);
                String patron = directorioLogs.resolve("cuestionario-%g.log").toAbsolutePath().toString();
                FileHandler fh = new FileHandler(patron, MAX_BYTES_ARCHIVO, CANTIDAD_ARCHIVOS, true);
                fh.setEncoding(StandardCharsets.UTF_8.name());
                fh.setFormatter(new FormatoEstructurado());
                fh.setLevel(Level.ALL);
                LOGGER.addHandler(fh);
                fileHandlerActivo = fh;
            } catch (IOException e) {
                LOGGER.log(Level.WARNING,
                        construirMensaje("AppLogger.configurar", "-", "-",
                                "No se pudo inicializar archivo rotativo en " + directorioLogs + ": " + e.getMessage()));
            }
        }
    }

    public static synchronized void cerrar() {
        if (fileHandlerActivo != null) {
            LOGGER.removeHandler(fileHandlerActivo);
            fileHandlerActivo.close();
            fileHandlerActivo = null;
        }
    }

    public static synchronized void agregarHandler(Handler handler) {
        if (handler != null) {
            handler.setFormatter(new FormatoEstructurado());
            LOGGER.addHandler(handler);
        }
    }

    public static synchronized void removerHandler(Handler handler) {
        if (handler != null) {
            LOGGER.removeHandler(handler);
        }
    }

    public static void info(String origen, String usuario, String ip, String mensaje) {
        LOGGER.log(Level.INFO, construirMensaje(origen, usuario, ip, mensaje));
    }

    public static void info(String origen, String mensaje) {
        info(origen, "-", "-", mensaje);
    }

    public static void warn(String origen, String usuario, String ip, String mensaje) {
        LOGGER.log(Level.WARNING, construirMensaje(origen, usuario, ip, mensaje));
    }

    public static void warn(String origen, String mensaje) {
        warn(origen, "-", "-", mensaje);
    }

    public static void error(String origen, String usuario, String ip, String mensaje, Throwable ex) {
        LOGGER.log(Level.SEVERE, construirMensaje(origen, usuario, ip, mensaje), ex);
    }

    public static void error(String origen, String mensaje, Throwable ex) {
        error(origen, "-", "-", mensaje, ex);
    }

    public static String sanitizar(String texto) {
        if (texto == null) {
            return "";
        }
        String res = PATRON_PASSWORD_JSON.matcher(texto).replaceAll("\"$1\":\"***\"");
        res = PATRON_PASSWORD_KV.matcher(res).replaceAll("$1=***");
        res = PATRON_TOKEN.matcher(res).replaceAll("$1=***");
        res = PATRON_PBKDF2_HASH.matcher(res).replaceAll("***HASH***");
        return res;
    }

    private static String construirMensaje(String origen, String usuario, String ip, String mensaje) {
        String orig = (origen != null && !origen.isBlank()) ? origen.trim() : "Sistema";
        String usr = (usuario != null && !usuario.isBlank()) ? usuario.trim() : "-";
        String addr = (ip != null && !ip.isBlank()) ? ip.trim() : "-";
        return "[" + orig + "] usuario=" + usr + " ip=" + addr + " | " + sanitizar(mensaje);
    }

    private static Level mapearNivel(String nivelTexto) {
        if (nivelTexto == null || nivelTexto.isBlank()) {
            return Level.INFO;
        }
        switch (nivelTexto.trim().toUpperCase(Locale.ROOT)) {
            case "WARN":
            case "WARNING":
                return Level.WARNING;
            case "ERROR":
            case "SEVERE":
                return Level.SEVERE;
            default:
                return Level.INFO;
        }
    }

    private static final class FormatoEstructurado extends Formatter {
        @Override
        public String format(LogRecord record) {
            String ts = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(record.getMillis()));
            String nivel = mapearEtiqueta(record.getLevel());
            StringBuilder sb = new StringBuilder();
            sb.append(ts).append(" [").append(nivel).append("] ")
                    .append(sanitizar(record.getMessage()))
                    .append(System.lineSeparator());
            if (record.getThrown() != null) {
                StringWriter sw = new StringWriter();
                record.getThrown().printStackTrace(new PrintWriter(sw));
                sb.append(sanitizar(sw.toString()));
            }
            return sb.toString();
        }

        private String mapearEtiqueta(Level level) {
            if (level == Level.SEVERE) {
                return "ERROR";
            }
            if (level == Level.WARNING) {
                return "WARN";
            }
            return "INFO";
        }
    }
}
