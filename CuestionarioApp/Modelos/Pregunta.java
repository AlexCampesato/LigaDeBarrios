package Modelos;

import java.util.List;

public class Pregunta {
	
    private  int id;
    private String enunciado;
    private String respuestaCorrecta;
    private String creadaPor;
    private int aciertos;
    private int fallos;
    private String[] respuestasIncorrectas;
    private int puntaje; 
	private int cuantasVecesSalio;
	private boolean dificulad; //facil dificil 
	private static List<String> CATEGORIAS = List.of("historia", "ciencia", "deporte", "geografia", "arte");

	private  String categoria;


    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor, String []respuestasIncorrectas
    		,String categoria, boolean dificultad ) {
    	 if(respuestasIncorrectas == null || respuestasIncorrectas.length != 3){
        	 throw new IllegalArgumentException("Se necesitan 3 respuestas incorrectas");
        }
    	 if (categoria == null || !CATEGORIAS.contains(categoria.trim().toLowerCase())) {
     		throw new IllegalArgumentException("Categoria invalida. Use: " + CATEGORIAS);
     	}
    	this.id = id;
        this.enunciado = enunciado;
        this.respuestaCorrecta = respuestaCorrecta;
        this.creadaPor = creadaPor;
        this.aciertos = 0;
        this.fallos = 0;
       	this.respuestasIncorrectas= respuestasIncorrectas;      
    	this.categoria = categoria.trim().toLowerCase();
    	this.dificulad= dificultad;
    }  
    
 // Suma un acierto o un fallo.

    public synchronized void   registrarRespuesta(boolean esCorrecta) {
    	  if (esCorrecta) {
 	        aciertos++;
	    } else {
  	        fallos++;
  	    }
    }

	public static List<String> getCategorias() { return CATEGORIAS; }
	public String getCategoria() { return categoria; }

    
	// Porcentaje de aciertos sobre el total de veces que se respondió
    //calculos de cantidad y porcentaje  con syncronicen para varias conexiones 
    public synchronized  double getPorcentajeAcierto() {
        //  calcular (aciertos * 100.0) / total, cuidando división por 0 si total == 0
    	int total = aciertos + fallos;
 	    if (total == 0) {
 	        return 0;
 	    }
 	    return aciertos * 100.0 / total;
        
    }


	// Compara la respuesta del jugador con la correcta, sin importar mayúsculas ni espaciosñ
	public boolean esCorrecta(String respuesta) {
	    if (respuesta == null) {
	        return false;
	    }
	    return respuestaCorrecta.equalsIgnoreCase(respuesta.trim());
	}

	
	
	public String[] getRespuestasIncorrectas() {
	    return respuestasIncorrectas;
	}


    public int getId() { return id; }
    public String getEnunciado() { return enunciado; }
    public String getRespuestaCorrecta() { return respuestaCorrecta; }
    public String getCreadaPor() { return creadaPor; }
    public synchronized int getAciertos() { return aciertos; }
    public synchronized int getFallos() { return fallos; }

    //String.format("%.1f", ...) muestra el porcentaje con decimal, 66.7% en lugar de 66.66666666666667%
	@Override
	public String toString() {
		return "#" + id + " - " + enunciado
				+ " (creada por " + creadaPor + ", "
				+ String.format("%.1f", getPorcentajeAcierto()) + "% de acierto)";
	}
	//name -> run -> server socker -> cliente acept -> socket -> comunicador socket  ->

}