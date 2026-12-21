package Seguridad;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import validador.ValidadorException;

public class ControladorIntentosLogin {

    private static final class EstadoIntento {
        Instant inicioVentana;
        int intentos;
        Instant bloqueadoHasta;

        EstadoIntento(Instant inicioVentana) {
            this.inicioVentana = inicioVentana;
            this.intentos = 0;
            this.bloqueadoHasta = null;
        }
    }

    private final int maxIntentosUsuarioIp;
    private final int maxIntentosSoloIp;
    private final Duration ventana;
    private final Duration duracionBloqueo;
    private final Clock clock;

    private final ConcurrentHashMap<String, EstadoIntento> registros = new ConcurrentHashMap<>();

    public ControladorIntentosLogin(int maxIntentosFallidos, int ventanaSegundos, int bloqueoSegundos) {
        this(maxIntentosFallidos, ventanaSegundos, bloqueoSegundos, Clock.systemUTC());
    }

    public ControladorIntentosLogin(int maxIntentosFallidos, int ventanaSegundos, int bloqueoSegundos, Clock clock) {
        if (maxIntentosFallidos < 1) {
            throw new IllegalArgumentException("maxIntentosFallidos debe ser >= 1.");
        }
        if (ventanaSegundos < 1) {
            throw new IllegalArgumentException("ventanaSegundos debe ser >= 1.");
        }
        if (bloqueoSegundos < 1) {
            throw new IllegalArgumentException("bloqueoSegundos debe ser >= 1.");
        }
        if (clock == null) {
            throw new IllegalArgumentException("El Clock no puede ser null.");
        }
        this.maxIntentosUsuarioIp = maxIntentosFallidos;
        this.maxIntentosSoloIp = Math.max(maxIntentosFallidos * 3, maxIntentosFallidos + 5);
        this.ventana = Duration.ofSeconds(ventanaSegundos);
        this.duracionBloqueo = Duration.ofSeconds(bloqueoSegundos);
        this.clock = clock;
    }

    public void verificarNoBloqueado(String username, String ip) {
        Instant ahora = clock.instant();
        verificarClave(claveUsuarioIp(username, ip), ahora);
        verificarClave(claveSoloIp(ip), ahora);
    }

    /**
     * Registra un intento fallido y devuelve true si acaba de activarse un bloqueo temporal.
     */
    public boolean registrarFallo(String username, String ip) {
        Instant ahora = clock.instant();
        boolean bloqueoUsuario = registrarFalloEnClave(claveUsuarioIp(username, ip), maxIntentosUsuarioIp, ahora);
        boolean bloqueoIp = registrarFalloEnClave(claveSoloIp(ip), maxIntentosSoloIp, ahora);
        return bloqueoUsuario || bloqueoIp;
    }

    public void registrarExito(String username, String ip) {
        registros.remove(claveUsuarioIp(username, ip));
    }

    private void verificarClave(String clave, Instant ahora) {
        EstadoIntento estado = registros.get(clave);
        if (estado == null) {
            return;
        }
        synchronized (estado) {
            if (estado.bloqueadoHasta != null) {
                if (ahora.isBefore(estado.bloqueadoHasta)) {
                    long segRestantes = Math.max(1L, Duration.between(ahora, estado.bloqueadoHasta).toSeconds());
                    throw new ValidadorException(
                            "Demasiados intentos fallidos. Intente nuevamente en " + segRestantes + " segundos.");
                }
                // Bloqueo expirado: reinicia estado
                estado.bloqueadoHasta = null;
                estado.intentos = 0;
                estado.inicioVentana = ahora;
            }
        }
    }

    private boolean registrarFalloEnClave(String clave, int limite, Instant ahora) {
        EstadoIntento estado = registros.computeIfAbsent(clave, k -> new EstadoIntento(ahora));
        synchronized (estado) {
            if (estado.bloqueadoHasta != null && ahora.isBefore(estado.bloqueadoHasta)) {
                return true;
            }
            if (estado.bloqueadoHasta != null || Duration.between(estado.inicioVentana, ahora).compareTo(ventana) >= 0) {
                estado.inicioVentana = ahora;
                estado.intentos = 0;
                estado.bloqueadoHasta = null;
            }
            estado.intentos++;
            if (estado.intentos >= limite) {
                estado.bloqueadoHasta = ahora.plus(duracionBloqueo);
                return true;
            }
            return false;
        }
    }

    private String claveUsuarioIp(String username, String ip) {
        String u = (username != null) ? username.trim().toLowerCase(Locale.ROOT) : "";
        String addr = (ip != null && !ip.isBlank()) ? ip.trim() : "desconocida";
        return "u:" + u + "@ip:" + addr;
    }

    private String claveSoloIp(String ip) {
        String addr = (ip != null && !ip.isBlank()) ? ip.trim() : "desconocida";
        return "ip:" + addr;
    }
}
