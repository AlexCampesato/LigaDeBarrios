package Contenedores;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import Modelos.Partida;
import Modelos.Pregunta;

public class ContenedorHistorial {

	private List<Partida> partidas = new ArrayList<>();

	public synchronized void registrarPartida(Partida partidaNueva) {
		partidas.add(partidaNueva);
	}

	//historial de partidas de un jugador
	public synchronized int cantPartidasDe(String jugador) {
		int cont = 0;
		for (Partida partida : partidas) {
			if (partida.getNombreJugador().equalsIgnoreCase(jugador)) {
				cont++;
			}
		}
		return cont;
	}

	public synchronized String cantidadInsigniasDeJugador(String jugador) {
		//busca nombre de jugador en partidas
		Map<String, Integer> conteo = new HashMap<>();
		for (Partida partida : partidas) {
			if (partida.getNombreJugador().equalsIgnoreCase(jugador)) {
				for (String categoria : partida.getInsignias()) {
					Integer cantidad = conteo.get(categoria);
					if (cantidad == null) {
						conteo.put(categoria, 1);            // primera vez que la gana
					} else {
						conteo.put(categoria, cantidad + 1); // ya tenia cagtegoria cargada y suma una
					}
				}
			}
		}

		//string de cantidad
		String resultado = "Insignias de " + jugador + ":\n";
		int total = 0;
		for (String categoria : Pregunta.getCategorias()) {
			Integer cantidad = conteo.get(categoria);
			if (cantidad == null) {
				cantidad = 0;
			}
			resultado += categoria + ": " + cantidad + "\n";
			total += cantidad;
		}
		resultado += "Total: " + total;
		return resultado;
	}

	//ranking(int cantidad): suma el puntaje de cada jugador entre todas sus partidas, ordena de mayor a menor y devuelve los primeros N como texto;
	public synchronized String rankingJugadores(int cantidad) {
		if (partidas.isEmpty()) {
			return "Todavía no hay partidas finalizadas.";
		}
		Map<String, Integer> puntajes = new HashMap<>();
		for (Partida p : partidas) {
			puntajes.put(p.getNombreJugador(),
					puntajes.getOrDefault(p.getNombreJugador(), 0) + p.getPuntajeTotal());
		}
		List<Map.Entry<String, Integer>> lista = new ArrayList<>(puntajes.entrySet());
		lista.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

		int limite = Math.min(cantidad, lista.size());
		StringBuilder sb = new StringBuilder("=== Ranking de Jugadores ===\n");
		for (int i = 0; i < limite; i++) {
			Map.Entry<String, Integer> e = lista.get(i);
			sb.append(i + 1).append(") ").append(e.getKey())
			  .append(" - ").append(e.getValue()).append(" pts\n");
		}
		return sb.toString();
	}
}