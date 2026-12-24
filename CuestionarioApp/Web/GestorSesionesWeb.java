package Web;

import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import Modelos.SesionUsuario;
import Seguridad.Autorizador;
import Sesiones.Contexto;

public class GestorSesionesWeb {

    public static final class EntradaSesion {
        private final Contexto contexto;
        private final Object lock = new Object();

        public EntradaSesion(Contexto contexto) {
            this.contexto = contexto;
        }

        public Contexto getContexto() {
            return contexto;
        }

        public Object getLock() {
            return lock;
        }
    }

    private final ConcurrentHashMap<String, EntradaSesion> sesiones = new ConcurrentHashMap<>();
    private final int maxSesiones;

    public GestorSesionesWeb() {
        this(1_000);
    }

    public GestorSesionesWeb(int maxSesiones) {
        if (maxSesiones < 1) {
            throw new IllegalArgumentException("maxSesiones debe ser >= 1.");
        }
        this.maxSesiones = maxSesiones;
    }

    public EntradaSesion obtener(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return sesiones.get(token.trim());
    }

    public void registrar(String token, EntradaSesion entrada, Duration timeoutSesion) {
        if (token == null || token.isBlank() || entrada == null) {
            return;
        }
        if (sesiones.size() >= maxSesiones) {
            limpiarExpiradas(timeoutSesion);
            if (sesiones.size() >= maxSesiones) {
                throw new IllegalStateException("Se alcanzo el limite maximo de sesiones web activas.");
            }
        }
        sesiones.put(token.trim(), entrada);
    }

    public void eliminar(String token) {
        if (token != null && !token.isBlank()) {
            sesiones.remove(token.trim());
        }
    }

    public int limpiarExpiradas(Duration timeoutSesion) {
        Instant ahora = Autorizador.ahora();
        int removidas = 0;
        Iterator<Map.Entry<String, EntradaSesion>> it = sesiones.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, EntradaSesion> entry = it.next();
            EntradaSesion entrada = entry.getValue();
            synchronized (entrada.getLock()) {
                SesionUsuario su = Autorizador.obtenerSesion(entrada.getContexto());
                if (su == null || su.estaExpirada(timeoutSesion, ahora)) {
                    it.remove();
                    removidas++;
                }
            }
        }
        return removidas;
    }

    public int cantidadActivas() {
        return sesiones.size();
    }
}
