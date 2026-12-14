package Modelos;
//Partida terminada de un jugador. Se guarda en el historial y la usan los reportes.

public class Partida {
	
	
		private String nombreJugador;   
		private int cantRespondidas;
		private int aciertos;
		private int puntajeTotal;
		
		private  String categoriaGanadora;
		
		public Partida(String nombreJugador, int cantRespondidas, int aciertos, int puntajeTotal, String categoriaGanadora) {
			this.nombreJugador = nombreJugador;
			this.cantRespondidas = cantRespondidas;
			this.aciertos = aciertos;
			this.puntajeTotal = puntajeTotal;
			this.categoriaGanadora = categoriaGanadora;
		}
		public String getNombreJugador() { return nombreJugador; }
		public int getCantRespondidas() { return cantRespondidas; }
		public int getAciertos() { return aciertos; }
		public int getPuntaje() { return puntajeTotal; }
		public String getCategoriaGanadora() { return categoriaGanadora; }

		// Los errores se calculan: no hace falta guardarlos
		public int getErrores() { return cantRespondidas - aciertos; }

		@Override
		public String toString() {
			return nombreJugador + " | " + puntajeTotal + " pts | "
					+ aciertos + "/" + cantRespondidas + " aciertos"
					+ " | mejor categoria: " + categoriaGanadora;
		}
}
