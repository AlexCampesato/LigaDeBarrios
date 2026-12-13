package Parser;

public class MensajeParser {

	// Formato: recurso=modelo!accion=metodo!clave=valor/clave2=valor2
	// Ejemplo: recurso=auto!accion=alta!patente=AB123CD/velocidad=120

	public Mensaje parse(String mensaje) {

		// Valida que el mensaje no venga vacio
		if (mensaje == null || mensaje.trim().isEmpty()) {
			throw new IllegalArgumentException("El mensaje no puede estar vacio.");
		}

		// Separa recurso, accion y parametros
		String[] segmentos = mensaje.trim().split("!");

		// Tiene que haber al menos recurso y accion
		if (segmentos.length < 2) {
			throw new IllegalArgumentException("Formato invalido. Use: recurso=x!accion=y!clave=valor/...");
		}

		// segmentos[0] = "recurso=modelo"
		// split con limite 2: corta solo en el primer "="
		String[] parteRecurso = segmentos[0].split("=", 2);
		if (parteRecurso.length < 2 || !parteRecurso[0].trim().equalsIgnoreCase("recurso")) {
			throw new IllegalArgumentException("Falta el segmento 'recurso=...' al inicio.");
		}
		String recurso = parteRecurso[1].trim();

		// segmentos[1] = "accion=metodo"
		String[] parteAccion = segmentos[1].split("=", 2);
		if (parteAccion.length < 2 || !parteAccion[0].trim().equalsIgnoreCase("accion")) {
			throw new IllegalArgumentException("Falta el segmento 'accion=...' en segundo lugar.");
		}
		String accion = parteAccion[1].trim();

		// segmentos[2] = "clave=valor/clave2=valor2" (opcional)
		String[] parametros = new String[0];
		if (segmentos.length > 2 && !segmentos[2].trim().isEmpty()) {
			parametros = segmentos[2].split("/");
		}

		return new Mensaje(recurso, accion, parametros);
	}
}