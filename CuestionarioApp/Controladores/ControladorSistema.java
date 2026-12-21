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

    public ControladorSistema(ServiceLocator sl, String modoPersistencia, boolean tlsHabilitado,
                              Supplier<Boolean> chequeoSaludBd, Instant inicioServidor) {
        super(sl);
        this.modoPersistencia = (modoPersistencia != null && !modoPersistencia.isBlank())
                ? modoPersistencia.trim().toUpperCase()
                : "MEMORIA";
        this.tlsHabilitado = tlsHabilitado;
        this.chequeoSaludBd = (chequeoSaludBd != null) ? chequeoSaludBd : () -> true;
        this.inicioServidor = (inicioServidor != null) ? inicioServidor : Instant.now();
    }

    @Override
    public String ProcesarMensaje(Mensaje mensaje, Contexto contexto) {
        String ip = (contexto != null) ? contexto.getIpCliente() : "desconocida";
        switch (mensaje.getAccion()) {
            case "ping":
                return "PONG";
            case "health": {
                boolean bdOk = Boolean.TRUE.equals(chequeoSaludBd.get());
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
}
