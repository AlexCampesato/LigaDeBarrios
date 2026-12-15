package Contenedores;

import java.util.ArrayList;
import java.util.List;
import Modelos.Pregunta;

public class ContenedorPreguntas {
    private  List<Pregunta> preguntas = new ArrayList<>();
    private int siguienteId = 1;

 
    //  crear Pregunta con siguienteId++, guardarla en la lista y devolverla

    public void synchronized Pregunta agregarPregunta(String enunciado, String respuestaCorrecta, String creadaPor) {
    }

    //  recorrer preguntas y devolver la que coincida con id (o null si no existe)

	public  Pregunta buscarPorId(int id) {
		for (Pregunta pregunta : preguntas) {
			if(pregunta.getId()==id) {
				return pregunta;
			}
		}
		return null;
	
	}
	
	  // devolver un String con el listado de preguntas (#id - enunciado - creadaPor)

	public synchronized List<Pregunta> listarPreguntas() {
	    List<Pregunta> preguntasCargadas = preguntas;
	    return preguntasCargadas;
	//agregar validacion por posible null
	}
	
	public synchronized  obtenerEstadisticasTotales () {
		// filtrar preguntas con respuestas > 0
        List<Pregunta> respondidas = new ArrayList<>();
        for (Pregunta pregunta : preguntas) {
            if (pregunta.getAciertos() + pregunta.getFallos() > 0) {
                respondidas.add(pregunta);
            }
        }
        respondidas.sort((a, b) -> Double.compare(b.getPorcentajeAcierto(), a.getPorcentajeAcierto()));

        List<Preguntas> ranking = respondidas;
        for (Preguntas preguntas : respondidas[4]) {
        	 ranking.add(respondidas[preguntas]);
		}
        
       
        
        // 5 con mayor cantidad de aciertos 
        String resultado = "=== Estadisticas de preguntas ===\n";
        for (Pregunta pregunta : ranking) {
        	resultado += "#" + pregunta.getId() + " - " + pregunta.getEnunciado()                    + " | aciertos: " + pregunta.getAciertos()
                    + " | fallos: " + pregunta.getFallos()
                    + " | " + String.format("%.1f", pregunta.getPorcentajeAcierto()) + "%\n";
	}
		
		//se puede implementar para cada una 
        
        
		//ordenar mejor respondidas y peor respondidas por % de acierto
		
		return "TODO: implementar ranking de preguntas mejor y peor respondidas";
	    return " implementar ranking de preguntas mejor y peor respondidas";
	    }
		
	
	
	
	obtenerAlAzar(int cantidad): devuelve una lista con cantidad preguntas distintas elegidas al azar. Lo usa juego para armar una partida.
	hace una copia de la lista (new ArrayList<>(preguntas));
	la mezcla con Collections.shuffle(copia);
	devuelve las primeras cantidad, o todas si hay menos.


}

