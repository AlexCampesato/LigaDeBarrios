package Mains;
import Builder.BuilderServiceLocator;
import Builder.BuilderApp;
import Contenedores.ContenedorAutos;
import Controladores.AutoControlador;
import Parser.MensajeParser;
import Servicios.ServiceLocator;
import Framework.AppFramework;

public class Main {
     public static void main(String[] args) {
    	
		//builder services
    	
    	//builder.build; sesion.run();
    	 
		//ControladorFactory factory = new ControladorFactory(() -> new AutoControlador(contenedor));

        ServiceLocator serviceLocator = new BuilderServiceLocator()
        	        .agregar("autos", new ContenedorAutos())
        	        .build();
         
         
		 //objeto Builderapp que va a guardar el registro de recursos y factories.
   
    	AppFramework app = new BuilderApp()
        .controlador("auto", () -> new AutoControlador(serviceLocator))
        .setParser(new MensajeParser())
        .usarConsola()          // o .usarSockets().setPuerto(5000)
        .build();

		app.run();
         
    	 
    	// StringBuilder sb = new StringBuilder();
    	 
    	// sb.append("ho");
    	// sb.append("la");
    	// String s = sb.toString();
    	 //o con factory 
        

       //main -> builder app -> buildersesion, builder locator .... crear sesion factory para crear controladores . 
      //agregar pregunta con factory 
    	 
    	
    }
}