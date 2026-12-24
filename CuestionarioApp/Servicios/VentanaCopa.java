package Servicios;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Calcula ventanas semanales de la Copa (lunes 00:00 a lunes siguiente 00:00, hora Argentina)
 * convertidas a UTC para coincidir exactamente con SYSUTCDATETIME() en SQL Server.
 */
public final class VentanaCopa {

    public static final ZoneId ZONA_ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final String[] MESES_ES = {
            "ene", "feb", "mar", "abr", "may", "jun",
            "jul", "ago", "sep", "oct", "nov", "dic"
    };

    private final String periodo;       // "actual" o "anterior"
    private final String estado;        // "ACTIVA" o "FINALIZADA"
    private final Instant inicioUtc;    // inclusivo
    private final Instant finUtc;       // exclusivo
    private final String etiquetaSemana;
    private final String cuentaRegresiva;

    private VentanaCopa(String periodo, String estado, Instant inicioUtc, Instant finUtc,
                        String etiquetaSemana, String cuentaRegresiva) {
        this.periodo = periodo;
        this.estado = estado;
        this.inicioUtc = inicioUtc;
        this.finUtc = finUtc;
        this.etiquetaSemana = etiquetaSemana;
        this.cuentaRegresiva = cuentaRegresiva;
    }

    public static VentanaCopa paraPeriodo(String periodoRaw, Instant ahora) {
        String p = (periodoRaw == null) ? "actual" : periodoRaw.trim().toLowerCase();
        if ("anterior".equals(p)) {
            return anterior(ahora);
        }
        return actual(ahora);
    }

    public static VentanaCopa actual(Instant ahora) {
        Instant ref = (ahora != null) ? ahora : Instant.now();
        LocalDate lunesActual = ref.atZone(ZONA_ARGENTINA)
                .toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lunesSiguiente = lunesActual.plusWeeks(1);

        Instant inicio = lunesActual.atStartOfDay(ZONA_ARGENTINA).toInstant();
        Instant fin = lunesSiguiente.atStartOfDay(ZONA_ARGENTINA).toInstant();

        String etiqueta = formatearRango(lunesActual, lunesSiguiente.minusDays(1));
        String regresiva = calcularCuentaRegresiva(ref, fin);

        return new VentanaCopa("actual", "ACTIVA", inicio, fin, etiqueta, regresiva);
    }

    public static VentanaCopa anterior(Instant ahora) {
        Instant ref = (ahora != null) ? ahora : Instant.now();
        LocalDate lunesActual = ref.atZone(ZONA_ARGENTINA)
                .toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate lunesAnterior = lunesActual.minusWeeks(1);

        Instant inicio = lunesAnterior.atStartOfDay(ZONA_ARGENTINA).toInstant();
        Instant fin = lunesActual.atStartOfDay(ZONA_ARGENTINA).toInstant();

        String etiqueta = formatearRango(lunesAnterior, lunesActual.minusDays(1));
        return new VentanaCopa("anterior", "FINALIZADA", inicio, fin, etiqueta, "Copa finalizada");
    }

    private static String formatearRango(LocalDate inicio, LocalDate fin) {
        String mesIni = MESES_ES[inicio.getMonthValue() - 1];
        String mesFin = MESES_ES[fin.getMonthValue() - 1];
        if (inicio.getMonthValue() == fin.getMonthValue()) {
            return inicio.getDayOfMonth() + " – " + fin.getDayOfMonth() + " " + mesFin;
        }
        return inicio.getDayOfMonth() + " " + mesIni + " – " + fin.getDayOfMonth() + " " + mesFin;
    }

    private static String calcularCuentaRegresiva(Instant ahora, Instant fin) {
        Duration restante = Duration.between(ahora, fin);
        if (restante.isNegative() || restante.isZero()) {
            return "Cerrando copa...";
        }
        long horas = restante.toHours();
        if (horas >= 48) {
            long dias = (horas + 23) / 24;
            return "Termina en " + dias + " días";
        }
        if (horas >= 24) {
            return "Termina mañana";
        }
        if (horas >= 1) {
            return "Termina en " + horas + (horas == 1 ? " hora" : " horas");
        }
        long mins = Math.max(1, restante.toMinutes());
        return "Termina en " + mins + " min";
    }

    public String getPeriodo() { return periodo; }
    public String getEstado() { return estado; }
    public Instant getInicioUtc() { return inicioUtc; }
    public Instant getFinUtc() { return finUtc; }
    public String getEtiquetaSemana() { return etiquetaSemana; }
    public String getCuentaRegresiva() { return cuentaRegresiva; }

    public ZonedDateTime getInicioArgentina() {
        return inicioUtc.atZone(ZONA_ARGENTINA);
    }
}
