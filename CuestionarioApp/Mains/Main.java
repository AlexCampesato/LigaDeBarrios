package Mains;

import java.util.ArrayList;
import App.OchurusApp;
import Builder.BuilderApp;
import Builder.BuilderServiceLocator;
import Builder.BuilderSesion;
import Comunicadores.ComunicadorConsola;
import Contenedores.ContenedorPreguntas;
import Contenedores.ContenedorHistorial;
import Controladores.ControllerLocator;
import Controladores.ControladorReportes;
import Interfaces.Comunicador;
import Parser.MensajeParser;
import Servicios.ServiceLocator;
import Sesiones.Sesion;
import java.util.List;
import Modelos.Partida;
public class Main {

    public static void main(String[] args) {
    		
    	//builder conoce metodos de sl porque lo construye 
    	//Servicios compartidos, se cren una sola vez
    	ServiceLocator sl = new BuilderServiceLocator()
    			.agregar("historial",  new ContenedorHistorial())
    			.agregar("preguntas",   new ContenedorPreguntas())
    			//agregar contenedor de reportes
    			.build();
    	
    	
    	//preguntas de prueba
    	String [] pregInco = {"2022","2020", "2019"};
    	((ContenedorPreguntas)sl.obtener("preguntas")).agregarPregunta("Que año es", "2026", "Natali", pregInco, "historia", false);
    	
    	//.agregar("preguntas", new ContenedorPreguntas())
		//.agregar("historial", new ContenedorHistorial())

		// Partidas de ejemplo, para probar los reportes sin el controlador de juego
		//registrarPartida(new Partida("Natali", "clasico", 5, 3, 30, List.of("historia", "arte")));
		//registrarPartida(new Partida("Natali", "clasico", 5, 1, 10, List.of("historia")));
		//registrarPartida(new Partida("Juan", "examen", 5, 4, 40, null));
		
//		n, BuilderSesion crea los controladores con sus factories. La lambda les pasa el Service Locator: () -> new ControladorPreguntas(sl). En el constructor, el controlador:
	//
//			llama a super(sl);
//			pide el contenedor con getServiceLocator().obtener("preguntas");
//			lo castea a ContenedorPreguntas y lo guarda en un atributo propio.
//		Resumen del recorrido
//		MainCuestionario crea ContenedorPreguntas → lo registra en el Service Locator con la clave "preguntas" → cada controlador, al crearse,
//		lo pide con esa clave → todos trabajan sobre el mismo contenedor
//    	//builder app
    	
    	//builder services
    	
    	//builder.build; sesion.run();
    	// ControllerLocator locator = new ControllerLocator();
    	  

    	// AutoControlador controladorA = new AutoControlador(contenedor);
         //locator.registrar("auto", controladorA);
       
         
         
//    	 Sesion sesionInicial = new BuilderSesion()
//    			 .setComunicador(new ComunicadorConsola())
//    			 .setParser(new MensajeParser())
//    			 .setLocator(locator)
//    			 .build();
//    		
    	// App: por ahora solo el controlador de reportes (los de juego y preguntas se agregan despues)
 		OchurusApp app = new BuilderApp()
 				.controlador("reporte", () -> new ControladorReportes(sl))
 				.setParser(new MensajeParser())
 				.usarConsola()
 				.build();
    	// StringBuilder sb = new StringBuilder();
    	 
    	// sb.append("ho");
    	// sb.append("la");
    	// String s = sb.toString();
    	 //o con factory 
        

       //main -> builder app -> buildersesion, builder locator .... crear sesion factory para crear controladores . 
      //agregar pregunta con factory 
    	 
    	 app.run();
    }
}