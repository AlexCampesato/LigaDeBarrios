package Modelos;

import java.util.ArrayList;
import java.util.List;

//Partida terminada de un jugador. Se guarda en el historial y la usan los reportes.

public class Partida {
	
	
		private String nombreJugador;   
		private int cantRespondidas;
		private int aciertos;
		private int puntajeTotal;
		private String modo;            // "clasico" o "examen"
		private List<String> insignias; // categorías acertadas en modo clásico (vacía en examen)

		
		public Partida(String nombreJugador, String modo , int cantRespondidas, int aciertos
				, int puntajeTotal, List<String> insignias) {
			this.nombreJugador = nombreJugador;
			this.cantRespondidas = cantRespondidas;
			this.aciertos = aciertos;
			this.puntajeTotal = puntajeTotal;
			this.modo = modo;
			// Copia: si quien la creó sigue modificando su lista, la partida no cambia
			this.insignias = (insignias != null) ? new ArrayList<>(insignias) : new ArrayList<>();
		}
		
		
		
		
		public String getNombreJugador() { return nombreJugador; }
		public int getCantRespondidas() { return cantRespondidas; }
		public int getAciertos() { return aciertos; }
		public int getPuntajeTotal() { return puntajeTotal; }
		public String getModo() { return modo; }
	
		
		// Copia: quien la reciba no puede modificar la lista de la partida
		public List<String> getInsignias() { return new ArrayList<>(insignias); }

		public int getCantidadInsignias() { return insignias.size(); }

		// Los errores se calculan: no hace falta guardarlos
		public int getErrores() { return cantRespondidas - aciertos; }
		
		// Modo examen: aprueba con 60% o más de aciertos
		public boolean aprobo() {
			if (cantRespondidas == 0) {
				return false;
			}
			return aciertos * 100.0 / cantRespondidas >= 60;
		}
		
		@Override
		public String toString() {
			String texto = nombreJugador + " | " + modo + " | " + puntajeTotal + " pts | "
					+ aciertos + "/" + cantRespondidas + " aciertos";

			if ("examen".equals(modo)) {
				texto += aprobo() ? " | APROBADO" : " | DESAPROBADO";
			} else if (insignias.isEmpty()) {
				texto += " | sin insignias";
			} else {
				texto += " | insignias: " + String.join(", ", insignias);
			}
			return texto;
		}
		
}
