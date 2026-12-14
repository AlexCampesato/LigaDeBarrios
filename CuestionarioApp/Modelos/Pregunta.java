package Modelos;

public class Pregunta {
	
    private  int id;
    private String enunciado;
    private String respuestaCorrecta;
    private String creadaPor;
    private int aciertos;
    private int fallos;
    private String[] respuestasIncorrectas;
    private double puntaje; 
	private int cuantasVecesSalio;
	private boolean dificulad; //facil dificil 
	private  String categoria;


    public Pregunta(int id, String enunciado, String respuestaCorrecta, String creadaPor, String []respuestasIncorrectas) {
    	 if(respuestasIncorrectas == null || respuestasIncorrectas.length != 3){
        	 throw new IllegalArgumentException("Se necesitan 3 respuestas incorrectas");
        }
    	this.id = id;
        this.enunciado = enunciado;
        this.respuestaCorrecta = respuestaCorrecta;
        this.creadaPor = creadaPor;
        this.aciertos = 0;
        this.fallos = 0;
       	this.respuestasIncorrectas= respuestasIncorrectas;      
        	
        }  
    

    public void registrarRespuesta(boolean esCorrecta) {
        // incrementar aciertos si esCorrecta == true, o fallos si es false
    }

    public double getPorcentajeAcierto() {
        //  calcular (aciertos * 100.0) / total, cuidando división por 0 si total == 0
        return 0;
    }

    public int getId() { return id; }
    public String getEnunciado() { return enunciado; }
    public String getRespuestaCorrecta() { return respuestaCorrecta; }
    public String getCreadaPor() { return creadaPor; }
    public int getAciertos() { return aciertos; }
    public int getFallos() { return fallos; }
}





	//name -> run -> server socker -> cliente acept -> socket -> comunicador socket  ->

