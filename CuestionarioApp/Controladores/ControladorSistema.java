package Controladores;

import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

import Infraestructura.AppLogger;
import Parser.Mensaje;
import Servicios.ServiceLocator;
import Sesiones.Contexto;

public class ControladorSistema extends Controlador {

    private final String modoPersistencia;
    private final boolean tlsHabilitado;
    private final Supplier<Boolean> chequeoSaludBd;
    private final Instant inicioServidor;
    private final long cacheSaludTtlNanos;

    private final Object lockSalud = new Object();
    private volatile long ultimoChequeoNanos = 0L;
    private volatile boolean ultimoEstadoBd = true;

    public ControladorSistema(ServiceLocator sl, String modoPersistencia, boolean tlsHabilitado,
                              Supplier<Boolean> chequeoSaludBd, Instant inicioServidor) {
        this(sl, modoPersistencia, tlsHabilitado, chequeoSaludBd, inicioServidor, Duration.ZERO);
    }

    public ControladorSistema(ServiceLocator sl, String modoPersistencia, boolean tlsHabilitado,
                              Supplier<Boolean> chequeoSaludBd, Instant inicioServidor,
                              Duration cacheSaludTtl) {
        super(sl);
        this.modoPersistencia = (modoPersistencia != null && !modoPersistencia.isBlank())
                ? modoPersistencia.trim().toUpperCase()
                : "MEMORIA";
        this.tlsHabilitado = tlsHabilitado;
        this.chequeoSaludBd = (chequeoSaludBd != null) ? chequeoSaludBd : () -> true;
        this.inicioServidor = (inicioServidor != null) ? inicioServidor : Instant.now();
        this.cacheSaludTtlNanos = (cacheSaludTtl != null && !cacheSaludTtl.isNegative())
                ? cacheSaludTtl.toNanos()
                : 0L;
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        String ip = (contexto != null) ? contexto.getIpCliente() : "desconocida";
        switch (mensaje.getAccion()) {
            case "ping":
                return "PONG";
            case "health": {
                boolean bdOk = consultarSaludBdConCache();
                long uptimeSeg = Math.max(0L, Duration.between(inicioServidor, Instant.now()).toSeconds());
                String estado = bdOk ? "UP" : "DEGRADED";
                String estadoBd = bdOk ? "UP" : "DOWN";
                String estadoTls = tlsHabilitado ? "ENABLED" : "DISABLED";

                AppLogger.info("ControladorSistema.health", "-", ip,
                        "estado=" + estado + " persistencia=" + modoPersistencia + " bd=" + estadoBd + " tls=" + estadoTls);

                return "HEALTH | estado=" + estado
                        + " | persistencia=" + modoPersistencia
                        + " | bd=" + estadoBd
                        + " | tls=" + estadoTls
                        + " | uptimeSeg=" + uptimeSeg;
            }
            default:
                return "Acción no reconocida. Opciones: ping, health";
        }
    }

    private boolean consultarSaludBdConCache() {
        if (cacheSaludTtlNanos <= 0L) {
            return Boolean.TRUE.equals(chequeoSaludBd.get());
        }
        long ahora = System.nanoTime();
        long ultimo = ultimoChequeoNanos;
        if (ultimo != 0L && (ahora - ultimo) < cacheSaludTtlNanos) {
            return ultimoEstadoBd;
        }
        synchronized (lockSalud) {
            ahora = System.nanoTime();
            if (ultimoChequeoNanos != 0L && (ahora - ultimoChequeoNanos) < cacheSaludTtlNanos) {
                return ultimoEstadoBd;
            }
            boolean ok = Boolean.TRUE.equals(chequeoSaludBd.get());
            ultimoEstadoBd = ok;
            ultimoChequeoNanos = System.nanoTime();
            return ok;
        }
    }
}
